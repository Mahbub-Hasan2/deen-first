// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.MakeUpEntity
import com.duljah.app.domain.Day
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.QuranGoal
import com.duljah.app.ui.today.TodayLinks
import com.duljah.app.ui.today.TodayScreen
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Section "Check" of design/today-goals/SPEC.md: what one touch on a goal of Today does. The screen is high enough for all of them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h1600dp-xhdpi")
class GoalTouchTest : TouchedPage() {
    private val gone = mutableListOf<String>()
    private val links = TodayLinks(
        read = { gone += "read" }, amal = { gone += "amal" }, prayer = { gone += "prayer" }, salah = { gone += "salah" }, qibla = { gone += "qibla" }, lock = { gone += "lock" }, plan = { gone += "plan" },
        counter = { gone += "counter $it" }, makeUp = { gone += "make-up $it" }, settings = { gone += "settings" }, calendar = { gone += "calendar" }, ramadan = { gone += "ramadan" }, quran = { gone += "quran" },
        search = { gone += "search" }, duas = { gone += "duas" }, fasting = { gone += "fasting" }, reminders = { gone += "reminders" }, adhan = { gone += "adhan" }, more = { gone += "more" },
    )

    private val counter = AmalEntity(id = 1, name = "Istighfar", kind = AmalKind.COUNTER, dailyTarget = 100)
    private val short = AmalEntity(id = 2, name = "Durood", kind = AmalKind.COUNTER, dailyTarget = 5)
    private val tick = AmalEntity(id = 3, name = "Sleep dua", kind = AmalKind.CHECK, dailyTarget = 1)

    private fun open(vararg amal: AmalEntity, prepare: suspend () -> Unit = {}) {
        runBlocking { app.quran.load(); amal.forEach { app.goals.saveAmal(it.copy(id = 0)) }; prepare() }
        show { TodayScreen(app, links) }
        settle()
    }

    private fun field(name: String): SemanticsNode = nodes().first { words(it).startsWith("$name, ") && it.config.getOrNull(SemanticsActions.OnLongClick) != null }
    private fun dots(name: String): SemanticsNode = nodes().first { words(it) == "More for $name" }
    /** The names of the goals as they are read, from the first line to the last. */
    private fun order() = nodes().filter { n -> nodes().any { words(it) == "More for " + words(n).substringBefore(", ") } && n.config.getOrNull(SemanticsActions.OnLongClick) != null }
        .sortedWith(compareBy({ it.boundsInWindow.top }, { it.boundsInWindow.left })).map { words(it).substringBefore(", ") }
    private fun sheetOpen() = says("Edit Amal")

    private fun comeBack() { screen.pause().stop(); settle(5); screen.start().resume(); settle(60) }

    @Test fun oneTouchOpensWhatIsCounted() {
        open(counter, short) { app.db.lock().addMakeUp(MakeUpEntity(name = "Fajr", kind = AmalKind.COUNTER, target = 5, createdDay = Day.key())) }
        touch(placeOf(field("Istighfar"))); settle()
        touch(placeOf(field("Durood"))); settle()
        assertEquals("also a short one", listOf("counter 1", "counter 2"), gone)
        touch(placeOf(nodes().first { "Fajr" in words(it) && it.config.getOrNull(SemanticsActions.OnLongClick) != null })); settle()
        assertEquals("make-up 1", gone.last())
        assertEquals("nothing was counted", listOf(0, 0), listOf(stored(1), stored(2)))
        assertFalse(sheetOpen())
    }

    @Test fun oneTouchOpensTheQuran() {
        open(counter)
        touch(placeOf(field("Quran"))); settle()
        assertEquals(listOf("read"), gone)
    }

    @Test fun oneTouchMarksAndTakesTheMarkAway() {
        open(tick)
        val before = order()
        assertEquals(2, before.size)
        touch(placeOf(field("Sleep dua"))); settle()
        assertEquals(1, stored())
        assertTrue(words(field("Sleep dua")), "Done" in words(field("Sleep dua")))
        assertEquals("it stays where it is", before, order())
        touch(placeOf(field("Sleep dua"))); settle()
        assertEquals(0, stored())
        assertEquals(emptyList<String>(), gone)
    }

    @Test fun dotsAndALongTouchOpenTheOptionsAndNothingElse() {
        open(counter, tick)
        for (name in listOf("Istighfar", "Sleep dua")) for (long in listOf(false, true)) {
            if (long) hold(placeOf(field(name))) else touch(placeOf(dots(name)))
            settle()
            assertTrue("$name, long $long", sheetOpen())
            screen.get().setContentGone()
        }
        assertEquals(emptyList<String>(), gone)
        assertEquals(listOf(0, 0), listOf(stored(1), stored(2)))
    }

    /** Closes the sheet by showing the page anew. */
    private fun androidx.activity.ComponentActivity.setContentGone() { onBackPressedDispatcher.onBackPressed(); screen.pause().stop().destroy(); show { TodayScreen(app, links) }; settle() }

    @Test fun aPausedGoalShowsItsOptions() {
        open(counter, tick) { app.goals.pause(1, LocalDate.now(), LocalDate.now()) }
        touch(placeOf(field("Istighfar"))); settle()
        assertTrue(sheetOpen())
        assertEquals(emptyList<String>(), gone)
        assertEquals(0, stored())
    }

    @Test fun aReachedGoalOpensAsWell() {
        open(counter) { app.goals.addToAmal(counter, 100) }
        assertTrue("Done" in words(field("Istighfar")))
        touch(placeOf(field("Istighfar"))); settle()
        assertEquals(listOf("counter 1"), gone)
    }

    @Test fun nothingIsCalledReachedWhileAMakeUpIsOpen() {
        open(short) {
            app.goals.setQuranGoal(QuranGoal(GoalUnit.PAGES, 1)); app.goals.markAyahsRead((0..60).toList())
            app.goals.addToAmal(short.copy(id = 1), 5)
            app.db.lock().addMakeUp(MakeUpEntity(name = "Fajr", kind = AmalKind.COUNTER, target = 2, createdDay = Day.key()))
        }
        val all = app.getString(R.string.today_all_done)
        assertFalse(says(all))
        runBlocking { app.lockLog.addToMakeUp(1, 2) }
        settle()
        assertTrue(says(all))
    }

    @Test fun comingBackShowsTheNewCountAndTheNextGoal() {
        open(counter, short, tick)
        val before = order()
        // Counted elsewhere while Today is looked at: the number follows at once, the places stay.
        runBlocking { app.goals.addToAmal(counter, 100) }
        settle()
        assertTrue(words(field("Istighfar")), "Done" in words(field("Istighfar")))
        assertEquals(before, order())
        comeBack()
        assertEquals("the reached one goes last", before - "Istighfar" + "Istighfar", order())
    }

    @Test fun everyNumberOfGoalsCanBeTouched() {
        for (n in listOf(1, 2, 3, 4, 5, 6, 9)) {
            // The goal of the Quran is one of them.
            runBlocking { app.goals.activeAmal.first().size.let { have -> repeat(n - 1 - have) { app.goals.saveAmal(AmalEntity(name = "Goal ${have + it}", kind = AmalKind.COUNTER, dailyTarget = 100)) } } }
            show { TodayScreen(app, links) }
            settle()
            val names = order()
            assertEquals("$n", n, names.size)
            for (name in names) {
                gone.clear()
                touch(placeOf(field(name))); settle(6)
                assertEquals("$name of $n: $gone", 1, gone.size)
            }
            screen.pause().stop().destroy()
        }
    }

    @Test fun aScreenReaderFindsTheGoalAndItsOptions() {
        open(counter)
        val node = field("Istighfar")
        assertEquals("open the counter", node.config[SemanticsActions.OnClick].label?.lowercase())
        assertEquals("more for istighfar", node.config[SemanticsActions.OnLongClick].label?.lowercase())
        assertTrue(words(node), "0 of 100" in words(node))
        assertTrue(dots("Istighfar").config.getOrNull(SemanticsActions.OnClick) != null)
        assertTrue("wide enough for a finger", dots("Istighfar").boundsInWindow.run { height >= 2 * 48 && width >= 2 * 40 })
    }
}
