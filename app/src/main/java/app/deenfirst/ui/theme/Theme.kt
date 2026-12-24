// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.deenfirst.data.ReaderTheme
import app.deenfirst.data.ThemeMode

/** Distances used by every screen. */
object Space {
    /** From the edge of the screen to a group. */
    val edge = 16.dp
    /** From the edge of a group to what is in it. */
    val inside = 20.dp
    /** Between two groups. */
    val between = 24.dp
    /** Text and rows stay readable on tablets. */
    val maxWidth = 640.dp
}

/** Large for groups, medium for things inside them, small for marks. Buttons are fully round. */
private val DeenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DeenFirstTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    Themed(if (dark) DarkColors else LightColors, content)
}

@Composable
fun GateTheme(content: @Composable () -> Unit) = Themed(GateColors, content)

@Composable
private fun Themed(colors: ColorScheme, content: @Composable () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    val asked = remember { mutableStateListOf<BarIcons>() }
    SystemBars(asked, isLight(colors).let { BarIcons(it, it) })
    CompositionLocalProvider(LocalBarIcons provides asked) {
        MaterialTheme(colors, DeenShapes, remember(language) { typographyFor(language) }, content)
    }
}

/** The reader's own colours; everything outside the reader keeps the app theme. */
@Composable
fun ReaderColors(theme: ReaderTheme, content: @Composable () -> Unit) {
    val colors = when (theme) {
        ReaderTheme.APP -> MaterialTheme.colorScheme.let { if (isLight(it)) PaperColors else it }
        ReaderTheme.SEPIA -> SepiaColors
        ReaderTheme.NIGHT -> NightColors
    }
    isLight(colors).let { AskBarIcons(it, it) }
    MaterialTheme(colorScheme = colors, content = content)
}

/** Whether the phone's clock and battery, and its navigation buttons, are drawn dark. */
private data class BarIcons(val statusDark: Boolean, val navigationDark: Boolean)

/** What the screens on show ask for. While one page fades into the next both are there, and the newer one counts. */
private val LocalBarIcons = staticCompositionLocalOf<SnapshotStateList<BarIcons>?> { null }

/** The phone's clock and battery stay readable on the colours the app shows, whatever the phone's own theme. */
@Composable
private fun SystemBars(asked: List<BarIcons>, usual: BarIcons) {
    val view = LocalView.current
    val icons = asked.lastOrNull() ?: usual
    LaunchedEffect(view, icons) {
        val bars = view.context.activity()?.window?.let { WindowCompat.getInsetsController(it, view) } ?: return@LaunchedEffect
        bars.isAppearanceLightStatusBars = icons.statusDark
        bars.isAppearanceLightNavigationBars = icons.navigationDark
    }
}

@Composable
private fun AskBarIcons(statusDark: Boolean, navigationDark: Boolean) {
    val asked = LocalBarIcons.current ?: return
    DisposableEffect(asked, statusDark, navigationDark) {
        // A new object each time, so that leaving removes this one and not an equal one of another page.
        val mine = BarIcons(statusDark, navigationDark)
        asked.add(mine)
        onDispose { asked.indexOfFirst { it === mine }.let { if (it >= 0) asked.removeAt(it) } }
    }
}

/** For a page whose top is dark in both themes. */
@Composable
fun DarkTop() = AskBarIcons(statusDark = false, navigationDark = isLight(MaterialTheme.colorScheme))

/** For a moment that covers the whole screen; [dark] icons on a light ground. */
@Composable
fun BarsOver(dark: Boolean) = AskBarIcons(statusDark = dark, navigationDark = dark)

private fun isLight(c: ColorScheme) = c.surface.luminance() > 0.5f

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
