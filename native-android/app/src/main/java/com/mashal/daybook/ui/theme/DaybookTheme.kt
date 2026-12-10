package com.mashal.daybook.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF6951D8), onPrimary = Color.White,
    primaryContainer = Color(0xFFEAE4FF), onPrimaryContainer = Color(0xFF26185F),
    secondary = Color(0xFF168F83), onSecondary = Color.White,
    tertiary = Color(0xFFE1845B), onTertiary = Color.White,
    background = Color(0xFFF6F5FB), onBackground = Color(0xFF201E2B),
    surface = Color(0xFFFFFEFF), onSurface = Color(0xFF201E2B),
    surfaceVariant = Color(0xFFF0EEF7), onSurfaceVariant = Color(0xFF666274),
    outline = Color(0xFFDCD9E8), outlineVariant = Color(0xFFEAE7F1)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7A5FF), onPrimary = Color(0xFF211944),
    primaryContainer = Color(0xFF44347E), onPrimaryContainer = Color(0xFFE8E0FF),
    secondary = Color(0xFF7EE0C2), onSecondary = Color(0xFF06382F),
    secondaryContainer = Color(0xFF164F45), onSecondaryContainer = Color(0xFFB7F3E3),
    tertiary = Color(0xFFFFA58B), onTertiary = Color(0xFF4D1E0D),
    background = Color(0xFF080B18), onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF171E35), onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF202844), onSurfaceVariant = Color(0xFFADB6D0),
    outline = Color(0xFF465071), outlineVariant = Color(0xFF2C3551)
)
private val DaybookShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)
@Composable
fun DaybookTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, shapes = DaybookShapes, content = content)
}
