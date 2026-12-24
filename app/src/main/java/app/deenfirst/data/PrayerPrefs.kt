// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.deenfirst.domain.AsrRule
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.PrayerSettings
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.prayerStore: DataStore<Preferences> by preferencesDataStore(name = "prayer")

/** Place and calculation choices for prayer times. Null place until the user gives one. */
data class PrayerChoices(val latitude: Double?, val longitude: Double?, val method: CalculationMethod, val asr: AsrRule) {
    fun toSettings(): PrayerSettings? =
        if (latitude != null && longitude != null) PrayerSettings(latitude, longitude, method, asr) else null
}

class PrayerPrefs(private val context: Context) {
    private val latKey = floatPreferencesKey("latitude")
    private val lonKey = floatPreferencesKey("longitude")
    private val methodKey = stringPreferencesKey("method")
    private val asrKey = stringPreferencesKey("asr")

    val choices: Flow<PrayerChoices> = context.prayerStore.data.map { p ->
        val southAsia = ZoneId.systemDefault().id in SOUTH_ASIA
        PrayerChoices(
            latitude = p[latKey]?.toDouble()?.takeIf { it in -90.0..90.0 },
            longitude = p[lonKey]?.toDouble()?.takeIf { it in -180.0..180.0 },
            method = p[methodKey]?.let { n -> CalculationMethod.entries.find { it.name == n } }
                ?: if (southAsia) CalculationMethod.KARACHI else CalculationMethod.MWL,
            asr = p[asrKey]?.let { n -> AsrRule.entries.find { it.name == n } }
                ?: if (southAsia) AsrRule.HANAFI else AsrRule.STANDARD,
        )
    }

    /** Kept to two decimals (about 1 km): enough for prayer times, and no exact address is stored. */
    suspend fun setPlace(latitude: Double, longitude: Double) = context.prayerStore.edit {
        it[latKey] = (latitude * 100).roundToInt() / 100f
        it[lonKey] = (longitude * 100).roundToInt() / 100f
    }

    suspend fun setMethod(m: CalculationMethod) = context.prayerStore.edit { it[methodKey] = m.name }
    suspend fun setAsr(a: AsrRule) = context.prayerStore.edit { it[asrKey] = a.name }

    private companion object {
        /** Starting point only, shown to the user and changeable. */
        val SOUTH_ASIA = setOf("Asia/Dhaka", "Asia/Dacca", "Asia/Kolkata", "Asia/Calcutta", "Asia/Karachi", "Asia/Kabul")
    }
}
