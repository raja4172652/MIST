package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArthaDarkColorScheme = darkColorScheme(
    primary = BullishEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = BullishEmeraldMuted,
    onPrimaryContainer = TextPrimary,
    secondary = AiCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = AiCyanMuted,
    onSecondaryContainer = TextPrimary,
    tertiary = IndigoPrimary,
    onTertiary = TextPrimary,
    tertiaryContainer = IndigoPrimaryContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = SlateContainer,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = ElevatedSlate,
    error = BearishCrimson,
    onError = TextPrimary,
    errorContainer = BearishCrimsonMuted,
    onErrorContainer = TextPrimary
)

val ArthaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ArthaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArthaDarkColorScheme,
        typography = AppTypography,
        shapes = ArthaShapes,
        content = content
    )
}
