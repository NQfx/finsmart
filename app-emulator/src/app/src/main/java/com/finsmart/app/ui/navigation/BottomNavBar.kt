package com.finsmart.app.ui.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NavBarColors {
    val Background = Color(0xFF18181B)
    val Divider = Color(0xFF2A2D35)
    val LabelActive = Color(0xFF1B9D38)
    val LabelInactive = Color(0xFF8A8F98)
}

@Composable
fun BottomNavBar(
    currentRoute: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NavBarColors.Background),
    ) {
        HorizontalDivider(color = NavBarColors.Divider, thickness = (0.7).dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) {
            NavTab(
                route = Routes.HOME,
                label = "Главная",
                active = currentRoute == Routes.HOME,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
            ) { green ->
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawCircle(color = green, radius = size.minDimension / 2)
                }
            }
            NavTab(
                route = Routes.IMPORT,
                label = "Импорт",
                active = currentRoute == Routes.IMPORT,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
            ) { _ ->
                Text("📥", fontSize = 18.sp)
            }
            NavTab(
                route = Routes.GOALS,
                label = "Цели",
                active = currentRoute == Routes.GOALS,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
            ) { _ ->
                Text("🎯", fontSize = 18.sp)
            }
            NavTab(
                route = Routes.ARTICLES,
                label = "Статьи",
                active = currentRoute == Routes.ARTICLES,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
            ) { green ->
                ArticleIcon(green)
            }
            NavTab(
                route = Routes.ADVICE,
                label = "Советы",
                active = currentRoute == Routes.ADVICE,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
            ) { green ->
                Text("💡", fontSize = 18.sp)
            }
            NavTab(
                route = Routes.PROFILE,
                label = "Профиль",
                active = currentRoute == Routes.PROFILE,
                onTabSelected = onTabSelected,
                modifier = Modifier.weight(1f),
            ) { green ->
                PersonIcon(green)
            }
        }
    }
}

@Composable
private fun NavTab(
    route: String,
    label: String,
    active: Boolean,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit,
) {
    val labelColor = if (active) NavBarColors.LabelActive else NavBarColors.LabelInactive
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onTabSelected(route) }
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .height(24.dp)
                .alpha(if (active) 1f else 0.6f),
            contentAlignment = Alignment.Center,
        ) {
            icon(labelColor)
        }
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor,
        )
    }
}

@Composable
private fun PersonIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(color = color, radius = w * 0.19f, center = center.copy(y = h * 0.28f))
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.42f),
            size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.68f),
        )
    }
}

@Composable
private fun ArticleIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.08f),
            size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.84f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f, w * 0.12f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
        )
        val lineColor = color.copy(alpha = 0.9f)
        for ((y, len) in listOf(0.32f to 0.62f, 0.48f to 0.62f, 0.64f to 0.42f)) {
            drawLine(
                color = lineColor,
                start = androidx.compose.ui.geometry.Offset(w * 0.32f, h * y),
                end = androidx.compose.ui.geometry.Offset(w * len, h * y),
                strokeWidth = stroke,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }
    }
}

val TAB_ROUTES = setOf(Routes.HOME, Routes.IMPORT, Routes.GOALS, Routes.ARTICLES, Routes.ADVICE, Routes.PROFILE)
