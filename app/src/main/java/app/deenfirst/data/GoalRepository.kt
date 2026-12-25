// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.AmalLogEntity
import app.deenfirst.data.db.KhatmAyahEntity
import app.deenfirst.data.db.KhatmEntity
import app.deenfirst.data.db.DayResultEntity
import app.deenfirst.data.db.PauseDayEntity
import app.deenfirst.data.db.ReadAyahEntity
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.Khatm
import app.deenfirst.domain.KhatmMath
import app.deenfirst.domain.KhatmPlan
import app.deenfirst.domain.QuranGoal
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal val Context.goalStore: DataStore<Preferences> by preferencesDataStore(name = "goals")

/** Daily Quran goal, Amal and reading log. Everything stays on the device. */
class GoalRepository(private val context: Context, private val db: UserDatabase) {
    private val unitKey = stringPreferencesKey("quran_goal_unit")
    private val amountKey = intPreferencesKey("quran_goal_amount")
    private val quranLockKey = booleanPreferencesKey("quran_goal_lock_target")
    private val planKey = stringPreferencesKey("khatm_plan")
    private val confirmedKey = stringSetPreferencesKey("confirmed_days")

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

    /** Counts per Amal and day, from [day] on. */
    fun amalLogsSince(day: String): Flow<List<AmalLogEntity>> = db.amal().logsSince(day)

    suspend fun saveAmal(amal: AmalEntity) { db.amal().upsert(amal) }
    suspend fun archiveAmal(id: Long) = db.amal().archive(id)
    suspend fun amal(id: Long): AmalEntity? = db.amal().byId(id)

    /** Goals paused on [day]: Amal ids, and [QURAN] for the Quran. */
    fun pausedOn(day: String): Flow<Set<Long>> = db.amal().pausedOn(day).map { it.toSet() }

    fun pausesSince(day: String): Flow<List<PauseDayEntity>> = db.amal().pausesSince(day)

    suspend fun pause(goalId: Long, from: LocalDate, to: LocalDate) = db.amal().pause(
        generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }.map { PauseDayEntity(goalId, Day.key(it)) }.toList(),
    )

    suspend fun unpause(goalId: Long, from: String = Day.key()) = db.amal().unpause(goalId, from)

    /** Add (or remove, with a negative delta) to today's count. Never goes below zero. Fast taps overlap, so each reads and writes in one step. */
    suspend fun addToAmal(amal: AmalEntity, delta: Int, day: String = Day.key()) = db.withTransaction {
        val cur = db.amal().countFor(amal.id, day) ?: 0
        val max = if (amal.kind == AmalKind.CHECK) 1 else Int.MAX_VALUE
        db.amal().upsertLog(AmalLogEntity(amal.id, day, (cur + delta).coerceIn(0, max)))
    }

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
