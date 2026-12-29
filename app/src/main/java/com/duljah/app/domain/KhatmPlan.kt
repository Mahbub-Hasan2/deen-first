// SPDX-License-Identifier: GPL-3.0-or-later
// Paces a Khatm towards the user's own date (C22, C25-C27; pure Kotlin, unit-tested).
package com.duljah.app.domain

import com.duljah.app.content.QuranIndex
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A juz plan is measured in pages, because a whole juz a day would be too coarse. */
enum class PlanUnit { PAGES, JUZ, AYAHS }

/** What happens to missed reading: shared over the days left, or all on the next reading day (C25). */
enum class CatchUp { SPREAD, NEXT_DAY }

data class KhatmPlan(
    val startDay: LocalDate,
    val deadline: LocalDate,
    val unit: PlanUnit = PlanUnit.PAGES,
    /** Serious: the daily amount is a lock goal. Normal: only advice. */
    val serious: Boolean = false,
    val restDays: Set<DayOfWeek> = emptySet(),
    /** Most the plan may ask for in a day, 0 for no maximum (C26). */
    val dailyMax: Int = 20,
    val catchUp: CatchUp = CatchUp.SPREAD,
    /** What was left when the plan began, in pages or ayahs. */
    val startRemaining: Int,
)

data class PlanToday(
    /** Amount for today; 0 on a rest day or when nothing is left. */
    val target: Int,
    val done: Int,
    val remaining: Int,
    /** How far behind the original schedule the plan was this morning. */
    val behind: Int,
    /** A date that fits the daily maximum. Only a suggestion: the app never changes the date (C23, C26). */
    val suggested: LocalDate?,
    /** When the Khatm would finish at the pace of the last week. */
    val forecast: LocalDate?,
    val restDay: Boolean,
) {
    val progress: GoalProgress get() = GoalProgress(done, target)
}

object KhatmPlanMath {
    const val DEFAULT_MAX_PAGES = 20
    const val DEFAULT_MAX_AYAHS = 200
    const val MAX_DAYS = 3650L

    fun total(unit: PlanUnit): Int = if (unit == PlanUnit.AYAHS) KhatmMath.TOTAL_AYAHS else 604

    fun measure(unit: PlanUnit, index: QuranIndex, ayahs: Set<Int>): Int =
        if (unit == PlanUnit.AYAHS) ayahs.size else DailyGoalMath.pagesRead(index, ayahs)

    /** Days from [from] to [to], both included, that are not rest days. */
    fun readingDays(from: LocalDate, to: LocalDate, rest: Set<DayOfWeek>): Int {
        if (to < from) return 0
        val days = ChronoUnit.DAYS.between(from, to) + 1
        return (0 until days).count { from.plusDays(it).dayOfWeek !in rest }
    }

    private fun up(a: Int, b: Int) = (a + b - 1) / b

    /** The first date by which [count] reading days have passed, counting from [from]. */
    private fun after(from: LocalDate, count: Int, rest: Set<DayOfWeek>): LocalDate {
        var day = from
        var left = count
        while (true) {
            if (day.dayOfWeek !in rest && --left <= 0) return day
            day = day.plusDays(1)
        }
    }

    /**
     * [remainingBefore]: what was left at midnight; [doneToday]: what was read since;
     * [recent] was read in the [recentDays] days before today. All in pages or ayahs.
     */
    fun today(plan: KhatmPlan, today: LocalDate, remainingBefore: Int, doneToday: Int, recent: Int, recentDays: Int): PlanToday {
        val rest = plan.restDays
        val base = up(plan.startRemaining, readingDays(plan.startDay, plan.deadline, rest).coerceAtLeast(1)).coerceAtLeast(1)
        fun planned(through: LocalDate) = minOf(plan.startRemaining.toLong(), base.toLong() * readingDays(plan.startDay, through, rest)).toInt()
        val doneBefore = plan.startRemaining - remainingBefore
        val daysLeft = readingDays(today, plan.deadline, rest)
        val needed = when {
            daysLeft == 0 -> remainingBefore
            plan.catchUp == CatchUp.NEXT_DAY -> (planned(today) - doneBefore).coerceIn(0, remainingBefore)
            else -> up(remainingBefore, daysLeft)
        }
        val max = plan.dailyMax.takeIf { it > 0 }
        // After the date has passed there is no number of days to divide by; the original pace continues.
        val cap = max ?: if (daysLeft == 0) base else Int.MAX_VALUE
        val restDay = today.dayOfWeek in rest
        // Missed reading placed on one day may exceed the maximum although the date is still reachable.
        val reachable = daysLeft > 0 && (max == null || up(remainingBefore, daysLeft) <= max)
        val left = (remainingBefore - doneToday).coerceAtLeast(0)
        return PlanToday(
            target = if (restDay) 0 else minOf(needed, cap),
            done = doneToday,
            remaining = left,
            behind = (planned(today.minusDays(1)) - doneBefore).coerceAtLeast(0),
            suggested = if (reachable || remainingBefore == 0) null else after(today, up(remainingBefore, max ?: base), rest),
            forecast = if (recent <= 0 || recentDays <= 0 || left == 0) null
            else (left.toLong() * recentDays + recent - 1).div(recent).takeIf { it <= MAX_DAYS }?.let(today::plusDays),
            restDay = restDay,
        )
    }

    /** True when [new] asks for less than a Serious [old] plan, or when that cannot be told. */
    fun softer(old: KhatmPlan?, new: KhatmPlan?, startsElsewhere: Boolean): Boolean {
        if (old == null || !old.serious) return false
        if (new == null || !new.serious || startsElsewhere) return true
        return new.unit != old.unit || new.deadline > old.deadline || !old.restDays.containsAll(new.restDays) ||
            new.catchUp != old.catchUp || (new.dailyMax != 0 && (old.dailyMax == 0 || new.dailyMax < old.dailyMax))
    }

    /**
     * The Quran part of the lock (C32): with a daily goal and a Serious plan, the higher amount counts.
     * When their units cannot be compared, both count.
     */
    fun lockItems(goal: QuranGoal, goalProgress: GoalProgress?, plan: KhatmPlan?, planToday: PlanToday?): List<LockItem> {
        val quran = goalProgress?.let { LockItem(LockGoal.QURAN, null, it) }
        val khatm = planToday?.takeIf { plan?.serious == true && it.target > 0 }?.let { LockItem(LockGoal.KHATM, null, it.progress) }
        if (quran == null || khatm == null) return listOfNotNull(quran, khatm)
        val sameUnit = when (goal.unit) {
            GoalUnit.PAGES, GoalUnit.JUZ -> plan!!.unit != PlanUnit.AYAHS
            GoalUnit.AYAHS -> plan!!.unit == PlanUnit.AYAHS
            GoalUnit.MINUTES -> false
        }
        return when {
            !sameUnit -> listOf(quran, khatm)
            khatm.progress.target >= quran.progress.target -> listOf(khatm)
            else -> listOf(quran)
        }
    }
}
