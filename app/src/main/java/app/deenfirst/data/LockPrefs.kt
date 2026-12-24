// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.lockStore: DataStore<Preferences> by preferencesDataStore(name = "lock")

/** The user's own lock rules. Only the user changes them; the app never relaxes them (C23). */
class LockPrefs(private val context: Context) {
    private val enabledKey = booleanPreferencesKey("enabled")
    private val packagesKey = stringSetPreferencesKey("packages")
    private val emergencyKey = longPreferencesKey("emergency_until")

    val settings: Flow<LockSettings> = context.lockStore.data.map {
        LockSettings(it[enabledKey] ?: false, it[packagesKey].orEmpty(), it[emergencyKey] ?: 0)
    }

    suspend fun setEnabled(v: Boolean) = context.lockStore.edit { it[enabledKey] = v }

    suspend fun setChosen(app: String, chosen: Boolean) = context.lockStore.edit {
        it[packagesKey] = it[packagesKey].orEmpty().let { all -> if (chosen) all + app else all - app }
    }

    suspend fun startEmergency(now: Long = System.currentTimeMillis()) =
        context.lockStore.edit { it[emergencyKey] = now + LockRules.EMERGENCY_MILLIS }
}
