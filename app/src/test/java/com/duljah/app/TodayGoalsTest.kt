// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.ui.today.FIELD_GAP
import com.duljah.app.ui.today.GoalOrder
import com.duljah.app.ui.today.GoalShape
import com.duljah.app.ui.today.TodayGoal
import com.duljah.app.ui.today.firstChoice
import com.duljah.app.ui.today.goalPlaces
import com.duljah.app.ui.today.orderOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayGoalsTest {
    private fun goal(key: String, done: Boolean = false, resting: Boolean = false, lock: Boolean = false) =
        TodayGoal(key, 0, key, "", "", 0f, done, resting, lock, "", null, "", {}) {}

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

    /** Whatever their number and the size of the letters, all goals are in sight, none lies over another, and those of one line fill it from edge to edge or are equally wide. */
    @Test
    fun allGoalsShareTheWidth() {
        for (room in listOf(288f, 328f, 361f, 608f)) for (letters in listOf(1f, 1.3f, 1.5f, 2f)) for (large in listOf(true, false)) for (n in listOf(1, 2, 3, 4, 5, 6, 9)) {
            val places = goalPlaces(n, large, room, letters)
            val name = "$n in $room at $letters, large $large"
            assertEquals(name, n, places.size)
            assertEquals(name, large, places[0].shape == GoalShape.LARGE || places[0].shape == GoalShape.WIDE)
            for (row in 0..places.last().row) {
                val line = places.filter { row in it.row until it.row + it.rows }.sortedBy { it.at }
                assertEquals(name, 0f, line.first().at, .01f)
                line.zipWithNext { a, b -> assertEquals(name, a.at + a.wide + FIELD_GAP, b.at, .01f) }
                val end = line.last().run { at + wide }
                assertTrue("$name: $end", if (row < places.last().row) kotlin.math.abs(end - room) < .01f else end <= room + .01f)
            }
        }
    }

    private fun shapes(n: Int, large: Boolean = true, letters: Float = 1f) = goalPlaces(n, large, 328f, letters).map { it.shape to it.row }

    /** The arrangements of design/today-goals. */
    @Test
    fun theNextGoalIsLargeAndTheOthersFollow() {
        assertEquals(listOf(GoalShape.WIDE to 0), shapes(1))
        assertEquals(listOf(GoalShape.LARGE to 0, GoalShape.TALL to 0), shapes(2))
        assertEquals(listOf(GoalShape.LARGE to 0, GoalShape.BESIDE to 0, GoalShape.BESIDE to 1), shapes(3))
        assertEquals(shapes(3) + List(3) { GoalShape.BELOW to 2 }, shapes(6))
        assertEquals(156f, goalPlaces(6, true, 328f, 1f)[0].wide)
        for ((n, columns) in listOf(2 to 2, 3 to 3, 4 to 2, 6 to 3, 9 to 3)) assertEquals("$n", columns, shapes(n, large = false).count { it.second == 0 })
    }

    @Test
    fun withLargeLettersFewerStandBesideEachOther() {
        assertEquals(listOf(1, 2, 2), shapes(5, letters = 1.4f).groupBy { it.second }.values.map { it.size })
        assertEquals(List(5) { 1 }, shapes(5, letters = 1.8f).groupBy { it.second }.values.map { it.size })
    }

    @Test
    fun openGoalsComeFirstThenThoseThatRestThenTheReached() {
        val order = orderOf(listOf(goal("a", done = true), goal("b", resting = true), goal("c"), goal("d"), goal("e", lock = true)))
        assertEquals(GoalOrder(listOf("e", "c", "d", "b", "a"), "e"), order)
    }

    @Test
    fun withoutAnOpenGoalNoneIsLarge() {
        assertNull(orderOf(listOf(goal("a", done = true), goal("b", resting = true))).large)
    }

    /** What is reached or added while Today is looked at moves nothing. */
    @Test
    fun theOrderStaysUntilTodayIsOpenedAgain() {
        val order = orderOf(listOf(goal("a"), goal("b"), goal("c")))
        assertEquals(listOf("a", "b", "c", "new"), order.of(listOf(goal("new"), goal("a", done = true), goal("b"), goal("c"))).map { it.key })
    }
}
