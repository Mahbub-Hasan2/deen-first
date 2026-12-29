// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.Emergency
import com.duljah.app.domain.FocusTime
import com.duljah.app.domain.GateOptions
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.Hold
import com.duljah.app.domain.LockDay
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.LoosenDelay
import com.duljah.app.domain.QuranGoal
import java.time.DayOfWeek
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockRulesTest {
    private val open = LockStatus(listOf(LockItem(LockGoal.QURAN, null, GoalProgress(1, 1)), LockItem(LockGoal.AMAL, "Istighfar", GoalProgress(3, 100))))
    private val done = LockStatus(listOf(LockItem(LockGoal.QURAN, null, GoalProgress(1, 1))))
    private val on = LockSettings(enabled = true, packages = setOf("video"))
    private val noon = ZonedDateTime.parse("2026-12-24T12:00:00+06:00[Asia/Dhaka]") // a Thursday
    private val now = noon.toInstant().toEpochMilli()

    private fun hold(
        app: String = "video", s: LockSettings = on, status: LockStatus? = open, at: ZonedDateTime = noon, used: Int = 0,
        never: Set<String> = emptySet(),
    ) = LockRules.hold(app, s, status, at, used, never)

    @Test fun aChosenAppWaitsUntilEveryLockGoalIsDone() {
        assertEquals(Hold.GOALS, hold())
        assertNull(hold(status = done))
    }

    @Test fun otherAppsAndADisabledLockAreLeftAlone() {
        assertNull(hold(app = "maps"))
        assertNull(hold(s = on.copy(enabled = false)))
    }

    @Test fun protectedAppsNeverWaitEvenIfChosen() = assertNull(hold(never = setOf("video")))

    @Test fun nothingWaitsWithoutLockGoalsOrBeforeTheyAreLoaded() {
        assertNull(hold(status = LockStatus(emptyList())))
        assertNull(hold(status = null))
    }

    @Test fun emergencyUnlockOpensAppsForFiveMinutesThenEnds() {
        assertNull(hold(s = on.copy(emergencyUntil = now + 5 * 60_000)))
        assertEquals(Hold.GOALS, hold(s = on.copy(emergencyUntil = now)))
        // Moving the clock back does not extend it.
        assertEquals(Hold.GOALS, hold(s = on.copy(emergencyUntil = now + 5 * 60_000 + 1)))
    }

    @Test fun openAnywayOpensOnlyThatApp() {
        val s = on.copy(packages = setOf("video", "social"), passApp = "video", passUntil = now + LockRules.PASS_MILLIS)
        assertNull(hold(s = s))
        assertEquals(Hold.GOALS, hold(app = "social", s = s))
        assertEquals(Hold.GOALS, hold(s = s.copy(passUntil = now + LockRules.PASS_MILLIS + 1)))
    }

    @Test fun aTimeLimitAppliesOnlyAfterTheGoals() {
        val s = on.copy(limits = mapOf("video" to 45))
        assertEquals(Hold.GOALS, hold(s = s, used = 99_999))
        assertNull(hold(s = s, status = done, used = 45 * 60 - 1))
        assertEquals(Hold.LIMIT, hold(s = s, status = done, used = 45 * 60))
    }

    @Test fun focusTimeHoldsAppsEvenWhenGoalsAreDone() {
        val s = on.copy(focus = listOf(FocusTime(21 * 60, 6 * 60, setOf(DayOfWeek.THURSDAY))))
        assertNull(hold(s = s, status = done))
        assertEquals(Hold.FOCUS, hold(s = s, status = done, at = noon.withHour(21)))
        assertEquals(Hold.FOCUS, hold(s = s, status = done, at = noon.plusDays(1).withHour(5)))
        assertNull(hold(s = s, status = done, at = noon.plusDays(1).withHour(6)))
        assertNull("Thursday morning belongs to Wednesday", hold(s = s, status = done, at = noon.withHour(5)))
        assertNull("an emergency unlock works here too", hold(s = s.copy(emergencyUntil = noon.withHour(21).toInstant().toEpochMilli() + 1), status = done, at = noon.withHour(21)))
    }

    @Test fun theMinutesAfterAPrayerTimeAreKeptFree() {
        val s = on.copy(prayerFocus = 20)
        fun at(minute: Long, settings: LockSettings = s) =
            LockRules.hold("video", settings, done, noon.plusMinutes(minute), 0, emptySet(), listOf(noon.toInstant()))
        assertNull(at(-1))
        assertEquals(Hold.PRAYER, at(0))
        assertEquals(Hold.PRAYER, at(19))
        assertNull(at(20))
        assertNull("off", at(0, on))
        assertNull("an emergency unlock works here too", at(1, s.copy(emergencyUntil = now + 2 * 60_000)))
        assertNull("without a place there are no prayer times", hold(s = s, status = done))
    }

    @Test fun eachModeOffersWhatTheUserAgreedTo() {
        fun options(mode: LockMode, day: LockDay = LockDay()) = LockRules.options(on.copy(mode = mode), day)
        assertEquals(GateOptions(null, Emergency.HIDDEN), options(LockMode.GENTLE, LockDay(opens = 50)))
        assertEquals(GateOptions(2, Emergency.HIDDEN), options(LockMode.BALANCED))
        assertEquals(GateOptions(1, Emergency.HIDDEN), options(LockMode.BALANCED, LockDay(opens = 1)))
        assertEquals(GateOptions(0, Emergency.READY), options(LockMode.BALANCED, LockDay(opens = 2)))
        assertEquals(GateOptions(0, Emergency.READY), options(LockMode.STRICT, LockDay(emergencies = 2)))
        assertEquals(GateOptions(0, Emergency.USED_UP), options(LockMode.STRICT, LockDay(emergencies = 3)))
        assertEquals(GateOptions(0, Emergency.MAKE_UP_FIRST), options(LockMode.STRICT, LockDay(overdue = true)))
    }

    @Test fun softerRulesWaitOnlyInBalancedAndStrict() {
        assertFalse(on.loosensLater)
        assertTrue(on.copy(mode = LockMode.BALANCED).loosensLater)
        assertTrue(on.copy(mode = LockMode.STRICT).loosensLater)
        assertFalse(on.copy(mode = LockMode.STRICT, enabled = false).loosensLater)
        assertFalse(on.copy(mode = LockMode.STRICT, packages = emptySet()).loosensLater)
    }

    @Test fun theDelayIsAsChosen() {
        assertEquals(noon.plusHours(1).toInstant(), LoosenDelay.ONE_HOUR.applyAt(noon))
        assertEquals(noon.plusDays(1).toLocalDate().atStartOfDay(noon.zone).toInstant(), LoosenDelay.MIDNIGHT.applyAt(noon))
    }

    @Test fun softerGoalsAreRecognised() {
        val two = QuranGoal(GoalUnit.PAGES, 2)
        assertFalse(LockRules.softerGoal(two, true, QuranGoal(GoalUnit.PAGES, 3), true))
        assertTrue(LockRules.softerGoal(two, true, QuranGoal(GoalUnit.PAGES, 1), true))
        assertTrue(LockRules.softerGoal(two, true, two, false))
        assertFalse(LockRules.softerGoal(two, false, QuranGoal(GoalUnit.PAGES, 1), false))
        assertFalse(LockRules.softerGoal(two, true, QuranGoal(GoalUnit.JUZ, 1), true))
        assertTrue(LockRules.softerGoal(two, true, QuranGoal(GoalUnit.MINUTES, 60), true))
    }

    @Test fun softerFocusAndLimitsAreRecognised() {
        val night = FocusTime(21 * 60, 6 * 60)
        assertFalse(LockRules.softerFocus(listOf(night), listOf(FocusTime(20 * 60, 7 * 60))))
        assertTrue(LockRules.softerFocus(listOf(night), listOf(FocusTime(22 * 60, 6 * 60))))
        assertTrue(LockRules.softerFocus(listOf(night), listOf(night.copy(days = setOf(DayOfWeek.MONDAY)))))
        assertFalse(LockRules.softerFocus(emptyList(), listOf(night)))
        assertTrue(LockRules.softerLimit(30, null))
        assertTrue(LockRules.softerLimit(30, 45))
        assertFalse(LockRules.softerLimit(null, 30))
    }
}
