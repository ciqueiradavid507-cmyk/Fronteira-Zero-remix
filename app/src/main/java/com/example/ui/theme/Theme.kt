package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FronteiraDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = ObsidianBg,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberGoldBright,
    secondary = RadarGreen,
    onSecondary = ObsidianBg,
    secondaryContainer = RadarGreenDark,
    onSecondaryContainer = RadarGreen,
    tertiary = CombatRed,
    onTertiary = BoneWhite,
    tertiaryContainer = CombatRedDark,
    onTertiaryContainer = CombatRed,
    background = ObsidianBg,
    onBackground = BoneWhite,
    surface = OliveSurface,
    onSurface = BoneWhite,
    surfaceVariant = OliveSurfaceHigh,
    onSurfaceVariant = SageMuted,
    surfaceContainerLow = TacticalBg,
    surfaceContainer = OliveSurface,
    surfaceContainerHigh = OliveSurfaceHigh,
    surfaceContainerHighest = OliveSurfaceHighest,
    outline = GridHairline,
    outlineVariant = GridHairline,
    error = CombatRed,
    onError = BoneWhite
)

private val FronteiraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun FronteiraZeroTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FronteiraDarkColorScheme,
        typography = FronteiraTypography,
        shapes = FronteiraShapes,
        content = content
    )
}
