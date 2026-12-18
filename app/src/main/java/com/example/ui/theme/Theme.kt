package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HeliosDarkColorScheme = darkColorScheme(
    primary = HumanBlue,
    onPrimary = TextPrimary,
    primaryContainer = HumanBlueDark,
    onPrimaryContainer = HumanBlueBright,
    secondary = AlienRed,
    onSecondary = TextPrimary,
    secondaryContainer = AlienRedDark,
    onSecondaryContainer = AlienRedBright,
    tertiary = MatchGreenBright,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderBright,
    error = AlienRedBright,
    onError = TextPrimary
)

val HeliosShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun HeliosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HeliosDarkColorScheme,
        typography = Typography,
        shapes = HeliosShapes,
        content = content
    )
}
