package com.finsmart.app.ui.screens.import

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ImportColors {

    val ScreenBg = Color(0xFF18181B)
    val CardBg = Color(0xFF242428)
    val CardBgDark = Color(0xFF1C1C20)
    val DashedBorder = Color(0xFF43434B)
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFFA1A1AA)
    val TextTertiary = Color(0xFF71717A)
    val GreenButton = Color(0xFF1B9D38)
    val GreenText = Color(0xFF10B981)
    val GreenBorder = Color(0xFF064E3B)
    val GreenCardBg = Color(0xFF064E3B)
    val RedButton = Color(0xFFDC2626)
    val RedText = Color(0xFFEF4444)
    val RedBorder = Color(0xFF7F1D1D)
    val RedCardBg = Color(0xFF2A1417)
    val BlueText = Color(0xFFA5B4FC)
    val SberCircle = Color(0xFF101C4D)
    val SberCircleBorder = Color(0xFF3B54C4)
    val DarkButton = Color(0xFF2E2E36)
    val ProgressTrack = Color(0xFF2E2E36)
}

@Composable
fun DashedBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    dashWidth: Dp = 4.dp,
    gapWidth: Dp = 5.dp,
    borderColor: Color = ImportColors.DashedBorder,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 2.dp.toPx()
            val radius = cornerRadius.toPx()
            drawRoundRect(
                color = borderColor,
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(
                    width = stroke,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(dashWidth.toPx(), gapWidth.toPx()),
                    ),
                ),
            )
        }
        Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun BackCircleButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .background(ImportColors.DarkButton, androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "←",
            color = Color.White,
            fontSize = 18.sp,
        )
    }
}
