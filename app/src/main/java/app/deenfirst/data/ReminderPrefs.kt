// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.deenfirst.domain.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.reminderStore: DataStore<Preferences> by preferencesDataStore(name = "reminders")

class ReminderPrefs(private val context: Context) {
    private val quranOn = booleanPreferencesKey("quran_on")
    private val quranMinute = intPreferencesKey("quran_minute")
    private val amalOn = booleanPreferencesKey("amal_on")
    private val amalMinute = intPreferencesKey("amal_minute")
    private val prayersOn = booleanPreferencesKey("prayers_on")

    val settings: Flow<ReminderSettings> = context.reminderStore.data.map { p ->
        val d = ReminderSettings()
        ReminderSettings(
            quranOn = p[quranOn] ?: d.quranOn,
            quranMinute = (p[quranMinute] ?: d.quranMinute).coerceIn(0, 1439),
            amalOn = p[amalOn] ?: d.amalOn,
            amalMinute = (p[amalMinute] ?: d.amalMinute).coerceIn(0, 1439),
            prayersOn = p[prayersOn] ?: d.prayersOn,
        )
    }

    suspend fun set(s: ReminderSettings) = context.reminderStore.edit {
        it[quranOn] = s.quranOn
        it[quranMinute] = s.quranMinute
        it[amalOn] = s.amalOn
        it[amalMinute] = s.amalMinute
        it[prayersOn] = s.prayersOn
    }
}
