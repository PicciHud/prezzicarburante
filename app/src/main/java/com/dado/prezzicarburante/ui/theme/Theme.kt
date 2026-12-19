package com.dado.prezzicarburante.ui.theme

import android.content.Context
import android.content.res.Resources
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dado.prezzicarburante.data.settings.ThemePreference

private val LightColors = lightColorScheme(
    primary = Color(0xFF116344),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2EDCB),
    onPrimaryContainer = Color(0xFF073923),
    inversePrimary = Color(0xFF91DAB4),
    secondary = Color(0xFF426451),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBECDF),
    onSecondaryContainer = Color(0xFF123A29),
    tertiary = Color(0xFF26636A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFBCEBF0),
    onTertiaryContainer = Color(0xFF07363B),
    background = Color(0xFFF9FAF4),
    onBackground = Color(0xFF142F26),
    surface = Color(0xFFF9FAF4),
    onSurface = Color(0xFF142F26),
    surfaceVariant = Color(0xFFE1E9DF),
    onSurfaceVariant = Color(0xFF42594F),
    surfaceBright = Color(0xFFF9FAF4),
    surfaceDim = Color(0xFFD8DFD5),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F4EB),
    surfaceContainer = Color(0xFFECF1E8),
    surfaceContainerHigh = Color(0xFFE7EDE4),
    surfaceContainerHighest = Color(0xFFE1E9DF),
    inverseSurface = Color(0xFF26362E),
    inverseOnSurface = Color(0xFFEDF4EC),
    outline = Color(0xFF68796F),
    outlineVariant = Color(0xFFC1CEC4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF91DAB4),
    onPrimary = Color(0xFF073923),
    primaryContainer = Color(0xFF145239),
    onPrimaryContainer = Color(0xFFB2EDCB),
    inversePrimary = Color(0xFF116344),
    secondary = Color(0xFFB2CEB9),
    onSecondary = Color(0xFF1E3729),
    secondaryContainer = Color(0xFF304B3B),
    onSecondaryContainer = Color(0xFFDBECDF),
    tertiary = Color(0xFFA0D0D6),
    onTertiary = Color(0xFF04363B),
    tertiaryContainer = Color(0xFF184D53),
    onTertiaryContainer = Color(0xFFBCEBF0),
    background = Color(0xFF101813),
    onBackground = Color(0xFFE1ECE3),
    surface = Color(0xFF101813),
    onSurface = Color(0xFFE1ECE3),
    surfaceVariant = Color(0xFF3C4B42),
    onSurfaceVariant = Color(0xFFBDCEC2),
    surfaceBright = Color(0xFF354139),
    surfaceDim = Color(0xFF101813),
    surfaceContainerLowest = Color(0xFF0B120E),
    surfaceContainerLow = Color(0xFF17211B),
    surfaceContainer = Color(0xFF1D2921),
    surfaceContainerHigh = Color(0xFF26332B),
    surfaceContainerHighest = Color(0xFF303E35),
    inverseSurface = Color(0xFFE1ECE3),
    inverseOnSurface = Color(0xFF26362E),
    outline = Color(0xFF91A297),
    outlineVariant = Color(0xFF405247),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// All supported Android versions expose dynamic colors. Some system images may lack palette resources.
private fun deviceColors(context: Context, dark: Boolean): ColorScheme? = try {
    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
} catch (_: Resources.NotFoundException) {
    null
}

@Composable
internal fun PrezziCarburanteTheme(
    theme: ThemePreference,
    useDeviceColors: Boolean,
    content: @Composable (deviceColorsAvailable: Boolean) -> Unit,
) {
    val dark = when (theme) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    val context = LocalContext.current
    val palette = remember(context, LocalConfiguration.current, dark) { deviceColors(context, dark) }
    val fallback = if (dark) DarkColors else LightColors
    MaterialTheme(
        colorScheme = if (useDeviceColors && palette != null) palette else fallback,
        typography = AppTypography,
        shapes = AppShapes,
    ) {
        content(palette != null)
    }
}
