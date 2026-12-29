// SPDX-License-Identifier: GPL-3.0-or-later
// How a day looks in the calendar (pure Kotlin, unit-tested).
package com.duljah.app.domain

/** No failure state on purpose: a day without reading is simply empty (C11). */
enum class DayState { COMPLETE, PARTIAL, EMPTY, PAUSED }

object DayStates {
    /** [goals] are the goals that counted on that day; paused ones are left out before. */
    fun of(goals: List<GoalProgress>, anyActivity: Boolean, paused: Boolean): DayState = when {
        goals.isEmpty() -> if (paused) DayState.PAUSED else if (anyActivity) DayState.PARTIAL else DayState.EMPTY
        goals.all { it.complete } -> DayState.COMPLETE
        anyActivity -> DayState.PARTIAL
        paused -> DayState.PAUSED
        else -> DayState.EMPTY
    }
}
