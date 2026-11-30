package com.finsmart.app.ui.screens.import

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ImportGuideScreen(onClose: () -> Unit) {
    var step by remember { mutableIntStateOf(1) }

    val (title, subtitle) = when (step) {
        1 -> "1. Откройте счёт или карту" to "Нажмите на нужную дебетовую карту Сбера"
        2 -> "2. Пролистайте до справок" to
            "Спуститесь ниже истории операций к документам и найдите пункт «Выписки и справки»"
        3 -> "3. «Выписка по счёту карты»" to "Выберите «Выписка по счёту дебетовой карты»"
        4 -> "4. Выберите период" to "Укажите период и нажмите «Заказать»"
        else -> "5. Экспорт в приложение" to
            "Нажмите «Сохранить или отправить» → «Только документ» → «Сохранить»"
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

        Box(
            modifier = Modifier
                .background(ImportColors.GreenButton, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                "ШАГ $step ИЗ 5",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = ImportColors.TextPrimary,
        )
        Text(
            subtitle,
            fontSize = 13.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(modifier = Modifier.height(16.dp))

        val stepImage = when (step) {
            1 -> com.finsmart.app.R.drawable.guide_step1
            2 -> com.finsmart.app.R.drawable.guide_step2
            3 -> com.finsmart.app.R.drawable.guide_step3
            4 -> com.finsmart.app.R.drawable.guide_step4
            else -> com.finsmart.app.R.drawable.guide_step5
        }
        DashedBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(stepImage),
                contentDescription = "Скриншот Сбербанка, шаг $step",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(
            modifier = Modifier
                .height(16.dp)
                .weight(1f),
        )

        when (step) {
            1 -> WhiteButton("Следующий шаг →", onClick = { step = 2 })
            in 2..4 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkButton(
                    "← Назад",
                    onClick = { step-- },
                    modifier = Modifier.weight(0.35f),
                )
                WhiteButton("Далее →", onClick = { step++ }, modifier = Modifier.weight(0.65f))
            }
            else -> GreenButton("Всё понятно, загрузить выписку", onClick = onClose)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun WhiteButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF18181B),
        )
    }
}
