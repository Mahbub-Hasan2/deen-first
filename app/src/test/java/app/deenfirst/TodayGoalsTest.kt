// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.ui.today.GoalAction
import app.deenfirst.ui.today.TodayGoal
import app.deenfirst.ui.today.firstChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TodayGoalsTest {
    private fun goal(key: String, done: Boolean = false, resting: Boolean = false, lock: Boolean = false) =
        TodayGoal(key, 0, key, "", "", 0f, done, resting, lock, key, null, "", GoalAction("") {}) {}

    private fun first(vararg goals: TodayGoal) = firstChoice(goals.toList())?.key

    @Test
    fun theFirstOpenGoalIsShown() = assertEquals("b", first(goal("a", done = true), goal("b"), goal("c")))

    @Test
    fun goalsOfTheLockComeBeforeOthers() = assertEquals("c", first(goal("a"), goal("b", done = true, lock = true), goal("c", lock = true)))

    @Test
    fun aRestingGoalIsNotAskedFor() = assertEquals("b", first(goal("a", resting = true, lock = true), goal("b")))

    @Test
    fun withEverythingDoneTheFirstGoalStays() = assertEquals("a", first(goal("a", done = true), goal("b", done = true)))

    @Test
    fun noGoalsNoChoice() = assertNull(first())
}
