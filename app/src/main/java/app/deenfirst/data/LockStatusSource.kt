// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import app.deenfirst.content.QuranRepository
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

/** Today's lock goals (C30), used by the lock, its screen and the reminders. */
class LockStatusSource(private val goals: GoalRepository, private val quran: QuranRepository) {
    /** Follows the calendar day, which starts at midnight (C31). Null when the Quran files cannot be read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val today: Flow<LockStatus?> = flow {
        while (true) { emit(Day.key()); delay(20_000) }
    }.distinctUntilChanged().flatMapLatest(::on)

    fun on(day: String): Flow<LockStatus?> = flow {
        val all = quranProgress(day)
        emitAll(
            combine(all, goals.quranGoalIsLockTarget, goals.activeAmal, goals.amalLogs(day)) { progress, quranIsLock, amal, logs ->
                if (progress == null) null
                else LockStatus(buildList {
                    if (quranIsLock) add(LockItem(null, progress))
                    amal.filter { it.lockTarget }.forEach { add(LockItem(it.name, GoalProgress(logs[it.id] ?: 0, it.dailyTarget))) }
                })
            },
        )
    }

    fun quranProgress(day: String): Flow<GoalProgress?> = flow {
        val index = runCatching { quran.load().index }.getOrNull()
        if (index == null) emit(null)
        else emitAll(combine(goals.quranGoal, goals.ayahsReadOn(day), goals.secondsOn(day)) { goal, ayahs, seconds ->
            DailyGoalMath.progress(goal, index, ayahs, seconds)
        })
    }

    fun allAmalDone(day: String): Flow<Boolean> = combine(goals.activeAmal, goals.amalLogs(day)) { amal, logs ->
        amal.all { (logs[it.id] ?: 0) >= it.dailyTarget }
    }
}
