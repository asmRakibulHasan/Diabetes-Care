package com.example.diabetescare.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Light only, no dynamic colour: the brand palette must stay fixed.
private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = PrimaryTint,
    onPrimaryContainer = PrimaryDark,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SegmentTrack,
    onSurfaceVariant = TextSecondary,
    outline = InputBorder,
    outlineVariant = Divider,
    // Dialogs, date and time pickers: keep them white and blue instead of Material's default purple tints.
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = SegmentTrack,
    tertiaryContainer = PrimaryTint,
    onTertiaryContainer = PrimaryDark,
    error = BadFg,
)

private val DcShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun DiabetesCareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = DcShapes,
    ) {
        // Text outside a Surface/Scaffold would otherwise default to black, not the design's navy.
        CompositionLocalProvider(LocalContentColor provides TextPrimary, content = content)
    }
}
