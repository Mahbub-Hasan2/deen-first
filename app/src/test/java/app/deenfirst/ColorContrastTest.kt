// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import app.deenfirst.domain.DayPart
import app.deenfirst.ui.components.DayLight
import app.deenfirst.ui.components.DoorWay
import app.deenfirst.ui.components.NightLight
import app.deenfirst.ui.components.spillAlpha
import app.deenfirst.ui.components.spillColor
import app.deenfirst.ui.components.sunStrength
import app.deenfirst.ui.theme.DarkColors
import app.deenfirst.ui.theme.DarkReaderColors
import app.deenfirst.ui.theme.DeepDark
import app.deenfirst.ui.theme.DeepLight
import app.deenfirst.ui.theme.DoorSky
import app.deenfirst.ui.theme.GateColors
import app.deenfirst.ui.theme.LightColors
import app.deenfirst.ui.theme.NightColors
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.PaperColors
import app.deenfirst.ui.theme.SepiaColors
import app.deenfirst.ui.theme.doorSkyOf
import app.deenfirst.ui.today.ON_LIGHT
import app.deenfirst.ui.today.PASSED_ALPHA
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** WCAG AA: 4.5 for text, 3 for the parts of controls (PRD 7). */
@RunWith(RobolectricTestRunner::class) // the way of the sun is measured on a real path
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ColorContrastTest {
    private val themes = mapOf("light" to LightColors, "dark" to DarkColors, "gate" to GateColors, "paper" to PaperColors, "sepia" to SepiaColors, "night" to NightColors, "dark reader" to DarkReaderColors)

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
            "side button" to (c.primary to c.surfaceContainerLow),
            "chosen tab" to (c.onPrimary to c.primary),
            "other tab" to (c.onSurfaceVariant to c.surfaceContainerLow),
            "strong ground" to (c.onSecondaryContainer to c.secondaryContainer),
            "tag" to (c.onTertiaryContainer to c.tertiaryContainer),
            "next prayer" to (Palette.Deep to Palette.Glow),
        )
    }

    /** The words in the door stand between x 115 and 275: white from y 122 to 232, the time left in [Palette.Glow] from 238 to 262. */
    private fun lowestInDoor(part: DayPart?, sun: Offset?): Pair<Float, Float> {
        val look = doorSkyOf(part)
        val at = look.glowAt ?: sun!!
        val strength = look.glowStrength * if (look.glowAt == null) sunStrength(at.y) else 1f
        fun ground(x: Int, y: Int): Color {
            val way = (y - 46) / 258f
            val n = DoorSky.STOPS.indexOfLast { it <= way }.coerceAtMost(DoorSky.STOPS.size - 2)
            // Android mixes the colours of a gradient as they are written, not as light.
            val sky = mixed(look.sky[n], look.sky[n + 1], (way - DoorSky.STOPS[n]) / (DoorSky.STOPS[n + 1] - DoorSky.STOPS[n]))
            val near = 1 - (Offset(x.toFloat(), y.toFloat()) - at).getDistance() / look.glowRadius
            return look.glow.copy(alpha = strength * near.coerceAtLeast(0f)).compositeOver(sky)
        }
        fun lowest(color: Color, rows: IntRange) = rows.step(2).minOf { y -> (115..275 step 5).minOf { x -> ratio(color, ground(x, y)) } }
        return lowest(Color.White, 122..232) to lowest(Palette.Glow, 238..262)
    }

    private fun mixed(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t)

    /** Where the sun can stand while [part] lasts; the other skies have a glow that stays in its place. */
    private fun sunPlaces(part: DayPart?): List<Offset?> = when (part) {
        DayPart.DAY -> 0f to .5f
        DayPart.AFTERNOON -> .5f to .682f
        else -> null
    }?.let { (from, to) -> DoorWay().let { way -> (0..40).map { way.at(from + (to - from) * it / 40) } } } ?: listOf(null)

    private fun checkDoor(what: String, value: (Pair<Float, Float>) -> Float) {
        val low = (DayPart.entries + null).flatMap { part ->
            sunPlaces(part).map { value(lowestInDoor(part, it)) to "$what ${part ?: "no place"} sun $it" }
        }.filter { it.first < 4.5f }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    @Test
    fun whiteIsReadableInEveryDoor() = checkDoor("white") { it.first }

    @Test
    fun timeLeftIsReadableInEveryDoor() = checkDoor("time left") { it.second }

    /** The line about the place and the method stands on the light below the door, between y 338 and 362 of its drawing. */
    @Test
    fun methodIsReadableOnTheLight() = listOf(LightColors to false, DarkColors to true).forEach { (c, dark) ->
        for (share in 0..10) for (y in 338..362) {
            val s = share / 10f
            val ground = spillColor(dark).copy(alpha = spillAlpha(s, dark) * ((384f - y) / 60f)).compositeOver(c.background)
            val found = ratio(lerp(c.onSurfaceVariant, c.onSurface, ON_LIGHT * s), ground)
            assertTrue("dark $dark share $s y $y: $found", found >= 4.5f)
        }
    }

    @Test
    fun deepPanelsAreReadable() = listOf(LightColors to DeepLight, DarkColors to DeepDark).forEach { (c, ground) ->
        ground.toList().forEach {
            assertTrue(ratio(c.onPrimaryContainer, it) >= 4.5f)
            assertTrue(ratio(Palette.Glow, it) >= 4.5f)
            assertTrue(ratio(Palette.Mint, it) >= 3f)
            assertTrue(ratio(c.onPrimaryContainer.copy(alpha = PASSED_ALPHA).compositeOver(it), it) >= 4.5f)
        }
    }

    /** The panel of Deen Focus, its door and the pages of the lock screen. */
    @Test
    fun deenFocusIsReadable() {
        val text = listOf(Palette.OnMint to Palette.Mint, Color.White to Palette.Room, Palette.Glow to Palette.Room, Palette.Deep to Palette.Gold, Palette.Deep to Palette.LightTop, Color.White to Palette.Pill, Palette.Glow to Palette.Deep)
        text.forEach { (a, b) -> assertTrue("$a on $b: ${ratio(a, b)}", ratio(a, b) >= 4.5f) }
        // The dots of the way are drawn as in the design; the words above them say the same.
        // Beside it the words say the same; in the dark the ring is far above the limit.
        assertTrue(ratio(Palette.Missing, DarkColors.surface) >= 3f)
    }

    /** A number in a door on the page, on the light and above it. */
    @Test
    fun numbersInTheDoorsAreReadable() = listOf(DayLight, NightLight).forEach { l ->
        listOf(l.top, l.foot).forEach { on -> listOf(l.ink, l.quiet).forEach { assertTrue("$it on $on: ${ratio(it, on)}", ratio(it, on) >= 4.5f) } }
    }

    @Test
    fun controlsAreVisible() = check(3f) { c ->
        mapOf(
            "control edge" to (c.outline to c.surfaceContainerLow),
            "icon on its ground" to (c.primary to c.surfaceContainerLow),
            "icon on a stronger ground" to (c.primary to c.secondaryContainer),
            "bar" to (c.primary to c.surfaceContainerHighest),
            "door frame" to (Palette.Mint to c.primaryContainer),
        )
    }
}
