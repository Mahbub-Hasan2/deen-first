// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.room.withTransaction
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.AmalLogEntity
import com.duljah.app.data.db.KhatmAyahEntity
import com.duljah.app.data.db.KhatmEntity
import com.duljah.app.data.db.DayResultEntity
import com.duljah.app.data.db.PauseDayEntity
import com.duljah.app.data.db.ReadAyahEntity
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.Day
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.HandReading
import com.duljah.app.domain.Khatm
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.PhoneClock
import com.duljah.app.domain.QuranGoal
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal val Context.goalStore: DataStore<Preferences> by settingsFile("goals")

/** Daily Quran goal, Amal and reading log. Everything stays on the device. */
class GoalRepository(private val context: Context, private val db: UserDatabase) {
    private val unitKey = stringPreferencesKey("quran_goal_unit")
    private val amountKey = intPreferencesKey("quran_goal_amount")
    private val quranLockKey = booleanPreferencesKey("quran_goal_lock_target")
    private val planKey = stringPreferencesKey("khatm_plan")
    private val confirmedKey = stringSetPreferencesKey("confirmed_days")
    private val handKey = stringPreferencesKey("hand_reading")

    val quranGoal: Flow<QuranGoal> = context.goalStore.data.map { p ->
        QuranGoal(
            unit = p[unitKey]?.let { runCatching { GoalUnit.valueOf(it) }.getOrNull() } ?: QuranGoal.DEFAULT.unit,
            amount = p[amountKey] ?: QuranGoal.DEFAULT.amount,
        )
    }

    /** Whether the Quran goal counts towards the app lock (C30). On by default. */
    val quranGoalIsLockTarget: Flow<Boolean> = context.goalStore.data.map { it[quranLockKey] ?: true }

    suspend fun setQuranGoal(goal: QuranGoal) = context.goalStore.edit {
        it[unitKey] = goal.unit.name
        it[amountKey] = goal.amount.coerceIn(1, 999)
    }

    suspend fun setQuranGoalLockTarget(v: Boolean) = context.goalStore.edit { it[quranLockKey] = v }

    /** Days on which the user confirmed "I read with intention" (PRD 3.1). */
    val confirmedDays: Flow<Set<String>> = context.goalStore.data.map { it[confirmedKey].orEmpty() }

    suspend fun setConfirmed(day: String, v: Boolean) = context.goalStore.edit {
        it[confirmedKey] = it[confirmedKey].orEmpty().let { all -> if (v) all + day else all - day }
    }

    // --- Amal -----------------------------------------------------------

    val activeAmal: Flow<List<AmalEntity>> = db.amal().activeAmal()

    fun amalLogs(day: String): Flow<Map<Long, Int>> =
        db.amal().logsForDay(day).map { logs -> logs.associate { it.amalId to it.count } }

    /** What of each count is for the lock; the same as [amalLogs] unless a number was typed. */
    fun amalForLock(day: String): Flow<Map<Long, Int>> =
        db.amal().logsForDay(day).map { logs -> logs.associate { it.amalId to it.forLock } }

    /** The whole logs of [day] by Amal. */
    fun amalDay(day: String): Flow<Map<Long, AmalLogEntity>> = db.amal().logsForDay(day).map { logs -> logs.associateBy { it.amalId } }

    /** Counts per Amal and day, from [day] on. */
    fun amalLogsSince(day: String): Flow<List<AmalLogEntity>> = db.amal().logsSince(day)

    suspend fun saveAmal(amal: AmalEntity) { db.amal().upsert(amal); endHandOf(amal.id) }
    suspend fun archiveAmal(id: Long) { db.amal().archive(id); endHandOf(id) }
    suspend fun amal(id: Long): AmalEntity? = db.amal().byId(id)

    /** Goals paused on [day]: Amal ids, and [QURAN] for the Quran. */
    fun pausedOn(day: String): Flow<Set<Long>> = db.amal().pausedOn(day).map { it.toSet() }

    fun pausesSince(day: String): Flow<List<PauseDayEntity>> = db.amal().pausesSince(day)

    suspend fun pause(goalId: Long, from: LocalDate, to: LocalDate) {
        db.amal().pause(generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.map { PauseDayEntity(goalId, Day.key(it)) }.toList())
        endHandOf(goalId)
    }

    suspend fun unpause(goalId: Long, from: String = Day.key()) = db.amal().unpause(goalId, from)

    /**
     * Add (or remove, with a negative delta) to today's count. Never goes below zero. Fast taps overlap, so each reads and writes in one step.
     * So many of [delta] as [aside] says are not for the lock. What is taken away otherwise comes off what is for the lock first.
     */
    suspend fun addToAmal(amal: AmalEntity, delta: Int, day: String = Day.key(), aside: Int = 0) = db.withTransaction {
        val cur = db.amal().logFor(amal.id, day) ?: AmalLogEntity(amal.id, day, 0)
        val max = if (amal.kind == AmalKind.CHECK) 1 else Int.MAX_VALUE
        val count = (cur.count.toLong() + delta).coerceIn(0, max.toLong()).toInt()
        db.amal().upsertLog(cur.copy(count = count, aside = (cur.aside.toLong() + aside).coerceIn(0, count.toLong()).toInt()))
    }

    // --- Reading with beads in the hand ---------------------------------

    /** The one reading that runs, also while the app is closed; null when there is none. */
    val handReading: Flow<HandReading?> = context.goalStore.data.map { it[handKey]?.let(::handOf) }.distinctUntilChanged()

    /** False when another one runs already. */
    suspend fun startHand(reading: HandReading): Boolean {
        var started = false
        context.goalStore.edit { p ->
            started = p[handKey]?.let(::handOf) == null
            if (started) p[handKey] = with(reading) { "$amal|${start.wall}|${start.running}|${start.boot}|${start.zone.id}" }
        }
        return started
    }

    suspend fun endHand() { context.goalStore.edit { it.remove(handKey) } }

    /** Whoever changes, pauses or deletes an Amal is no longer reading what was begun. */
    private suspend fun endHandOf(id: Long) { if (handReading.first()?.amal == id) endHand() }

    private fun handOf(text: String): HandReading? = runCatching {
        text.split('|').let { (amal, wall, running, boot, zone) -> HandReading(amal.toLong(), PhoneClock(wall.toLong(), running.toLong(), boot.toInt(), ZoneId.of(zone))) }
    }.getOrNull()

    // --- Reading log ----------------------------------------------------

    fun ayahsReadOn(day: String): Flow<Set<Int>> = db.reading().ayahsReadOn(day).map { it.toSet() }
    fun secondsOn(day: String): Flow<Int> = db.reading().secondsOn(day).map { it ?: 0 }

    suspend fun markAyahsRead(ayahs: Collection<Int>, day: String = Day.key()) {
        if (ayahs.isEmpty()) return
        db.withTransaction {
            db.reading().markRead(ayahs.map { ReadAyahEntity(day, it) })
            addToKhatm(ayahs, day)
        }
    }

    /** Ayahs read on each day, from [day] on. Days without reading are absent. */
    fun ayahsReadSince(day: String): Flow<Map<String, Set<Int>>> =
        db.reading().ayahsReadSince(day).map { rows -> rows.groupBy({ it.day }, { it.ayah }).mapValues { it.value.toSet() } }

    fun secondsSince(day: String): Flow<Map<String, Int>> =
        db.reading().secondsSince(day).map { rows -> rows.associate { it.day to it.seconds } }

    suspend fun addReadingSeconds(seconds: Int, day: String = Day.key()) {
        if (seconds > 0) db.reading().addSeconds(day, seconds)
    }

    val totalAyahs: Flow<Int> = db.reading().totalAyahs()
    val totalSeconds: Flow<Int> = db.reading().totalSeconds()
    val activeDays: Flow<List<String>> = db.reading().activeDays()

    suspend fun saveResult(day: String, done: Int, total: Int) = db.reading().saveResult(DayResultEntity(day, done, total))
    fun resultsSince(day: String): Flow<Map<String, DayResultEntity>> =
        db.reading().resultsSince(day).map { rows -> rows.associateBy { it.day } }

    // --- Khatm ----------------------------------------------------------

    /** The user's plan for the current Khatm; null without one. */
    val khatmPlan: Flow<KhatmPlan?> = context.goalStore.data.map { it[planKey]?.let(PlanText::decode) }

    suspend fun setKhatmPlan(plan: KhatmPlan?) = context.goalStore.edit {
        if (plan == null) it.remove(planKey) else it[planKey] = PlanText.encode(plan)
    }

    /** The current Khatm, or null before anything was read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val khatm: Flow<Khatm?> = db.khatm().latest().flatMapLatest { k ->
        when {
            k == null -> flowOf(null)
            k.completedDay != null -> flowOf(Khatm(k.startedDay, k.completedDay, (0 until KhatmMath.TOTAL_AYAHS).associateWith { "" }))
            else -> db.khatm().ayahs(k.id).map { rows -> Khatm(k.startedDay, null, rows.associate { it.ayah to it.day }) }
        }
    }

    val completedKhatms: Flow<Int> = db.khatm().completedCount()

    /**
     * Begins a new Khatm. An unfinished one is dropped; the daily reading log is not touched.
     * With [position], everything before that ayah counts as already read.
     */
    suspend fun startKhatm(day: String = Day.key(), position: Int = 0) = db.withTransaction {
        db.khatm().clearAyahs()
        db.khatm().deleteUnfinished()
        val id = db.khatm().insert(KhatmEntity(startedDay = day))
        db.khatm().addAyahs((0 until position).map { KhatmAyahEntity(id, it) })
    }

    /** The first reading starts a Khatm by itself; after a finished one, the user starts the next. */
    private suspend fun addToKhatm(ayahs: Collection<Int>, day: String) {
        val dao = db.khatm()
        val current = dao.latestNow() ?: KhatmEntity(startedDay = day).let { it.copy(id = dao.insert(it)) }
        if (current.completedDay != null) return
        dao.addAyahs(ayahs.map { KhatmAyahEntity(current.id, it, day) })
        if (dao.ayahCount(current.id) == KhatmMath.TOTAL_AYAHS) {
            dao.complete(current.id, day)
            dao.clearAyahs()
        }
    }

    companion object {
        /** Stands for the Quran among the goals that can be paused; Amal ids start at 1. */
        const val QURAN = 0L
    }
}
