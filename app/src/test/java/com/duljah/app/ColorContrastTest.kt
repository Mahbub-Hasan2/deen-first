// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.duljah.app.domain.DayPart
import com.duljah.app.ui.amal.BeadArt
import com.duljah.app.ui.amal.BeadPlan
import com.duljah.app.ui.components.DayLight
import com.duljah.app.ui.components.NightLight
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.quran.GreenArt
import com.duljah.app.ui.theme.DarkColors
import com.duljah.app.ui.theme.DarkProgress
import com.duljah.app.ui.theme.DarkReaderColors
import com.duljah.app.ui.theme.DeepDark
import com.duljah.app.ui.theme.DeepLight
import com.duljah.app.ui.theme.GateColors
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.LightColors
import com.duljah.app.ui.theme.LightPage
import com.duljah.app.ui.theme.LightProgress
import com.duljah.app.ui.theme.LockGreen
import com.duljah.app.ui.theme.DarkPage
import com.duljah.app.ui.theme.NightColors
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.PaperColors
import com.duljah.app.ui.theme.SepiaColors
import com.duljah.app.ui.theme.skyOf
import com.duljah.app.ui.today.CLOCK_ALPHA
import com.duljah.app.ui.today.DATES_ALPHA
import com.duljah.app.ui.today.DarkCard
import com.duljah.app.ui.today.DarkEvening
import com.duljah.app.ui.today.EveningText
import com.duljah.app.ui.today.LightCard
import com.duljah.app.ui.today.LightEvening
import com.duljah.app.ui.today.METHOD_ALPHA
import com.duljah.app.ui.today.NEXT_ALPHA
import com.duljah.app.ui.today.SkyArt
import com.duljah.app.ui.today.SkyPlan
import com.duljah.app.ui.today.clockGround
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** WCAG AA: 4.5 for text, 3 for the parts of controls (PRD 7). */
@RunWith(RobolectricTestRunner::class) // the sky is really drawn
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

    /** One text on the sky: its colour and the part of the drawing it stands on, in dp, 360 wide. */
    private class OnSky(val name: String, val ink: Color, val x: IntRange, val y: IntRange)

    /** The texts where TodaySky puts them, when the arch begins [down] lower and is [longer] than in the drawing. */
    private fun textsOnSky(down: Int, longer: Int): List<OnSky> {
        val m = down + longer
        return listOf(
            OnSky("greeting", Color.White, 20..256, 44..66), OnSky("dates", Color.White.copy(alpha = DATES_ALPHA), 20..256, 66..84 + down),
            OnSky("next prayer", Color.White.copy(alpha = NEXT_ALPHA), 90..270, 157 + down..175 + down + longer / 4),
            OnSky("its name", Color.White, 80..280, 175 + down..228 + m), OnSky("its time", Color.White, 72..288, 228 + down..250 + m),
            OnSky("time left", Palette.Glow, 72..288, 252 + down..273 + m),
            OnSky("a prayer", Color.White, 10..350, 308 + m..325 + m), OnSky("the prayer of now", Palette.Glow, 10..350, 308 + m..325 + m),
            OnSky("its clock", Color.White.copy(alpha = CLOCK_ALPHA), 10..350, 361 + m..378 + m), OnSky("the clock of now", Palette.Glow.copy(alpha = CLOCK_ALPHA), 10..350, 361 + m..378 + m),
            OnSky("place and method", Color.White.copy(alpha = METHOD_ALPHA), 20..340, 383 + m..400 + m),
        )
    }

    /** The sky as it is really drawn, with its glow and the halo of sun or moon, below every text of the page. */
    @Test
    fun everyTextOnTheSkyIsReadable() {
        val low = (DayPart.entries + null).flatMap { part ->
            // As drawn, with a high status bar, and with letters twice as large; the brightest moon.
            listOf(0 to 0, 24 to 0, 60 to 110).flatMap { (down, longer) ->
                val plan = SkyPlan(down.toFloat(), longer.toFloat(), 412f + down + longer)
                val size = Size(360f, plan.sheet + SHEET_CORNER)
                val drawn = ImageBitmap(size.width.toInt(), size.height.toInt())
                val art = SkyArt(size, 1f, part, 15, plan, Color.White)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(drawn), size) { art.draw(this, 1f) }
                val pixels = drawn.toPixelMap()
                textsOnSky(down, longer).map { t ->
                    val worst = t.y.step(2).minOf { y -> t.x.step(4).minOf { x -> pixels[x, y].let { ratio(t.ink.compositeOver(it), it) } } }
                    worst to "${part ?: "no place"} $down $longer ${t.name}: $worst"
                }
            }
        }.filter { it.first < 4.5f }
        assertTrue(low.joinToString("\n") { it.second }, low.isEmpty())
    }

    /** The phone's own clock and icons are white on the colour that lies behind them while the sky moves up under them. */
    @Test
    fun theClockOfThePhoneIsReadableWhileScrolling() {
        val low = (DayPart.entries + null).map { it to ratio(Color.White, skyOf(it).sky[0]) }.filter { it.second < 4.5f }
        assertTrue(low.toString(), low.isEmpty())
        assertEquals("nothing changes at rest", 0f, clockGround(0f), 0f)
        // The greeting begins 8 dp below the phone's clock.
        assertEquals("solid before the first word arrives", 1f, clockGround(8f), 0f)
    }

    /** The green top of the Quran tab as it is really drawn, with the arch and the light behind the book, below every text on it. */
    @Test
    fun everyTextOnTheGreenIsReadable() {
        val low = mutableListOf<String>()
        fun need(name: String, ink: Color, ground: Color) { ratio(ink.compositeOver(ground), ground).let { if (it < 4.5f) low += "$name: $it" } }
        // As drawn, with a high status bar, and with letters twice as large. Tabs end, words begin, the book begins.
        for ((tabs, words, book) in listOf(Triple(144, 176, 274), Triple(168, 200, 298), Triple(260, 292, 480))) {
            val size = Size(360f, book + 338f)
            val drawn = ImageBitmap(size.width.toInt(), size.height.toInt())
            val art = GreenArt(size, 1f, tabs + 14f, book.toFloat(), Color.White)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(drawn), size) { art.draw(this) }
            val pixels = drawn.toPixelMap()
            for (x in 0 until 360 step 4) {
                for (y in 0 until tabs step 2) {
                    need("title, icons and clock $tabs $x $y", Color.White, pixels[x, y])
                    if (y >= 90) need("tab $tabs $x $y", Green.ON_TABS, Green.TABS.compositeOver(pixels[x, y]))
                }
                // The name is at most 84 dp wide, the two lines below it end above the book, and all stand inside the line of light.
                if (x in 138..222) for (y in words + 10 until words + 52 step 2) need("name $tabs $x $y", Palette.Glow, pixels[x, y])
                if (x in 84..276) for (y in words + 50 until book - 8 step 2) for ((name, ink) in listOf("place" to Color.White, "page" to Palette.OnDeep)) need("$name $tabs $x $y", ink, pixels[x, y])
            }
        }
        for (ground in listOf(Green.TOP, Green.MIDDLE, Green.STAYS)) {
            need("clock on $ground", Color.White, ground)
            need("tab on $ground", Green.ON_TABS, Green.TABS.compositeOver(ground))
        }
        need("open tab", Green.ON_CHOSEN, Color.White)
        need("button", Palette.Emerald, Color.White)
        assertTrue(low.take(20).joinToString("\n"), low.isEmpty())
    }

    /** Half the width of the white button of the arch of beads with its ring; nothing is written there. */
    private val buttonAndRing = 54

    /** The arch of beads as it is really drawn, below every text that stands in it or beside it. */
    @Test
    fun everyTextInTheArchOfBeadsIsReadable() {
        val low = mutableListOf<String>()
        fun need(name: String, ink: Color, ground: Color) { ratio(ink, ground).let { if (it < 4.5f) low += "$name: $it" } }
        // The tab with a counter and without one, with large letters, held in landscape, and the counter page, also as large as it is on most phones.
        for ((at, size, plan) in listOf(
            Triple("counted", Size(360f, 452f), BeadPlan(180f, 98f, 322f)), Triple("words", Size(360f, 392f), BeadPlan(180f, 98f, 322f)), Triple("large", Size(360f, 520f), BeadPlan(180f, 112f, 390f)),
            Triple("landscape", Size(720f, 360f), BeadPlan(360f, 98f, 322f)), Triple("page", Size(306f, 680f), BeadPlan(153f, 90f, 372f)), Triple("full", Size(308f, 707f), BeadPlan(154f, 92f, 459f)),
        )) {
            val drawn = ImageBitmap(size.width.toInt(), size.height.toInt())
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(drawn), size) { BeadArt(size, 1f, 1f, plan, null).draw(this) }
            val pixels = drawn.toPixelMap()
            for (x in 0 until size.width.toInt() step 4) for (y in 0 until size.height.toInt() step 4) {
                val aside = abs(x - plan.middle)
                // A name begins 48 below the point and is at most 130 wide; a wider one stands 24 lower, at most 192 wide. Everything else follows below, at most 226 wide.
                val room = when { y < plan.point + 48 -> 0; y < plan.point + 72 -> 65; y < plan.point + 100 -> 96; else -> 113 }
                val inside = aside < room && y < plan.feet - 30
                // Names of buttons stand on both sides of the white button, the hint of the counter page below it, or all of them beside the arch.
                val around = aside > BeadPlan.HALF + 10 || y > plan.feet + 40 && at != "words" && (aside > buttonAndRing || y > plan.feet + 100)
                if (y < plan.point - 12 || inside || around) for ((name, ink) in listOf("strong" to Color.White, "quiet" to Green.ON_TABS, "done" to Palette.Glow)) need("$at $name $x $y", ink, pixels[x, y])
            }
        }
        for (ground in listOf(Green.TOP, Green.HEAD)) need("head on $ground", Green.ON_TABS, ground)
        assertTrue(low.take(20).joinToString("\n"), low.isEmpty())
    }

    /** The card of goals and the two tiles below it, which have tones of their own. */
    @Test
    fun theCardsOfTodayAreReadable() {
        val low = mutableListOf<String>()
        fun need(name: String, least: Float, ink: Color, ground: Color) { ratio(ink, ground).let { if (it < least) low += "$name: $it" } }
        for ((theme, c, tones) in listOf(Triple("light", LightColors, LightCard), Triple("dark", DarkColors, DarkCard))) {
            for ((name, ground) in listOf("card" to tones.card, "chosen" to tones.chosen)) {
                for ((what, ink) in listOf("text" to c.onSurface, "quiet" to c.onSurfaceVariant, "accent" to c.primary)) need("$theme $name $what", 4.5f, ink, ground)
            }
            // How far a goal is, against the rest of its ring; the count beside it says the same.
            need("$theme ring", 3f, c.primary, tones.track)
            need("$theme chosen ring", 3f, c.primary, tones.trackChosen)
            need("$theme tick", 3f, c.onPrimary, c.primary)
        }
        // The next goal stands on the same green in both themes. Its name begins at the middle of the light, what is left a third of the way out of it.
        for (green in Green.GOAL) for (share in listOf(0f, .7f, 1f)) {
            val ground = Green.GOAL_LAMP.copy(alpha = Green.GOAL_LAMP.alpha * share).compositeOver(green)
            need("next goal at $share", 4.5f, Color.White, ground)
            if (share < 1f) for (ink in listOf(Palette.Glow, Green.GOAL_TEXT)) need("what is left at $share", 4.5f, ink, ground)
            need("icon at $share", 3f, Palette.Glow, ground)
            need("dots at $share", 3f, Green.GOAL_DOTS, ground)
        }
        for (tones in listOf(LightCard, DarkCard)) need("dots", 3f, tones.dots, tones.card)
        for (ground in LightEvening + DarkEvening) for (ink in listOf(Color.White, Palette.Glow, EveningText)) need("Ramadan $ink on $ground", 4.5f, ink, ground)
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    /** Every area of Progress has a colour of its own; its words and its charts can be told from its ground. */
    @Test
    fun theCardsOfProgressAreReadable() {
        val low = mutableListOf<String>()
        fun need(name: String, least: Float, ink: Color, ground: Color) { ratio(ink, ground).let { if (it < least) low += "$name: $it" } }
        for ((theme, c, t) in listOf(Triple("light", LightColors, LightProgress), Triple("dark", DarkColors, DarkProgress))) {
            for ((name, ink) in listOf("prayer" to t.prayer, "Quran" to t.quran, "Amal" to t.amal)) {
                for ((what, text) in listOf("text" to c.onSurface, "quiet" to c.onSurfaceVariant, "word" to ink.word)) need("$theme $name $what", 4.5f, text, ink.ground)
                need("$theme $name icon", 3f, ink.strong, c.background)
                need("$theme $name marks", 3f, ink.strong, ink.ground)
            }
            for ((what, text) in listOf("text" to c.onSurface, "quiet" to c.onSurfaceVariant, "accent" to c.primary)) need("$theme plain $what", 4.5f, text, t.plain)
            need("$theme full day", 4.5f, c.onPrimary, t.quran.strong)
            for ((what, ground) in listOf("some" to t.some, "empty" to t.none, "begun juz" to t.begun)) need("$theme $what day", 4.5f, c.onSurface, ground)
        }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    @Test
    fun thePagesOfTheSettingsAreReadable() {
        for ((c, t) in listOf(LightColors to LightPage, DarkColors to DarkPage)) {
            for (ink in listOf(c.onSurface, c.onSurfaceVariant, c.primary, c.error, t.value)) for (ground in listOf(t.card, t.ground)) assertTrue("$ink on $ground", ratio(ink, ground) >= 4.5f)
            assertTrue(ratio(t.value, t.field) >= 4.5f)
            assertTrue(ratio(c.outline, t.card) >= 3f)
        }
        for (ground in LockGreen.GROUND) for (ink in listOf(LockGreen.TITLE, LockGreen.TEXT, LockGreen.GOLD)) assertTrue("$ink on $ground", ratio(ink, ground) >= 4.5f)
    }

    @Test
    fun deepPanelsAreReadable() = listOf(LightColors to DeepLight, DarkColors to DeepDark).forEach { (c, ground) ->
        ground.toList().forEach {
            assertTrue(ratio(c.onPrimaryContainer, it) >= 4.5f)
            assertTrue(ratio(Palette.Glow, it) >= 4.5f)
            assertTrue(ratio(Palette.Mint, it) >= 3f)
            assertTrue(ratio(c.onPrimaryContainer.copy(alpha = 0.85f).compositeOver(it), it) >= 4.5f)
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
