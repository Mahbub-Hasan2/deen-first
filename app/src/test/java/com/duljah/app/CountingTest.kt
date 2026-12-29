// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.duljah.app.data.InOrder
import com.duljah.app.data.ThemeMode
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.MakeUpEntity
import com.duljah.app.domain.Day
import com.duljah.app.ui.amal.AmalScreen
import com.duljah.app.ui.amal.BEADS
import com.duljah.app.ui.amal.BeadPlan
import com.duljah.app.ui.amal.InArch
import com.duljah.app.ui.amal.Tally
import com.duljah.app.ui.amal.inArch
import com.duljah.app.ui.amal.litBeads
import com.duljah.app.ui.amal.pickAtOpening
import com.duljah.app.ui.theme.DuljahTheme
import com.duljah.app.ui.today.AmalCounter
import com.duljah.app.ui.today.MakeUpCounter
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every touch counts exactly once, for the Amal that was touched, and is never lost. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xhdpi")
class CountingTest {
    private val app = RuntimeEnvironment.getApplication() as DuljahApp
    private val density = app.resources.displayMetrics.density

    @After fun tidy() = runBlocking { work.end(); app.counting.after {}; app.backup.deleteEverything(); app.db.close() }

    @Test fun theLitBeadsShowTheShareOfTheGoal() {
        for (target in listOf(1, 33, 100, 1000)) {
            assertEquals("none for 0 of $target", 0, litBeads(0, target))
            assertEquals("all at $target", BEADS, litBeads(target, target))
            assertEquals("and not more after it", BEADS, litBeads(target + 1, target))
            assertEquals(BEADS, litBeads(target * 50, target))
            if (target > 1) {
                assertEquals("one for the first of $target", 1, litBeads(1, target))
                assertEquals("one is missing just before $target", BEADS - 1, litBeads(target - 1, target))
            }
        }
        assertEquals("the picture of the design", 13, litBeads(42, 100))
        assertEquals(1, litBeads(4, 1000))
        for (n in 1..33) assertEquals(n, litBeads(n, 33))
        assertEquals("no overflow", BEADS - 1, litBeads(Int.MAX_VALUE - 1, Int.MAX_VALUE))
        assertTrue((1..1000).all { litBeads(it, 1000) >= litBeads(it - 1, 1000) })
    }

    @Test fun onlyWhatLiesBetweenTheBeadsIsInTheArch() {
        val plan = BeadPlan(180f, 98f, 322f)
        for (at in listOf(Offset(180f, 100f), Offset(180f, 200f), Offset(60f, 300f), Offset(300f, 300f))) assertTrue("$at", plan.holds(at))
        for (at in listOf(Offset(180f, 90f), Offset(60f, 110f), Offset(300f, 110f), Offset(20f, 300f), Offset(180f, 330f))) assertFalse("$at", plan.holds(at))
        assertEquals(BEADS, plan.beads.size)
        assertEquals(98f, plan.beads[BEADS / 2].y, 1f)
    }

    @Test fun aSlowStoreKeepsEveryTouchInOrder() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Default)
        var stored = 0
        val tally = Tally(33, 0, Int.MAX_VALUE, InOrder(scope), { stored }) { by -> val now = stored; delay(2); stored = (now + by).coerceAtLeast(0) }
        assertFalse("nothing to take away", tally.add(-1))
        repeat(40) { assertTrue(tally.add(1)); if (it % 4 == 0) tally.add(-1) }
        assertEquals("seen at once", 30, tally.count)
        assertEquals("the goal is not reached yet", 0, tally.reached)
        repeat(5) { tally.add(1) }
        assertEquals("only the one that reaches it", 1, tally.reached)
        // An old value of the store must not take the number back.
        tally.follow(flowOf(Unit))
        assertEquals(35, tally.count)
        assertEquals(35, stored)
        stored = 50
        tally.follow(flowOf(Unit))
        assertEquals("counted elsewhere", 50, tally.count)
        scope.cancel()
    }

    @Test fun aCountOfThePastIsNotTakenWhileATouchIsWritten() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Default)
        var stored = 0
        lateinit var tally: Tally
        tally = Tally(100, 0, Int.MAX_VALUE, InOrder(scope), { stored.also { if (it == 0) tally.add(1) } }) { stored += it }
        tally.follow(flowOf(Unit))
        assertEquals("the touch that came during reading stays", 1, tally.count)
        scope.cancel()
    }

    private fun amal(id: Long, kind: AmalKind = AmalKind.COUNTER, target: Int = 100) = AmalEntity(id = id, name = "$id", kind = kind, dailyTarget = target)

    @Test fun whatStandsInTheArchNeverChangesByItself() {
        val list = listOf(amal(1), amal(2), amal(3, AmalKind.CHECK, 1))
        assertEquals("the first open one", 2L, pickAtOpening(list, emptySet(), mapOf(1L to 100), null))
        assertEquals("the last chosen one", 1L, pickAtOpening(list, emptySet(), mapOf(1L to 100), 1L))
        assertEquals("never a paused one", 2L, pickAtOpening(list, setOf(1L), emptyMap(), 1L))
        assertNull("all is done", pickAtOpening(list, emptySet(), mapOf(1L to 100, 2L to 100, 3L to 1), 1L))
        assertNull("only a tick is left", pickAtOpening(list, emptySet(), mapOf(1L to 100, 2L to 100), null))

        assertEquals("it stays after its goal", InArch.Counter(list[0]), inArch(list, emptySet(), mapOf(1L to 100), 1L))
        assertEquals("gone: no other takes its place", InArch.Left(2), inArch(list.drop(1), emptySet(), emptyMap(), 1L))
        assertEquals("paused: no other takes its place", InArch.Left(2), inArch(list, setOf(1L), emptyMap(), 1L))
        assertEquals(InArch.Left(1), inArch(list, emptySet(), mapOf(1L to 100, 2L to 100), null))
        assertEquals(InArch.AllDone, inArch(list, emptySet(), mapOf(1L to 100, 2L to 100, 3L to 1), null))
        assertEquals(InArch.AllDone, inArch(list, setOf(2L, 3L), mapOf(1L to 100), null))
        assertEquals(InArch.Resting, inArch(list, setOf(1L, 2L, 3L), emptyMap(), 1L))
        assertEquals(InArch.None, inArch(emptyList(), emptySet(), emptyMap(), 1L))
    }

    // From here on the real page is touched.

    // Compose keeps its clock for the whole process, but the main thread of Robolectric begins anew with each test; so the page gets a clock of ours.
    private val frames = BroadcastFrameClock()
    private val work = CoroutineScope(Dispatchers.Main + frames)
    private val clockwork by lazy { Recomposer(work.coroutineContext).also { work.launch { it.runRecomposeAndApplyChanges() } } }
    private lateinit var screen: ActivityController<ComponentActivity>

    private fun open(vararg names: String) {
        runBlocking { names.forEach { app.goals.saveAmal(AmalEntity(name = it, kind = AmalKind.COUNTER, dailyTarget = 100)) } }
        show()
    }

    private fun show(page: @Composable () -> Unit = { AmalScreen(app, {}, {}, {}) }) {
        screen = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        screen.get().setContent(clockwork) { DuljahTheme(ThemeMode.LIGHT) { page() } }
        settle()
    }

    /** Lets the page and the store come to rest. */
    private fun settle() = repeat(25) {
        Snapshot.sendApplyNotifications()
        frames.sendFrame(SystemClock.uptimeMillis() * 1_000_000)
        shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
        Thread.sleep(8)
    }

    private fun send(action: Int, start: Long, vararg fingers: Pair<Int, Offset>) {
        val ids = fingers.map { (id, _) -> MotionEvent.PointerProperties().apply { this.id = id; toolType = MotionEvent.TOOL_TYPE_FINGER } }.toTypedArray()
        val at = fingers.map { (_, p) -> MotionEvent.PointerCoords().apply { x = p.x * density; y = p.y * density; pressure = 1f; size = 1f } }.toTypedArray()
        screen.get().window.decorView.dispatchTouchEvent(MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, fingers.size, ids, at, 0, 0, 1f, 1f, 0, 0, 0, 0))
    }

    private fun touch(at: Offset = middle) {
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to at)
        send(MotionEvent.ACTION_UP, start, 0 to at)
    }

    private fun stored(id: Long = 1): Int = runBlocking { app.counting.after { app.goals.amalLogs(Day.key()).first()[id] ?: 0 } }

    /** In the arch, over the number. */
    private val middle = Offset(180f, 200f)

    @Test fun veryFastTouchesAreAllCounted() {
        open("Istighfar", "Durood")
        // Without any time between them: no frame is drawn and nothing is written before the next one comes.
        repeat(137) { touch() }
        assertEquals(137, stored(1))
        assertEquals(0, stored(2))
    }

    @Test fun twoThumbsThatOverlapAreTwo() {
        open("Istighfar")
        val left = Offset(150f, 250f); val right = Offset(210f, 250f)
        repeat(20) {
            val start = SystemClock.uptimeMillis()
            send(MotionEvent.ACTION_DOWN, start, 0 to left)
            send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), start, 0 to left, 1 to right)
            send(MotionEvent.ACTION_POINTER_UP, start, 0 to left, 1 to right)
            send(MotionEvent.ACTION_UP, start, 1 to right)
        }
        assertEquals(40, stored())
    }

    @Test fun aFingerThatScrollsNeverCounts() {
        open("Istighfar", "Durood", "Tasbih")
        for (way in listOf(-300f, 60f, -40f)) {
            val start = SystemClock.uptimeMillis()
            send(MotionEvent.ACTION_DOWN, start, 0 to middle)
            for (i in 1..20) { shadowOf(Looper.getMainLooper()).idleFor(8, TimeUnit.MILLISECONDS); send(MotionEvent.ACTION_MOVE, start, 0 to middle + Offset(0f, way * i / 20)) }
            // Back to where it began, it is still a finger that has scrolled.
            for (i in 19 downTo 0) { shadowOf(Looper.getMainLooper()).idleFor(8, TimeUnit.MILLISECONDS); send(MotionEvent.ACTION_MOVE, start, 0 to middle + Offset(0f, way * i / 20)) }
            send(MotionEvent.ACTION_UP, start, 0 to middle)
            settle()
        }
        assertEquals(0, stored())
        // A finger that only trembles does count.
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to middle)
        send(MotionEvent.ACTION_MOVE, start, 0 to middle + Offset(2f, 3f))
        send(MotionEvent.ACTION_UP, start, 0 to middle + Offset(2f, 3f))
        assertEquals(1, stored())
    }

    @Test fun aTouchThatAndroidTakesAwayOrThatIsBesideTheArchDoesNotCount() {
        open("Istighfar")
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to middle)
        send(MotionEvent.ACTION_CANCEL, start, 0 to middle)
        touch(Offset(20f, 110f))
        assertEquals(0, stored())
        touch()
        assertEquals("and the next one counts again", 1, stored())
    }

    @Test fun nothingIsLostWhenThePageIsLeftAtOnce() {
        open("Istighfar")
        repeat(60) { touch() }
        // In the same moment: nothing had the time to be written on this page.
        screen.get().setContent(clockwork) {}
        screen.pause().stop().destroy()
        assertEquals(60, stored())
        show()
        repeat(5) { touch() }
        assertEquals("it goes on where it was", 65, stored())
    }

    @Test fun aTouchNeverCountsForAnotherAmal() {
        open("Istighfar", "Durood")
        touch()
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to middle)
        // The one that is counted is paused under the finger.
        runBlocking { app.goals.pause(1, LocalDate.now(), LocalDate.now()) }
        settle()
        send(MotionEvent.ACTION_UP, start, 0 to middle)
        repeat(10) { touch() }
        assertEquals(1, stored(1))
        assertEquals("the next one did not take its place", 0, stored(2))
    }

    @Test fun undoAndTheListNeverCount() {
        open("Istighfar", "Durood")
        repeat(3) { touch() }
        settle()
        touch(Offset(68f, 350f))
        assertEquals("undo takes one away and adds none", 2, stored(1))
        // The second row of the list brings its Amal into the arch.
        touch(Offset(150f, 600f))
        settle()
        repeat(4) { touch() }
        assertEquals(2, stored(1))
        assertEquals(4, stored(2))
    }

    @Test fun theWholeCounterPageCounts() {
        runBlocking { app.goals.saveAmal(AmalEntity(name = "Istighfar", kind = AmalKind.COUNTER, dailyTarget = 33)) }
        var back = 0
        show { AmalCounter(app, 1) { back++ } }
        for (at in listOf(Offset(10f, 120f), Offset(350f, 780f), middle, Offset(180f, 700f))) touch(at)
        assertEquals(4, stored())
        touch(Offset(28f, 28f))
        assertEquals(1, back)
        assertEquals("the way back does not count", 4, stored())
    }

    @Test fun makeUpPrayersCountUpToTheirNumberAndNoFurther() {
        runBlocking { app.db.lock().addMakeUp(MakeUpEntity(name = "Fajr", kind = AmalKind.COUNTER, target = 5, createdDay = Day.key())) }
        show { MakeUpCounter(app, 1) {} }
        repeat(9) { touch() }
        val done = runBlocking { app.counting.after { app.lockLog.makeUps(Day.key()).first().single().done } }
        assertEquals(5, done)
    }

    /** Arch and white button are one thing for a screen reader; it says the new count, and nothing of the beads. */
    @Test fun aScreenReaderFindsOnePlaceToCount() {
        open("Istighfar")
        fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::all)
        fun root(v: View): RootForTest? = v as? RootForTest ?: (v as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { root(g.getChildAt(it)) } }
        fun counting() = all(root(screen.get().window.decorView)!!.semanticsOwner.rootSemanticsNode).filter { n -> n.config.getOrNull(SemanticsProperties.LiveRegion) != null }
        assertEquals(listOf("Istighfar, 0 of 100"), counting().map { it.config[SemanticsProperties.ContentDescription].single() })
        assertTrue(counting().single().config[SemanticsActions.OnClick].action!!())
        settle()
        assertEquals(1, stored())
        assertEquals("Istighfar, 1 of 100", counting().single().config[SemanticsProperties.ContentDescription].single())
    }
}
