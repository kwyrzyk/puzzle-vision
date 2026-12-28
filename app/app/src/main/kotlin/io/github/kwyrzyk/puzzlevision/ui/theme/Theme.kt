package io.github.kwyrzyk.puzzlevision.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val ColorScheme = darkColorScheme(
    primary = Palette.Text,
    onPrimary = Palette.Background,
    secondary = Palette.TextSecondary,
    onSecondary = Palette.Background,
    background = Palette.Background,
    onBackground = Palette.Text,
    surface = Palette.Background,
    onSurface = Palette.Text,
    surfaceVariant = Palette.Surface,
    onSurfaceVariant = Palette.TextSecondary,
    outline = Palette.Line,
    outlineVariant = Palette.LineStrong,
    error = Palette.Mismatch,
    onError = Palette.Background
)

private val SharpCorners = RoundedCornerShape(2.dp)

private val AppShapes = Shapes(
    extraSmall = SharpCorners,
    small = SharpCorners,
    medium = SharpCorners,
    large = SharpCorners,
    extraLarge = SharpCorners
)

/** The only theme of the app (dark); Material 3 components are restyled by it. */
@Composable
fun DisMissTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = AppTypography, shapes = AppShapes) {
        // Text outside a Surface would otherwise be black.
        CompositionLocalProvider(LocalContentColor provides Palette.Text, content = content)
    }
}
