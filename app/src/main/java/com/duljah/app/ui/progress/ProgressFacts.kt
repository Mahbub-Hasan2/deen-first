// SPDX-License-Identifier: GPL-3.0-or-later
// Everything the page Progress shows, read and counted once for its three tabs and away from the drawing.
package com.duljah.app.ui.progress

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.duljah.app.DuljahApp
import com.duljah.app.content.QuranIndex
import com.duljah.app.data.ActivePlan
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.OpenReason
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.domain.Day
import com.duljah.app.domain.DayFacts
import com.duljah.app.domain.DayRecords
import com.duljah.app.domain.FastMarks
import com.duljah.app.domain.Glance
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.Khatm
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.SalahPeriod
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn


/** What is stored, as the page shows it on [today]. The days reach from the beginning of the month, or of the last seven days, to the end of the month. */
internal class ProgressFacts(
    val today: LocalDate, val index: QuranIndex, days: List<DayFacts>, active: List<String>, val prayerMarks: Boolean, val amal: List<AmalEntity>,
    paused: Set<Long>, goal: QuranGoal, quran: GoalProgress, val khatm: Khatm?, val completed: Int, val plan: ActivePlan?,
    fasts: FastMarks, val opens: Int?, val hijri: Hijri?, val ayahs: Int, val seconds: Int, val reasons: Map<OpenReason, Int>,
) {
    val month: YearMonth = YearMonth.from(today)
    val week = days.filter { it.date > today.minusDays(7) && it.date <= today }
    val monthDays = days.filter { YearMonth.from(it.date) == month }
    val activeInMonth = today.toString().let { t -> active.count { it >= month.atDay(1).toString() && it <= t } }
    val active30 = today.minusDays(29).toString().let { from -> active.count { it >= from } }
    val activeDays = active.size
    val fastsInMonth = fasts.count { (day, mark) -> mark.fasted && YearMonth.from(day) == month }

    /** Prayers written down in the week of the prayer record, which begins on Saturday. */
    val prayersThisWeek = SalahPeriod.weeks(1, today).single().from.let { from -> week.filter { it.date >= from }.sumOf { it.prayers.size } }

    private val prayersToday = week.last().prayers.size.takeIf { prayerMarks }
    private val asked = amal.filter { it.id !in paused }.map { GoalProgress(week.last().amal[it.id] ?: 0, it.dailyTarget) }
    val shares = Glance.shares(prayersToday, goal.unit to quran, plan?.let { it.plan.unit to it.today }, GoalRepository.QURAN in paused, asked)
    val sentence = Glance.sentence(week, asked.count { it.complete }, prayersToday)

    val read: Set<Int> = khatm?.ayahs.orEmpty()
    val juz = KhatmMath.juzProgress(index, read)
}

/** The facts of the days [from] to [to]. */
internal fun dayFacts(app: DuljahApp, index: QuranIndex, from: LocalDate, to: LocalDate): Flow<List<DayFacts>> {
    val goals = app.goals
    val day = Day.key(from)
    val reading = combine(goals.ayahsReadSince(day), goals.secondsSince(day), goals.quranGoal, ::Triple)
    val results = combine(goals.resultsSince(day), goals.pausesSince(day), goals.activeDays, ::Triple)
    return combine(reading, results, app.salah.since(from), goals.amalLogsSince(day)) { (ayahs, seconds, goal), (kept, pauses, active), prayers, logs ->
        val all = DayRecords(
            ayahs, seconds, kept.mapValues { GoalProgress(it.value.done, it.value.total) }, pauses.mapTo(HashSet()) { it.day }, active.toHashSet(), prayers,
            logs.groupBy { it.day }.mapValues { (_, l) -> l.associate { it.amalId to it.count } },
        )
        generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.map { all.of(it, index, goal) }.toList()
    }.flowOn(Dispatchers.Default)
}

internal fun progressFacts(app: DuljahApp, index: QuranIndex, today: LocalDate): Flow<ProgressFacts> {
    val goals = app.goals
    val day = Day.key(today)
    val month = YearMonth.from(today)
    val last30 = Day.key(today.minusDays(29))
    val days = combine(dayFacts(app, index, minOf(month.atDay(1), today.minusDays(6)), month.atEndOfMonth()), goals.activeDays, ::Pair)
    val asked = combine(app.settings.salahOnToday, goals.activeAmal, goals.pausedOn(day), goals.quranGoal, app.lockStatus.quranProgress(day)) { marks, amal, paused, goal, quran -> Asked(marks, amal, paused, goal, quran) }
    val khatm = combine(goals.khatm, goals.completedKhatms, app.lockStatus.activePlan(day), ::Triple)
    val own = combine(app.fasting.marks, app.lockLog.opensSince(last30), app.settings.hijri, ::Triple)
    val total = combine(goals.totalAyahs, goals.totalSeconds, app.lockLog.reasonsSince(last30), ::Triple)
    return combine(days, asked, khatm, own, total) { (all, active), a, (k, completed, plan), (fasts, opens, hijri), (ayahs, seconds, reasons) ->
        ProgressFacts(
            today, index, all, active, a.marks, a.amal, a.paused, a.goal, a.quran ?: GoalProgress(0, a.goal.amount), k, completed, plan,
            fasts, opens, hijri.of(today), ayahs, seconds, reasons,
        )
    }.flowOn(Dispatchers.Default)
}

private class Asked(val marks: Boolean, val amal: List<AmalEntity>, val paused: Set<Long>, val goal: QuranGoal, val quran: GoalProgress?)
