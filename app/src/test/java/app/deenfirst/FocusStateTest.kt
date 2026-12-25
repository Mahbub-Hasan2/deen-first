// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.domain.FocusState
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.hasOtherRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusStateTest {
    private val on = LockSettings(enabled = true, packages = setOf("a"))
    private fun goals(vararg done: Int) = LockStatus(done.map { LockItem(LockGoal.AMAL, "x", GoalProgress(it, 10)) })

    @Test
    fun neverCalledActiveWhenNothingCanBeHeldBack() {
        assertEquals(FocusState.OFF, FocusState.of(LockSettings(packages = setOf("a")), true, goals(0)))
        assertEquals(FocusState.NO_APPS, FocusState.of(LockSettings(enabled = true), true, goals(0)))
        assertEquals(FocusState.NO_ACCESS, FocusState.of(on, false, goals(0)))
        assertEquals(FocusState.NO_GOALS, FocusState.of(on, true, goals()))
        assertNull(FocusState.of(on, true, null))
    }

    @Test
    fun followsTheGoals() {
        assertEquals(FocusState.OPEN, FocusState.of(on, true, goals(10, 9)))
        assertEquals(FocusState.DONE, FocusState.of(on, true, goals(10, 12)))
    }

    @Test
    fun knowsTheOtherRules() {
        assertFalse(on.hasOtherRules)
        assertTrue(on.copy(pauseFirst = true).hasOtherRules)
        assertTrue(on.copy(limits = mapOf("a" to 30)).hasOtherRules)
        assertTrue(on.copy(prayerFocus = 10).hasOtherRules)
    }
}
