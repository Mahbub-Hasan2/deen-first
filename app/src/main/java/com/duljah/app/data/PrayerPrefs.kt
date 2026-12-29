// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.FastTimes
import com.duljah.app.domain.HighLatitude
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.RegionalProfile
import com.duljah.app.domain.TimeCorrection
import com.duljah.app.domain.Updates
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal val Context.prayerStore: DataStore<Preferences> by settingsFile("prayer")

/** Place and calculation choices for prayer times. Null place until the user gives one. */
data class PrayerChoices(
    val latitude: Double?,
    val longitude: Double?,
    val method: CalculationMethod,
    val asr: AsrRule,
    /** The city the user picked; null for coordinates or a location reading. */
    val placeName: String? = null,
    /** ISO code of the place's country, when known. */
    val country: String? = null,
    /** The place's own clock: times are shown in it, also when the phone is set to another one. */
    val zone: ZoneId = ZoneId.systemDefault(),
    /** Whether [method] and [asr] follow the country because the user has not chosen. */
    val methodIsUsual: Boolean = false,
    val asrIsUsual: Boolean = false,
    val adjustments: Map<Prayer, Int> = emptyMap(),
    /** The user lets the app look, when it is opened, whether the phone is somewhere else now. */
    val followPlace: Boolean = false,
    val highLatitude: HighLatitude = HighLatitude.ANGLE,
    /** Minutes of care that the user chose: Suhoor ends so long before Fajr, Iftar is so long after Maghrib. None unless chosen. */
    val suhoorBefore: Int = 0,
    val iftarAfter: Int = 0,
    /** The user was told that method or Asr rule are not the usual ones here, and wants to keep them. */
    val kept: Boolean = false,
    /** Differences that are published for this country; [usePublished] is the user's choice. */
    val published: List<TimeCorrection> = emptyList(),
    val usePublished: Boolean = true,
) {
    /** The usual settings of the country, when the user's own differ and nothing was said about it yet. */
    val worthAsking: RegionalProfile? get() = RegionalProfile.of(country)?.takeIf { !kept && toSettings() != null && (it.method != method || it.asr != asr) }

    /** Whether everything is as the app sets it for the country. */
    val isUsual: Boolean get() = method == RegionalProfile.methodIn(country) && asr == RegionalProfile.asrIn(country) &&
        adjustments.none { it.value != 0 } && highLatitude == HighLatitude.ANGLE

    fun toSettings(): PrayerSettings? =
        if (latitude != null && longitude != null) PrayerSettings(latitude, longitude, method, asr, adjustments, zone, highLatitude, if (usePublished) published else emptyList()) else null

    /** The end of Suhoor and the time of Iftar on [date], or null without a place or where the sun does not set. */
    fun fastOn(date: LocalDate): FastTimes? = toSettings()?.let { PrayerTimes.on(date, it) }?.let { FastTimes.of(it, suhoorBefore, iftarAfter) }
}

/** A place for prayer times. [country] and [zone] are null when unknown. [here]: read from the phone, not chosen. */
data class Place(val latitude: Double, val longitude: Double, val name: String?, val country: String?, val zone: String?, val here: Boolean = false)

class PrayerPrefs(private val context: Context, updates: Flow<Updates> = flowOf(Updates.NONE)) {
    private val latKey = floatPreferencesKey("latitude")
    private val lonKey = floatPreferencesKey("longitude")
    private val methodKey = stringPreferencesKey("method")
    private val asrKey = stringPreferencesKey("asr")
    private val placeKey = stringPreferencesKey("place_name")
    private val countryKey = stringPreferencesKey("place_country")
    private val zoneKey = stringPreferencesKey("place_zone")
    private val followKey = booleanPreferencesKey("follow_place")
    private val followedKey = longPreferencesKey("followed_at")
    private val adjustKey = stringPreferencesKey("adjustments")
    private val highKey = stringPreferencesKey("high_latitude")
    private val suhoorKey = intPreferencesKey("suhoor_before")
    private val iftarKey = intPreferencesKey("iftar_after")
    private val publishedKey = booleanPreferencesKey("use_published")
    private val keptKey = stringPreferencesKey("kept_choice")

    val choices: Flow<PrayerChoices> = combine(context.prayerStore.data, updates) { p, u ->
        // A place far from every known one has no country; then the phone's country is no answer either.
        val country = (if (p[latKey] == null) null else p[countryKey]).let { if (it == null) phoneCountry() else it.ifEmpty { null } }
        val method = p[methodKey]?.let { n -> CalculationMethod.entries.find { it.name == n } }
        val asr = p[asrKey]?.let { n -> AsrRule.entries.find { it.name == n } }
        PrayerChoices(
            latitude = p[latKey]?.toDouble()?.takeIf { it in -90.0..90.0 },
            longitude = p[lonKey]?.toDouble()?.takeIf { it in -180.0..180.0 },
            method = method ?: RegionalProfile.methodIn(country),
            asr = asr ?: RegionalProfile.asrIn(country),
            country = country,
            zone = zoneOf(p[zoneKey]) ?: ZoneId.systemDefault(),
            methodIsUsual = method == null,
            asrIsUsual = asr == null,
            placeName = p[placeKey]?.takeIf { it.isNotEmpty() },
            followPlace = p[followKey] ?: false,
            highLatitude = HighLatitude.entries.find { it.name == p[highKey] } ?: HighLatitude.ANGLE,
            suhoorBefore = (p[suhoorKey] ?: 0).coerceIn(FastTimes.CARE),
            iftarAfter = (p[iftarKey] ?: 0).coerceIn(FastTimes.CARE),
            published = u.timesIn(country),
            usePublished = p[publishedKey] ?: true,
            kept = p[keptKey] == choice(country, method ?: RegionalProfile.methodIn(country), asr ?: RegionalProfile.asrIn(country)),
            adjustments = p[adjustKey].orEmpty().split(',').mapNotNull { t ->
                val prayer = Prayer.entries.find { it.name == t.substringBefore('=') }
                val minutes = t.substringAfter('=', "").toIntOrNull()?.coerceIn(ADJUST)
                if (prayer != null && minutes != null) prayer to minutes else null
            }.toMap(),
        )
    }

    /** Kept to two decimals (about 1 km): enough for prayer times, and no exact address is stored. */
    suspend fun setPlace(place: Place) = context.prayerStore.edit {
        it[latKey] = (place.latitude * 100).roundToInt() / 100f
        it[lonKey] = (place.longitude * 100).roundToInt() / 100f
        it[placeKey] = place.name.orEmpty()
        it[countryKey] = place.country.orEmpty()
        it[zoneKey] = place.zone.orEmpty()
        // A place the user chose stays until they change it.
        if (!place.here) it.remove(followKey)
    }

    suspend fun setFollowPlace(on: Boolean) = context.prayerStore.edit { it[followKey] = on }

    /** True at most once an hour, also when the app was closed in between; [always] when the user has just asked. */
    suspend fun mayLookForPlace(now: Long, always: Boolean = false): Boolean {
        var may = false
        context.prayerStore.edit {
            val last = it[followedKey]
            may = always || last == null || now < last || now - last >= 60 * 60_000L
            if (may) it[followedKey] = now
        }
        return may
    }

    /** Gives a place saved by an older version its country and time zone. */
    suspend fun completePlace(find: suspend (Double, Double) -> Place) {
        val p = context.prayerStore.data.first()
        val lat = p[latKey] ?: return
        val lon = p[lonKey] ?: return
        if (p[zoneKey] != null) return
        val place = find(lat.toDouble(), lon.toDouble())
        context.prayerStore.edit {
            if (it[latKey] == lat && it[lonKey] == lon && it[zoneKey] == null) {
                it[countryKey] = place.country.orEmpty()
                it[zoneKey] = place.zone.orEmpty()
            }
        }
    }

    suspend fun setAdjustments(all: Map<Prayer, Int>) = context.prayerStore.edit {
        it[adjustKey] = all.filterValues { m -> m != 0 }.entries.joinToString(",") { (p, m) -> "${p.name}=$m" }
    }

    /** Null: follow the country again. */
    suspend fun setMethod(m: CalculationMethod?) = context.prayerStore.edit { if (m == null) it.remove(methodKey) else it[methodKey] = m.name }
    suspend fun setUsePublished(on: Boolean) = context.prayerStore.edit { it[publishedKey] = on }
    suspend fun setHighLatitude(h: HighLatitude) = context.prayerStore.edit { it[highKey] = h.name }
    suspend fun setSuhoorBefore(minutes: Int) = context.prayerStore.edit { it[suhoorKey] = minutes.coerceIn(FastTimes.CARE) }
    suspend fun setIftarAfter(minutes: Int) = context.prayerStore.edit { it[iftarKey] = minutes.coerceIn(FastTimes.CARE) }
    /** Null: follow the country again. */
    suspend fun setAsr(a: AsrRule?) = context.prayerStore.edit { if (a == null) it.remove(asrKey) else it[asrKey] = a.name }

    /** Method and Asr rule follow the country again; own minutes stay. */
    suspend fun followCountry() = context.prayerStore.edit { it.remove(methodKey); it.remove(asrKey) }

    /** Holds for this country and these choices only: elsewhere the app may ask again. */
    suspend fun keepChoice(c: PrayerChoices) = context.prayerStore.edit { it[keptKey] = choice(c.country, c.method, c.asr) }

    /** Back to what is usual in the country, without own minutes. The place and the minutes of care for Ramadan stay. */
    suspend fun restoreUsual() = context.prayerStore.edit { p -> listOf(methodKey, asrKey, adjustKey, highKey).forEach { p.remove(it) } }

    companion object {
        val ADJUST = -60..60

        private fun choice(country: String?, m: CalculationMethod, a: AsrRule) = "$country/${m.name}/${a.name}"

        /** Null for an empty name, or one that this phone's older time-zone data does not know. */
        private fun zoneOf(id: String?): ZoneId? = id?.takeIf { it.isNotEmpty() }?.let { runCatching { ZoneId.of(it) }.getOrNull() }

        /** The country of the phone's time zone, used until a place is chosen. */
        private fun phoneCountry(): String? =
            runCatching { android.icu.util.TimeZone.getRegion(ZoneId.systemDefault().id) }.getOrNull()?.takeIf { it.length == 2 }
    }
}
