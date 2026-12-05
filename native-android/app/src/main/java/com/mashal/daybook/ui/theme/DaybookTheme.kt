package com.mashal.daybook.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val DaybookLightColors = lightColorScheme(
    primary = Color(0xFF6257D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E5FF),
    onPrimaryContainer = Color(0xFF21165F),
    secondary = Color(0xFF168F83),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F4EE),
    onSecondaryContainer = Color(0xFF073E37),
    tertiary = Color(0xFFE1845B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8DC),
    onTertiaryContainer = Color(0xFF54230C),
    background = Color(0xFFF6F5FB),
    onBackground = Color(0xFF201E2B),
    surface = Color(0xFFFFFEFF),
    onSurface = Color(0xFF201E2B),
    surfaceVariant = Color(0xFFF0EEF7),
    onSurfaceVariant = Color(0xFF666274),
    outline = Color(0xFFDCD9E8),
    outlineVariant = Color(0xFFEAE7F1)
)

private val DaybookDarkColors = darkColorScheme(
    primary = Color(0xFFC65BFF),
    onPrimary = Color(0xFF25083D),
    primaryContainer = Color(0xFF542078),
    onPrimaryContainer = Color(0xFFF5DFFF),
    secondary = Color(0xFF8E7BFF),
    onSecondary = Color(0xFF160D3A),
    secondaryContainer = Color(0xFF30205F),
    onSecondaryContainer = Color(0xFFE5DDFF),
    tertiary = Color(0xFF4E91FF),
    onTertiary = Color(0xFF071B3D),
    tertiaryContainer = Color(0xFF183B78),
    onTertiaryContainer = Color(0xFFDCE8FF),
    background = Color(0xFF050611),
    onBackground = Color(0xFFF5F2FF),
    surface = Color(0xFF0D1022),
    onSurface = Color(0xFFF5F2FF),
    surfaceVariant = Color(0xFF191D39),
    onSurfaceVariant = Color(0xFFAAA5C4),
    outline = Color(0xFF51456F),
    outlineVariant = Color(0xFF302846)
)

private val DaybookShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DaybookTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DaybookDarkColors else DaybookLightColors,
        typography = MaterialTheme.typography,
        shapes = DaybookShapes,
        content = content
    )
}
