// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.QuranIndex
import com.duljah.app.content.TanzilParsers
import com.duljah.app.domain.DayFacts
import com.duljah.app.domain.DayRecords
import com.duljah.app.domain.DayState
import com.duljah.app.domain.Glance
import com.duljah.app.domain.GlancePart
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.KhatmPlanMath
import com.duljah.app.domain.PlanToday
import com.duljah.app.domain.PlanUnit
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.SalahMark
import com.duljah.app.domain.SalahState
import com.duljah.app.domain.WeekSentence
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What Progress shows is only counted from what is stored, and says nothing about what is missing. */
class GlanceTest {
    private val q = QuranIndex(TanzilParsers.parseMetadata(File("../content/assets/tanzil/quran-data.xml").readText()))
    private val today = LocalDate.parse("2026-12-27")

    /** The last days, today last, with so many ayahs on each. */
    private fun week(vararg ayahs: Int) = ayahs.mapIndexed { i, n -> DayFacts(today.minusDays((ayahs.size - 1 - i).toLong()), ayahs = n) }

    @Test fun theSentenceSaysTheFirstThingThatHappened() {
        assertEquals(WeekSentence.QuranDays(2), Glance.sentence(week(0, 0, 4, 0, 0, 0, 9), 1, 3))
        assertEquals(WeekSentence.QuranDays(7), Glance.sentence(week(1, 1, 1, 1, 1, 1, 1), 0, null))
        // Two days count, although nothing was read today.
        assertEquals(WeekSentence.QuranDays(2), Glance.sentence(week(3, 4, 0, 0, 0, 0, 0), 2, 5))
        assertEquals(WeekSentence.AyahsToday(9), Glance.sentence(week(0, 0, 0, 0, 0, 0, 9), 1, 3))
        assertEquals(WeekSentence.AmalToday(2), Glance.sentence(week(0, 0, 0, 0, 0, 0, 0), 2, 3))
        assertEquals(WeekSentence.PrayersToday(3), Glance.sentence(week(0, 0, 0, 0, 0, 0, 0), 0, 3))
        // One day, but not today: the sentence does not say how long ago it was.
        assertEquals(WeekSentence.Begins, Glance.sentence(week(0, 5, 0, 0, 0, 0, 0), 0, 0))
        assertEquals(WeekSentence.Begins, Glance.sentence(week(0, 0, 0, 0, 0, 0, 0), 0, null))
        assertEquals(WeekSentence.Begins, Glance.sentence(emptyList(), 0, null))
    }

    private val pages = GoalUnit.PAGES to GoalProgress(1, 2)
    private fun shares(prayers: Int? = 2, goal: Pair<GoalUnit, GoalProgress> = pages, plan: Pair<PlanUnit, PlanToday>? = null, paused: Boolean = false, amal: List<GoalProgress> = listOf(GoalProgress(1, 1), GoalProgress(3, 9))) =
        Glance.shares(prayers, goal, plan, paused, amal)

    @Test fun theThreeArchesFromTheOuterToTheInnerOne() {
        val all = shares()
        assertEquals(GlancePart.entries, all.map { it.part })
        assertEquals(listOf(GoalProgress(2, 5), GoalProgress(1, 2), GoalProgress(1, 2)), all.map { it.progress })
        assertEquals(listOf(null, GoalUnit.PAGES, null), all.map { it.unit })
    }

    @Test fun nothingAPartAndMoreThanTheGoal() {
        assertEquals(listOf(0f, 0f, 0f), shares(0, GoalUnit.AYAHS to GoalProgress(0, 10), amal = listOf(GoalProgress(0, 3))).map { it.progress.fraction })
        assertEquals(.5f, shares(goal = GoalUnit.MINUTES to GoalProgress(5, 10))[1].progress.fraction)
        // An arch is never more than full, and an Amal that was done three times over is still one.
        assertEquals(listOf(1f, 1f, 1f), shares(5, GoalUnit.PAGES to GoalProgress(7, 2), amal = listOf(GoalProgress(300, 100))).map { it.progress.fraction })
    }

    @Test fun whatIsSwitchedOffOrPausedHasNoArch() {
        assertEquals(listOf(GlancePart.QURAN, GlancePart.AMAL), shares(prayers = null).map { it.part })
        assertEquals(listOf(GlancePart.PRAYER, GlancePart.AMAL), shares(paused = true).map { it.part })
        assertEquals(listOf(GlancePart.PRAYER, GlancePart.QURAN), shares(amal = emptyList()).map { it.part })
        assertTrue(shares(null, paused = true, amal = emptyList()).isEmpty())
    }

    @Test fun theShareOfThePlanStandsInPlaceOfTheGoalButNotOnARestDay() {
        val plan = KhatmPlan(today.minusDays(6), today.plusDays(9), startRemaining = 300)
        fun on(p: KhatmPlan) = p.unit to KhatmPlanMath.today(p, today, 200, 6, 0, 6)
        shares(plan = on(plan))[1].let { assertEquals(GoalUnit.PAGES, it.unit); assertEquals(6, it.progress.done); assertEquals(20, it.progress.target) }
        assertEquals(GoalUnit.AYAHS, shares(plan = on(plan.copy(unit = PlanUnit.AYAHS)))[1].unit)
        // Without a plan, and on its rest day, the daily goal is shown.
        assertEquals(GoalProgress(1, 2), shares()[1].progress)
        val rest = on(plan.copy(restDays = setOf(today.dayOfWeek)))
        assertTrue(rest.second.restDay)
        assertEquals(GoalProgress(1, 2), shares(plan = rest)[1].progress)
    }

    @Test fun theKhatmFromNothingToItsEnd() {
        fun juz(read: Set<Int>) = KhatmMath.juzProgress(q, read)
        assertNull(Glance.juzNow(juz(emptySet())))
        assertEquals(0, juz(emptySet()).count { it.done > 0 })
        assertEquals(1, Glance.juzNow(juz(setOf(0))))
        assertTrue(juz(setOf(0)).first().fraction > 0f)
        // Reading can begin anywhere.
        assertEquals(30, Glance.juzNow(juz(setOf(6235))))
        val all = (0 until KhatmMath.TOTAL_AYAHS).toSet()
        assertNull(Glance.juzNow(juz(all)))
        assertEquals(30, juz(all).count { it.complete })
        assertEquals(100, KhatmMath.percent(all.size))
    }

    @Test fun aDayIsWhatWasStoredOnIt() {
        val page = q.pageRange(3).toSet()
        val old = today.minusDays(1).toString()
        val all = DayRecords(
            ayahs = mapOf(today.toString() to page, old to page), seconds = mapOf(today.toString() to 130), results = mapOf(today.toString() to GoalProgress(1, 3), "2026-12-20" to GoalProgress(2, 2)),
            paused = setOf("2026-12-19"), active = setOf(today.toString(), old, "2026-12-20"),
            prayers = mapOf(today to mapOf(Prayer.FAJR to SalahMark(SalahState.ON_TIME))), amal = mapOf(today.toString() to mapOf(4L to 33)),
        )
        fun on(day: String, goal: Int = 1) = all.of(LocalDate.parse(day), q, QuranGoal(GoalUnit.PAGES, goal))
        assertEquals(DayFacts(today, DayState.PARTIAL, page.size, 1, 2, setOf(Prayer.FAJR), mapOf(4L to 33)), on(today.toString()))
        assertEquals(DayState.COMPLETE, on("2026-12-20").state)
        assertEquals(DayState.PAUSED, on("2026-12-19").state)
        assertEquals(DayFacts(LocalDate.parse("2026-12-18")), on("2026-12-18"))
        // A day without a kept result is measured with the goal of today.
        assertEquals(DayState.COMPLETE, on(old).state)
        assertEquals(DayState.PARTIAL, on(old, goal = 2).state)
    }
}
