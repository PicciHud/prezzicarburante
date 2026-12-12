package com.dado.prezzicarburante.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.dado.prezzicarburante.data.settings.ThemePreference

private val LightColors = lightColorScheme(
    primary = Color(0xFF22683D),
    onPrimary = Color.White,
    surface = Color(0xFFF7FBF6),
    onSurface = Color(0xFF18211A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD6A3),
    onPrimary = Color(0xFF07371D),
    surface = Color(0xFF101A13),
    onSurface = Color(0xFFE0EBDF),
)

@Composable
internal fun PrezziCarburanteTheme(theme: ThemePreference, content: @Composable () -> Unit) {
    val dark = when (theme) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content,
    )
}
