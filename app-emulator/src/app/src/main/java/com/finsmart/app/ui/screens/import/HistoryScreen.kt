package com.finsmart.app.ui.screens.import

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    container: AppContainer,
) {
    val viewModel: HistoryViewModel =
        viewModel(factory = vmFactory { HistoryViewModel(container) })
    val state = viewModel.state

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        BackCircleButton(onClick = onBack)

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "История загрузок",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = ImportColors.TextPrimary,
        )
        Text(
            "Загруженные выписки этого устройства",
            fontSize = 14.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier.padding(top = 2.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))

        when {
            state.isLoading -> Unit

            state.records.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Пока нет загруженных выписок.\nЗагрузите первую на экране импорта.",
                        fontSize = 13.sp,
                        color = ImportColors.TextTertiary,
                        modifier = Modifier.padding(top = 32.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }

            else -> {
                state.records.forEachIndexed { index, record ->
                    HistoryRecordCard(record)
                    if (index != state.records.lastIndex) {
                        HorizontalDivider(
                            color = ImportColors.DashedBorder,
                            thickness = (0.7).dp,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }

        if (state.records.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            DarkButton("Очистить историю", onClick = { viewModel.clear() }, modifier = Modifier.fillMaxWidth())
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun HistoryRecordCard(record: com.finsmart.app.data.local.HistoryRecord) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            record.fileName,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = ImportColors.TextPrimary,
        )
        Text(
            formatSavedAt(record.savedAtMillis),
            fontSize = 12.sp,
            color = ImportColors.TextTertiary,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            record.periodLabel,
            fontSize = 13.sp,
            color = ImportColors.TextSecondary,
        )
        val net = record.netIncomeRub
        Text(
            "${record.transactionCount} транзакции • чистый доход " +
                (if (net >= 0) "+" else "-") + "${formatRubles(kotlin.math.abs(net))} ₽",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (net >= 0) ImportColors.GreenText else ImportColors.RedText,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
