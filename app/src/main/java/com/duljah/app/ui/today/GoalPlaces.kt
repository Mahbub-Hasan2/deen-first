// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

/** The next goal, large, with an arch of beads: [LARGE], or [WIDE] when it is alone. The others: ring [BESIDE] the words, or above them, high as the large one ([TALL]) or not ([BELOW]). */
internal enum class GoalShape { LARGE, WIDE, TALL, BESIDE, BELOW }

/** Where the field of a goal stands: [at] from the beginning of the line and [wide], in dp, in the line [row] and as many as [rows] of them. */
internal data class GoalPlace(val shape: GoalShape, val at: Float, val wide: Float, val row: Int, val rows: Int = 1)

/** The space between two fields. */
internal const val FIELD_GAP = 8f
internal const val LARGE_WIDE = 156f

/** A screen narrower than this has no room for words beside the large field. */
private const val NARROW = 312f

/** The places of [goals] fields in [room] dp, for letters of the size [letters]. With [large] the first one is the next goal. All of them are in sight, none is scrolled to. */
internal fun goalPlaces(goals: Int, large: Boolean, room: Float, letters: Float): List<GoalPlace> {
    val stacked = letters > 1.3f || room < NARROW
    if (!large) return fields(goals, room, letters, stacked, 0)
    if (stacked) return listOf(GoalPlace(GoalShape.LARGE, 0f, room, 0)) + fields(goals - 1, room, letters, true, 1)
    val beside = LARGE_WIDE + FIELD_GAP
    return when (goals) {
        1 -> listOf(GoalPlace(GoalShape.WIDE, 0f, room, 0))
        2 -> listOf(GoalPlace(GoalShape.LARGE, 0f, LARGE_WIDE, 0), GoalPlace(GoalShape.TALL, beside, room - beside, 0))
        else -> listOf(GoalPlace(GoalShape.LARGE, 0f, LARGE_WIDE, 0, rows = 2)) + List(2) { GoalPlace(GoalShape.BESIDE, beside, room - beside, it) } + fields(goals - 3, room, letters, false, 2)
    }
}

/** Equal fields from the line [first] on: three beside each other, but two for 2 or 4 of them; with large letters fewer. */
private fun fields(goals: Int, room: Float, letters: Float, stacked: Boolean, first: Int): List<GoalPlace> {
    val columns = when {
        letters >= 1.8f || goals == 1 -> 1
        stacked || goals == 2 || goals == 4 -> 2
        else -> 3
    }
    val wide = (room - FIELD_GAP * (columns - 1)) / columns
    return List(goals) { GoalPlace(if (columns == 1) GoalShape.BESIDE else GoalShape.BELOW, it % columns * (wide + FIELD_GAP), wide, first + it / columns) }
}

/** What the fields show before anything is done: the first open goal, those of the lock before others. */
internal fun firstChoice(goals: List<TodayGoal>): TodayGoal? {
    val open = goals.filter { !it.done && !it.resting }
    return open.firstOrNull { it.lock } ?: open.firstOrNull() ?: goals.firstOrNull()
}

/** In which order the goals stand, by their [keys], and which of them is [large]. It is kept while Today is looked at. */
internal data class GoalOrder(val keys: List<String>, val large: String?) {
    /** What is new since then stands at the end, until Today is opened again. */
    fun of(goals: List<TodayGoal>): List<TodayGoal> = goals.sortedBy { g -> keys.indexOf(g.key).let { if (it < 0) keys.size else it } }
}

/** The next goal, the other open ones, then those that rest, then the reached ones, each in the user's own order. */
internal fun orderOf(goals: List<TodayGoal>): GoalOrder {
    val next = firstChoice(goals)?.takeIf { !it.done && !it.resting }
    return GoalOrder(goals.sortedBy { if (it === next) 0 else if (it.done) 3 else if (it.resting) 2 else 1 }.map { it.key }, next?.key)
}
