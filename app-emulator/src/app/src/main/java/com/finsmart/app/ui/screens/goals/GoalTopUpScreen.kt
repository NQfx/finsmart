package com.finsmart.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.GoalsRepository
import com.finsmart.app.data.StatisticsRepository
import com.finsmart.app.data.local.Goal
import com.finsmart.app.ui.screens.import.BackCircleButton
import com.finsmart.app.ui.screens.import.GreenButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch

class GoalTopUpViewModel(
    private val goalsRepo: GoalsRepository,
    private val statistics: StatisticsRepository,
    private val goalId: String,
) : ViewModel() {
    var amount by mutableStateOf("15000")
        private set
    var goal by mutableStateOf<Goal?>(null)
        private set
    var availableRub by mutableStateOf<Long?>(null)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            goalsRepo.list().onSuccess { list -> goal = list.firstOrNull { it.id == goalId } }
            statistics.incomeExpense().onSuccess { stats ->
                availableRub = com.finsmart.app.data.availableFrom(stats)
            }
        }
    }

    fun onAmountChange(v: String) { amount = v.filter { it.isDigit() }.take(9) }

    fun confirm(onDone: () -> Unit) {
        val value = amount.toLongOrNull() ?: return
        val current = goal ?: return
        if (value <= 0 || isSaving) return
        viewModelScope.launch {
            isSaving = true
            goalsRepo.topUp(goalId, current.currentAmountRub + value).fold(
                onSuccess = { onDone() },
                onFailure = { errorMessage = it.message ?: "Не удалось пополнить цель" },
            )
            isSaving = false
        }
    }
}

@Composable
fun GoalTopUpScreen(
    goalId: String,
    onBack: () -> Unit,
    container: AppContainer,
) {
    val vm: GoalTopUpViewModel = viewModel(factory = vmFactory {
        GoalTopUpViewModel(container.goalsRepository, container.statisticsRepository, goalId)
    })
    val goal = vm.goal

    if (goal == null) {
        Column(
            Modifier.fillMaxSize().background(ImportColors.ScreenBg).systemBarsPadding().padding(16.dp)
        ) {
            BackCircleButton(onBack)
            Spacer(Modifier.height(20.dp))
            Text("Цель не найдена", color = ImportColors.TextPrimary, fontSize = 16.sp)
        }
        return
    }

    val amount = vm.amount.toLongOrNull() ?: 0
    val newCurrent = goal.currentAmountRub + amount
    val oldPercent = goal.progressPercent()
    val newPercent = if (goal.targetAmountRub > 0) (newCurrent * 100 / goal.targetAmountRub).coerceAtMost(100) else 0
    val available = vm.availableRub
    val after = (available ?: 0L) - amount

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
        Text("Пополнение цели", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
        Text(goal.name, fontSize = 13.sp, color = ImportColors.TextSecondary, modifier = Modifier.padding(top = 3.dp))

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ImportColors.CardBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text("ПРОГРЕСС ПОСЛЕ ПОПОЛНЕНИЯ", fontSize = 10.sp, color = ImportColors.TextTertiary, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${formatRub(newCurrent)} ₽ / ${formatRub(goal.targetAmountRub)} ₽",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "$newPercent% (+${newPercent - oldPercent}%)",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GoalsColors.Green,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)).background(ImportColors.DarkButton)) {
                Box(
                    Modifier.fillMaxWidth(newPercent / 100f).height(6.dp)
                        .clip(RoundedCornerShape(4.dp)).background(GoalsColors.Green)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("Остается накопить: ${formatRub((goal.targetAmountRub - newCurrent).coerceAtLeast(0))} ₽", fontSize = 12.sp, color = ImportColors.TextSecondary)
        }

        Spacer(Modifier.height(18.dp))
        Text("СУММА ПОПОЛНЕНИЯ (₽)", fontSize = 10.sp, color = ImportColors.TextTertiary, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = formatRub(amount),
            onValueChange = { raw -> vm.onAmountChange(raw.filter { it.isDigit() }) },
            suffix = { Text("₽", color = ImportColors.TextPrimary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoalsColors.Green,
                unfocusedBorderColor = ImportColors.DashedBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = GoalsColors.Green,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            QuickAmount("+ 5 000 ₽", 5000, vm, Modifier.weight(1f))
            QuickAmount("+ 15 000 ₽", 15000, vm, Modifier.weight(1f))
            QuickAmount("+ 20 000 ₽", 20000, vm, Modifier.weight(1f))
        }

        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(ImportColors.CardBg).padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row {
                Text("Доступный свободный остаток:", fontSize = 12.sp, color = ImportColors.TextSecondary)
                Spacer(Modifier.weight(1f))
                Text(
                    if (available != null) "${formatRub(available)} ₽" else "нет данных",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (available != null) GoalsColors.Green else ImportColors.TextTertiary,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row {
                Text("Останется после перевода:", fontSize = 12.sp, color = ImportColors.TextSecondary)
                Spacer(Modifier.weight(1f))
                Text(
                    if (available != null) "${formatRub(after.coerceAtLeast(0))} ₽" else "нет данных",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (available != null) GoalsColors.Green else ImportColors.TextTertiary,
                )
            }
        }

        Spacer(Modifier.height(24.dp).weight(1f))
        vm.errorMessage?.let { msg ->
            Text(msg, color = ImportColors.RedText, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
        }
        GreenButton(
            if (vm.isSaving) "Зачисляем..." else "Зачислить ${formatRub(amount)} ₽ в цель",
            onClick = { vm.confirm(onBack) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QuickAmount(label: String, value: Long, vm: GoalTopUpViewModel, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (vm.amount == value.toString()) ImportColors.GreenCardBg else ImportColors.CardBg)
            .border(1.dp, if (vm.amount == value.toString()) GoalsColors.Green else ImportColors.DashedBorder, RoundedCornerShape(6.dp))
            .clickable { vm.onAmountChange(value.toString()) }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 12.sp, color = if (vm.amount == value.toString()) GoalsColors.Green else ImportColors.TextSecondary)
    }
}
