// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.deenfirst.data.ReaderTheme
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

private val Sepia = Light.copy(
    background = Color(0xFFF4EAD2), surface = Color(0xFFF4EAD2), onBackground = Color(0xFF33291A), onSurface = Color(0xFF33291A),
    surfaceContainerHighest = Color(0xFFE9DBBC), surfaceContainer = Color(0xFFE9DBBC), onSurfaceVariant = Color(0xFF55472F),
)

private val Night = Dark.copy(
    background = Color(0xFF000000), surface = Color(0xFF000000), onBackground = Color(0xFFD6D3CB), onSurface = Color(0xFFD6D3CB),
)

/** The reader's own colours; everything outside the reader keeps the app theme. */
@Composable
fun ReaderColors(theme: ReaderTheme, content: @Composable () -> Unit) {
    val colors = when (theme) {
        ReaderTheme.APP -> MaterialTheme.colorScheme
        ReaderTheme.SEPIA -> Sepia
        ReaderTheme.NIGHT -> Night
    }
    MaterialTheme(colorScheme = colors, content = content)
}
