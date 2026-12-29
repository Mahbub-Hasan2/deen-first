// SPDX-License-Identifier: GPL-3.0-or-later
// Pure logic for the daily Quran goal (unit-tested, no Android dependency).
package com.duljah.app.domain

import com.duljah.app.content.QuranIndex
import java.time.LocalDate

/** Daily Quran goal units (C43). */
enum class GoalUnit { PAGES, JUZ, AYAHS, MINUTES }

data class QuranGoal(val unit: GoalUnit = GoalUnit.PAGES, val amount: Int = 1) {
    companion object {
        /** Small default to start gently (PRD 5.1). */
        val DEFAULT = QuranGoal(GoalUnit.PAGES, 1)
    }
}

data class GoalProgress(val done: Int, val target: Int) {
    val complete: Boolean get() = done >= target
    val fraction: Float get() = if (target <= 0) 1f else (done.toFloat() / target).coerceIn(0f, 1f)
}

object DailyGoalMath {
    /** A page counts as read when at least this share of its ayahs was seen on screen. */
    const val PAGE_READ_SHARE = 0.8

    /** A juz goal is measured in pages: one juz ≈ 20 pages of the Medina Mushaf. */
    const val PAGES_PER_JUZ = 20

    fun pagesRead(index: QuranIndex, ayahsRead: Set<Int>): Int =
        (1..index.pageCount).count { p ->
            val range = index.pageRange(p)
            val seen = range.count { it in ayahsRead }
            seen >= kotlin.math.ceil(range.count() * PAGE_READ_SHARE).toInt()
        }

    fun progress(goal: QuranGoal, index: QuranIndex, ayahsRead: Set<Int>, seconds: Int): GoalProgress =
        when (goal.unit) {
            GoalUnit.PAGES -> GoalProgress(pagesRead(index, ayahsRead), goal.amount)
            GoalUnit.JUZ -> GoalProgress(pagesRead(index, ayahsRead), goal.amount * PAGES_PER_JUZ)
            GoalUnit.AYAHS -> GoalProgress(ayahsRead.size, goal.amount)
            GoalUnit.MINUTES -> GoalProgress(seconds / 60, goal.amount)
        }
}

/** The day key used everywhere. The day starts at midnight (C31). */
object Day {
    fun key(date: LocalDate = LocalDate.now()): String = date.toString()

    /** The last [n] days, oldest first, ending with [today]. */
    fun last(n: Int, today: LocalDate = LocalDate.now()): List<LocalDate> =
        (n - 1 downTo 0).map { today.minusDays(it.toLong()) }
}
