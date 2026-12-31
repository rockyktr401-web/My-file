package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MayaDarkColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = TextOnCyan,
    primaryContainer = ArcBlueDeep,
    onPrimaryContainer = ArcCyanSoft,
    secondary = ArcBlue,
    onSecondary = TextPrimary,
    secondaryContainer = HudSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalEmerald,
    onTertiary = TextOnCyan,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = SignalEmerald,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianDeep,
    onSurface = TextPrimary,
    surfaceVariant = HudSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianDeep,
    surfaceContainer = HudSurface,
    surfaceContainerHigh = HudSurfaceVariant,
    surfaceContainerHighest = HudSurfaceElevated,
    outline = HudBorderBright,
    outlineVariant = HudBorder,
    error = SignalCrimson,
    onError = TextPrimary,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = SignalCrimson
)

val MayaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MayaAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MayaDarkColorScheme,
        typography = MayaTypography,
        shapes = MayaShapes,
        content = content
    )
}
