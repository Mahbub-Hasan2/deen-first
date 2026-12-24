// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockRulesTest {
    private val open = LockStatus(listOf(LockItem(null, GoalProgress(1, 1)), LockItem("Istighfar", GoalProgress(3, 100))))
    private val done = LockStatus(listOf(LockItem(null, GoalProgress(1, 1))))
    private val on = LockSettings(enabled = true, packages = setOf("video"))
    private val now = 1_000_000_000L

    private fun waits(app: String = "video", s: LockSettings = on, status: LockStatus? = open, never: Set<String> = emptySet()) =
        LockRules.waits(app, s, status, now, never)

    @Test fun aChosenAppWaitsUntilEveryLockGoalIsDone() {
        assertTrue(waits())
        assertFalse(waits(status = done))
    }

    @Test fun otherAppsAndADisabledLockAreLeftAlone() {
        assertFalse(waits(app = "maps"))
        assertFalse(waits(s = on.copy(enabled = false)))
    }

    @Test fun protectedAppsNeverWaitEvenIfChosen() {
        assertFalse(waits(never = setOf("video")))
    }

    @Test fun nothingWaitsWithoutLockGoalsOrBeforeTheyAreLoaded() {
        assertFalse(waits(status = LockStatus(emptyList())))
        assertFalse(waits(status = null))
    }

    @Test fun emergencyUnlockOpensAppsThenEnds() {
        assertFalse(waits(s = on.copy(emergencyUntil = now + 1)))
        assertTrue(waits(s = on.copy(emergencyUntil = now)))
        assertTrue(waits(s = on.copy(emergencyUntil = now - 1)))
    }

    @Test fun movingTheClockBackDoesNotExtendAnEmergencyUnlock() {
        assertTrue(waits(s = on.copy(emergencyUntil = now + LockRules.EMERGENCY_MILLIS + 1)))
    }
}
