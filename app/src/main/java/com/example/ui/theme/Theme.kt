package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = MintLuminous,
    onPrimary = Color(0xFF04261B),
    primaryContainer = MintContainerDark,
    onPrimaryContainer = Color(0xFFB7F4DA),
    secondary = SunriseGold,
    onSecondary = Color(0xFF2D1B00),
    secondaryContainer = SunriseContainerDark,
    onSecondaryContainer = Color(0xFFFFE1A6),
    tertiary = EmeraldAccent,
    onTertiary = Color(0xFF04261B),
    background = CanvasDark,
    onBackground = InkLight,
    surface = SurfaceDark,
    onSurface = InkLight,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = Color(0xFF073124),
    secondary = SunriseAmber,
    onSecondary = Color(0xFF2C1900),
    secondaryContainer = SunriseContainer,
    onSecondaryContainer = Color(0xFF593500),
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    background = CanvasLight,
    onBackground = InkDark,
    surface = SurfaceLight,
    onSurface = InkDark,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkMutedLight,
    outline = OutlineLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CaminataLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
