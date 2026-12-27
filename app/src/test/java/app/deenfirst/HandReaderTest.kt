// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.os.Looper
import android.os.Process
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
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.core.app.NotificationCompat
import app.deenfirst.data.ThemeMode
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.AmalLogEntity
import app.deenfirst.domain.Day
import app.deenfirst.domain.HandReading
import app.deenfirst.domain.LockMode
import app.deenfirst.ui.amal.AmalScreen
import app.deenfirst.ui.amal.clockText
import app.deenfirst.ui.theme.DeenFirstTheme
import app.deenfirst.ui.today.AmalCounter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

/** Reading with beads in the hand on the real pages, and what of an entered number counts for the lock. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xhdpi")
class HandReaderTest {
    private val app = RuntimeEnvironment.getApplication() as DeenFirstApp
    private val frames = BroadcastFrameClock()
    private val work = CoroutineScope(Dispatchers.Main + frames)
    private val clockwork by lazy { Recomposer(work.coroutineContext).also { work.launch { it.runRecomposeAndApplyChanges() } } }
    private lateinit var screen: ActivityController<ComponentActivity>

    @After fun tidy() = runBlocking {
        work.cancel(); app.counting.after {}
        app.lockPrefs.setEnabled(false); app.lockPrefs.setChosen(CHOSEN, false); app.lockPrefs.setMode(LockMode.GENTLE)
        app.backup.deleteEverything(); app.db.close()
    }

    private fun save(name: String = "Durood", lock: Boolean = true, target: Int = 100): AmalEntity = runBlocking {
        app.goals.saveAmal(AmalEntity(name = name, kind = AmalKind.COUNTER, dailyTarget = target, lockTarget = lock))
        app.goals.activeAmal.first().last()
    }

    private fun lock(mode: LockMode) = runBlocking { app.lockPrefs.setEnabled(true); app.lockPrefs.setChosen(CHOSEN, true); app.lockPrefs.setMode(mode) }

    /** As if it had been begun so many [seconds] ago. */
    private fun reading(amal: AmalEntity, seconds: Int): HandReading = runBlocking {
        val now = app.hand.now()
        HandReading(amal.id, now.copy(wall = now.wall - seconds * 1000L, running = now.running - seconds * 1000L)).also { assertTrue(app.goals.startHand(it)) }
    }

    private fun stored(id: Long = 1): AmalLogEntity? = runBlocking { app.counting.after { app.goals.amalDay(Day.key()).first()[id] } }
    private fun sums(id: Long = 1): Pair<Int, Int>? = stored(id)?.let { it.count to it.aside }
    private fun runs(): HandReading? = runBlocking { app.counting.after { app.hand.reading.first() } }

    private fun show(page: @Composable () -> Unit = { AmalScreen(app, {}, {}, {}) }) {
        screen = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        screen.get().setContent(clockwork) { DeenFirstTheme(ThemeMode.LIGHT) { page() } }
        settle()
    }

    private fun settle() = repeat(40) {
        Snapshot.sendApplyNotifications()
        frames.sendFrame(SystemClock.uptimeMillis() * 1_000_000)
        shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
        Thread.sleep(8)
    }

    // Sheets and questions are windows of their own.
    private fun nodes(): List<SemanticsNode> {
        fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::all)
        fun roots(v: View): List<RootForTest> = listOfNotNull(v as? RootForTest) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { roots(g.getChildAt(it)) } }.orEmpty())
        return windows().flatMap(::roots).flatMap { all(it.semanticsOwner.rootSemanticsNode) }
    }

    private fun windows(): List<View> {
        val global = Class.forName("android.view.WindowManagerGlobal")
        val it = global.getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        return (global.getDeclaredField("mViews").apply { isAccessible = true }.get(it) as List<View>).toList()
    }

    private fun said(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    private fun seen(text: Int, vararg with: Any) = nodes().any { app.getString(text, *with) in said(it) }

    private fun press(text: Int) {
        val name = app.getString(text)
        val n = nodes().lastOrNull { it.config.getOrNull(SemanticsActions.OnClick) != null && name in said(it) } ?: error("no $name in ${nodes().flatMap(::said)}")
        n.config[SemanticsActions.OnClick].action!!()
        settle()
    }

    private fun type(number: String) {
        nodes().last { it.config.getOrNull(SemanticsActions.SetText) != null }.config[SemanticsActions.SetText].action!!(AnnotatedString(number))
        settle()
    }

    private fun touchTheArch() {
        val d = app.resources.displayMetrics.density
        val at = SystemClock.uptimeMillis()
        for (a in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) screen.get().window.decorView.dispatchTouchEvent(MotionEvent.obtain(at, at, a, 180 * d, 200 * d, 0))
    }

    @Test fun startingReadingAndEnteringTheNumber() {
        lock(LockMode.STRICT); save(); show()
        press(R.string.hand_read)
        press(R.string.hand_start)
        assertEquals(1L, runs()?.amal)
        repeat(3) { touchTheArch() }
        assertNull("while it is read it cannot be counted by touch", stored())
        press(R.string.hand_done)
        type("40")
        press(R.string.hand_add)
        assertNull(runs())
        val (count, aside) = sums()!!
        assertEquals(40, count)
        assertTrue("a moment is only worth a few for the lock, not $aside", aside in 30..40)
        assertTrue(seen(R.string.hand_added, "40"))
        press(R.string.hand_undo)
        assertEquals(0 to 0, sums())
        touchTheArch()
        assertEquals("and counting by touch goes on", 1 to 0, sums())
    }

    @Test fun forTheLockOneCountsForEachSecond() {
        lock(LockMode.GENTLE); reading(save(target = 5000), 740); show()
        press(R.string.hand_done)
        type("1000")
        assertTrue(seen(R.string.hand_for_lock) && seen(R.string.hand_for_day))
        press(R.string.hand_add)
        val (count, aside) = sums()!!
        assertEquals(1000, count)
        assertTrue("$aside", aside in 250..260)
    }

    @Test fun aNumberWithinTheTimeCountsWhole() {
        lock(LockMode.STRICT); reading(save(), 740); show()
        press(R.string.hand_done); type("100"); press(R.string.hand_add)
        assertEquals(100 to 0, sums())
    }

    @Test fun withoutALockNothingIsSaidAboutIt() {
        reading(save(), 5); show()
        press(R.string.hand_done); type("500")
        assertFalse(seen(R.string.hand_for_lock)); assertFalse(seen(R.string.hand_note))
        press(R.string.hand_add)
        assertEquals(500 to 0, sums())
    }

    @Test fun anAmalOutsideTheLockIsNotJudged() {
        lock(LockMode.STRICT); save(lock = false); show()
        press(R.string.hand_read)
        assertFalse(seen(R.string.hand_before_day))
        press(R.string.hand_before); type("70"); press(R.string.hand_add)
        assertEquals(70 to 0, sums())
    }

    @Test fun alreadyReadDoesNotOpenAStrictOrBalancedLock() {
        for ((i, mode) in listOf(LockMode.BALANCED, LockMode.STRICT).withIndex()) {
            lock(mode); val a = save("n$i"); show { AmalCounter(app, a.id) {} }
            press(R.string.hand_read)
            assertTrue("it says so before", seen(R.string.hand_before_day))
            press(R.string.hand_before); type("100"); press(R.string.hand_add)
            assertEquals(100 to 100, sums(a.id))
            assertEquals(0, runBlocking { app.goals.amalForLock(Day.key()).first()[a.id] ?: 0 })
            press(R.string.hand_undo)
            assertEquals(0 to 0, sums(a.id))
        }
    }

    @Test fun inGentleTheUserSaysWhetherItCounts() {
        lock(LockMode.GENTLE); save(); show()
        press(R.string.hand_read); assertFalse(seen(R.string.hand_before_day))
        press(R.string.hand_before); type("60"); press(R.string.hand_add)
        assertNull("nothing before the answer", stored())
        press(R.string.hand_ask_yes)
        assertEquals(60 to 0, sums())
        press(R.string.hand_read); press(R.string.hand_before); type("30"); press(R.string.hand_add); press(R.string.hand_ask_no)
        assertEquals(90 to 30, sums())
    }

    @Test fun onlyNumbersThatCanBeAreTaken() {
        save(); show()
        press(R.string.hand_read); press(R.string.hand_before)
        type("0"); press(R.string.hand_add)
        type(""); press(R.string.hand_add)
        assertNull(stored())
        type("9999999"); press(R.string.hand_add)
        assertEquals(99_999 to 0, sums())
    }

    @Test fun leavingOutAsksOnlyAfterAMinute() {
        val a = save(); reading(a, 30); show()
        press(R.string.hand_leave)
        assertNull(runs()); assertNull(stored())
        reading(a, 90); settle()
        press(R.string.hand_leave)
        assertNotNull("it asks first", runs())
        press(R.string.hand_on)
        assertNotNull(runs())
        press(R.string.hand_leave)
        // The question has a button of the same name, over the page.
        press(R.string.hand_leave)
        assertNull(runs()); assertNull(stored())
    }

    @Test fun readOnGoesBackAndTheTimeRunsOn() {
        lock(LockMode.STRICT); val r = reading(save(), 100); show()
        press(R.string.hand_done); type("200"); press(R.string.hand_on)
        assertEquals(r, runs()); assertNull(stored())
        shadowOf(Looper.getMainLooper()).idleFor(60, TimeUnit.SECONDS)
        press(R.string.hand_done); type("200"); press(R.string.hand_add)
        val (count, aside) = sums()!!
        assertEquals(200, count)
        assertTrue("$aside", aside in 30..40)
    }

    @Test fun oneReadingAtATimeAndOthersCanBeCounted() {
        val first = save("Istighfar"); val second = save("Durood")
        reading(second, 10); show()
        assertTrue("the page opens with what is being read", seen(R.string.hand_done))
        show { AmalCounter(app, first.id) {} }
        touchTheArch()
        assertEquals(1 to 0, sums(first.id))
        press(R.string.hand_read)
        assertTrue(seen(R.string.hand_other, "Durood"))
        press(R.string.hand_before); type("5"); press(R.string.hand_add)
        assertEquals("already read stays possible", 6 to 0, sums(first.id))
        assertEquals(second.id, runs()?.amal)
        assertFalse(runBlocking { app.hand.start(first.id) })
    }

    @Test fun aReadingThatWasEndedElsewhereAddsNothing() = runBlocking {
        val a = save(); val r = reading(a, 100)
        app.goals.endHand()
        assertFalse(app.hand.finish(r, a, 50, 0, Day.key()))
        assertNull(stored())
    }

    @Test fun timeInAChosenAppIsNotReadingTime() = runBlocking {
        lock(LockMode.STRICT)
        val r = reading(save(), 600)
        val usage = shadowOf(app.getSystemService(UsageStatsManager::class.java))
        usage.addEvent(CHOSEN, r.start.wall + 100_000, UsageEvents.Event.MOVE_TO_FOREGROUND)
        usage.addEvent(CHOSEN, r.start.wall + 250_000, UsageEvents.Event.MOVE_TO_BACKGROUND)
        usage.addEvent("a.b", r.start.wall + 300_000, UsageEvents.Event.MOVE_TO_FOREGROUND)
        usage.addEvent("a.b", r.start.wall + 400_000, UsageEvents.Event.MOVE_TO_BACKGROUND)
        allowUsage(AppOpsManager.MODE_IGNORED)
        assertEquals("without the permission nothing is taken off", 600, app.hand.seconds(r, end(r, 600)))
        allowUsage(AppOpsManager.MODE_ALLOWED)
        assertEquals("another app does not matter", 450, app.hand.seconds(r, end(r, 600)))
    }

    @Test fun aChosenAppInFrontAllTheTimeLeavesNothing() = runBlocking {
        lock(LockMode.STRICT); allowUsage(AppOpsManager.MODE_ALLOWED)
        val r = reading(save(), 600)
        shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(CHOSEN, r.start.wall, UsageEvents.Event.MOVE_TO_FOREGROUND)
        assertEquals(0, app.hand.seconds(r, end(r, 600)))
    }

    private fun end(r: HandReading, seconds: Int) = r.start.copy(wall = r.start.wall + seconds * 1000L, running = r.start.running + seconds * 1000L)

    private fun allowUsage(mode: Int) = shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, mode)

    @Test fun aQuietNotificationLeadsBackToTheReading() {
        val all = shadowOf(app.getSystemService(NotificationManager::class.java))
        fun waitFor(n: Int) { repeat(100) { if (all.activeNotifications.size != n) Thread.sleep(20) }; assertEquals(n, all.activeNotifications.size) }
        val a = save()
        reading(a, 5)
        Thread.sleep(300)
        assertEquals("never without permission", 0, all.activeNotifications.size)
        runBlocking { app.goals.endHand() }
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        reading(a, 5)
        waitFor(1)
        val n = all.activeNotifications.single().notification
        assertEquals("Durood", NotificationCompat.getContentTitle(n))
        assertTrue(NotificationCompat.getOngoing(n))
        assertEquals(NotificationManager.IMPORTANCE_LOW, app.getSystemService(NotificationManager::class.java).getNotificationChannel(n.channelId).importance)
        assertEquals(MainActivity.counterOf(a.id), shadowOf(n.contentIntent).savedIntent.getStringExtra("open"))
        runBlocking { app.goals.endHand() }
        waitFor(0)
    }

    @Test fun theTimeIsWrittenAsAClock() {
        assertEquals("00:00", clockText(0, Locale.ENGLISH))
        assertEquals("12:20", clockText(740, Locale.ENGLISH))
        assertEquals("1:05:09", clockText(3909, Locale.ENGLISH))
        assertEquals("2:00:00", clockText(7200, Locale.ENGLISH))
        assertEquals("১২:২০", clockText(740, Locale.forLanguageTag("bn")))
    }

    private companion object { const val CHOSEN = "a.chosen" }
}
