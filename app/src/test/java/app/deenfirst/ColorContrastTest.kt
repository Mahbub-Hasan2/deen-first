// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import app.deenfirst.domain.DayPart
import app.deenfirst.ui.theme.DarkColors
import app.deenfirst.ui.theme.GateColors
import app.deenfirst.ui.theme.LightColors
import app.deenfirst.ui.theme.NightColors
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.PaperColors
import app.deenfirst.ui.theme.SepiaColors
import app.deenfirst.ui.theme.skyOf
import app.deenfirst.ui.theme.PASSED_ALPHA
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: 4.5 for text, 3 for the parts of controls (PRD 7). */
class ColorContrastTest {
    private val themes = mapOf("light" to LightColors, "dark" to DarkColors, "gate" to GateColors, "paper" to PaperColors, "sepia" to SepiaColors, "night" to NightColors)

    private fun ratio(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(least: Float, pairs: (ColorScheme) -> Map<String, Pair<Color, Color>>) {
        val low = themes.flatMap { (theme, c) ->
            pairs(c).filter { ratio(it.value.first, it.value.second) < least }.map { "$theme ${it.key}: ${ratio(it.value.first, it.value.second)}" }
        }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    @Test
    fun textIsReadable() = check(4.5f) { c ->
        mapOf(
            "text" to (c.onSurface to c.surface),
            "text on a group" to (c.onSurface to c.surfaceContainerLow),
            "quiet text" to (c.onSurfaceVariant to c.surface),
            "quiet text on a group" to (c.onSurfaceVariant to c.surfaceContainerLow),
            "accent text" to (c.primary to c.surface),
            "accent text on a group" to (c.primary to c.surfaceContainerLow),
            "button" to (c.onPrimary to c.primary),
            "panel" to (c.onPrimaryContainer to c.primaryContainer),
            "side button" to (c.onSecondaryContainer to c.secondaryContainer),
            "tag" to (c.onTertiaryContainer to c.tertiaryContainer),
            "next prayer" to (Palette.Deep to Palette.Glow),
        )
    }

    @Test
    fun whiteIsReadableOnEverySky() = DayPart.entries.forEach { part ->
        val (top, horizon) = skyOf(part)
        (0..10).map { lerp(top, horizon, it / 10f) }.forEach { assertTrue("$part ${ratio(Color.White, it)}", ratio(Color.White, it) >= 4.5f) }
    }

    @Test
    fun prayerTimesAreReadableInEveryState() = DayPart.entries.forEach { part ->
        val (top, horizon) = skyOf(part)
        (0..10).map { lerp(top, horizon, it / 10f) }.forEach {
            assertTrue("next $part ${ratio(Palette.Glow, it)}", ratio(Palette.Glow, it) >= 4.5f)
            val passed = ratio(Color.White.copy(alpha = PASSED_ALPHA).compositeOver(it), it)
            assertTrue("passed $part $passed", passed >= 4.5f)
        }
    }

    @Test
    fun theButtonOnTheDeepPanelIsReadable() = assertTrue(ratio(Palette.Deep, Palette.Mint) >= 4.5f)

    @Test
    fun controlsAreVisible() = check(3f) { c ->
        mapOf(
            "control edge" to (c.outline to c.surfaceContainerLow),
            "ring of the next prayer" to (c.primary to c.secondaryContainer),
            "icon on its ground" to (c.primary to c.secondaryContainer),
            "bar" to (c.primary to c.surfaceContainerHighest),
            "door frame" to (Palette.Mint to c.primaryContainer),
        )
    }
}
