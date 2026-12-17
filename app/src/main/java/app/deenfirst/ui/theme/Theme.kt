// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.deenfirst.data.ThemeMode

// Calm green/teal palette; no "failure red" for missed days (PRD 7).
private val Light = lightColorScheme(
    primary = Color(0xFF0F5E4D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEBE2),
    onPrimaryContainer = Color(0xFF00201A),
    secondary = Color(0xFF4A635C),
    background = Color(0xFFFBFAF5),
    surface = Color(0xFFFBFAF5),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8FD5C1),
    onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF005142),
    onPrimaryContainer = Color(0xFFCDEBE2),
    secondary = Color(0xFFB1CCC3),
    background = Color(0xFF111614),
    surface = Color(0xFF111614),
)

@Composable
fun DeenFirstTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
