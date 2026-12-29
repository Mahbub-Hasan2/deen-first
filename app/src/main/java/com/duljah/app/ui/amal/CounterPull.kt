// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.amal

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The bar with the tabs below a page: how high it is, and how far it has gone out of the way, from 0 to 1. */
@Stable
internal class TabBar(val height: () -> Dp = { 0.dp }) {
    var away by mutableFloatStateOf(0f)
}

/** After this share of the way the counter goes on by itself when the finger leaves. */
internal const val PULL_ENOUGH = .25f
/** Faster than this, in dp in a second, is a quick pull. */
private const val PULL_QUICK = 600f
/** The pull back to the small counter begins only in the lowest part of the screen. */
internal val PULL_FROM = 72.dp
private const val PULL_TIME = 300

/** Where the counter goes when a finger leaves it [at] a place between small, 0, and large, 1, with [speed] in dp in a second, down being more than 0. */
internal fun opens(at: Float, speed: Float, wasLarge: Boolean): Boolean = when {
    speed > PULL_QUICK -> true
    speed < -PULL_QUICK -> false
    else -> if (wasLarge) at > 1 - PULL_ENOUGH else at >= PULL_ENOUGH
}

/** How large the counter is. It is the same counter in both sizes and between them; a finger or a button only brings it from one to the other. */
@Stable
internal class CounterPull(large: Boolean, private val scope: CoroutineScope) {
    /** From 0, small, to 1, over the whole screen. */
    var at by mutableFloatStateOf(if (large) 1f else 0f)
        private set
    /** Where it is, or goes to. */
    var large by mutableStateOf(large)
        private set
    /** How far a finger pulls from the one to the other, in pixels. */
    var way = 1f
    private var going: Job? = null

    fun move(by: Float) {
        going?.cancel()
        at = (at + by / way).coerceIn(0f, 1f)
    }

    fun go(toLarge: Boolean) {
        going?.cancel()
        large = toLarge
        going = scope.launch { animate(at, if (toLarge) 1f else 0f, animationSpec = tween(PULL_TIME, easing = FastOutSlowInEasing)) { value, _ -> at = value } }
    }

    /** Without any movement, when there is nothing left to be counted. */
    fun close() { going?.cancel(); large = false; at = 0f }
}

@Composable
internal fun rememberCounterPull(): CounterPull {
    val scope = rememberCoroutineScope()
    var saved by rememberSaveable { mutableStateOf(false) }
    return remember { CounterPull(saved, scope) }.also { saved = it.large }
}

/**
 * Pulling the sheet of the [list], which begins at [sheet], down makes the counter large, while the page stands at its top and [can] says so.
 * A finger that begins above [bottom] in the lowest part of the large counter pulls it back up. What pulls never counts, and nothing scrolls meanwhile.
 */
@Composable
internal fun Modifier.pullsCounter(pull: CounterPull, list: LazyListState, sheet: () -> Int, bottom: () -> Int, can: () -> Boolean): Modifier {
    val hand = remember(pull, list) { Pulling(pull, list) }
    return nestedScroll(hand).pointerInput(pull, list) {
        val quick = VelocityTracker()
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            hand.may = pull.at == 0f && can() && first.position.y >= sheet() && list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0
            hand.pulls = false
            val back = pull.large && pull.at == 1f && first.position.y >= size.height - bottom() - PULL_FROM.toPx()
            var moved = 0f
            quick.resetTracking()
            quick.addPointerInputChange(first)
            var seen = first.uptimeMillis
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val c = event.changes.find { it.id == first.id } ?: break
                    // A second thumb repeats the place of this finger at the same moment; from two such places no speed can be told.
                    if (c.uptimeMillis > seen) { seen = c.uptimeMillis; quick.addPointerInputChange(c) }
                    if (back) {
                        moved += c.positionChange().y
                        if (hand.pulls) pull.move(c.positionChange().y)
                        else if (moved < -viewConfiguration.touchSlop) { hand.pulls = true; pull.move(moved + viewConfiguration.touchSlop) }
                        // It belongs to the pull now and to nothing below it.
                        if (hand.pulls) c.consume()
                    }
                    if (!c.pressed) break
                }
            } finally {
                hand.may = false
                if (hand.pulls) {
                    hand.pulls = false
                    pull.go(opens(pull.at, quick.calculateVelocity(Velocity(viewConfiguration.maximumFlingVelocity, viewConfiguration.maximumFlingVelocity)).y / density, back))
                }
            }
        }
    }
}

/** Takes what the list does not need itself at its top, and everything while the counter is on its way. */
private class Pulling(private val pull: CounterPull, private val list: LazyListState) : NestedScrollConnection {
    /** Whether the finger that is down may still begin a pull; not after it has scrolled the page. */
    var may = false
    var pulls = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (pulls && source == NestedScrollSource.UserInput) pull.move(available.y)
        return if (pulls || pull.at > 0f) Offset(0f, available.y) else Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (abs(consumed.y) > 0f || list.firstVisibleItemScrollOffset > 0) may = false
        if (!may || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        pulls = true
        pull.move(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity) = if (pulls || pull.at > 0f) available else Velocity.Zero
}
