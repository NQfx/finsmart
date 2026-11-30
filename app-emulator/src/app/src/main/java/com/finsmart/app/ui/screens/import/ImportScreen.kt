package com.finsmart.app.ui.screens.import

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory

@Composable
fun ImportScreen(
    onBack: () -> Unit,
    onGuide: () -> Unit,
    onParsed: () -> Unit,
    container: AppContainer,
) {
    val viewModel: ImportViewModel =
        viewModel(factory = vmFactory { ImportViewModel(container) })

    val pdfMimeTypes = rememberPdfMimeTypes()
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> viewModel.onFilePicked(uri) },
    )
    val launchPicker = { filePickerLauncher.launch(pdfMimeTypes) }

    LaunchedEffect(viewModel.parsedReady) {
        if (viewModel.parsedReady) {
            viewModel.reset()
            onParsed()
        }
    }

    val step = viewModel.step
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        if (step != ImportStep.PROCESSING) {
            BackCircleButton(onClick = onBack)
        }

        when (step) {
            ImportStep.DEFAULT -> DefaultState(viewModel, launchPicker, onGuide)
            ImportStep.PROCESSING -> ProcessingState(viewModel)
            ImportStep.ERROR -> ErrorState(viewModel, launchPicker, onGuide)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun rememberPdfMimeTypes(): Array<String> =

    arrayOf("*/*")

@Composable
private fun DefaultState(
    viewModel: ImportViewModel,
    launchPicker: () -> Unit,
    onGuide: () -> Unit,
) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        "Импорт выписки",
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = ImportColors.TextPrimary,
    )
    Text(
        "Загрузка PDF-выписки Сбербанка",
        fontSize = 14.sp,
        color = ImportColors.TextSecondary,
        modifier = Modifier.padding(top = 2.dp),
    )

    Spacer(modifier = Modifier.height(20.dp))

    DashedBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(ImportColors.DarkButton, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("📄", fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Перетащите PDF выписки сюда",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "или нажмите кнопку ниже для выбора",
                fontSize = 13.sp,
                color = ImportColors.TextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Поддерживается PDF СберБанка • До 20 мб",
                fontSize = 12.sp,
                color = ImportColors.TextTertiary,
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    GreenButton("Выбрать файл из памяти", onClick = launchPicker)

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.CardBgDark)
            .clickable(onClick = onGuide)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("?", color = ImportColors.RedText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            "Как скачать выписку? Гайд по Сбер →",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = ImportColors.TextPrimary,
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.GreenCardBg)
            .border(1.dp, ImportColors.GreenBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🛡️", fontSize = 14.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Защита банковской тайны",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.GreenText,
            )
        }
        Text(
            "ФИО, номера счетов и карт заменяются кешем на стороне сервера. " +
                "Модель анализирует только чистые суммы транзакций.",
            fontSize = 12.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun ProcessingState(viewModel: ImportViewModel) {
    Spacer(modifier = Modifier.height(24.dp))
    Text(
        "Обработка файла",
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = ImportColors.TextPrimary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(28.dp))
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        SberEmblem()
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text(
        "Серверное обезличивание...",
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = ImportColors.TextPrimary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    viewModel.pickedFile?.let { file ->
        Text(
            "${file.displayName} (${ImportViewModel.formatSizeMb(file.sizeBytes)} MB)",
            fontSize = 12.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }

    Spacer(modifier = Modifier.height(20.dp))
    ProgressBar(viewModel.progressPercent)
    Text(
        "Выполнено ${viewModel.progressPercent}%",
        fontSize = 12.sp,
        color = ImportColors.TextSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(16.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ImportColors.CardBgDark)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ProcessingStageRow(0, viewModel.processedSteps, "Проверка подписи СберБанка")
        ProcessingStageRow(1, viewModel.processedSteps, "Удаление персональных данных (PII)")
        ProcessingStageRow(2, viewModel.processedSteps, "Вычисление чистого дохода")
        ProcessingStageRow(3, viewModel.processedSteps, "Распределение по целям экономии")
    }

    Spacer(modifier = Modifier.height(24.dp))
    DarkButton(
        "Отменить операцию",
        onClick = viewModel::cancelProcessing,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ProcessingStageRow(index: Int, doneSteps: Int, label: String) {
    val current = index == doneSteps
    val done = index < doneSteps
    Row(verticalAlignment = Alignment.CenterVertically) {
        val (icon, color) = when {
            done -> "✔" to ImportColors.GreenText
            current -> "●" to ImportColors.BlueText
            else -> "○" to ImportColors.TextTertiary
        }
        Text(icon, color = color, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(10.dp))
        val suffix = if (current) " (в процессе)" else ""
        Text(label + suffix, fontSize = 13.sp, color = color)
    }
}

@Composable
private fun ErrorState(
    viewModel: ImportViewModel,
    launchPicker: () -> Unit,
    onGuide: () -> Unit,
) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        "Ошибка импорта",
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = ImportColors.TextPrimary,
    )
    Spacer(modifier = Modifier.height(16.dp))

    when (val error = viewModel.error) {
        null -> {}
        else -> ImportErrorCard(
            icon = when (error.code) {
                ImportErrorCode.WRONG_FORMAT -> "⚠"
                ImportErrorCode.TOO_LARGE -> "⚖"
                ImportErrorCode.WRONG_TYPE -> "🏛"
            },
            title = when (error.code) {
                ImportErrorCode.WRONG_FORMAT -> "Неверный формат файла"
                ImportErrorCode.TOO_LARGE -> "Превышен лимит размера (20 МБ)"
                ImportErrorCode.WRONG_TYPE -> "Неверный тип документа Сбера"
            },
            message = when (error.code) {
                ImportErrorCode.WRONG_FORMAT ->
                    "Вы загрузили изображение или архив. Приложение принимает " +
                        "только официальную выписку СберБанка в формате PDF."
                ImportErrorCode.TOO_LARGE ->
                    "Размер файла ${error.sizeMb} МБ. Сформируйте в Сбере выписку " +
                        "за меньший период (например, за 1 месяц вместо года)."
                ImportErrorCode.WRONG_TYPE ->
                    "Загружена справка об остатке или выписка другого банка. " +
                        "Нужна именно «Выписка по счёту карты» Сбербанка."
            },
            primaryLabel = when (error.code) {
                ImportErrorCode.WRONG_FORMAT -> "Выбрать заново"
                ImportErrorCode.TOO_LARGE -> "Загрузить другой"
                ImportErrorCode.WRONG_TYPE -> "Инструкция Сбера"
            },
            onPrimary = when (error.code) {
                ImportErrorCode.WRONG_FORMAT, ImportErrorCode.TOO_LARGE -> launchPicker
                ImportErrorCode.WRONG_TYPE -> onGuide
            },
            secondaryLabel = if (error.code == ImportErrorCode.WRONG_TYPE) {
                "Попробовать снова"
            } else {
                null
            },
            onSecondary = if (error.code == ImportErrorCode.WRONG_TYPE) {
                ({ launchPicker() })
            } else {
                null
            },
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    DarkButton(
        "Вернуться к загрузке",
        onClick = viewModel::reset,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ImportErrorCard(
    icon: String,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String?,
    onSecondary: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ImportColors.RedCardBg)
            .border(1.dp, ImportColors.RedBorder, RoundedCornerShape(12.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 15.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ImportColors.RedText,
            )
        }
        Text(
            message,
            fontSize = 13.sp,
            color = ImportColors.TextSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RedButton(primaryLabel, onClick = onPrimary, modifier = Modifier.weight(1f))
            secondaryLabel?.let { label ->
                DarkButton(label, onClick = onSecondary ?: {}, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SberEmblem() {
    Canvas(modifier = Modifier.size(88.dp)) {
        val radius = size.minDimension / 2
        drawCircle(color = ImportColors.SberCircle, radius = radius)
        drawCircle(
            color = ImportColors.SberCircleBorder,
            radius = radius,
            style = Stroke(width = 2.dp.toPx()),
        )

        drawCircle(
            color = Color.White,
            radius = radius * 0.42f,
            center = center.copy(y = center.y + radius * 0.12f),
        )
        drawArc(
            color = ImportColors.GreenButton,
            startAngle = -35f,
            sweepAngle = 250f,
            useCenter = false,
            style = Stroke(
                width = radius * 0.16f,
                cap = StrokeCap.Round,
            ),
        )
    }
}

@Composable
private fun ProgressBar(percent: Int) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(6.dp)),
    ) {
        drawRect(color = ImportColors.ProgressTrack)
        val filled = size.width * percent.coerceIn(0, 100) / 100f
        if (filled > 0f) {
            drawRoundRect(
                color = ImportColors.GreenButton,
                size = Size(filled, size.height),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
        }
    }
}

@Composable
fun GreenButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,

        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(modifier),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ImportColors.GreenButton),
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
    }
}

@Composable
fun DarkButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .height(52.dp)
            .then(modifier),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ImportColors.DarkButton),
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
    }
}

@Composable
private fun RedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(44.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ImportColors.RedButton),
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}
