package com.finsmart.app.ui.screens.transactions

import androidx.compose.foundation.background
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
import com.finsmart.app.data.remote.TransactionCreate
import com.finsmart.app.data.remote.TxCategory
import com.finsmart.app.ui.screens.import.BackCircleButton
import com.finsmart.app.ui.screens.import.GreenButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class TxCreateState(
    val amount: String = "",
    val type: String = "expense",
    val category: String = TxCategory.SUPERMARKETS,
    val date: String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
    val amountError: String? = null,
    val dateError: String? = null,
    val submitError: String? = null,
    val isSaving: Boolean = false,
)

class TransactionCreateViewModel(private val container: AppContainer) : ViewModel() {

    var state by mutableStateOf(TxCreateState())
        private set

    fun onAmountChange(v: String) { state = state.copy(amount = v.filter { it.isDigit() || it == '.' }.take(12), amountError = null) }
    fun onCategoryChange(v: String) { state = state.copy(category = v) }
    fun onTypeChange(v: String) { state = state.copy(type = v) }
    fun onDateChange(v: String) { state = state.copy(date = v.take(10), dateError = null) }

    fun save(onSaved: () -> Unit) {
        val amount = state.amount.toBigDecimalOrNull()
        if (amount == null || amount <= java.math.BigDecimal.ZERO) {
            state = state.copy(amountError = "Введите сумму больше нуля")
            return
        }
        val ts = try {
            val d = LocalDate.parse(state.date.trim(), DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            LocalDateTime.of(d, LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toString()
        } catch (_: DateTimeParseException) {
            state = state.copy(dateError = "Формат даты: ДД.ММ.ГГГГ")
            return
        }
        viewModelScope.launch {
            state = state.copy(isSaving = true, submitError = null)
            val accountId = container.statementRepository.ensureDefaultAccount().getOrElse {
                state = state.copy(isSaving = false, submitError = it.message)
                return@launch
            }
            val body = TransactionCreate(
                accountId = accountId,
                amount = amount.stripTrailingZeros().toPlainString(),
                type = state.type,
                category = state.category,
                ts = ts,
            )
            container.transactionsRepository.create(body).fold(
                onSuccess = { state = state.copy(isSaving = false); onSaved() },
                onFailure = { state = state.copy(isSaving = false, submitError = it.message ?: "Не удалось сохранить") },
            )
        }
    }
}

@Composable
fun TransactionCreateScreen(
    onBack: () -> Unit,
    container: AppContainer,
) {
    val vm: TransactionCreateViewModel = viewModel(factory = vmFactory { TransactionCreateViewModel(container) })
    val state = vm.state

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
        Text("Новая операция", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)

        Spacer(Modifier.height(20.dp))
        FieldLabel("Сумма, ₽")
        DarkField(value = state.amount, onValueChange = vm::onAmountChange, placeholder = "1500", error = state.amountError, keyboardType = KeyboardType.Decimal)
        Spacer(Modifier.height(12.dp))

        FieldLabel("Тип операции")
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            TypeChip("Расход", state.type == "expense", Modifier.weight(1f)) { vm.onTypeChange("expense") }
            TypeChip("Доход", state.type == "income", Modifier.weight(1f)) { vm.onTypeChange("income") }
        }
        Spacer(Modifier.height(12.dp))

        FieldLabel("Категория")
        CategoryPicker(selected = state.category, onSelect = vm::onCategoryChange)
        Spacer(Modifier.height(12.dp))

        FieldLabel("Дата (ДД.ММ.ГГГГ)")
        DarkField(value = state.date, onValueChange = vm::onDateChange, placeholder = "22.11.2026", error = state.dateError)
        Spacer(Modifier.height(12.dp))

        state.submitError?.let {
            Text(it, color = ImportColors.RedText, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }

        GreenButton(if (state.isSaving) "Сохраняем..." else "Сохранить операцию", onClick = { if (!state.isSaving) vm.save(onBack) })
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ImportColors.TextSecondary)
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
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ImportColors.GreenButton,
            unfocusedBorderColor = ImportColors.DashedBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = ImportColors.GreenButton,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
    error?.let { Text(it, fontSize = 11.sp, color = ImportColors.RedText, modifier = Modifier.padding(top = 4.dp)) }
}

@Composable
private fun CategoryPicker(selected: String, onSelect: (String) -> Unit) {
    Column {
        TxCategory.ALL.forEach { code ->
            val active = code == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) ImportColors.GreenButton.copy(alpha = 0.18f) else ImportColors.CardBg)
                    .clickable { onSelect(code) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    TxCategory.label(code),
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) ImportColors.GreenText else ImportColors.TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun TypeChip(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ImportColors.GreenButton.copy(alpha = 0.18f) else ImportColors.CardBg)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active) ImportColors.GreenText else ImportColors.TextSecondary,
        )
    }
}
