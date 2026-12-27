// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.graphics.Bitmap
import android.graphics.Canvas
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
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.deenfirst.data.ThemeMode
import app.deenfirst.domain.Day
import app.deenfirst.ui.theme.DeenFirstTheme
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

/** Ends the work of a page. What it was writing goes back to the main thread to finish, so the thread must not wait for the store before that. */
internal fun CoroutineScope.end() {
    val job = coroutineContext.job
    job.cancel()
    val limit = System.nanoTime() + 20_000_000_000
    while (!job.isCompleted) {
        check(System.nanoTime() < limit) { "the page does not end" }
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(2)
    }
}

/** A real page that real fingers touch; places are in dp of a screen of 360 x 800. */
abstract class TouchedPage {
    protected val app = RuntimeEnvironment.getApplication() as DeenFirstApp
    private val density = app.resources.displayMetrics.density

    // Compose keeps its clock for the whole process, but the main thread of Robolectric begins anew with each test; so the page gets a clock of ours.
    private val frames = BroadcastFrameClock()
    private val work = CoroutineScope(Dispatchers.Main + frames)
    private val clockwork by lazy { Recomposer(work.coroutineContext).also { work.launch { it.runRecomposeAndApplyChanges() } } }
    protected lateinit var screen: ActivityController<ComponentActivity>

    @After fun tidy() = runBlocking { work.end(); app.counting.after {}; app.backup.deleteEverything(); app.db.close() }

    protected fun show(page: @Composable () -> Unit) {
        screen = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        screen.get().setContent(clockwork) { DeenFirstTheme(ThemeMode.LIGHT) { page() } }
        settle()
    }

    private fun frame(millis: Long = 16) {
        Snapshot.sendApplyNotifications()
        frames.sendFrame(SystemClock.uptimeMillis() * 1_000_000)
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS)
    }

    /** Lets the page and the store come to rest. */
    protected fun settle(frames: Int = 40) {
        repeat(frames) { frame(); Thread.sleep(6) }
        // Nothing draws the window here, and a page is only laid out anew when it is drawn.
        repeat(2) { screen.get().window.decorView.draw(paper); frame() }
    }

    private val paper by lazy { Canvas(Bitmap.createBitmap(720, 1600, Bitmap.Config.ARGB_8888)) }

    protected fun send(action: Int, start: Long, vararg fingers: Pair<Int, Offset>) {
        val ids = fingers.map { (id, _) -> MotionEvent.PointerProperties().apply { this.id = id; toolType = MotionEvent.TOOL_TYPE_FINGER } }.toTypedArray()
        val at = fingers.map { (_, p) -> MotionEvent.PointerCoords().apply { x = p.x * density; y = p.y * density; pressure = 1f; size = 1f } }.toTypedArray()
        screen.get().window.decorView.dispatchTouchEvent(MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, fingers.size, ids, at, 0, 0, 1f, 1f, 0, 0, 0, 0))
    }

    protected fun touch(at: Offset) {
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to at)
        send(MotionEvent.ACTION_UP, start, 0 to at)
    }

    protected fun hold(at: Offset) {
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to at)
        repeat(50) { frame() }
        send(MotionEvent.ACTION_UP, start, 0 to at)
    }

    /** A finger that goes [by] down in so many [steps] of 16 ms, and [rests] before it leaves. */
    protected fun pull(from: Offset, by: Float, steps: Int = 30, rests: Boolean = true, meanwhile: () -> Unit = {}) {
        val start = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, start, 0 to from)
        for (i in 1..steps) { frame(); send(MotionEvent.ACTION_MOVE, start, 0 to from + Offset(0f, by * i / steps)) }
        val end = from + Offset(0f, by)
        if (rests) repeat(15) { frame(); send(MotionEvent.ACTION_MOVE, start, 0 to end) }
        meanwhile()
        send(MotionEvent.ACTION_UP, start, 0 to end)
        settle()
    }

    protected fun nodes(): List<SemanticsNode> {
        fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::all)
        fun roots(v: View): List<RootForTest> = listOfNotNull(v as? RootForTest) + ((v as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { roots(g.getChildAt(it)) } }.orEmpty())
        // Also what stands in a window of its own, like a sheet.
        val global = Class.forName("android.view.WindowManagerGlobal")
        val views = global.getDeclaredField("mViews").apply { isAccessible = true }.get(global.getMethod("getInstance").invoke(null)) as List<*>
        return views.flatMap { roots(it as View) }.flatMap { all(it.semanticsOwner.rootSemanticsNode) }
    }

    protected fun words(n: SemanticsNode): String =
        (n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).joinToString(" ")

    protected fun says(text: String) = nodes().any { text in words(it) }

    /** The middle of what is called so. */
    protected fun placeOf(node: SemanticsNode) = node.boundsInWindow.center / density

    protected fun stored(id: Long = 1): Int = runBlocking { app.counting.after { app.goals.amalLogs(Day.key()).first()[id] ?: 0 } }
}
