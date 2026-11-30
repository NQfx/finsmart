package com.finsmart.app.ui.screens.import

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.local.HistoryRecord
import com.finsmart.app.data.local.MockTransactions
import com.finsmart.app.data.local.ParsedStatement
import com.finsmart.app.data.local.TransactionsData
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

data class PreviewUiState(
    val parsed: ParsedStatement? = null,
    val saving: Boolean = false,
)

class StatementPreviewViewModel(
    private val container: AppContainer,
) : ViewModel() {

    var state by mutableStateOf(PreviewUiState(parsed = container.statementSession.pending))
        private set

    fun confirmImport(onSaved: () -> Unit) {
        val parsed = state.parsed ?: return
        if (state.saving) return
        viewModelScope.launch {
            state = state.copy(saving = true)
            container.statementHistory.addForUser(
                HistoryRecord.fromParsed(parsed, System.currentTimeMillis(), container.tokenStore.userKey)
            )

            container.transactionsStore.replace(
                TransactionsData(
                    fileName = parsed.fileName,
                    transactions = MockTransactions.generate(
                        count = parsed.transactionCount,
                        netIncomeRub = parsed.netIncomeRub,
                    ),
                ),
            )
            container.statementSession.consume()
            onSaved()
        }
    }
}

@Composable
fun StatementPreviewScreen(
    onConfirmed: () -> Unit,
    container: AppContainer,
) {
    val viewModel: StatementPreviewViewModel =
        viewModel(factory = vmFactory { StatementPreviewViewModel(container) })
    val parsed = viewModel.state.parsed

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(
            modifier = Modifier
                .height(48.dp)
                .weight(1f),
        )

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SuccessCircle()
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            "Выписка обработана!",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = ImportColors.TextPrimary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Text(
            "Личные данные очищены, транзакции структурированы",
            fontSize = 13.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        if (parsed != null) {
            Spacer(modifier = Modifier.height(20.dp))
            ParsingSummaryCard(parsed)
            Spacer(modifier = Modifier.height(12.dp))
            GoalCard(parsed)
        }

        Spacer(
            modifier = Modifier
                .height(32.dp)
                .weight(1f),
        )

        GreenButton(
            "Перейти к дашборду",
            onClick = { viewModel.confirmImport(onConfirmed) },
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SuccessCircle() {
    Canvas(modifier = Modifier.size(96.dp)) {
        val radius = size.minDimension / 2
        drawCircle(color = Color(0xFF0F2A1D), radius = radius)
        drawCircle(
            color = ImportColors.GreenButton,
            radius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
        )

        val stroke = 6.dp.toPx()
        drawLine(
            color = ImportColors.GreenText,
            start = Offset(radius * 0.58f, radius * 1.02f),
            end = Offset(radius * 0.88f, radius * 1.32f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ImportColors.GreenText,
            start = Offset(radius * 0.88f, radius * 1.32f),
            end = Offset(radius * 1.42f, radius * 0.72f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ParsingSummaryCard(parsed: ParsedStatement) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            "ИТОГИ ПАРСИНГА СБЕРА",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = ImportColors.TextTertiary,
        )
        Spacer(modifier = Modifier.height(12.dp))
        SummaryRow("Период выписки:", parsed.periodLabel)
        Spacer(modifier = Modifier.height(8.dp))
        SummaryRow("Распознано операций:", "${parsed.transactionCount} транзакции")
        Spacer(modifier = Modifier.height(8.dp))
        val net = parsed.netIncomeRub
        SummaryRow(
            "Чистый доход за период:",
            (if (net >= 0) "+" else "-") + "${formatRubles(kotlin.math.abs(net))} ₽",
            valueColor = if (net >= 0) ImportColors.GreenText else ImportColors.RedText,
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = ImportColors.DashedBorder, thickness = (0.7).dp)
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = ImportColors.TextPrimary,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            fontSize = 13.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun GoalCard(parsed: ParsedStatement) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🎯", fontSize = 14.sp)
            Spacer(modifier = Modifier.padding(start = 2.dp))
            Text(
                "Цель «${parsed.goalName}»",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.GreenText,
            )
        }
        Text(
            "Автоматически распределено ${parsed.goalPercent}%: " +
                "+${formatRubles(parsed.goalAmountRub)} ₽",
            fontSize = 12.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

internal fun formatRubles(value: Long): String {
    val groups = StringBuilder()
    val digits = value.toString()
    digits.forEachIndexed { index, c ->
        groups.append(c)
        val left = digits.length - index - 1
        if (left > 0 && left % 3 == 0) groups.append(' ')
    }
    return groups.toString()
}

internal fun formatSavedAt(millis: Long): String =
    DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))
