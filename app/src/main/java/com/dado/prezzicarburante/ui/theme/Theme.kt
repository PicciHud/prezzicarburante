package com.dado.prezzicarburante.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF22683D),
    surface = Color(0xFFF7FBF6),
    onSurface = Color(0xFF18211A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD6A3),
    surface = Color(0xFF101A13),
    onSurface = Color(0xFFE0EBDF),
)

@Composable
fun PrezziCarburanteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
