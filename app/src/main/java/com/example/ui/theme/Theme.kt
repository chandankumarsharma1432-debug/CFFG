package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CffgDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = EmeraldObsidian,
    primaryContainer = GoldContainer,
    onPrimaryContainer = ChampagneGold,
    secondary = EmeraldSage,
    onSecondary = EmeraldObsidian,
    secondaryContainer = EmeraldBadgeBg,
    onSecondaryContainer = WarmIvory,
    tertiary = WarmAmber,
    onTertiary = EmeraldObsidian,
    tertiaryContainer = AmberBadgeBg,
    onTertiaryContainer = ChampagneGold,
    error = CoralCrimson,
    onError = EmeraldObsidian,
    errorContainer = CrimsonBadgeBg,
    onErrorContainer = WarmIvory,
    background = EmeraldObsidian,
    onBackground = WarmIvory,
    surface = ForestSurface,
    onSurface = WarmIvory,
    surfaceVariant = PineCard,
    onSurfaceVariant = MutedSageGray,
    surfaceContainerLow = ForestSurface,
    surfaceContainer = PineCard,
    surfaceContainerHigh = PineElevated,
    outline = EmeraldBorder,
    outlineVariant = DeepBronzeGold
)

val CffgShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CffgTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CffgDarkColorScheme,
        typography = CffgTypography,
        shapes = CffgShapes,
        content = content
    )
}
