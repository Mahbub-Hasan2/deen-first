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
import com.duljah.app.domain.Announcement
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.HijriMethod
import com.duljah.app.domain.HijriMonth
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

internal val Context.settingsStore: DataStore<Preferences> by settingsFile("settings")

/** App settings, stored only on the device (PRD P-3). */
class SettingsRepository(private val context: Context, announced: Flow<Map<HijriMonth, Announcement>> = flowOf(emptyMap())) {
    private val themeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.settingsStore.data.map { prefs ->
        prefs[themeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
    }

    private val onboardedKey = booleanPreferencesKey("onboarded")
    private val vibrateKey = booleanPreferencesKey("count_vibrate")
    private val hijriKey = intPreferencesKey("hijri_offset")
    private val hijriMethodKey = stringPreferencesKey("hijri_method")
    private val hijriStartsKey = stringSetPreferencesKey("hijri_starts")
    private val welcomedKey = stringPreferencesKey("welcomed_day")

    /** Whether the first steps were finished or skipped. */
    val onboarded: Flow<Boolean> = context.settingsStore.data.map { it[onboardedKey] ?: false }
    suspend fun setOnboarded() = context.settingsStore.edit { it[onboardedKey] = true }

    /** A light vibration at every count, a stronger one at 33, 100 and the target. On until the user turns it off. */
    val countVibrate: Flow<Boolean> = context.settingsStore.data.map { it[vibrateKey] ?: true }
    suspend fun setCountVibrate(v: Boolean) = context.settingsStore.edit { it[vibrateKey] = v }

    /** The Hijri calendar of the whole app: the calculation the user chose, what was announced in their country, and their own changes. */
    val hijri: Flow<HijriCalendar> = combine(context.settingsStore.data, announced) { p, a -> readHijri(p).copy(announced = a) }.distinctUntilChanged()

    private fun readHijri(p: Preferences) = HijriCalendar(
        HijriMethod.entries.find { it.name == p[hijriMethodKey] } ?: HijriMethod.UMM_AL_QURA,
        (p[hijriKey] ?: 0).coerceIn(HIJRI_OFFSETS),
        p[hijriStartsKey].orEmpty().mapNotNull { t ->
            runCatching {
                val (year, month) = t.substringBefore('=').split('-').map(String::toInt)
                HijriMonth(year, month.also { require(it in 1..12) }) to LocalDate.parse(t.substringAfter('='))
            }.getOrNull()
        }.toMap(),
    )

    suspend fun setHijriMethod(m: HijriMethod) = context.settingsStore.edit { it[hijriMethodKey] = m.name }

    /** The first day of [month] as announced where the user lives; null to calculate it again. */
    suspend fun setHijriStart(month: HijriMonth, day: LocalDate?) = context.settingsStore.edit { p ->
        p[hijriStartsKey] = readHijri(p).with(month, day).starts.map { (m, d) -> "${m.year}-${m.month}=$d" }.toSet()
    }
    suspend fun setHijriOffset(days: Int) = context.settingsStore.edit { it[hijriKey] = days.coerceIn(HIJRI_OFFSETS) }

    /** The day on which the "welcome back" card was last closed. */
    val welcomedDay: Flow<String> = context.settingsStore.data.map { it[welcomedKey].orEmpty() }
    suspend fun setWelcomed(day: String) = context.settingsStore.edit { it[welcomedKey] = day }

    private val pullShownKey = booleanPreferencesKey("counter_pull_shown")

    /** Whether the handle of the sheet on the tab Amal has shown once that it can be pulled. */
    val pullShown: Flow<Boolean> = context.settingsStore.data.map { it[pullShownKey] ?: false }
    suspend fun setPullShown() = context.settingsStore.edit { it[pullShownKey] = true }

    private val salahKey = booleanPreferencesKey("salah_on_today")

    /** Whether the five prayers can be marked on Today. */
    val salahOnToday: Flow<Boolean> = context.settingsStore.data.map { it[salahKey] ?: true }
    suspend fun setSalahOnToday(v: Boolean) = context.settingsStore.edit { it[salahKey] = v }

    companion object {
        val HIJRI_OFFSETS = -2..2
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[themeKey] = mode.name }
    }
}
