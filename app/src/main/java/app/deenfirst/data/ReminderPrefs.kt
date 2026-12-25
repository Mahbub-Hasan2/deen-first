// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.reminderStore: DataStore<Preferences> by preferencesDataStore(name = "reminders")

class ReminderPrefs(private val context: Context) {
    private val quranOn = booleanPreferencesKey("quran_on")
    private val quranMinute = intPreferencesKey("quran_minute")
    private val amalOn = booleanPreferencesKey("amal_on")
    private val amalMinute = intPreferencesKey("amal_minute")
    private val khatmOn = booleanPreferencesKey("khatm_on")
    private val khatmMinute = intPreferencesKey("khatm_minute")
    private val prayersOn = booleanPreferencesKey("prayers_on")
    private val prayersBefore = intPreferencesKey("prayers_before")
    private val prayersMuted = stringSetPreferencesKey("prayers_muted")

    private val quietOn = booleanPreferencesKey("quiet_on")
    private val quietFrom = intPreferencesKey("quiet_from")
    private val quietTo = intPreferencesKey("quiet_to")

    val settings: Flow<ReminderSettings> = context.reminderStore.data.map { p ->
        val d = ReminderSettings()
        ReminderSettings(
            quranOn = p[quranOn] ?: d.quranOn,
            quranMinute = (p[quranMinute] ?: d.quranMinute).coerceIn(0, 1439),
            amalOn = p[amalOn] ?: d.amalOn,
            amalMinute = (p[amalMinute] ?: d.amalMinute).coerceIn(0, 1439),
            khatmOn = p[khatmOn] ?: d.khatmOn,
            khatmMinute = (p[khatmMinute] ?: d.khatmMinute).coerceIn(0, 1439),
            prayersOn = p[prayersOn] ?: d.prayersOn,
            mutedPrayers = p[prayersMuted].orEmpty().mapNotNull { n -> Prayer.entries.find { it.name == n } }.toSet(),
            prayersBefore = (p[prayersBefore] ?: d.prayersBefore).coerceIn(0, 60),
            quietOn = p[quietOn] ?: d.quietOn,
            quietFrom = (p[quietFrom] ?: d.quietFrom).coerceIn(0, 1439),
            quietTo = (p[quietTo] ?: d.quietTo).coerceIn(0, 1439),
        )
    }

    suspend fun set(s: ReminderSettings) = context.reminderStore.edit {
        it[quranOn] = s.quranOn
        it[quranMinute] = s.quranMinute
        it[amalOn] = s.amalOn
        it[amalMinute] = s.amalMinute
        it[khatmOn] = s.khatmOn
        it[khatmMinute] = s.khatmMinute
        it[prayersOn] = s.prayersOn
        it[prayersBefore] = s.prayersBefore
        it[quietOn] = s.quietOn
        it[quietFrom] = s.quietFrom
        it[quietTo] = s.quietTo
        it[prayersMuted] = s.mutedPrayers.map { p -> p.name }.toSet()
    }
}
