package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DarkroomColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianCanvas,
    primaryContainer = ChampagneGoldDim,
    onPrimaryContainer = ChampagneGoldBright,
    secondary = TerracottaBronze,
    onSecondary = ObsidianCanvas,
    secondaryContainer = BronzeContainer,
    onSecondaryContainer = IvoryText,
    tertiary = PrivacyMint,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = PrivacyMintContainer,
    onTertiaryContainer = PrivacyMint,
    background = ObsidianCanvas,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = StoneMuted,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = GraphiteElevated,
    surfaceContainerHigh = SlateCard,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = SlateCard,
    error = StudioCoral,
    onError = ObsidianCanvas,
    errorContainer = StudioCoralContainer,
    onErrorContainer = StudioCoral,
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PixelPooshTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = DarkroomColorScheme,
            typography = AppTypography,
            shapes = StudioShapes,
            content = content,
        )
    }
}
