package com.example.cavcals.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RotundaOrangeDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC0),
    onPrimaryContainer = Color(0xFF3F1A00),
    secondary = JeffersonBlue,
    onSecondary = Color.White,
    secondaryContainer = Navy100,
    onSecondaryContainer = Navy900,
    tertiary = Color(0xFF00749F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC6EAFF),
    onTertiaryContainer = Color(0xFF001E2D),
    error = Color(0xFFBA1A3A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDADC),
    onErrorContainer = Color(0xFF40000F),
    background = Cream,
    onBackground = JeffersonBlue,
    surface = Cream,
    onSurface = JeffersonBlue,
    surfaceVariant = CreamDim,
    onSurfaceVariant = Color(0xFF5A6077),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFCF8),
    surfaceContainer = Color.White,
    surfaceContainerHigh = CreamDim,
    surfaceContainerHighest = CreamDeep,
    outline = Color(0xFFB5ADA4),
    outlineVariant = Color(0xFFE6DCD1),
    inverseSurface = JeffersonBlue,
    inverseOnSurface = Cream,
    inversePrimary = RotundaOrangeLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = RotundaOrangeLight,
    onPrimary = Color(0xFF2E1500),
    primaryContainer = Color(0xFF7A3500),
    onPrimaryContainer = Color(0xFFFFDCC0),
    secondary = Navy200,
    onSecondary = Navy900,
    secondaryContainer = Navy700,
    onSecondaryContainer = Navy100,
    tertiary = Color(0xFF7DD0FF),
    onTertiary = Color(0xFF00344B),
    tertiaryContainer = Color(0xFF004C6B),
    onTertiaryContainer = Color(0xFFC6EAFF),
    error = Color(0xFFFFB2B8),
    onError = Color(0xFF67001E),
    errorContainer = Color(0xFF8C0A2E),
    onErrorContainer = Color(0xFFFFDADC),
    background = Navy950,
    onBackground = Color(0xFFEDEFF7),
    surface = Navy950,
    onSurface = Color(0xFFEDEFF7),
    surfaceVariant = Navy800,
    onSurfaceVariant = Color(0xFFB4BBD3),
    surfaceContainerLowest = Color(0xFF090D1B),
    surfaceContainerLow = Navy900,
    surfaceContainer = Navy850,
    surfaceContainerHigh = Navy800,
    surfaceContainerHighest = Navy700,
    outline = Color(0xFF6E7899),
    outlineVariant = Navy700,
    inverseSurface = Color(0xFFEDEFF7),
    inverseOnSurface = Navy900,
    inversePrimary = RotundaOrangeDeep,
)

/** Rounder than Material's defaults, for a softer, playful look. */
val CavShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/**
 * Colors Material's scheme has no slot for: one fixed color per macro (used everywhere that
 * macro appears) and the navy gradient behind hero cards.
 */
@Immutable
data class CavColors(
    val calories: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val heroGradient: Brush,
    val onHero: Color,
    val onHeroMuted: Color,
    val scanGradient: Brush,
    val success: Color,
)

private val LightCavColors = CavColors(
    calories = RotundaOrange,
    protein = UvaCyan,
    carbs = UvaGreen,
    fat = UvaMagenta,
    heroGradient = Brush.linearGradient(listOf(JeffersonBlue, Navy600)),
    onHero = Color.White,
    onHeroMuted = Navy200,
    scanGradient = Brush.linearGradient(listOf(RotundaOrange, Color(0xFFFF9330))),
    success = Color(0xFF2E8B3A),
)

private val DarkCavColors = LightCavColors.copy(
    heroGradient = Brush.linearGradient(listOf(Navy800, Navy600)),
    success = Color(0xFF8BD88F),
)

val LocalCavColors = staticCompositionLocalOf { LightCavColors }

/** Shortcut so screens can write `MaterialTheme.cav.protein`. */
val MaterialTheme.cav: CavColors
    @Composable get() = LocalCavColors.current

@Composable
fun CavCalsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Always the UVA scheme: dynamic (wallpaper) color is off so the app keeps its brand look.
    CompositionLocalProvider(LocalCavColors provides if (darkTheme) DarkCavColors else LightCavColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            shapes = CavShapes,
            content = content,
        )
    }
}
