// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.data.InOrder
import com.duljah.app.domain.AmalParts
import com.duljah.app.ui.amal.BEADS
import com.duljah.app.ui.amal.Portion
import com.duljah.app.ui.amal.Stored
import com.duljah.app.ui.amal.Tally
import com.duljah.app.ui.amal.litBeads
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the arch shows of a shared Amal, and of one with numbers that are not for the lock. */
class SharedCountingTest {
    private val scope = CoroutineScope(Dispatchers.Default)
    private val inOrder = InOrder(scope)

    @After fun tidy() = scope.cancel()

    private fun tally(target: Int, count: Int, aside: Int = 0, parts: Boolean = true, lock: Boolean = true) =
        Tally(target, Stored(count, aside), Int.MAX_VALUE, inOrder, { Stored(count, aside) }) {}.also { it.inParts = parts; it.forLock = lock }

    @Test fun theArchShowsTheFirstPartThatIsNotFinished() {
        for (target in listOf(5, 6, 33, 100, 5000)) for (part in 0 until AmalParts.COUNT) {
            val from = AmalParts.end(target, part)
            val size = AmalParts.end(target, part + 1) - from
            assertEquals(Portion(part, from, size), tally(target, from).portion)
            assertEquals(0, tally(target, from).here)
            assertEquals("the last one of the part is still open", part, tally(target, from + size - 1).portion.part)
        }
    }

    @Test fun afterTheLastPartTheWholeGoalStandsThere() {
        val t = tally(5000, 5001)
        assertEquals(Portion(null, 0, 5000), t.portion)
        assertEquals(5001, t.here)
        assertEquals(BEADS, litBeads(t.here, t.portion.size))
    }

    @Test fun theBeadsLightUpOnceForEachPart() {
        val t = tally(10, 0)
        val reached = (1..12).map { t.add(1); t.reached }
        assertEquals(listOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 5), reached)
        t.add(-1); t.add(-1); t.add(-1)
        assertEquals("taking back is not reaching", 5, t.reached)
        assertEquals("back in the last part", 4, t.portion.part)
        t.add(1)
        assertEquals(6, t.reached)
    }

    @Test fun whatIsAsideIsNotShownWhileTheLockLooks() {
        val t = tally(5000, 1680, 260)
        assertEquals(1420, t.shown)
        assertEquals(Portion(1, 1000, 1000), t.portion)
        assertEquals(420, t.here)
        t.forLock = false
        assertEquals("the whole count without a lock", 680, t.here)
        val whole = tally(5000, 1680, 260, parts = false)
        assertEquals(1420, whole.here)
        assertEquals(Portion(null, 0, 5000), whole.portion)
    }

    @Test fun takingBackTakesWhatIsForTheLockFirst() {
        val t = tally(100, 11, 10)
        assertTrue(t.add(-1))
        assertEquals(10 to 10, t.count to t.aside)
        assertEquals(0, t.shown)
        assertTrue("then what is aside", t.add(-1))
        assertEquals(9 to 9, t.count to t.aside)
        repeat(9) { t.add(-1) }
        assertFalse(t.add(-1))
        assertEquals(0 to 0, t.count to t.aside)
    }

    @Test fun whatIsStoredElsewhereIsTakenOverWithItsAside() = runBlocking {
        var stored = Stored(0)
        val t = Tally(100, Stored(0), Int.MAX_VALUE, inOrder, { stored }) {}
        t.forLock = true
        stored = Stored(50, 20)
        t.follow(flowOf(Unit))
        assertEquals(30, t.here)
    }
}
