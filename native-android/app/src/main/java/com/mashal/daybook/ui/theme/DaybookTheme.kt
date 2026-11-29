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
    primary = Color(0xFFB8AEFF),
    onPrimary = Color(0xFF2C236F),
    primaryContainer = Color(0xFF40378B),
    onPrimaryContainer = Color(0xFFE9E5FF),
    secondary = Color(0xFF76D7C8),
    onSecondary = Color(0xFF003B35),
    secondaryContainer = Color(0xFF145B53),
    onSecondaryContainer = Color(0xFFB8F2E9),
    tertiary = Color(0xFFFFB18D),
    onTertiary = Color(0xFF54230C),
    tertiaryContainer = Color(0xFF713D25),
    onTertiaryContainer = Color(0xFFFFDBCA),
    background = Color(0xFF12111A),
    onBackground = Color(0xFFF1EFF8),
    surface = Color(0xFF1C1A26),
    onSurface = Color(0xFFF1EFF8),
    surfaceVariant = Color(0xFF292635),
    onSurfaceVariant = Color(0xFFC3BECE),
    outline = Color(0xFF494557),
    outlineVariant = Color(0xFF393544)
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
