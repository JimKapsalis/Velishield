package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildGlassScheme(oledPureBlack: Boolean) = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = TextOnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldPrimary,
    secondary = CyanAccent,
    onSecondary = ObsidianVoid,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanAccent,
    tertiary = AmberWarning,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberWarning,
    error = CoralAlert,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = CoralAlert,
    background = if (oledPureBlack) PureOledBlack else ObsidianVoid,
    onBackground = TextPrimary,
    surface = if (oledPureBlack) PureOledBlack else ObsidianVoid,
    onSurface = TextPrimary,
    surfaceVariant = if (oledPureBlack) Color(0x99080B10) else GlassBase,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = if (oledPureBlack) PureOledBlack else ObsidianVoid,
    surfaceContainerLow = if (oledPureBlack) Color(0xA6080C12) else Color(0x780C121B),
    surfaceContainer = if (oledPureBlack) Color(0xB80A0E15) else GlassBase,
    surfaceContainerHigh = if (oledPureBlack) Color(0xCC10151E) else GlassElevated,
    surfaceContainerHighest = if (oledPureBlack) Color(0xD9161D29) else GlassHighest,
    outline = GlassSpecularTop,
    outlineVariant = GlassSpecularMid,
)

val VeilShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun VeilShieldTheme(
    oledPureBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = buildGlassScheme(oledPureBlack),
        typography = VeilTypography,
        shapes = VeilShapes,
        content = content,
    )
}
