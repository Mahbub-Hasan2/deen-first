// SPDX-License-Identifier: GPL-3.0-or-later
// What the page Progress shows (pure Kotlin, unit-tested). Everything is counted from what is stored; nothing says what is missing.
package com.duljah.app.domain

import com.duljah.app.content.QuranIndex
import java.time.LocalDate

/** What was written down on one day. */
data class DayFacts(
    val date: LocalDate,
    val state: DayState = DayState.EMPTY,
    val ayahs: Int = 0,
    val pages: Int = 0,
    val minutes: Int = 0,
    val prayers: Set<Prayer> = emptySet(),
    /** The count of each Amal. */
    val amal: Map<Long, Int> = emptyMap(),
)

/** Everything that is stored about some days; the days are written as "yyyy-MM-dd". */
class DayRecords(
    val ayahs: Map<String, Set<Int>>,
    val seconds: Map<String, Int>,
    /** How many goals were done on a day, of how many. */
    val results: Map<String, GoalProgress>,
    val paused: Set<String>,
    val active: Set<String>,
    val prayers: SalahMarks,
    val amal: Map<String, Map<Long, Int>>,
) {
    fun of(date: LocalDate, index: QuranIndex, goal: QuranGoal): DayFacts {
        val day = date.toString()
        val read = ayahs[day].orEmpty()
        val time = seconds[day] ?: 0
        val result = results[day]
        val counted = when {
            result != null -> List(result.target) { GoalProgress(if (it < result.done) 1 else 0, 1) }
            // Days before the app kept results are measured with today's Quran goal.
            day in active -> listOf(DailyGoalMath.progress(goal, index, read, time))
            else -> emptyList()
        }
        return DayFacts(
            date, DayStates.of(counted, day in active, day in paused), read.size, if (read.isEmpty()) 0 else DailyGoalMath.pagesRead(index, read), time / 60,
            prayers[date]?.keys.orEmpty(), amal[day].orEmpty(),
        )
    }
}

/** The three arches, from the outer one to the inner one. */
enum class GlancePart { PRAYER, QURAN, AMAL }

/** How far one arch is lit. The [unit] is only known for the Quran. */
data class GlanceShare(val part: GlancePart, val progress: GoalProgress, val unit: GoalUnit? = null)

/** The one sentence about the week. It says only what has happened. */
sealed interface WeekSentence {
    data class QuranDays(val days: Int) : WeekSentence
    data class AyahsToday(val ayahs: Int) : WeekSentence
    data class AmalToday(val done: Int) : WeekSentence
    data class PrayersToday(val marked: Int) : WeekSentence
    data object Begins : WeekSentence
}

object Glance {
    /**
     * The arches of today. [prayers] is null while prayer marks are switched off; [amal] holds those that are not paused.
     * The Quran is shown with today's share of the Khatm plan where there is one, otherwise with the goal.
     */
    fun shares(prayers: Int?, goal: Pair<GoalUnit, GoalProgress>, plan: Pair<PlanUnit, PlanToday>?, quranPaused: Boolean, amal: List<GoalProgress>): List<GlanceShare> = buildList {
        if (prayers != null) add(GlanceShare(GlancePart.PRAYER, GoalProgress(prayers, Salah.PRAYERS.size)))
        if (!quranPaused) {
            val share = plan?.takeIf { (_, today) -> !today.restDay && today.target > 0 }
            add(
                if (share != null) GlanceShare(GlancePart.QURAN, share.second.progress, if (share.first == PlanUnit.AYAHS) GoalUnit.AYAHS else GoalUnit.PAGES)
                else GlanceShare(GlancePart.QURAN, goal.second, goal.first),
            )
        }
        if (amal.isNotEmpty()) add(GlanceShare(GlancePart.AMAL, GoalProgress(amal.count { it.complete }, amal.size)))
    }

    /** The first that fits. [week] ends with today. */
    fun sentence(week: List<DayFacts>, amalDone: Int, prayers: Int?): WeekSentence {
        val days = week.count { it.ayahs > 0 }
        val today = week.lastOrNull()?.ayahs ?: 0
        return when {
            days >= 2 -> WeekSentence.QuranDays(days)
            today > 0 -> WeekSentence.AyahsToday(today)
            amalDone > 0 -> WeekSentence.AmalToday(amalDone)
            prayers != null && prayers > 0 -> WeekSentence.PrayersToday(prayers)
            else -> WeekSentence.Begins
        }
    }

    /** The juz the reader is in, 1 for the first: the one that was begun, or null when none is. */
    fun juzNow(juz: List<GoalProgress>): Int? = juz.indexOfFirst { it.done > 0 && !it.complete }.takeIf { it >= 0 }?.plus(1)
}
