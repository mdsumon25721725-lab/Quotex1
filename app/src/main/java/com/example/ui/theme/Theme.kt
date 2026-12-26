package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChartPulseColorScheme = darkColorScheme(
    primary = BullEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = BullEmeraldContainer,
    onPrimaryContainer = BullEmerald,
    secondary = CyberCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = CyberCyanContainer,
    onSecondaryContainer = CyberCyan,
    tertiary = SignalAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = SignalAmberContainer,
    onTertiaryContainer = SignalAmber,
    error = BearCrimson,
    onError = ObsidianBg,
    errorContainer = BearCrimsonContainer,
    onErrorContainer = BearCrimson,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = DeepNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = GlassyCard,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = SoftBorder
)

private val ChartPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChartPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChartPulseColorScheme,
        typography = ChartPulseTypography,
        shapes = ChartPulseShapes,
        content = content
    )
}
