// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.FocusState
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.hasOtherRules
import com.duljah.app.ui.today.LockWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    /** What Today says of the lock in each state. */
    @Test
    fun theTileNeverCallsItOnWhileNothingCouldBeHeldBack() {
        for (s in listOf(FocusState.OFF, FocusState.NO_APPS, FocusState.NO_ACCESS, FocusState.NO_GOALS)) {
            assertFalse(LockWords.of(s, 6).holds)
            assertNotEquals(R.string.focus_is_on, LockWords.of(s, 6).state)
        }
        assertEquals(LockWords(true, R.string.focus_is_on, R.string.today_lock_waits), LockWords.of(FocusState.OPEN, 6))
        assertEquals(LockWords(true, R.string.focus_is_on, R.string.today_lock_waits_one), LockWords.of(FocusState.OPEN, 1))
        // Not that the apps are open: the times and limits may still apply.
        assertEquals(LockWords(true, R.string.focus_is_on, R.string.today_lock_done), LockWords.of(FocusState.DONE, 6))
    }
}
