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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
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
    val edge = 20.dp
    /** From the edge of a group to what is in it. */
    val inside = 20.dp
    /** Between two groups. */
    val between = 24.dp
    /** Text and rows stay readable on tablets. */
    val maxWidth = 640.dp
}

/** Large for panels, medium for tiles, small for the ground of an icon. Buttons and tabs are fully round. */
private val DeenShapes = Shapes(
    extraSmall = RoundedCornerShape(16.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(28.dp),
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

@Composable
internal fun readerColors(theme: ReaderTheme): ColorScheme = when (theme) {
    ReaderTheme.APP -> if (isLight(MaterialTheme.colorScheme)) PaperColors else DarkReaderColors
    ReaderTheme.SEPIA -> SepiaColors
    ReaderTheme.NIGHT -> NightColors
}

/** The reader's own colours; everything outside the reader keeps the app theme. */
@Composable
fun ReaderColors(theme: ReaderTheme, content: @Composable () -> Unit) {
    val colors = readerColors(theme)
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

/** For a moment that covers the whole screen; [dark] icons on a light ground. */
@Composable
fun BarsOver(dark: Boolean) = AskBarIcons(statusDark = dark, navigationDark = dark)

/** For a page that begins with a deep sky behind the phone's clock. The buttons below stand on the page as always, unless the sky reaches [navigationToo]. */
@Composable
internal fun ClockOnSky(navigationToo: Boolean = false) = AskBarIcons(statusDark = false, navigationDark = !navigationToo && isLight(MaterialTheme.colorScheme))

/** The deep green of a panel, from top to bottom. What stands on it takes `onPrimaryContainer`. */
@Composable
@ReadOnlyComposable
internal fun deepGround(): Brush = (if (isLight(MaterialTheme.colorScheme)) DeepLight else DeepDark).let { Brush.verticalGradient(it.toList()) }

internal fun isLight(c: ColorScheme) = c.surface.luminance() > 0.5f

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
