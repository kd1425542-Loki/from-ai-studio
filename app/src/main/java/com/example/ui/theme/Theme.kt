package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = AppleWaterDrop,
    onPrimary = Color(0xFF041222),
    primaryContainer = WaterGlassElevated,
    onPrimaryContainer = TextPrimary,
    secondary = GoldAccent,
    onSecondary = Color(0xFF1A1200),
    secondaryContainer = WaterGlassSurface,
    onSecondaryContainer = TextPrimary,
    tertiary = RivalRed,
    onTertiary = Color.White,
    background = WaterOceanBg,
    onBackground = OnBlackTextPrimary,
    surface = WaterGlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = WaterGlassElevated,
    onSurfaceVariant = TextSecondary,
    outline = WaterGlassBorder,
    outlineVariant = Color(0xFF334155)
)

@Composable
fun RunWarsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    RunWarsTheme(content = content)
}
