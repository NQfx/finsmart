package com.finsmart.app.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.ui.screens.import.DashedBox
import com.finsmart.app.ui.screens.import.GreenButton
import com.finsmart.app.ui.screens.import.ImportColors

@Composable
fun HomeScreen(
    onUploadStatement: () -> Unit,
    container: AppContainer,
) {
    val viewModel: HomeViewModel = viewModel(factory = vmFactory { HomeViewModel(container.authRepository, container.statisticsRepository, container) })
    val state = viewModel.state

    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.load()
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
        Spacer(modifier = Modifier.height(16.dp))

        ProfileHeader(
            email = state.email,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onRetry = viewModel::load,
        )

        val stats = state.stats
        val hasData = stats != null && (
            (stats.totalIncome.toDoubleOrNull() ?: 0.0) > 0 ||
            (stats.totalExpense.toDoubleOrNull() ?: 0.0) > 0
        )
        if (hasData) {

            Spacer(modifier = Modifier.height(16.dp))
            MetricsDashboard(state = state)
        } else {
            Spacer(modifier = Modifier.height(120.dp))
            UploadInviteCard(onUploadStatement = onUploadStatement)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun UploadInviteCard(onUploadStatement: () -> Unit) {
    DashedBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(410.dp),
        cornerRadius = 8.dp,
        dashWidth = 4.dp,
        gapWidth = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(30.dp))

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .background(ImportColors.GreenButton, RoundedCornerShape(100.dp)),
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                "Загрузите выписку Сбербанка",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Поддерживается выписка по счёту в формате PDF",
                fontSize = 12.sp,
                color = ImportColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Text(
                "Данные будут обезличены на сервере",
                fontSize = 12.sp,
                color = ImportColors.GreenText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 3.dp),
            )
            Spacer(modifier = Modifier.height(18.dp))
            GreenButton(
                "Загрузить выписку",
                onClick = onUploadStatement,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            )
        }
    }

}

@Composable
fun ProfileHeader(
    email: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarCircle()
        Spacer(modifier = Modifier.height(0.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
        ) {
            when {
                isLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CircularProgressIndicator(
                        color = ImportColors.GreenButton,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                }

                errorMessage != null -> Column {
                    Text(
                        "Не удалось загрузить профиль",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ImportColors.RedText,
                    )
                    Text(
                        "Повторить",
                        fontSize = 11.sp,
                        color = ImportColors.GreenText,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clickable(onClick = onRetry),
                    )
                }

                else -> Text(
                    email ?: "",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ImportColors.TextPrimary,
                    maxLines = 1,
                )
            }
        }
        TokenBadge()
    }
}

@Composable
private fun AvatarCircle() {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(ImportColors.DarkButton, RoundedCornerShape(100.dp)),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val iconColor = Color(0xFF71717A)
            drawCircle(iconColor, radius = w * 0.22f, center = center.copy(y = h * 0.3f))
            drawArc(
                color = iconColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.48f),
                size = androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.72f),
            )
        }
    }
}

@Composable
private fun TokenBadge() {
    Box(
        modifier = Modifier
            .background(Color(0xFF2D2872), RoundedCornerShape(100.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🛡", fontSize = 12.sp)
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                "Токен активен",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFA5B4FC),
            )
        }
    }
}

@Composable
private fun MetricsDashboard(state: HomeUiState) {
    val s = state.stats ?: return
    val income = s.totalIncome.toDoubleOrNull() ?: 0.0
    val expense = s.totalExpense.toDoubleOrNull() ?: 0.0
    val net = s.netCashFlow.toDoubleOrNull() ?: (income - expense)
    val fmt: (Double) -> String = { v ->
        val l = v.toLong()
        l.toString().reversed().chunked(3).joinToString(" ").reversed()
    }

    Column(modifier = Modifier.fillMaxWidth()) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ImportColors.CardBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text("АКТУАЛЬНЫЙ БАЛАНС", fontSize = 10.sp, color = ImportColors.TextTertiary)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${fmt(net)} ₽",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ImportColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (net >= 0) "Профицит +${fmt(net)} ₽" else "Дефицит ${fmt(net)} ₽",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (net >= 0) ImportColors.GreenText else ImportColors.RedText,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Доходы", fontSize = 11.sp, color = ImportColors.TextTertiary)
                    Text("+${fmt(income)} ₽", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ImportColors.GreenText)
                }
                Column {
                    Text("Расходы", fontSize = 11.sp, color = ImportColors.TextTertiary)
                    Text("-${fmt(expense)} ₽", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ImportColors.RedText)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ImportColors.CardBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text("Расходы по категориям", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            val catColors = listOf(
                ImportColors.GreenText, Color(0xFF3B82F6), Color(0xFFFACC15), Color(0xFFEF4444), Color(0xFF9CA3AF)
            )
            state.categories.take(5).forEachIndexed { index, cat ->
                val amount = cat.totalExpense.toDoubleOrNull() ?: 0.0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(catColors[index % catColors.size]))
                    Spacer(Modifier.width(6.dp))
                    Text(com.finsmart.app.data.remote.TxCategory.label(cat.category), fontSize = 12.sp, color = ImportColors.TextSecondary, modifier = Modifier.weight(1f))
                    Text("${fmt(amount)} ₽", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
            }
            if (state.categories.isEmpty()) {
                Text("Категории появятся после загрузки выписки", fontSize = 12.sp, color = ImportColors.TextTertiary)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.timeseries.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ImportColors.CardBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text("Динамика", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ImportColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.timeseries.take(6).forEach { point ->
                        val inc = point.totalIncome.toDoubleOrNull() ?: 0.0
                        val exp = point.totalExpense.toDoubleOrNull() ?: 0.0
                        val max = maxOf(inc, exp, 1.0)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.height(40.dp)) {
                                Box(Modifier.weight(1f).height((inc / max * 40).dp.coerceAtLeast(2.dp)).background(ImportColors.GreenText))
                                Spacer(Modifier.width(2.dp))
                                Box(Modifier.weight(1f).height((exp / max * 40).dp.coerceAtLeast(2.dp)).background(ImportColors.RedText))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(point.bucket.take(7), fontSize = 9.sp, color = ImportColors.TextTertiary)
                        }
                    }
                }
            }
        }
    }
}
