package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NullDeckDarkColorScheme = darkColorScheme(
    primary = PhosphorEmerald,
    onPrimary = ObsidianVoid,
    primaryContainer = PhosphorEmeraldContainer,
    onPrimaryContainer = PhosphorEmerald,
    secondary = TacticalCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = TacticalCyanContainer,
    onSecondaryContainer = TacticalCyan,
    tertiary = WarningAmber,
    onTertiary = ObsidianVoid,
    tertiaryContainer = WarningAmberContainer,
    onTertiaryContainer = WarningAmber,
    error = AlertCrimson,
    onError = ObsidianVoid,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = AlertCrimson,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = DeckSurface,
    onSurface = TextPrimary,
    surfaceVariant = DeckElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeckSurface,
    surfaceContainer = DeckElevated,
    surfaceContainerHigh = DeckSurfaceHigh,
    surfaceContainerHighest = DeckBorder,
    outline = DeckBorder,
    outlineVariant = DeckBorderBright,
)

val NullDeckShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun NullDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NullDeckDarkColorScheme,
        typography = NullDeckTypography,
        shapes = NullDeckShapes,
        content = content,
    )
}
