// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import app.deenfirst.content.QuranIndex
import app.deenfirst.content.QuranRepository
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.Khatm
import app.deenfirst.domain.KhatmPlan
import app.deenfirst.domain.KhatmPlanMath
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.PlanToday
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

data class ActivePlan(val plan: KhatmPlan, val today: PlanToday)

/** Today's goals as the lock, its screen, the calendar and the reminders see them. */
class LockStatusSource(private val goals: GoalRepository, private val quran: QuranRepository, private val log: LockLog) {
    private val day: Flow<String> = flow { while (true) { emit(Day.key()); delay(20_000) } }.distinctUntilChanged()

    /** Follows the calendar day, which starts at midnight (C31). Null when the Quran files cannot be read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val today: Flow<LockStatus?> = day.flatMapLatest(::on)

    fun on(day: String): Flow<LockStatus?> = flow {
        val quranPart = combine(quranProgress(day), activePlan(day), goals.quranGoal, goals.quranGoalIsLockTarget) { progress, plan, goal, isLock ->
            if (progress == null) null
            else KhatmPlanMath.lockItems(goal, progress.takeIf { isLock }, plan?.plan, plan?.today)
        }
        emitAll(
            combine(quranPart, goals.activeAmal, goals.amalLogs(day), log.makeUps(day), goals.pausedOn(day)) { quran, amal, logs, makeUps, paused ->
                if (quran == null) null
                else LockStatus(buildList {
                    if (GoalRepository.QURAN !in paused) addAll(quran)
                    amal.filter { it.lockTarget && it.id !in paused }
                        .forEach { add(LockItem(LockGoal.AMAL, it.name, GoalProgress(logs[it.id] ?: 0, it.dailyTarget))) }
                    makeUps.filter { it.createdDay < day }
                        .forEach { add(LockItem(LockGoal.MAKE_UP, it.name, GoalProgress(it.done, it.target))) }
                })
            },
        )
    }

    private suspend fun index(): QuranIndex? = runCatching { quran.load().index }.getOrNull()

    fun quranProgress(day: String): Flow<GoalProgress?> = flow {
        val index = index()
        if (index == null) emit(null)
        else emitAll(combine(goals.quranGoal, goals.ayahsReadOn(day), goals.secondsOn(day)) { goal, ayahs, seconds ->
            DailyGoalMath.progress(goal, index, ayahs, seconds)
        })
    }

    /** The plan of the current Khatm on [day]; null without a plan or once the Khatm is finished. */
    fun activePlan(day: String): Flow<ActivePlan?> = flow {
        val index = index()
        if (index == null) emit(null)
        else emitAll(combine(goals.khatmPlan, goals.khatm) { plan, khatm ->
            if (plan == null || khatm?.completedDay != null) null
            else ActivePlan(plan, planToday(plan, khatm, LocalDate.parse(day), index))
        })
    }

    private fun planToday(plan: KhatmPlan, khatm: Khatm?, date: LocalDate, index: QuranIndex): PlanToday {
        val days = khatm?.days.orEmpty()
        val today = Day.key(date)
        val weekAgo = Day.key(date.minusDays(7))
        fun measure(which: (String) -> Boolean) = KhatmPlanMath.measure(plan.unit, index, days.filterValues(which).keys)
        val before = measure { it < today }
        val started = khatm?.let { LocalDate.parse(it.startedDay) } ?: date
        return KhatmPlanMath.today(
            plan, date,
            remainingBefore = KhatmPlanMath.total(plan.unit) - before,
            doneToday = measure { true } - before,
            recent = before - measure { it < weekAgo },
            recentDays = ChronoUnit.DAYS.between(started, date).toInt().coerceIn(0, 7),
        )
    }

    /** Every goal of [day] except paused ones: the Quran goal and all Amal. */
    fun allGoals(day: String): Flow<List<GoalProgress>> =
        combine(quranProgress(day), goals.activeAmal, goals.amalLogs(day), goals.pausedOn(day)) { quran, amal, logs, paused ->
            buildList {
                if (quran != null && GoalRepository.QURAN !in paused) add(quran)
                amal.filter { it.id !in paused }.forEach { add(GoalProgress(logs[it.id] ?: 0, it.dailyTarget)) }
            }
        }

    /** The first goal of [day] that is not done: the name of an Amal, "" for the Quran, null when nothing is left. */
    fun nextGoal(day: String): Flow<String?> =
        combine(quranProgress(day), goals.activeAmal, goals.amalLogs(day), goals.pausedOn(day)) { quran, amal, logs, paused ->
            if (quran != null && !quran.complete && GoalRepository.QURAN !in paused) ""
            else amal.firstOrNull { it.id !in paused && (logs[it.id] ?: 0) < it.dailyTarget }?.name
        }

    /** What the user asks of themselves on [day]: every goal, a serious plan and open commitments. A normal plan is only shown. */
    fun asked(day: String): Flow<List<GoalProgress>> = combine(allGoals(day), activePlan(day), log.makeUps(day)) { all, plan, makeUps ->
        all + listOfNotNull(plan?.takeIf { it.plan.serious && !it.today.restDay }?.today?.progress) + makeUps.map { GoalProgress(it.done, it.target) }
    }

    fun allAmalDone(day: String): Flow<Boolean> = combine(goals.activeAmal, goals.amalLogs(day), goals.pausedOn(day)) { amal, logs, paused ->
        amal.all { it.id in paused || (logs[it.id] ?: 0) >= it.dailyTarget }
    }

    /** Keeps each day's result for the calendar, so that later goal changes do not rewrite it. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun recordDays() = day.flatMapLatest { d -> combine(allGoals(d), goals.activeDays) { all, active -> Triple(d, all, d in active) } }
        .distinctUntilChanged()
        .collect { (d, all, active) -> if (active) goals.saveResult(d, all.count { it.complete }, all.size) }
}
