package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CozyWinterColorScheme = lightColorScheme(
    primary = SprucePrimary,
    onPrimary = Color.White,
    primaryContainer = SpruceContainer,
    onPrimaryContainer = OnSpruceContainer,
    secondary = CranberryRed,
    onSecondary = Color.White,
    secondaryContainer = CranberryContainer,
    onSecondaryContainer = OnCranberryContainer,
    tertiary = HoneyGold,
    onTertiary = CedarInk,
    tertiaryContainer = HoneyGoldContainer,
    onTertiaryContainer = OnHoneyGoldContainer,
    background = CreamSurface,
    onBackground = CedarInk,
    surface = CreamCard,
    onSurface = CedarInk,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = CedarMuted,
    outline = CedarBorderStrong,
    outlineVariant = CedarBorder,
    error = CranberryDark,
    onError = Color.White,
)

private val CozyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KaleduKaimasTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CozyWinterColorScheme,
        typography = AppTypography,
        shapes = CozyShapes,
        content = content,
    )
}
