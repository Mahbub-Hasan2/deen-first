// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.AmalLogEntity
import app.deenfirst.data.db.ReadAyahEntity
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.QuranGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.goalStore: DataStore<Preferences> by preferencesDataStore(name = "goals")

/** Daily Quran goal, Amal and reading log. Everything stays on the device. */
class GoalRepository(private val context: Context, private val db: UserDatabase) {
    private val unitKey = stringPreferencesKey("quran_goal_unit")
    private val amountKey = intPreferencesKey("quran_goal_amount")
    private val quranLockKey = booleanPreferencesKey("quran_goal_lock_target")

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

    // --- Amal -----------------------------------------------------------

    val activeAmal: Flow<List<AmalEntity>> = db.amal().activeAmal()

    fun amalLogs(day: String): Flow<Map<Long, Int>> =
        db.amal().logsForDay(day).map { logs -> logs.associate { it.amalId to it.count } }

    suspend fun saveAmal(amal: AmalEntity) { db.amal().upsert(amal) }
    suspend fun archiveAmal(id: Long) = db.amal().archive(id)

    /** Add (or remove, with a negative delta) to today's count. Never goes below zero. */
    suspend fun addToAmal(amal: AmalEntity, delta: Int, day: String = Day.key()) {
        val cur = db.amal().countFor(amal.id, day) ?: 0
        val max = if (amal.kind == AmalKind.CHECK) 1 else Int.MAX_VALUE
        db.amal().upsertLog(AmalLogEntity(amal.id, day, (cur + delta).coerceIn(0, max)))
    }

    // --- Reading log ----------------------------------------------------

    fun ayahsReadOn(day: String): Flow<Set<Int>> = db.reading().ayahsReadOn(day).map { it.toSet() }
    fun secondsOn(day: String): Flow<Int> = db.reading().secondsOn(day).map { it ?: 0 }

    suspend fun markAyahsRead(ayahs: Collection<Int>, day: String = Day.key()) {
        if (ayahs.isNotEmpty()) db.reading().markRead(ayahs.map { ReadAyahEntity(day, it) })
    }

    suspend fun addReadingSeconds(seconds: Int, day: String = Day.key()) {
        if (seconds > 0) db.reading().addSeconds(day, seconds)
    }
}
