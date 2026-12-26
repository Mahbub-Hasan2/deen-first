// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.ui.today.CARD_EDGE
import app.deenfirst.ui.today.FIELD_GAP
import app.deenfirst.ui.today.GoalAction
import app.deenfirst.ui.today.TodayGoal
import app.deenfirst.ui.today.fieldWidth
import app.deenfirst.ui.today.firstChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun upToFourGoalsShareTheCard() {
        for (n in 2..4) assertEquals(328f, 2 * CARD_EDGE + n * fieldWidth(328f, n, 68f) + (n - 1) * FIELD_GAP, .01f)
    }

    /** With five and more, four are whole and a part of the next one says that there are others. */
    @Test
    fun manyGoalsScrollAndTheNextOneIsSeenInPart() {
        for (card in listOf(328f, 361f, 380f)) {
            val w = fieldWidth(card, 6, 68f)
            assertTrue("$card: $w", w >= 68f)
            val seen = (card - CARD_EDGE) / (w + FIELD_GAP)
            assertTrue("$card: $seen", seen % 1 in .3f..<.5f)
        }
    }

    @Test
    fun wideScreensShowAllGoals() = assertEquals((600f - 2 * CARD_EDGE - 5 * FIELD_GAP) / 6, fieldWidth(600f, 6, 68f), .01f)
}
