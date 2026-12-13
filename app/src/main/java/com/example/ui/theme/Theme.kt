package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LezonDarkColorScheme = darkColorScheme(
    primary = LezonLime,
    onPrimary = LezonDarkText,
    primaryContainer = LezonPanel2,
    onPrimaryContainer = LezonLime,
    secondary = LezonPurple,
    onSecondary = LezonText,
    secondaryContainer = LezonPanel2,
    onSecondaryContainer = LezonText,
    tertiary = LezonPink,
    onTertiary = LezonText,
    background = LezonBg,
    onBackground = LezonText,
    surface = LezonPanel,
    onSurface = LezonText,
    surfaceVariant = LezonPanel2,
    onSurfaceVariant = LezonMuted,
    outline = LezonLine,
    outlineVariant = LezonLine,
    error = LezonDanger,
    onError = Color.White
)

val LezonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun LezonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LezonDarkColorScheme,
        typography = LezonTypography,
        shapes = LezonShapes,
        content = content
    )
}
