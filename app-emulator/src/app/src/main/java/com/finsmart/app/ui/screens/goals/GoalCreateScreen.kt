package com.finsmart.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import com.finsmart.app.ui.screens.import.BackCircleButton
import com.finsmart.app.ui.screens.import.GreenButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class GoalFormState(
    val name: String = "",
    val targetAmount: String = "",
    val date: String = "",
    val monthsPreset: Int? = null,
    val nameError: String? = null,
    val amountError: String? = null,
    val dateError: String? = null,
)

class GoalCreateViewModel(private val container: AppContainer) : ViewModel() {
    var state by mutableStateOf(GoalFormState())
        private set
    var availableRub by mutableStateOf<Long?>(null)
        private set

    init {
        viewModelScope.launch {
            container.statisticsRepository.incomeExpense().onSuccess { stats ->
                availableRub = com.finsmart.app.data.availableFrom(stats)
            }
        }
    }

    fun onNameChange(v: String) { state = state.copy(name = v.take(40), nameError = null) }
    fun onAmountChange(v: String) { state = state.copy(targetAmount = v.filter { it.isDigit() }.take(9), amountError = null) }
    fun onDateChange(v: String) { state = state.copy(date = v.take(10), monthsPreset = null, dateError = null) }
    fun pickMonths(m: Int) {
        val date = LocalDate.now().plusMonths(m.toLong()).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        state = state.copy(monthsPreset = m, date = date, dateError = null)
    }

    private fun parseDate(): Pair<Long?, String?> {
        val raw = state.date.trim()
        if (raw.isBlank()) return null to null
        return try {
            val d = LocalDate.parse(raw, DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            if (d.isBefore(LocalDate.now())) null to "Дата должна быть в будущем"
            else d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() to null
        } catch (_: DateTimeParseException) {
            null to "Формат даты: ДД.ММ.ГГГГ"
        }
    }

    fun save(onSaved: () -> Unit) {
        val nameErr = if (state.name.isBlank()) "Введите название цели" else null
        val amount = state.targetAmount.toLongOrNull()
        val amountErr = when {
            state.targetAmount.isBlank() -> "Введите целевую сумму"
            amount == null || amount <= 0 -> "Сумма должна быть больше нуля"
            else -> null
        }
        val (dateMillis, dateErr) = parseDate()
        if (nameErr != null || amountErr != null || dateErr != null) {
            state = state.copy(nameError = nameErr, amountError = amountErr, dateError = dateErr)
            return
        }
        viewModelScope.launch {
            val accountId = container.statementRepository.ensureDefaultAccount().getOrNull()
            container.goalsRepository.create(
                name = state.name.trim(),
                targetAmountRub = amount!!,
                targetDateMillis = dateMillis,
                accountId = accountId,
            ).fold(
                onSuccess = { onSaved() },
                onFailure = { state = state.copy(nameError = it.message ?: "Не удалось создать цель") },
            )
        }
    }
}

@Composable
fun GoalCreateScreen(onBack: () -> Unit, container: AppContainer) {
    val vm: GoalCreateViewModel = viewModel(factory = vmFactory { GoalCreateViewModel(container) })
    val state = vm.state

    val amount = state.targetAmount.toLongOrNull() ?: 0L
    val months = state.date.takeIf { it.isNotBlank() }?.let { raw ->
        runCatching {
            val d = LocalDate.parse(raw, DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            java.time.temporal.ChronoUnit.MONTHS.between(LocalDate.now(), d).toInt().coerceAtLeast(1)
        }.getOrNull()
    }
    val monthly = if (amount > 0 && months != null) kotlin.math.ceil(amount.toDouble() / months).toLong() else 0L
    val dateLabel = state.date.takeIf { it.isNotBlank() }?.let { raw ->
        runCatching {
            val d = LocalDate.parse(raw, DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            "${java.time.temporal.ChronoUnit.MONTHS.between(LocalDate.now(), d).coerceAtLeast(1)} месяцев (до ${d.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${d.year})"
        }.getOrNull()
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ImportColors.ScreenBg)
            .systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        BackCircleButton(onClick = onBack)
        Spacer(Modifier.height(16.dp))
        Text("Новая цель", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
        Text("Задайте три базовых параметра накопления", fontSize = 13.sp, color = ImportColors.TextSecondary, modifier = Modifier.padding(top = 3.dp))

        Spacer(Modifier.height(20.dp))
        FieldLabel("НАЗВАНИЕ ЦЕЛИ")
        DarkField(state.name, vm::onNameChange, "Введите название цели", state.nameError)
        Spacer(Modifier.height(14.dp))

        FieldLabel("ЦЕЛЕВАЯ СУММА (₽)")
        DarkField(state.targetAmount, vm::onAmountChange, "Введите сумму", state.amountError, KeyboardType.Number)
        Spacer(Modifier.height(14.dp))

        FieldLabel("ПЕРИОД НАКОПЛЕНИЯ (СРОК)")
        Box {
            DarkField(state.date.ifBlank { dateLabel ?: "" }, vm::onDateChange, "Выберите срок цели", state.dateError)
            Text("📅", modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), fontSize = 16.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 6, 12).forEach { m ->
                PeriodChip("$m мес.", state.monthsPreset == m, Modifier.weight(1f)) { vm.pickMonths(m) }
            }
            PeriodChip("Ввести", state.monthsPreset == null && state.date.isNotBlank(), Modifier.weight(1f)) { }
        }
        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .background(ImportColors.CardBg).padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text("РАСЧЁТНЫЙ ПЛАН НАКОПЛЕНИЙ", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ImportColors.TextTertiary)
            Spacer(Modifier.height(8.dp))
            if (monthly > 0) {
                Row {
                    Text("Рекомендуемый взнос:", fontSize = 13.sp, color = ImportColors.TextSecondary)
                    Spacer(Modifier.weight(1f))
                    Text("$monthly ₽/мес", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GoalsColors.Green)
                }
                Spacer(Modifier.height(4.dp))
                val available = vm.availableRub
                if (available != null && available > 0) {
                    Text(
                        "Составляет ${formatRub((monthly * 100 / available).coerceAtMost(100))}% от вашего свободного остатка (${formatRub(available)} ₽)",
                        fontSize = 11.sp, color = ImportColors.TextTertiary,
                    )
                } else {
                    Text("Загрузите выписку, чтобы увидеть нагрузку на бюджет", fontSize = 11.sp, color = ImportColors.TextTertiary)
                }
            } else {
                Text("Здесь появится рекомендуемый взнос и нагрузка на ваш бюджет", fontSize = 12.sp, color = ImportColors.TextTertiary)
            }
        }

        Spacer(Modifier.height(24.dp).weight(1f))
        GreenButton("Создать цель", onClick = { vm.save(onBack) }, modifier = Modifier.fillMaxWidth().height(52.dp))
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ImportColors.TextTertiary)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, fontSize = 14.sp, color = ImportColors.TextTertiary) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        isError = error != null,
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
    error?.let { Text(it, fontSize = 11.sp, color = ImportColors.RedText, modifier = Modifier.padding(top = 4.dp)) }
}

@Composable
private fun PeriodChip(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(6.dp))
            .background(if (active) ImportColors.GreenCardBg else ImportColors.CardBg)
            .border(1.dp, if (active) GoalsColors.Green else ImportColors.DashedBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 12.sp, color = if (active) GoalsColors.Green else ImportColors.TextSecondary)
    }
}
