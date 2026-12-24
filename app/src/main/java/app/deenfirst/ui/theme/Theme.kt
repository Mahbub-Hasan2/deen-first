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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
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
    SystemBars(colors)
    MaterialTheme(colors, DeenShapes, remember(language) { typographyFor(language) }, content)
}

/** The reader's own colours; everything outside the reader keeps the app theme. */
@Composable
fun ReaderColors(theme: ReaderTheme, content: @Composable () -> Unit) {
    val colors = when (theme) {
        ReaderTheme.APP -> MaterialTheme.colorScheme
        ReaderTheme.SEPIA -> SepiaColors
        ReaderTheme.NIGHT -> NightColors
    }
    SystemBars(colors)
    MaterialTheme(colorScheme = colors, content = content)
}

/** The phone's clock and battery stay readable on the colours the app shows, whatever the phone's own theme. */
@Composable
private fun SystemBars(colors: ColorScheme) {
    val view = LocalView.current
    val light = colors.surface.luminance() > 0.5f
    DisposableEffect(view, light) {
        val window = view.context.activity()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = light
        bars?.isAppearanceLightNavigationBars = light
        onDispose {
            if (before != null) {
                bars.isAppearanceLightStatusBars = before
                bars.isAppearanceLightNavigationBars = before
            }
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
