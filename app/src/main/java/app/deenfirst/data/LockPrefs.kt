// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.deenfirst.domain.FocusTime
import app.deenfirst.domain.LockMode
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LoosenDelay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

internal val Context.lockStore: DataStore<Preferences> by preferencesDataStore(name = "lock")

/** A change the user asked for that takes effect later (C40). */
data class PendingChange(val change: Change, val at: Long)

/**
 * The user's own lock rules. The app never relaxes them (C23). Screens change them through [RuleChanges],
 * which makes softer rules wait.
 */
class LockPrefs(private val context: Context) {
    private val enabledKey = booleanPreferencesKey("enabled")
    private val packagesKey = stringSetPreferencesKey("packages")
    private val modeKey = stringPreferencesKey("lock_mode")
    private val delayKey = stringPreferencesKey("loosen_delay")
    private val countKey = intPreferencesKey("emergency_count")
    private val minutesKey = intPreferencesKey("emergency_minutes")
    private val emergencyKey = longPreferencesKey("emergency_until")
    private val passAppKey = stringPreferencesKey("pass_app")
    private val passUntilKey = longPreferencesKey("pass_until")
    private val limitsKey = stringSetPreferencesKey("limits")
    private val focusKey = stringSetPreferencesKey("focus")
    private val pauseFirstKey = booleanPreferencesKey("pause_first")
    private val prayerFocusKey = intPreferencesKey("prayer_focus")
    private val pendingKey = stringPreferencesKey("pending")

    val settings: Flow<LockSettings> = context.lockStore.data.map { p ->
        val d = LockSettings()
        LockSettings(
            enabled = p[enabledKey] ?: false,
            packages = p[packagesKey].orEmpty(),
            mode = p[modeKey]?.let { n -> LockMode.entries.find { it.name == n } } ?: d.mode,
            delay = p[delayKey]?.let { n -> LoosenDelay.entries.find { it.name == n } } ?: d.delay,
            emergencyCount = (p[countKey] ?: d.emergencyCount).coerceIn(EMERGENCY_COUNTS),
            emergencyMinutes = (p[minutesKey] ?: d.emergencyMinutes).coerceIn(EMERGENCY_MINUTES),
            emergencyUntil = p[emergencyKey] ?: 0,
            passApp = p[passAppKey],
            passUntil = p[passUntilKey] ?: 0,
            limits = p[limitsKey].orEmpty().mapNotNull { t ->
                t.substringAfterLast('=').toIntOrNull()?.takeIf { it in LIMIT_MINUTES }?.let { t.substringBeforeLast('=') to it }
            }.toMap(),
            focus = p[focusKey].orEmpty().mapNotNull(::focusOf).sortedBy { it.start },
            pauseFirst = p[pauseFirstKey] ?: false,
            prayerFocus = (p[prayerFocusKey] ?: 0).coerceIn(PRAYER_FOCUS_MINUTES),
        )
    }

    suspend fun setEnabled(v: Boolean) = context.lockStore.edit { it[enabledKey] = v }

    suspend fun setChosen(app: String, chosen: Boolean) = context.lockStore.edit {
        it[packagesKey] = it[packagesKey].orEmpty().let { all -> if (chosen) all + app else all - app }
    }

    suspend fun setMode(m: LockMode) = context.lockStore.edit { it[modeKey] = m.name }
    suspend fun setDelay(d: LoosenDelay) = context.lockStore.edit { it[delayKey] = d.name }
    suspend fun setEmergencyCount(n: Int) = context.lockStore.edit { it[countKey] = n.coerceIn(EMERGENCY_COUNTS) }
    suspend fun setEmergencyMinutes(n: Int) = context.lockStore.edit { it[minutesKey] = n.coerceIn(EMERGENCY_MINUTES) }

    suspend fun setLimit(app: String, minutes: Int?) = context.lockStore.edit {
        val others = it[limitsKey].orEmpty().filterNot { t -> t.substringBeforeLast('=') == app }.toSet()
        it[limitsKey] = if (minutes == null) others else others + "$app=$minutes"
    }

    suspend fun setFocus(all: List<FocusTime>) = context.lockStore.edit { it[focusKey] = all.map(::focusText).toSet() }

    suspend fun setPauseFirst(v: Boolean) = context.lockStore.edit { it[pauseFirstKey] = v }
    suspend fun setPrayerFocus(minutes: Int) = context.lockStore.edit { it[prayerFocusKey] = minutes.coerceIn(PRAYER_FOCUS_MINUTES) }

    suspend fun startEmergency(now: Long = System.currentTimeMillis()) {
        val minutes = settings.first().emergencyMinutes
        context.lockStore.edit { it[emergencyKey] = now + minutes * 60_000L }
    }

    suspend fun startPass(app: String, now: Long = System.currentTimeMillis()) = context.lockStore.edit {
        it[passAppKey] = app
        it[passUntilKey] = now + LockRules.PASS_MILLIS
    }

    val pending: Flow<List<PendingChange>> = context.lockStore.data.map { p ->
        runCatching {
            val a = JSONArray(p[pendingKey] ?: "[]")
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                PendingChange(Change(ChangeKind.valueOf(o.getString("kind")), o.getString("key"), o.getString("value")), o.getLong("at"))
            }.sortedBy { it.at }
        }.getOrDefault(emptyList())
    }

    suspend fun setPending(all: List<PendingChange>) = context.lockStore.edit { p ->
        p[pendingKey] = JSONArray(all.map { JSONObject().put("kind", it.change.kind.name).put("key", it.change.key).put("value", it.change.value).put("at", it.at) }).toString()
    }

    companion object {
        val EMERGENCY_COUNTS = 0..10
        val EMERGENCY_MINUTES = 1..30
        val LIMIT_MINUTES = 1..1439
        val PRAYER_FOCUS_MINUTES = 0..60

        fun focusText(f: FocusTime): String = "${f.start}-${f.end}-${daysText(f.days)}"
        fun focusOf(text: String): FocusTime? = runCatching {
            val (start, end, days) = text.split('-')
            FocusTime(start.toInt(), end.toInt(), daysOf(days))
                .takeIf { it.start in 0..1439 && it.end in 0..1439 && it.start != it.end && it.days.isNotEmpty() }
        }.getOrNull()
    }
}
