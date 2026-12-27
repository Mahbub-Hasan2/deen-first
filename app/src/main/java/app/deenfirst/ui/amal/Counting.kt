// SPDX-License-Identifier: GPL-3.0-or-later
// Counting that can be trusted: every touch counts once, also very fast ones, and nothing is lost when the page is left.
package app.deenfirst.ui.amal

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import app.deenfirst.data.InOrder
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow

/**
 * The count that is being worked on. It is ahead of what is stored for as long as writing takes, so that each touch is seen at once.
 * It belongs to one thing on one day: [write] adds to that one, whatever the page shows by then. Used on the main thread only.
 */
@Stable
internal class Tally(val target: Int, start: Int, private val most: Int, private val inOrder: InOrder, private val stored: suspend () -> Int, private val write: suspend (Int) -> Unit) {
    var count by mutableIntStateOf(start)
        private set

    /** How often the goal was reached here. */
    var reached by mutableIntStateOf(0)
        private set
    private var touches = 0

    /** False when there is nothing to take away or nothing left to add. */
    fun add(by: Int): Boolean {
        val next = (count + by).coerceIn(0, most)
        if (next == count) return false
        if (count < target && next >= target) reached++
        count = next
        touches++
        inOrder.run { write(by) }
        return true
    }

    /** Takes over what was counted elsewhere, whenever [changes] says that something was stored. */
    suspend fun follow(changes: Flow<*>) = changes.collect {
        val before = touches
        val now = inOrder.after(stored)
        // After a touch in the meantime this is too old; storing that touch brings the next change.
        if (before == touches) count = now
    }
}

/**
 * Counts each finger that goes down and up again on what [holds] it, also when a second one comes before the first has left.
 * A finger that scrolls the page, or stops it, does not count, nor one that Android takes away. With a new [key] a finger that is
 * still down belongs to nothing any more.
 */
internal fun Modifier.countTouches(key: Any?, scrolls: Boolean, holds: (Offset) -> Boolean, onPress: (Boolean) -> Unit, onCount: () -> Unit) = pointerInput(key) {
    val down = mutableMapOf<PointerId, Offset>()
    try {
        awaitPointerEventScope {
            while (true) {
                for (c in awaitPointerEvent().changes) {
                    val from = down[c.id]
                    when {
                        c.changedToDown() -> if (holds(c.position)) down[c.id] = c.position
                        from == null -> {}
                        c.isConsumed || c.position.x !in 0f..size.width.toFloat() || c.position.y !in 0f..size.height.toFloat() ||
                            scrolls && abs(c.position.y - from.y) > viewConfiguration.touchSlop -> down -= c.id
                        c.changedToUp() -> { down -= c.id; c.consume(); onCount() }
                    }
                }
                // The page around it takes a finger for scrolling only after this.
                if (down.isNotEmpty()) for (c in awaitPointerEvent(PointerEventPass.Final).changes) if (c.isConsumed) down -= c.id
                onPress(down.isNotEmpty())
            }
        }
    } finally { onPress(false) }
}
