package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChronoAmoledColorScheme = darkColorScheme(
    primary = ChronoMint,
    onPrimary = OnChronoMint,
    primaryContainer = ChronoMintDim,
    onPrimaryContainer = ChronoMint,
    secondary = ElectricIndigo,
    onSecondary = AmoledBlack,
    secondaryContainer = ElectricIndigoDim,
    onSecondaryContainer = ElectricIndigo,
    tertiary = AmberQuartz,
    onTertiary = AmoledBlack,
    tertiaryContainer = AmberQuartzDim,
    onTertiaryContainer = AmberQuartz,
    error = CoralSignal,
    onError = AmoledBlack,
    errorContainer = CoralSignalDim,
    onErrorContainer = CoralSignal,
    background = AmoledBlack,
    onBackground = SlateTextPrimary,
    surface = AmoledBlack,
    onSurface = SlateTextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceBase,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle,
)

private val ChronoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ChronoPromptTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ChronoAmoledColorScheme,
        typography = ChronoTypography,
        shapes = ChronoShapes,
        content = content,
    )
}
