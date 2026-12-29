// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.OpenPauses
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenPausesTest {
    private val rest = LockRules.PAUSE_REST_MILLIS
    private val on = LockSettings(enabled = true, packages = setOf("video"), pauseFirst = true)
    private val done = LockStatus(listOf(LockItem(LockGoal.QURAN, null, GoalProgress(1, 1))))

    @Test fun aPauseComesAtOpeningAndNotDuringUse() {
        val p = OpenPauses()
        assertTrue(p.due("video", 0))
        // An hour of use, seen every few seconds.
        for (t in 0..3_600_000L step 5_000) { p.used("video", t); assertFalse(p.due("video", t + 5_000)) }
        assertFalse("a quick look elsewhere", p.due("video", 3_600_000 + rest))
        assertTrue(p.due("video", 3_600_000 + rest + 1))
    }

    @Test fun everyAppHasItsOwnPause() {
        val p = OpenPauses()
        p.used("video", 0)
        assertTrue(p.due("social", 1))
        p.clear()
        assertTrue(p.due("video", 1))
    }

    @Test fun onlyTheAppsTheUserChoseCanPause() {
        fun pauses(app: String = "video", s: LockSettings = on, status: LockStatus? = done, never: Set<String> = emptySet()) =
            LockRules.pausesFirst(app, s, status, 1_000, never)
        assertTrue(pauses())
        assertTrue("it also works without lock goals", pauses(status = LockStatus(emptyList())))
        assertFalse(pauses(app = "maps"))
        assertFalse(pauses(s = on.copy(pauseFirst = false)))
        assertFalse(pauses(s = on.copy(enabled = false)))
        assertFalse("phone and SMS never wait", pauses(never = setOf("video")))
        assertFalse("not before the goals are known", pauses(status = null))
        assertFalse("not in an emergency unlock", pauses(s = on.copy(emergencyUntil = 2_000)))
        assertFalse("open anyway has waited already", pauses(s = on.copy(passApp = "video", passUntil = 2_000)))
    }
}
