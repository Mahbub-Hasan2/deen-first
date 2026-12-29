// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.MakeUpEntity
import com.duljah.app.domain.FocusPage
import com.duljah.app.domain.FocusStep
import com.duljah.app.domain.FocusSteps
import com.duljah.app.domain.FocusTime
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.LineStop
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.line
import com.duljah.app.domain.mayHoldLater
import com.duljah.app.domain.share
import com.duljah.app.ui.lock.PlaceKind
import com.duljah.app.ui.lock.placeOf
import com.duljah.app.ui.lock.sampleOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusStepsTest {
    private val chosen = LockSettings(packages = setOf("a"))
    private fun goals(vararg done: Int) = LockStatus(done.mapIndexed { i, it -> LockItem(LockGoal.AMAL, "x$i", GoalProgress(it, 10)) })

    @Test
    fun theFirstVisitExplainsAndALaterOneGoesOn() {
        assertEquals(FocusPage.INTRO, FocusSteps.start(LockSettings(), hasGoals = false, works = false))
        assertEquals(FocusPage.INTRO, FocusSteps.start(LockSettings(), hasGoals = true, works = true))
        assertEquals(FocusPage.GOALS, FocusSteps.start(chosen, hasGoals = false, works = false))
        assertEquals(FocusPage.ACCESS, FocusSteps.start(chosen, hasGoals = true, works = false))
        assertEquals(FocusPage.HOME, FocusSteps.start(chosen, hasGoals = true, works = true))
    }

    @Test
    fun aLockThatIsOnButCannotWorkSaysSo() {
        for (hasGoals in listOf(true, false)) {
            assertEquals(FocusPage.FIX, FocusSteps.start(LockSettings(enabled = true), hasGoals, works = true))
            assertEquals(FocusPage.FIX, FocusSteps.start(chosen.copy(enabled = true), hasGoals, works = false))
            assertEquals(FocusPage.HOME, FocusSteps.start(chosen.copy(enabled = true), hasGoals, works = true))
        }
    }

    @Test
    fun missingStepsStayInOrder() {
        assertEquals(FocusStep.entries, FocusSteps.missing(hasGoals = false, LockSettings(), works = false))
        assertEquals(listOf(FocusStep.ACCESS), FocusSteps.missing(hasGoals = true, chosen, works = false))
        assertTrue(FocusSteps.missing(hasGoals = true, chosen, works = true).isEmpty())
    }

    @Test
    fun aFocusTimeOverMidnightHasTwoParts() {
        assertEquals(listOf(21 * 60 to 23 * 60), FocusSteps.parts(FocusTime(21 * 60, 23 * 60)))
        assertEquals(listOf(0 to 360, 1320 to 1440), FocusSteps.parts(FocusTime(1320, 360)))
        assertEquals(listOf(1320 to 1440), FocusSteps.parts(FocusTime(1320, 0)))
    }

    @Test
    fun manyGoalsStandTogetherAndNoneIsLost() {
        val three = goals(10, 0, 3)
        assertEquals(three.items.map { LineStop.One(it) }, three.line())
        val five = goals(10, 0, 10, 3, 0)
        assertEquals(listOf(LineStop.Done(2), LineStop.One(five.items[1]), LineStop.More(2)), five.line())
        assertEquals(listOf(LineStop.Done(4)), goals(10, 10, 10, 10).line())
        assertEquals(listOf(LineStop.Done(3), LineStop.One(goals(10, 10, 10, 1).items[3])), goals(10, 10, 10, 1).line())
    }

    @Test
    fun theDoorIsFullOnlyWhenEveryGoalIsDone() {
        assertEquals(0f, goals().share)
        assertEquals(0.5f, goals(10, 0).share)
        assertTrue(goals(20, 5).share < 1f)
        assertEquals(1f, goals(20, 10).share)
    }

    @Test
    fun appsAreCalledOpenOnlyWithoutOtherRules() {
        assertFalse(chosen.mayHoldLater)
        assertFalse(chosen.copy(pauseFirst = true).mayHoldLater)
        assertTrue(chosen.copy(prayerFocus = 15).mayHoldLater)
        assertTrue(chosen.copy(focus = listOf(FocusTime(0, 60))).mayHoldLater)
        assertTrue(chosen.copy(limits = mapOf("a" to 30)).mayHoldLater)
        assertFalse(chosen.copy(limits = mapOf("not chosen" to 30)).mayHoldLater)
    }

    @Test
    fun aGoalOpensWhereItIsDone() {
        val amal = listOf(
            AmalEntity(id = 7, name = "count", kind = AmalKind.COUNTER, dailyTarget = 100, lockTarget = true),
            AmalEntity(id = 8, name = "tick", kind = AmalKind.CHECK, dailyTarget = 1, lockTarget = true),
        )
        fun place(goal: LockGoal, name: String?, done: Int, target: Int) = placeOf(LockItem(goal, name, GoalProgress(done, target)), amal, mapOf(7L to 40), emptyList<MakeUpEntity>())
        assertEquals(PlaceKind.READ, place(LockGoal.QURAN, null, 0, 1).kind)
        assertEquals(PlaceKind.READ, place(LockGoal.KHATM, null, 0, 1).kind)
        assertEquals(PlaceKind.COUNT, place(LockGoal.AMAL, "count", 40, 100).kind)
        assertTrue(MainActivity.isCounter(place(LockGoal.AMAL, "count", 40, 100).route!!))
        assertEquals(PlaceKind.TODAY, place(LockGoal.AMAL, "tick", 0, 1).kind)
        assertEquals(PlaceKind.TODAY, place(LockGoal.AMAL, "gone", 0, 1).kind)
    }

    @Test
    fun onlyACounterCanBeOpenedFromOutside() {
        assertTrue(MainActivity.isCounter(MainActivity.counterOf(3)))
        assertTrue(MainActivity.isCounter(MainActivity.makeUpOf(3)))
        for (open in listOf("", "counter/", "counter/x", "settings", "make_up/1/2")) assertFalse(open, MainActivity.isCounter(open))
    }

    @Test
    fun thePreviewShowsAnOpenGoal() {
        val quran = QuranGoal(GoalUnit.PAGES, 2)
        val open = goals(10, 3)
        assertSame(open, sampleOf(open, quran))
        assertTrue(sampleOf(goals(10, 10), quran).items.none { it.progress.complete })
        assertEquals(GoalProgress(0, 2), sampleOf(goals(), quran).items.single().progress)
    }
}
