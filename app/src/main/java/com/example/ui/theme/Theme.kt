package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GlyphGlassDarkScheme = darkColorScheme(
    primary = FrostWhite,
    onPrimary = ObsidianBg,
    primaryContainer = GlassFillMedium,
    onPrimaryContainer = FrostWhite,
    secondary = NothingRed,
    onSecondary = FrostWhite,
    secondaryContainer = NothingRedSoft,
    onSecondaryContainer = FrostWhite,
    tertiary = IceAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = FrostWhite,
    surface = ObsidianSurface,
    onSurface = FrostWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = SilverMuted,
    outline = GlassBorder,
    outlineVariant = GlassFillSubtle,
    error = NothingRedGlow,
    onError = FrostWhite
)

private val GlyphGlassShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GlyphGlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlyphGlassDarkScheme,
        typography = GlyphGlassTypography,
        shapes = GlyphGlassShapes,
        content = content
    )
}
