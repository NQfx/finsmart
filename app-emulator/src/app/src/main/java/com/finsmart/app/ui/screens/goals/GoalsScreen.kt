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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.local.Goal
import com.finsmart.app.ui.screens.import.GreenButton
import com.finsmart.app.ui.screens.import.ImportColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

@Composable
fun GoalsScreen(
    onCreateGoal: () -> Unit,
    onTopUp: (String) -> Unit,
    container: AppContainer,
) {
    val viewModel: GoalsViewModel = viewModel(factory = vmFactory { GoalsViewModel(container.goalsRepository, container.statisticsRepository) })
    val goals = viewModel.goals

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.reload()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Цели",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = GoalsColors.Green,
                modifier = Modifier.weight(1f),
            )
            SmallGreenButton("+ Новая", onClick = onCreateGoal)
        }

        Spacer(modifier = Modifier.height(16.dp))

        FreeBalanceCard(availableRub = viewModel.state.availableRub)

        Spacer(modifier = Modifier.height(12.dp))

        if (goals.isEmpty()) {
            EmptyGoalsCard(onCreateGoal = onCreateGoal)
        } else {
            goals.forEach { goal ->
                GoalCard(
                    goal = goal,
                    onTopUp = { onTopUp(goal.id) },
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun FreeBalanceCard(availableRub: Long?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            "Свободный остаток для распределения",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = ImportColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (availableRub != null) "${formatRub(availableRub)} ₽" else "0 ₽",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (availableRub != null) GoalsColors.Green else ImportColors.TextTertiary,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                if (availableRub != null) "из выписки" else "загрузите выписку для просмотра",
                fontSize = 11.sp,
                color = ImportColors.TextTertiary,
            )
        }
    }
}

@Composable
private fun EmptyGoalsCard(onCreateGoal: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBgDark),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(ImportColors.DarkButton, RoundedCornerShape(100.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("🎯", fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "У вас пока нет целей",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Укажите название, нужную сумму и срок — приложение рассчитает комфортный платёж в месяц на основе вашего бюджета.",
                fontSize = 13.sp,
                color = ImportColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            GreenButton("+ Создать первую цель", onClick = onCreateGoal)
        }
    }
}

@Composable
private fun GoalCard(goal: Goal, onTopUp: () -> Unit) {
    val percent = goal.progressPercent()
    val done = percent >= 100
    val monthsLeft = monthsUntil(goal.targetDateMillis)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                goal.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            if (done) {
                Text(
                    "✓ Выполнено 100%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GoalsColors.Green,
                )
            } else {
                Text(
                    "$percent%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoalsColors.Green,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${formatRub(goal.currentAmountRub)} ₽ / ${formatRub(goal.targetAmountRub)} ₽",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.TextPrimary,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!done && monthsLeft != null) {
                Text("Осталось $monthsLeft мес.", fontSize = 11.sp, color = ImportColors.TextTertiary)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ProgressBar(percent, done)

        if (!done) {
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                Text(
                    "Рекомендуемый взнос: ",
                    fontSize = 12.sp,
                    color = ImportColors.TextSecondary,
                )
                Text(
                    "${formatRub(monthlyPayment(goal))} ₽/мес",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoalsColors.Green,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SmallGreenButton("+ Пополнить цель", onClick = onTopUp)
        }
    }
}

@Composable
private fun ProgressBar(percent: Int, done: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(ImportColors.DarkButton),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth((percent.coerceIn(0, 100)) / 100f)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (done) Color(0xFF7F31AB) else GoalsColors.Green),
        )
    }
}

@Composable
private fun SmallGreenButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(GoalsColors.Green)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

internal fun monthsUntil(targetDateMillis: Long?): Int? {
    if (targetDateMillis == null) return null
    val target = Instant.ofEpochMilli(targetDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    val months = java.time.temporal.ChronoUnit.MONTHS.between(LocalDate.now(), target).toInt()
    return if (months > 0) months else null
}

internal fun monthlyPayment(goal: Goal): Long {
    val remaining = goal.targetAmountRub - goal.currentAmountRub
    if (remaining <= 0) return 0
    val date = goal.targetDateMillis ?: return 0
    val months = monthsUntil(date) ?: 1
    return ceil(remaining.toDouble() / months.toDouble()).toLong()
}

internal fun formatRub(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(" ").reversed()

internal fun formatDate(millis: Long): String =
    DateTimeFormatter.ofPattern("dd.MM.yyyy")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))

object GoalsColors {
    val Green = Color(0xFF10B981)
    val GreenDark = Color(0xFF059669)
    val GreenCardBg = Color(0xFF064E3B)
}
