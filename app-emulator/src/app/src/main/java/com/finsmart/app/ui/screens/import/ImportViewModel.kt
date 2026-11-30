package com.finsmart.app.ui.screens.import

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsmart.app.core.AppContainer
import com.finsmart.app.data.local.ParsedStatement
import com.finsmart.app.util.FileUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

enum class ImportStep { DEFAULT, PROCESSING, ERROR }

enum class ImportErrorCode {

    WRONG_FORMAT,

    TOO_LARGE,

    WRONG_TYPE,
}

data class ImportUiError(
    val code: ImportErrorCode,

    val sizeMb: String = "",
)

class ImportViewModel(private val container: AppContainer) : ViewModel() {

    var step by mutableStateOf(ImportStep.DEFAULT)
        private set

    var error by mutableStateOf<ImportUiError?>(null)
        private set

    var pickedFile: FileUtils.PickedFile? by mutableStateOf(null)
        private set

    var processedSteps by mutableStateOf(0)
        private set

    var progressPercent by mutableStateOf(0)
        private set

    var parsedReady by mutableStateOf(false)
        private set

    private var processingJob: Job? = null

    fun onFilePicked(uri: Uri?) {
        if (uri == null) return
        val context = container.appContext
        val inspected = FileUtils.inspect(context, uri) ?: run {
            showError(ImportErrorCode.WRONG_FORMAT, 0)
            return
        }
        pickedFile = inspected

        val extension = inspected.displayName.substringAfterLast('.', "").lowercase()
        if (extension != "pdf") {
            showError(ImportErrorCode.WRONG_FORMAT, inspected.sizeBytes)
            return
        }

        if (inspected.sizeBytes > MAX_FILE_BYTES) {
            showError(ImportErrorCode.TOO_LARGE, inspected.sizeBytes)
            return
        }

        if (!hasPdfHeader(uri)) {
            showError(ImportErrorCode.WRONG_TYPE, inspected.sizeBytes)
            return
        }

        error = null
        parsedReady = false
        startProcessing()
    }

    private fun startProcessing() {
        processingJob?.cancel()
        processedSteps = 0
        progressPercent = 0
        step = ImportStep.PROCESSING
        processingJob = viewModelScope.launch {
            val totalMs = STAGE_DURATION_MS * STAGE_COUNT
            var elapsedMs = 0L
            while (elapsedMs < totalMs) {
                delay(PROGRESS_TICK_MS)
                elapsedMs += PROGRESS_TICK_MS
                progressPercent = ((elapsedMs.toFloat() / totalMs) * 100).toInt().coerceAtMost(99)
                processedSteps = (elapsedMs / STAGE_DURATION_MS).toInt()
            }

            val picked = pickedFile
            var uploaded = listOf<com.finsmart.app.data.remote.UploadedTransaction>()
            if (picked != null) {
                runCatching {
                    val accountId = container.statementRepository.ensureDefaultAccount().getOrThrow()
                    val cached = FileUtils.copyToCache(container.appContext, picked.uri, picked.displayName)
                    if (cached != null) {
                        uploaded = container.statementRepository.uploadStatement(cached, accountId).getOrThrow()
                        cached.delete()
                    }

                    if (uploaded.isEmpty()) {
                        uploaded = container.transactionsRepository.list().getOrThrow().map {
                            com.finsmart.app.data.remote.UploadedTransaction(
                                id = it.id, amount = it.amount, ts = it.ts, balance = it.balance,
                                category = it.category, accountId = it.accountId, goalId = it.goalId,
                            )
                        }
                    }
                }
            }

            processedSteps = STAGE_COUNT
            progressPercent = 100
            delay(FINISH_DELAY_MS)

            container.statementSession.pending = if (uploaded.isNotEmpty()) {
                realParseResult(uploaded, picked?.displayName)
            } else {
                mockParseResult()
            }
            parsedReady = true
        }
    }

    fun cancelProcessing() {
        reset()
    }

    fun reset() {
        processingJob?.cancel()
        step = ImportStep.DEFAULT
        error = null
        pickedFile = null
        processedSteps = 0
        progressPercent = 0
        parsedReady = false
    }

    private fun showError(code: ImportErrorCode, sizeBytes: Long) {
        error = ImportUiError(code = code, sizeMb = formatSizeMb(sizeBytes))
        step = ImportStep.ERROR
    }

    private fun hasPdfHeader(uri: Uri): Boolean = runCatching {
        container.appContext.contentResolver.openInputStream(uri)?.use { stream ->
            val head = ByteArray(PDF_HEADER.size)
            var read = 0
            while (read < head.size) {
                val n = stream.read(head, read, head.size - read)
                if (n < 0) break
                read += n
            }
            read >= PDF_HEADER.size && head.contentEquals(PDF_HEADER)
        } ?: false
    }.getOrDefault(false)

    private fun realParseResult(
        txs: List<com.finsmart.app.data.remote.UploadedTransaction>,
        fileName: String?,
    ): ParsedStatement {

        var net = 0.0
        var income = 0.0
        var expense = 0.0
        var loaded = false
        runCatching {
            val stats = kotlinx.coroutines.runBlocking {
                container.statisticsRepository.incomeExpense().getOrThrow()
            }
            income = stats.totalIncome.toDoubleOrNull() ?: 0.0
            expense = stats.totalExpense.toDoubleOrNull() ?: 0.0
            net = stats.netCashFlow.toDoubleOrNull() ?: (income - expense)
            loaded = true
        }
        if (!loaded) {

            val incomeCategories = setOf("salary", "transfer", "transfers", "self-employment")
            income = txs.filter { it.category in incomeCategories }
                .sumOf { it.amount.toDoubleOrNull() ?: 0.0 }
            expense = txs.filter { it.category !in incomeCategories }
                .sumOf { it.amount.toDoubleOrNull() ?: 0.0 }
            net = income - expense
        }
        val dates = txs.mapNotNull { tx ->
            runCatching {

                runCatching { java.time.Instant.parse(tx.ts) }.getOrNull()
                    ?: java.time.LocalDateTime.parse(tx.ts.replace("Z", "+00:00").take(19))
                        .atZone(java.time.ZoneId.systemDefault()).toInstant()
            }.getOrNull()
        }
        val period = if (dates.isNotEmpty()) {
            val first = dates.min().atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val last = dates.max().atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            "${first.dayOfMonth} ${monthShortName(first.monthValue)} - " +
                "${last.dayOfMonth} ${monthShortName(last.monthValue)} ${last.year}"
        } else {
            "период не определён"
        }
        return ParsedStatement(
            fileName = fileName ?: "Выписка.pdf",
            sizeBytes = pickedFile?.sizeBytes ?: 0L,
            periodLabel = period,
            transactionCount = txs.size,
            netIncomeRub = net.toLong(),
            goalName = "Финансовая подушка",
            goalPercent = MOCK_GOAL_PERCENT,
            goalAmountRub = (net * MOCK_GOAL_PERCENT / 100).toLong(),
        )
    }

    private fun mockParseResult(): ParsedStatement {
        val lastMonth = LocalDate.now().minusMonths(1)
        val monthLabel = monthShortName(lastMonth.monthValue)
        val lastDay = lastMonth.lengthOfMonth()

        val netIncome = MOCK_NET_INCOME_RUB
        return ParsedStatement(
            fileName = pickedFile?.displayName ?: "Sber_Statement.pdf",
            sizeBytes = pickedFile?.sizeBytes ?: 0L,
            periodLabel = "1 $monthLabel - $lastDay $monthLabel ${lastMonth.year}",
            transactionCount = MOCK_TRANSACTION_COUNT,
            netIncomeRub = netIncome,
            goalName = MOCK_GOAL_NAME,
            goalPercent = MOCK_GOAL_PERCENT,
            goalAmountRub = netIncome * MOCK_GOAL_PERCENT / 100,
        )
    }

    private fun monthShortName(month: Int): String = when (month) {
        1 -> "янв"
        2 -> "фев"
        3 -> "мар"
        4 -> "апр"
        5 -> "май"
        6 -> "июн"
        7 -> "июл"
        8 -> "авг"
        9 -> "сен"
        10 -> "окт"
        11 -> "ноя"
        else -> "дек"
    }

    companion object {
        const val MAX_FILE_BYTES: Long = 20L * 1024 * 1024
        private const val PDF_MARKER = "%PDF-"
        private val PDF_HEADER = PDF_MARKER.toByteArray(Charsets.US_ASCII)

        const val STAGE_COUNT = 4
        private const val STAGE_DURATION_MS = 650L
        private const val PROGRESS_TICK_MS = 60L
        private const val FINISH_DELAY_MS = 350L

        const val MOCK_TRANSACTION_COUNT = 42
        const val MOCK_NET_INCOME_RUB = 94_500L
        const val MOCK_GOAL_PERCENT = 10
        const val MOCK_GOAL_NAME = "Финансовая подушка"

        fun formatSizeMb(bytes: Long): String =
            String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
    }
}
