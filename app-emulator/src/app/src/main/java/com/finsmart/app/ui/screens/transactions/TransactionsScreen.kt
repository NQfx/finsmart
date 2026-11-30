package com.finsmart.app.ui.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.remote.TransactionRead
import com.finsmart.app.data.remote.TxCategory
import com.finsmart.app.ui.screens.import.BackCircleButton
import com.finsmart.app.ui.screens.import.GreenButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val items: List<TransactionRead> = emptyList(),
    val errorMessage: String? = null,
)

class TransactionsViewModel(private val container: AppContainer) : ViewModel() {

    var state by mutableStateOf(TransactionsUiState())
        private set

    init { reload() }

    fun reload() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, errorMessage = null)
            container.transactionsRepository.list().fold(
                onSuccess = { state = TransactionsUiState(isLoading = false, items = it) },
                onFailure = { state = TransactionsUiState(isLoading = false, errorMessage = it.message) },
            )
        }
    }
}

@Composable
fun TransactionsScreen(
    onBack: () -> Unit,
    onAddTransaction: () -> Unit,
    container: AppContainer,
) {
    val vm: TransactionsViewModel = viewModel(factory = vmFactory { TransactionsViewModel(container) })
    val state = vm.state

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) vm.reload() }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        BackCircleButton(onClick = onBack)

        Spacer(Modifier.height(16.dp))
        Text("Транзакции", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)

        Spacer(Modifier.height(16.dp))
        GreenButton("+ Добавить операцию", onClick = onAddTransaction)
        Spacer(Modifier.height(16.dp))

        when {
            state.isLoading -> Unit
            state.errorMessage != null && state.items.isEmpty() -> Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ImportColors.CardBgDark).padding(16.dp)
            ) { Text(state.errorMessage, color = ImportColors.RedText, fontSize = 13.sp) }
            state.items.isEmpty() -> Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ImportColors.CardBgDark)
                    .padding(horizontal = 16.dp, vertical = 32.dp)
            ) {
                Text(
                    "Транзакций ещё нет.\nДобавьте операцию вручную или загрузите выписку.",
                    fontSize = 13.sp, color = ImportColors.TextTertiary,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> {
                val income = state.items.filter { isIncome(it) }.sumOf { amountRub(it) }
                val expense = state.items.filter { !isIncome(it) }.sumOf { amountRub(it) }
                TotalsCard(income, expense)
                Spacer(Modifier.height(12.dp))
                state.items.forEachIndexed { index, tx ->
                    TransactionRow(tx)
                    if (index != state.items.lastIndex) {
                        HorizontalDivider(color = ImportColors.DashedBorder, thickness = 0.7.dp, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun amountRub(tx: TransactionRead): Long =
    tx.amount.toBigDecimalOrNull()?.toLong() ?: 0L

private fun isIncome(tx: TransactionRead): Boolean = tx.type.equals("income", ignoreCase = true)

@Composable
private fun TotalsCard(income: Long, expense: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBg).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Доходы", fontSize = 11.sp, color = ImportColors.TextTertiary)
            Text("+${formatRub(income)} ₽", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ImportColors.GreenText)
        }
        Column {
            Text("Расходы", fontSize = 11.sp, color = ImportColors.TextTertiary)
            Text("-${formatRub(expense)} ₽", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ImportColors.RedText)
        }
    }
}

@Composable
private fun TransactionRow(tx: TransactionRead) {
    val income = isIncome(tx)
    val rub = amountRub(tx)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(TxCategory.label(tx.category), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ImportColors.TextPrimary)
            Text(formatDate(tx.ts), fontSize = 11.sp, color = ImportColors.TextTertiary, modifier = Modifier.padding(top = 2.dp))
        }
        Text(
            (if (income) "+" else "-") + formatRub(abs(rub)) + " ₽",
            fontSize = 14.sp, fontWeight = FontWeight.Bold,
            color = if (income) ImportColors.GreenText else ImportColors.TextSecondary,
        )
    }
}

internal fun formatRub(value: Long): String =
    abs(value).toString().reversed().chunked(3).joinToString(" ").reversed()

internal fun formatDate(ts: String): String = try {
    val instant = Instant.parse(ts)
    val day = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    val month = when (day.monthValue) {
        1 -> "янв"; 2 -> "фев"; 3 -> "мар"; 4 -> "апр"; 5 -> "май"; 6 -> "июн"
        7 -> "июл"; 8 -> "авг"; 9 -> "сен"; 10 -> "окт"; 11 -> "ноя"; else -> "дек"
    }
    "${day.dayOfMonth} $month"
} catch (_: Exception) {
    ts.take(10)
}
