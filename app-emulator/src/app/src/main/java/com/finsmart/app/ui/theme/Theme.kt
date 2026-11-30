package com.finsmart.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = DarkNavy,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    secondary = Indigo,
    error = RedError,
    errorContainer = RedErrorBg,
    surface = androidx.compose.ui.graphics.Color.White,
    surfaceVariant = SurfaceLight,
    background = androidx.compose.ui.graphics.Color.White,
)

@Composable
fun FinSmartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = androidx.compose.material3.Typography(),
        content = content,
    )
}
