// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.view.MotionEvent
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.MakeUpEntity
import com.duljah.app.domain.Day
import com.duljah.app.domain.HandReading
import com.duljah.app.ui.amal.AmalScreen
import com.duljah.app.ui.amal.TabBar
import com.duljah.app.ui.amal.opens
import com.duljah.app.ui.today.AmalCounter
import com.duljah.app.ui.today.MakeUpCounter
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

/** Section 3 of design/amal-counter/SPEC.md: the small and the large counter of the tab Amal, touched by real fingers. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xhdpi")
class CounterPullTest : TouchedPage() {
    private val bar = TabBar { 68.dp }

    private fun open(vararg names: String = arrayOf("Istighfar", "Durood"), kind: AmalKind = AmalKind.COUNTER, target: Int = 100, prepare: suspend () -> Unit = {}) {
        runBlocking { app.settings.setPullShown(); names.forEach { app.goals.saveAmal(AmalEntity(name = it, kind = kind, dailyTarget = target)) }; prepare() }
        show { AmalScreen(app, {}, {}, {}, bar = bar) }
    }

    /** The bar is gone when the counter fills the screen. */
    private fun assertLarge(why: String) { assertEquals(why, 1f, bar.away); assertTrue(why, says("Back")) }
    private fun assertSmall(why: String) { assertEquals(why, 0f, bar.away); val there = nodes().map(::words).filter { it.isNotEmpty() }; assertFalse("$why: $there", "Back" in there); assertTrue("$why: $there", there.any { "Your Amal" in it }) }

    /** On the title of the sheet, and on the handle of the large counter. */
    private val title = Offset(200f, 465f)
    private val handle = Offset(180f, 780f)
    private val middle = Offset(180f, 200f)
    /** "Undo" in the head of the large counter, before "In hand", and where there is no "In hand". */
    private val undoAbove = Offset(284f, 28f)
    private val undoLast = Offset(332f, 28f)
    /** From the sheet to the end of the screen. */
    private val way = 800f - 426f

    private fun enlarge() = pull(title, way * .6f)

    @Test fun aQuarterOfTheWayDecides() {
        assertFalse(opens(.24f, 0f, wasLarge = false)); assertTrue(opens(.25f, 0f, wasLarge = false))
        assertTrue(opens(.76f, 0f, wasLarge = true)); assertFalse(opens(.75f, 0f, wasLarge = true))
        assertTrue("quickly down", opens(.05f, 900f, wasLarge = false)); assertFalse("quickly up", opens(.95f, -900f, wasLarge = true))
        assertFalse("turned back at the end", opens(.6f, -900f, wasLarge = false))
    }

    @Test fun aPullBelowAQuarterGoesBack() {
        open()
        pull(title, way * .2f)
        assertSmall("too short")
        assertEquals("a pull does not count", 0, stored())
    }

    @Test fun aPullAboveAQuarterOpensAndNothingIsCounted() {
        open()
        var during = -1f
        pull(title, way * .4f) { during = bar.away }
        assertEquals("the bar goes away only towards the end", 0f, during)
        assertLarge("far enough")
        assertEquals(0, stored())
        touch(middle)
        assertEquals("the same counter goes on", 1, stored())
        assertEquals(0, stored(2))
    }

    @Test fun aQuickPullOpens() {
        open()
        pull(title, 80f, steps = 2, rests = false)
        assertLarge("short but quick")
        assertEquals(0, stored())
    }

    @Test fun everyPartOfTheSheetCanBePulled() {
        for ((where, at) in listOf("handle" to Offset(180f, 438f), "list" to Offset(150f, 600f), "below it" to Offset(100f, 700f))) {
            if (where == "handle") open()
            pull(at, way * .5f)
            assertLarge(where)
            screen.get().onBackPressedDispatcher.onBackPressed()
            settle()
            assertSmall("$where, back")
        }
        assertEquals(0, stored())
        assertEquals("the row under the finger was not touched", 0, stored(2))
    }

    @Test fun aFingerOnTheGreenDoesNotPull() {
        open()
        pull(middle, way * .5f)
        assertSmall("only the sheet is pulled")
        assertEquals(0, stored())
    }

    @Test fun aScrolledPageGoesToItsTopFirst() {
        open(*Array(14) { "Amal $it" })
        pull(Offset(200f, 600f), -300f)
        pull(Offset(200f, 200f), 560f)
        assertEquals("the same finger only scrolls", 0f, bar.away)
        assertFalse(says("Back"))
        enlarge()
        assertLarge("a new pull")
        assertEquals(0, stored())
    }

    @Test fun pullUpBackKeyAndArrowMakeItSmallAgain() {
        open()
        enlarge()
        pull(handle, -way * .5f)
        assertSmall("pulled up")
        pull(title, way * .6f)
        pull(handle, -way * .15f)
        assertLarge("not far enough")
        pull(Offset(180f, 600f), -way * .5f)
        assertLarge("only from the lowest part")
        assertEquals("no movement began a pull there, so it is a touch", 1, stored())
        screen.get().onBackPressedDispatcher.onBackPressed(); settle()
        assertSmall("back key")
        enlarge()
        touch(Offset(28f, 28f)); settle()
        assertSmall("back arrow")
    }

    @Test fun thePullUpDoesNotCountButATouchThereDoes() {
        open()
        enlarge()
        pull(handle, -way * .15f)
        assertEquals(0, stored())
        touch(handle)
        assertEquals(1, stored())
    }

    @Test fun fullScreenDoesTheSame() {
        open()
        touch(Offset(280f, 64f)); settle()
        assertLarge("button")
        assertEquals(0, stored())
    }

    @Test fun aCountIsNotLostWhileTheOtherHandPulls() {
        open()
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to title)
        var at = title
        for (i in 1..30) {
            at = title + Offset(0f, i * 8f)
            settle(1); send(MotionEvent.ACTION_MOVE, start, 0 to at)
            if (i % 3 == 0) {
                val thumb = Offset(180f, 260f)
                send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), start, 0 to at, 1 to thumb)
                send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), start, 0 to at, 1 to thumb)
            }
        }
        send(MotionEvent.ACTION_UP, start, 0 to at)
        settle()
        assertEquals(10, stored())
        assertLarge("and it opened")
    }

    @Test fun fiftyQuickTouchesAllCountInBothSizes() {
        open(target = 1000)
        // In the small counter where "In hand" was, on the white button and in the arch.
        val small = listOf(Offset(292f, 350f), Offset(292f, 385f), Offset(180f, 362f), middle, Offset(240f, 380f))
        repeat(50) { touch(small[it % small.size]) }
        assertEquals(50, stored())
        enlarge()
        // In the large one where both were, and at its edges.
        val large = listOf(Offset(68f, 604f), Offset(292f, 604f), Offset(68f, 350f), Offset(292f, 350f), Offset(5f, 795f), Offset(355f, 100f))
        repeat(50) { touch(large[it % large.size]) }
        assertEquals(100, stored())
        // Two thumbs that overlap.
        repeat(25) {
            val start = SystemClock.uptimeMillis()
            send(MotionEvent.ACTION_DOWN, start, 0 to large[0])
            send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), start, 0 to large[0], 1 to large[1])
            send(MotionEvent.ACTION_POINTER_UP, start, 0 to large[0], 1 to large[1])
            send(MotionEvent.ACTION_UP, start, 1 to large[1])
        }
        assertEquals(150, stored())
    }

    @Test fun undoIsOffAtZeroAndTakesOneAway() {
        open()
        val small = Offset(68f, 350f)
        touch(small); settle()
        assertEquals("small, at 0", 0, stored())
        repeat(3) { touch(middle) }; settle()
        touch(small)
        assertEquals(2, stored())
        enlarge()
        repeat(5) { touch(undoAbove); settle(5) }
        assertEquals("never below 0", 0, stored())
    }

    @Test fun aTouchInTheHeadOrJustBelowItDoesNothing() {
        open()
        enlarge()
        for (x in listOf(150f, 230f, 284f, 332f)) for (y in listOf(60f, 92f)) touch(Offset(x, y))
        for (x in listOf(180f, 200f, 250f)) touch(Offset(x, 30f))
        settle()
        assertEquals(0, stored())
        assertLarge("nothing else happened either")
    }

    @Test fun aLongTouchShowsTheNameOfAnIcon() {
        open()
        enlarge()
        repeat(2) { touch(middle) }; settle()
        hold(undoAbove)
        settle(5)
        assertTrue(nodes().any { words(it) == "Undo" })
        assertEquals("it only says its name", 2, stored())
    }

    @Test fun withoutACounterInTheArchNothingIsPulled() {
        open("Dua", kind = AmalKind.CHECK, target = 1)
        pull(title, way * .7f)
        assertEquals(0f, bar.away)
        assertFalse(says("Back"))
        assertFalse(says("Full screen"))
    }

    @Test fun aReadingInHandGoesOnAndIsNotPulled() {
        open { app.goals.startHand(HandReading(1, app.hand.now())) }
        pull(Offset(200f, 540f), way * .6f)
        assertEquals(0f, bar.away)
        assertEquals(1L, runBlocking { app.hand.reading.first() }?.amal)
        assertEquals(0, stored())
    }

    @Test fun theHandleShowsOnceThatItCanBePulled() {
        runBlocking { app.goals.saveAmal(AmalEntity(name = "Istighfar", kind = AmalKind.COUNTER, dailyTarget = 100)) }
        assertFalse(runBlocking { app.settings.pullShown.first() })
        show { AmalScreen(app, {}, {}, {}, bar = bar) }
        settle(60)
        assertTrue(runBlocking { app.settings.pullShown.first() })
    }

    @Test fun theLargeCounterOfTodayHasTheSameHead() {
        runBlocking { app.goals.saveAmal(AmalEntity(name = "Istighfar", kind = AmalKind.COUNTER, dailyTarget = 33)) }
        show { AmalCounter(app, 1) {} }
        repeat(3) { touch(Offset(68f, 604f)) }; settle()
        touch(undoAbove)
        assertEquals("undo before the last one", 2, stored())
        touch(Offset(332f, 28f)); settle()
        assertTrue("in hand at the end", says("Begin now") || says("already"))
        assertEquals(2, stored())
    }

    @Test fun makeUpPrayersHaveUndoInTheHeadAndNoReadingInHand() {
        runBlocking { app.db.lock().addMakeUp(MakeUpEntity(name = "Fajr", kind = AmalKind.COUNTER, target = 5, createdDay = Day.key())) }
        show { MakeUpCounter(app, 1) {} }
        assertFalse(says("In hand"))
        fun done() = runBlocking { app.counting.after { app.lockLog.makeUps(Day.key()).first().single().done } }
        touch(undoLast); settle()
        assertEquals("at 0", 0, done())
        repeat(3) { touch(Offset(292f, 604f)) }; settle()
        touch(undoLast)
        assertEquals(2, done())
    }
}
