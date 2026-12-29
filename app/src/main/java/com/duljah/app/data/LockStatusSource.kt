// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import com.duljah.app.content.QuranIndex
import com.duljah.app.content.QuranRepository
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.domain.DailyGoalMath
import com.duljah.app.domain.Day
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.Khatm
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.KhatmPlanMath
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.PartTimes
import com.duljah.app.domain.PlanToday
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.SharedAmal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

data class ActivePlan(val plan: KhatmPlan, val today: PlanToday)

/** A goal that is not done: [name] of an Amal, null for the Quran. [shared] when a part of it is due. */
data class NextGoal(val name: String?, val shared: SharedAmal? = null)

/** Today's goals as the lock, its screen, the calendar and the reminders see them. */
class LockStatusSource(
    private val goals: GoalRepository,
    private val quran: QuranRepository,
    private val log: LockLog,
    /** The user's place and method; null settings without a place. */
    private val place: Flow<PrayerSettings?> = flowOf(null),
    private val clock: () -> Instant = Instant::now,
) {
    private val day: Flow<String> = flow { while (true) { emit(Day.key(today())); delay(LOOK) } }.distinctUntilChanged()

    private fun today(): LocalDate = clock().atZone(ZoneId.systemDefault()).toLocalDate()

    /** Follows the calendar day, which starts at midnight (C31). Null when the Quran files cannot be read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val today: Flow<LockStatus?> = day.flatMapLatest(::on)

    fun on(day: String): Flow<LockStatus?> = state(day).atEachPart()

    /** When the parts of a shared Amal begin on [day]; null without a place. Calculated once for a day, a place and its settings. */
    fun partTimes(day: String): Flow<PartTimes?> =
        combine(place.distinctUntilChanged(), flow { while (true) { emit(ZoneId.systemDefault()); delay(LOOK) } }.distinctUntilChanged()) { p, zone ->
            p?.let { PartTimes.of(LocalDate.parse(day), zone, it) }
        }.distinctUntilChanged()

    /** Says the state again whenever a prayer time has begun, or the phone's clock was changed. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun Flow<LockStatus?>.atEachPart(): Flow<LockStatus?> = flatMapLatest { s ->
        val begins = s?.items.orEmpty().flatMap { it.shared?.times?.begins.orEmpty() }.distinct()
        if (s == null || begins.isEmpty()) flowOf(s)
        else flow {
            while (true) {
                val now = clock()
                emit(s.at(now))
                delay(begins.filter { it > now }.minOfOrNull { Duration.between(now, it).toMillis() + 1 }?.coerceAtMost(LOOK) ?: LOOK)
            }
        }
    }.distinctUntilChanged()

    /** Not yet for a certain moment. A shared Amal is one at any time as long as the prayer times are not known. */
    private fun state(day: String): Flow<LockStatus?> = flow {
        val quranPart = combine(quranProgress(day), activePlan(day), goals.quranGoal, goals.quranGoalIsLockTarget) { progress, plan, goal, isLock ->
            if (progress == null) null
            else KhatmPlanMath.lockItems(goal, progress.takeIf { isLock }, plan?.plan, plan?.today)
        }
        emitAll(
            combine(quranPart, combine(goals.activeAmal, partTimes(day), ::Pair), goals.amalForLock(day), log.makeUps(day), goals.pausedOn(day)) { quran, (amal, times), logs, makeUps, paused ->
                if (quran == null) null
                else LockStatus(buildList {
                    if (GoalRepository.QURAN !in paused) addAll(quran)
                    amal.filter { it.lockTarget && it.id !in paused }
                        .forEach { a ->
                            val done = logs[a.id] ?: 0
                            add(LockItem(LockGoal.AMAL, a.name, GoalProgress(done, a.dailyTarget), times?.takeIf { a.inParts }?.let { SharedAmal(a.dailyTarget, done, it) }))
                        }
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

    /** The first goal of [day] that is not done; null when nothing is left. A shared Amal is one only while something of it is due. */
    fun nextGoal(day: String): Flow<NextGoal?> =
        combine(quranProgress(day), combine(goals.activeAmal, partTimes(day), ::Pair), goals.amalLogs(day), goals.pausedOn(day)) { quran, (amal, times), logs, paused ->
            if (quran != null && !quran.complete && GoalRepository.QURAN !in paused) NextGoal(null)
            else amal.filter { it.id !in paused }.firstNotNullOfOrNull { a -> nextOf(a, logs[a.id] ?: 0, times) }
        }

    private fun nextOf(a: AmalEntity, done: Int, times: PartTimes?): NextGoal? {
        if (done >= a.dailyTarget) return null
        val shared = times?.takeIf { a.inParts }?.let { SharedAmal(a.dailyTarget, done, it) } ?: return NextGoal(a.name)
        return if (shared.isOpen(clock())) NextGoal(a.name, shared) else null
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

    private companion object {
        /** The clock is looked at so often, also because it can be changed; while the phone sleeps nothing runs, and then it is late by this much at most. */
        const val LOOK = 20_000L
    }
}
