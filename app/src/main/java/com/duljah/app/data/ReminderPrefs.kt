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
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.reminderStore: DataStore<Preferences> by settingsFile("reminders")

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

    private val sunriseOn = booleanPreferencesKey("sunrise_on")
    private val suhoorOn = booleanPreferencesKey("suhoor_on")
    private val suhoorLead = intPreferencesKey("suhoor_lead")
    private val iftarOn = booleanPreferencesKey("iftar_on")
    private val ramadanOn = booleanPreferencesKey("ramadan_on")

    private val quietOn = booleanPreferencesKey("quiet_on")
    private val quietFrom = intPreferencesKey("quiet_from")
    private val quietTo = intPreferencesKey("quiet_to")

    private val adhanOn = booleanPreferencesKey("adhan_on")
    private val adhanFile = stringPreferencesKey("adhan_file")
    private val adhanFajr = stringPreferencesKey("adhan_fajr")
    private val adhanVolume = intPreferencesKey("adhan_volume")
    private val adhanFajrSilent = booleanPreferencesKey("adhan_fajr_silent")

    val settings: Flow<ReminderSettings> = context.reminderStore.data.map(::read)

    private fun read(p: Preferences): ReminderSettings {
        val d = ReminderSettings()
        return ReminderSettings(
            quranOn = p[quranOn] ?: d.quranOn,
            quranMinute = (p[quranMinute] ?: d.quranMinute).coerceIn(0, 1439),
            amalOn = p[amalOn] ?: d.amalOn,
            amalMinute = (p[amalMinute] ?: d.amalMinute).coerceIn(0, 1439),
            khatmOn = p[khatmOn] ?: d.khatmOn,
            khatmMinute = (p[khatmMinute] ?: d.khatmMinute).coerceIn(0, 1439),
            prayersOn = p[prayersOn] ?: d.prayersOn,
            mutedPrayers = p[prayersMuted].orEmpty().mapNotNull { n -> Prayer.entries.find { it.name == n } }.toSet(),
            prayersBefore = (p[prayersBefore] ?: d.prayersBefore).coerceIn(0, 60),
            sunriseOn = p[sunriseOn] ?: d.sunriseOn,
            suhoorOn = p[suhoorOn] ?: d.suhoorOn,
            suhoorLead = (p[suhoorLead] ?: d.suhoorLead).coerceIn(5, 120),
            iftarOn = p[iftarOn] ?: d.iftarOn,
            ramadanOn = p[ramadanOn] ?: d.ramadanOn,
            quietOn = p[quietOn] ?: d.quietOn,
            quietFrom = (p[quietFrom] ?: d.quietFrom).coerceIn(0, 1439),
            quietTo = (p[quietTo] ?: d.quietTo).coerceIn(0, 1439),
            adhanOn = p[adhanOn] ?: d.adhanOn,
            adhanFile = p[adhanFile],
            adhanFajr = p[adhanFajr],
            adhanVolume = (p[adhanVolume] ?: d.adhanVolume).coerceIn(5, 100),
            adhanFajrSilent = p[adhanFajrSilent] ?: d.adhanFajrSilent,
        )
    }

    suspend fun set(s: ReminderSettings) = change { s }

    /** Changes what is saved now, so that two changes shortly after each other cannot undo one another. */
    suspend fun change(change: (ReminderSettings) -> ReminderSettings) = context.reminderStore.edit {
        val s = change(read(it))
        it[quranOn] = s.quranOn
        it[quranMinute] = s.quranMinute
        it[amalOn] = s.amalOn
        it[amalMinute] = s.amalMinute
        it[khatmOn] = s.khatmOn
        it[khatmMinute] = s.khatmMinute
        it[prayersOn] = s.prayersOn
        it[prayersBefore] = s.prayersBefore
        it[sunriseOn] = s.sunriseOn
        it[suhoorOn] = s.suhoorOn
        it[suhoorLead] = s.suhoorLead
        it[iftarOn] = s.iftarOn
        it[ramadanOn] = s.ramadanOn
        it[quietOn] = s.quietOn
        it[quietFrom] = s.quietFrom
        it[quietTo] = s.quietTo
        it[adhanOn] = s.adhanOn
        if (s.adhanFile == null) it.remove(adhanFile) else it[adhanFile] = s.adhanFile
        if (s.adhanFajr == null) it.remove(adhanFajr) else it[adhanFajr] = s.adhanFajr
        it[adhanVolume] = s.adhanVolume
        it[adhanFajrSilent] = s.adhanFajrSilent
        it[prayersMuted] = s.mutedPrayers.map { p -> p.name }.toSet()
    }
}
