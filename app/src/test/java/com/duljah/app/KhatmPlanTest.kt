// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.CatchUp
import com.duljah.app.domain.DayState
import com.duljah.app.domain.DayStates
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.KhatmPlanMath
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.PlanUnit
import com.duljah.app.domain.QuranGoal
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KhatmPlanTest {
    private val start = LocalDate.parse("2026-12-01") // a Tuesday
    /** 600 pages in 60 days: 10 a day. */
    private val plan = KhatmPlan(start, start.plusDays(59), startRemaining = 600)

    private fun on(p: KhatmPlan, day: Long, remaining: Int, done: Int = 0, recent: Int = 0, days: Int = 7) =
        KhatmPlanMath.today(p, start.plusDays(day), remaining, done, recent, days)

    @Test fun theRestIsSharedOverTheDaysLeftAndRoundedUp() {
        assertEquals(10, on(plan, 0, 600).target)
        assertEquals(11, on(plan, 1, 600).target) // 600 / 59
        assertEquals(9, on(plan, 1, 500).target) // ahead: less each day
        assertEquals(0, on(plan, 1, 500).behind)
    }

    @Test fun missedReadingCanGoToTheNextDayInstead() {
        val p = plan.copy(catchUp = CatchUp.NEXT_DAY)
        val t = on(p, 1, 596) // 4 of 10 read on the first day
        assertEquals(6, t.behind)
        assertEquals(16, t.target)
        assertNull("the date is still reachable", t.suggested)
        assertEquals(20, on(p, 5, 600).target) // never above the daily maximum
        assertEquals(0, on(p, 1, 500).target)
    }

    @Test fun aboveTheMaximumTheAppOnlySuggestsADate() {
        val t = on(plan, 50, 400) // 10 days left, 40 a day needed
        assertEquals(20, t.target)
        assertEquals(start.plusDays(50 + 19), t.suggested)
        assertEquals(40, on(plan.copy(dailyMax = 0), 50, 400).target)
        assertNull(on(plan.copy(dailyMax = 0), 50, 400).suggested)
    }

    @Test fun afterTheDateThePlanGoesOnAndSuggestsANewOne() {
        val t = on(plan.copy(dailyMax = 0), 70, 100)
        assertEquals(10, t.target)
        assertEquals(start.plusDays(79), t.suggested)
        assertEquals(5, on(plan, 70, 5).target)
    }

    @Test fun restDaysAskForNothingAndAreNotCounted() {
        val p = plan.copy(restDays = setOf(DayOfWeek.FRIDAY))
        assertEquals(51, KhatmPlanMath.readingDays(p.startDay, p.deadline, p.restDays))
        val friday = on(p, 3, 564)
        assertTrue(friday.restDay)
        assertEquals(0, friday.target)
        assertEquals(12, on(p, 0, 600).target)
    }

    @Test fun theForecastFollowsTheLastWeek() {
        assertEquals(start.plusDays(10 + 100), on(plan, 10, 500, recent = 35).forecast)
        assertNull(on(plan, 10, 500, recent = 0).forecast)
        assertEquals("today's reading counts", start.plusDays(10 + 98), on(plan, 10, 500, done = 10, recent = 35).forecast)
    }

    @Test fun nothingIsAskedWhenEverythingWasRead() {
        val t = on(plan, 5, 0)
        assertEquals(0, t.target)
        assertNull(t.suggested)
    }

    @Test fun theHigherAmountIsTheLockGoal() {
        val serious = plan.copy(serious = true)
        val today = on(serious, 0, 600, done = 3) // 10 pages
        fun items(goal: QuranGoal, p: KhatmPlan = serious) =
            KhatmPlanMath.lockItems(goal, GoalProgress(3, goal.amount), p, today).map { it.goal }
        assertEquals(listOf(LockGoal.KHATM), items(QuranGoal(GoalUnit.PAGES, 2)))
        assertEquals(listOf(LockGoal.QURAN), items(QuranGoal(GoalUnit.PAGES, 12)))
        assertEquals(listOf(LockGoal.QURAN, LockGoal.KHATM), items(QuranGoal(GoalUnit.MINUTES, 10)))
        assertEquals("a Normal plan is only advice", listOf(LockGoal.QURAN), items(QuranGoal(GoalUnit.PAGES, 2), plan))
        assertEquals(listOf(LockGoal.KHATM), KhatmPlanMath.lockItems(QuranGoal.DEFAULT, null, serious, today).map { it.goal })
    }

    @Test fun softerPlansAreRecognised() {
        val s = plan.copy(serious = true)
        fun softer(old: KhatmPlan?, new: KhatmPlan?) = KhatmPlanMath.softer(old, new, startsElsewhere = false)
        assertFalse(softer(plan, null))
        assertTrue(softer(s, null))
        assertTrue(softer(s, s.copy(deadline = s.deadline.plusDays(1))))
        assertFalse(softer(s, s.copy(deadline = s.deadline.minusDays(1))))
        assertTrue(softer(s, s.copy(dailyMax = 5)))
        assertFalse(softer(s, s.copy(dailyMax = 0)))
        assertTrue(softer(s, s.copy(restDays = setOf(DayOfWeek.FRIDAY))))
        assertTrue(softer(s, s.copy(unit = PlanUnit.AYAHS)))
    }

    @Test fun aMissedDayIsEmptyAndAPausedDayIsNotMissed() {
        val done = GoalProgress(1, 1)
        val not = GoalProgress(0, 1)
        assertEquals(DayState.COMPLETE, DayStates.of(listOf(done, done), true, false))
        assertEquals(DayState.PARTIAL, DayStates.of(listOf(done, not), true, false))
        assertEquals(DayState.EMPTY, DayStates.of(listOf(not), false, false))
        assertEquals(DayState.PAUSED, DayStates.of(emptyList(), false, true))
        assertEquals(DayState.PAUSED, DayStates.of(listOf(not), false, true))
    }
}
