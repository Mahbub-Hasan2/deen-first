// SPDX-License-Identifier: GPL-3.0-or-later
// Counting that can be trusted: every touch counts once, also very fast ones, and nothing is lost when the page is left.
package com.duljah.app.ui.amal

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import com.duljah.app.data.InOrder
import com.duljah.app.domain.AmalParts
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow

/** What is stored of one Amal for a day: its whole count, and how many of these are not for the lock. */
internal data class Stored(val count: Int, val aside: Int = 0)

/** What the arch shows: a [part] of a shared goal, counted from 0, or the whole goal when it is null. It begins after [from] and has [size]. */
internal data class Portion(val part: Int?, val from: Int, val size: Int)

/**
 * The count that is being worked on. It is ahead of what is stored for as long as writing takes, so that each touch is seen at once.
 * It belongs to one thing on one day: [write] adds to that one, whatever the page shows by then. Used on the main thread only.
 */
@Stable
internal class Tally(val target: Int, start: Stored, private val most: Int, private val inOrder: InOrder, private val stored: suspend () -> Stored, private val write: suspend (Int) -> Unit) {
    constructor(target: Int, start: Int, most: Int, inOrder: InOrder, stored: suspend () -> Int, write: suspend (Int) -> Unit) :
        this(target, Stored(start), most, inOrder, { Stored(stored()) }, write)

    /** All of the day. */
    var count by mutableIntStateOf(start.count)
        private set

    /** So many of [count] are not for the lock. */
    var aside by mutableIntStateOf(start.aside)
        private set

    /** Whether the lock looks at this Amal: then what is for the lock is shown. */
    var forLock by mutableStateOf(false)

    /** Whether the goal is shared out over the prayers today. */
    var inParts by mutableStateOf(false)

    val shown: Int get() = if (forLock) count - aside else count

    /** The first part that is not finished; the whole goal once all are, or when it has no parts. */
    val portion: Portion by derivedStateOf {
        val part = if (inParts) (0 until AmalParts.COUNT).firstOrNull { shown < AmalParts.end(target, it + 1) } else null
        if (part == null) Portion(null, 0, target)
        else AmalParts.end(target, part).let { Portion(part, it, AmalParts.end(target, part + 1) - it) }
    }

    /** What is done of [portion]. */
    val here: Int get() = shown - portion.from

    /** How often the goal, or a part of it, was reached here. */
    var reached by mutableIntStateOf(0)
        private set
    private var touches = 0

    /** False when there is nothing to take away or nothing left to add. */
    fun add(by: Int): Boolean {
        val next = (count + by).coerceIn(0, most)
        if (next == count) return false
        val end = portion.run { from + size }
        val open = shown < end
        count = next
        // What is taken away was for the lock first.
        aside = minOf(aside, next)
        if (open && shown >= end) reached++
        touches++
        inOrder.run { write(by) }
        return true
    }

    /** Takes over what was counted elsewhere, whenever [changes] says that something was stored. */
    suspend fun follow(changes: Flow<*>) = changes.collect {
        val before = touches
        val now = inOrder.after(stored)
        // After a touch in the meantime this is too old; storing that touch brings the next change.
        if (before == touches) {
            val end = portion.run { from + size }
            val open = shown < end
            count = now.count
            aside = now.aside
            // Also a number that was entered can finish a part.
            if (open && shown >= end) reached++
        }
    }
}

/**
 * Counts each finger that goes down and up again on what [holds] it, also when a second one comes before the first has left.
 * A finger that scrolls the page, or stops it, does not count, nor one that Android takes away. With a new [key] a finger that is
 * still down belongs to nothing any more.
 */
internal fun Modifier.countTouches(key: Any?, scrolls: () -> Boolean, holds: (Offset) -> Boolean, onPress: (Boolean) -> Unit, onCount: () -> Unit) = pointerInput(key) {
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
                            scrolls() && abs(c.position.y - from.y) > viewConfiguration.touchSlop -> down -= c.id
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
