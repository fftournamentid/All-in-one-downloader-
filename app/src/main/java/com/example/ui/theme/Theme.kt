package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

@Immutable
data class GetItExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

private val LightExtendedColors = GetItExtendedColors(
    success = SuccessGreen,
    successContainer = SuccessGreenSoft,
    warning = WarningAmber,
    warningContainer = WarningAmberSoft,
    info = InfoBlue,
    infoContainer = InfoBlueSoft,
    cardBorder = LightBorder,
    subtleSurface = LightSurfaceVariant
)

private val DarkExtendedColors = GetItExtendedColors(
    success = Color(0xFF34C759),
    successContainer = SuccessGreenSoftDark,
    warning = Color(0xFFFFB020),
    warningContainer = WarningAmberSoftDark,
    info = Color(0xFF60A5FA),
    infoContainer = InfoBlueSoftDark,
    cardBorder = DarkBorder,
    subtleSurface = DarkSurfaceVariant
)

val LocalGetItColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = BrandRed,
    onPrimary = Color.White,
    primaryContainer = BrandRedSoft,
    onPrimaryContainer = BrandRedDark,
    secondary = Color(0xFF3B3B45),
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightTextPrimary,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFF0F0F4),
    error = Color(0xFFD92D20),
    onError = Color.White,
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF912018)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandRed,
    onPrimary = Color.White,
    primaryContainer = BrandRedSoftDark,
    onPrimaryContainer = Color(0xFFFFB3BA),
    secondary = Color(0xFFD0D0DA),
    onSecondary = Color(0xFF141418),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = Color(0xFF34C759),
    onTertiary = Color(0xFF0A2411),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF23232A),
    error = Color(0xFFF97066),
    onError = Color(0xFF3D0C09),
    errorContainer = Color(0xFF451614),
    onErrorContainer = Color(0xFFFECDCA)
)

val GetItShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GetItTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalGetItColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GetItTypography,
            shapes = GetItShapes,
            content = content
        )
    }
}
