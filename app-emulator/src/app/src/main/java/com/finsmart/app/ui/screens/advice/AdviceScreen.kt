package com.finsmart.app.ui.screens.advice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.StatisticsRepository
import com.finsmart.app.data.remote.DailyReport
import com.finsmart.app.data.remote.MonthlyReport
import com.finsmart.app.ui.screens.import.DarkButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch

enum class ReportPeriod { DAY, MONTH }

data class AdviceUiState(
    val period: ReportPeriod = ReportPeriod.DAY,
    val isLoading: Boolean = true,
    val daily: DailyReport? = null,
    val monthly: MonthlyReport? = null,
    val errorMessage: String? = null,
)

class AdviceViewModel(private val repo: StatisticsRepository) : ViewModel() {
    var state by mutableStateOf(AdviceUiState())
        private set

    init { load(ReportPeriod.DAY) }

    fun load(period: ReportPeriod) {
        state = state.copy(period = period, isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (period) {
                ReportPeriod.DAY -> repo.dailyReport().fold(
                    onSuccess = { state = state.copy(isLoading = false, daily = it) },
                    onFailure = { state = state.copy(isLoading = false, errorMessage = it.message) },
                )
                ReportPeriod.MONTH -> repo.monthlyReport().fold(
                    onSuccess = { state = state.copy(isLoading = false, monthly = it) },
                    onFailure = { state = state.copy(isLoading = false, errorMessage = it.message) },
                )
            }
        }
    }
}

@Composable
fun AdviceScreen(container: AppContainer) {
    val vm: AdviceViewModel = viewModel(factory = vmFactory { AdviceViewModel(container.statisticsRepository) })
    val state = vm.state

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        Text("Советы", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = ImportColors.GreenText)
        Text(
            "Разбор ваших финансов и рекомендации",
            fontSize = 13.sp, color = ImportColors.TextSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            PeriodTab("За день", state.period == ReportPeriod.DAY, Modifier.weight(1f)) { vm.load(ReportPeriod.DAY) }
            PeriodTab("За месяц", state.period == ReportPeriod.MONTH, Modifier.weight(1f)) { vm.load(ReportPeriod.MONTH) }
        }
        Spacer(Modifier.height(16.dp))

        when {
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ImportColors.GreenButton, modifier = Modifier.size(28.dp))
            }
            state.errorMessage != null -> {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(ImportColors.CardBgDark).padding(16.dp)
                ) {
                    Column {
                        Text(state.errorMessage, color = ImportColors.RedText, fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        DarkButton("Повторить", onClick = { vm.load(state.period) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            state.period == ReportPeriod.DAY && state.daily != null -> {
                val r = state.daily!!
                AdviceCard("Коротко", r.summary, ImportColors.BlueText, "✦")
                Spacer(Modifier.height(12.dp))
                AdviceCard("Что хорошо", r.successes, ImportColors.GreenText, "✓")
                Spacer(Modifier.height(12.dp))
                AdviceCard("На что обратить внимание", r.problems, ImportColors.RedText, "!")
                Spacer(Modifier.height(12.dp))
                AdviceCard("Рекомендации", r.interpretation, ImportColors.GreenText, "→")
            }
            state.period == ReportPeriod.MONTH && state.monthly != null -> {
                val r = state.monthly!!
                AdviceCard(
                    "Коротко", r.summary, ImportColors.BlueText, "✦",
                    verdict = verdictLabel(r.verdictStatus),
                )
                Spacer(Modifier.height(12.dp))
                AdviceCard("Что хорошо", r.successes, ImportColors.GreenText, "✓")
                Spacer(Modifier.height(12.dp))
                AdviceCard("На что обратить внимание", r.problems, ImportColors.RedText, "!")
                Spacer(Modifier.height(12.dp))
                AdviceCard("Рекомендации", r.interpretation, ImportColors.GreenText, "→")
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun verdictLabel(code: String): String = when (code) {
    "excellent" -> "Отлично"
    "good" -> "Хорошо"
    "well" -> "Нормально"
    "bad" -> "Плохо"
    "terrible" -> "Очень плохо"
    else -> code
}

@Composable
private fun PeriodTab(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ImportColors.GreenButton else ImportColors.CardBg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = if (active) Color.White else ImportColors.TextSecondary,
        )
    }
}

@Composable
private fun AdviceCard(
    title: String,
    text: String,
    accent: Color,
    mark: String,
    verdict: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(mark, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(Modifier.size(8.dp))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = accent)
            if (verdict != null) {
                Spacer(Modifier.weight(1f))
                Text(verdict, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
            }
        }
        Spacer(Modifier.height(8.dp))
        MarkdownText(text = text, color = ImportColors.TextPrimary)
    }
}
