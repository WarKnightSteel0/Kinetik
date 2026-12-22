package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevatedHighest = androidx.compose.ui.graphics.Color(0xFF2B2B3C)

private val KinetikDarkColorScheme = darkColorScheme(
    primary = VermilionPrimary,
    onPrimary = AlabasterText,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = VermilionOnContainer,
    secondary = EmeraldOffline,
    onSecondary = ObsidianVoid,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldOffline,
    tertiary = AmberTelemetry,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberTelemetry,
    background = ObsidianVoid,
    onBackground = AlabasterText,
    surface = ObsidianSurface,
    onSurface = AlabasterText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle
)

val KinetikShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KinetikTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KinetikDarkColorScheme,
        typography = KinetikTypography,
        shapes = KinetikShapes,
        content = content
    )
}
