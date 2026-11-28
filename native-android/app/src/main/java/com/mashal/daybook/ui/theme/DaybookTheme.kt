package com.mashal.daybook.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DaybookLightColors = lightColorScheme(
    primary = Color(0xFF6257D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E5FF),
    onPrimaryContainer = Color(0xFF21165F),
    secondary = Color(0xFF168F83),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F4EE),
    tertiary = Color(0xFFE58A62),
    background = Color(0xFFF7F6FC),
    surface = Color(0xFFFFFEFF),
    surfaceVariant = Color(0xFFF0EEF7),
    outline = Color(0xFFDCD9E8)
)

private val DaybookDarkColors = darkColorScheme(
    primary = Color(0xFFB8AEFF),
    onPrimary = Color(0xFF2C236F),
    primaryContainer = Color(0xFF40378B),
    onPrimaryContainer = Color(0xFFE9E5FF),
    secondary = Color(0xFF76D7C8),
    onSecondary = Color(0xFF003B35),
    secondaryContainer = Color(0xFF145B53),
    tertiary = Color(0xFFFFB18D),
    background = Color(0xFF14131C),
    surface = Color(0xFF1D1B27),
    surfaceVariant = Color(0xFF292635),
    outline = Color(0xFF494557)
)

@Composable
fun DaybookTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DaybookDarkColors else DaybookLightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
