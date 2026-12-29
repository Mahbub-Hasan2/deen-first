// SPDX-License-Identifier: GPL-3.0-or-later
// Prayer times from the Adhan library (MIT), with the user's own choices.
package com.duljah.app.domain

import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import com.batoulapps.adhan2.CalculationMethod as AdhanMethod
import com.batoulapps.adhan2.PrayerTimes as AdhanTimes

enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/**
 * Published conventions. The user chooses; the app does not say which one is right.
 * Those that the Adhan library does not have are given by the angles their authority uses.
 */
enum class CalculationMethod(
    internal val parameters: CalculationParameters,
    /** Maghrib when the sun is so far below the horizon; null where it is at sunset. */
    val maghribAngle: Double? = null,
) {
    KARACHI(AdhanMethod.KARACHI.parameters),
    MWL(AdhanMethod.MUSLIM_WORLD_LEAGUE.parameters),
    EGYPT(AdhanMethod.EGYPTIAN.parameters),
    MAKKAH(AdhanMethod.UMM_AL_QURA.parameters),
    ISNA(AdhanMethod.NORTH_AMERICA.parameters),
    MOONSIGHTING(AdhanMethod.MOON_SIGHTING_COMMITTEE.parameters),
    DUBAI(AdhanMethod.DUBAI.parameters),
    KUWAIT(AdhanMethod.KUWAIT.parameters),
    QATAR(AdhanMethod.QATAR.parameters),
    JORDAN(angles(18.0, 18.0, PrayerAdjustments(maghrib = 5))),
    TURKEY(AdhanMethod.TURKEY.parameters),
    MOROCCO(angles(19.0, 17.0, PrayerAdjustments(sunrise = -3, dhuhr = 5, maghrib = 5))),
    ALGERIA(angles(18.0, 17.0)),
    TUNISIA(angles(18.0, 18.0)),
    SINGAPORE(AdhanMethod.SINGAPORE.parameters),
    // Fitted to all days of 2026 as published by JAKIM and Kemenag, who round up; Kemenag also adds two minutes of care.
    // The times are never before the published ones and at most a minute after; sunrise is the other way round.
    MALAYSIA(angles(18.0, 18.0, PrayerAdjustments(fajr = 1, sunrise = -1, dhuhr = 2, asr = 1, maghrib = 1, isha = 1))),
    INDONESIA(angles(20.0, 18.0, PrayerAdjustments(fajr = 3, sunrise = -4, dhuhr = 4, asr = 3, maghrib = 4, isha = 3))),
    RUSSIA(angles(16.0, 15.0)),
    FRANCE(angles(12.0, 12.0)),
    TEHRAN(angles(17.7, 14.0), 4.5),
    JAFARI(angles(16.0, 14.0), 4.0),
    ;

    /** What the method is made of, so that the app can say it. */
    val fajrAngle: Double get() = parameters.fajrAngle
    val ishaAngle: Double get() = parameters.ishaAngle
    /** Minutes from Maghrib to Isha, or 0 when Isha goes by the angle. */
    val ishaMinutes: Int get() = parameters.ishaInterval
    /** Minutes that belong to the method itself; the user's own come on top. */
    val fixedMinutes: Map<Prayer, Int> get() = with(parameters.methodAdjustments) {
        mapOf(Prayer.FAJR to fajr, Prayer.SUNRISE to sunrise, Prayer.DHUHR to dhuhr, Prayer.ASR to asr, Prayer.MAGHRIB to maghrib, Prayer.ISHA to isha).filterValues { it != 0 }
    }
}

private fun angles(fajr: Double, isha: Double, minutes: PrayerAdjustments = PrayerAdjustments()) =
    CalculationParameters(fajrAngle = fajr, ishaAngle = isha, methodAdjustments = minutes)

/** Asr when an object's shadow is as long as the object (standard) or twice as long (Hanafi), plus its noon shadow. */
enum class AsrRule { STANDARD, HANAFI }

/** How the night is shared out where twilight lasts very long. No rule is said to be the right one; the first is the app's usual one. */
enum class HighLatitude(internal val rule: HighLatitudeRule) {
    ANGLE(HighLatitudeRule.TWILIGHT_ANGLE), MIDDLE(HighLatitudeRule.MIDDLE_OF_THE_NIGHT), SEVENTH(HighLatitudeRule.SEVENTH_OF_THE_NIGHT);

    companion object {
        /** From here on the rule can change the times of a summer night. The Moonsighting Committee has its own rule. */
        fun matters(latitude: Double?, method: CalculationMethod): Boolean =
            latitude != null && Math.abs(latitude) >= 45 && method != CalculationMethod.MOONSIGHTING
    }
}

data class PrayerSettings(
    val latitude: Double,
    val longitude: Double,
    val method: CalculationMethod,
    val asr: AsrRule,
    /** The user's own correction in minutes, e.g. to match the local mosque. */
    val adjustments: Map<Prayer, Int> = emptyMap(),
    /** The clock of the place; it decides which day a date means near the date line. */
    val zone: ZoneId? = null,
    val highLatitude: HighLatitude = HighLatitude.ANGLE,
    /** Known differences of the published times in this country. The user's own minutes for a prayer replace them. */
    val published: List<TimeCorrection> = emptyList(),
) {
    /** The plain calculation, without the user's own minutes and published differences, so that both can be shown. */
    val calculated: PrayerSettings get() = copy(adjustments = emptyMap(), published = emptyList())

    /** The published difference that holds on [date] for this method. */
    fun correction(date: LocalDate): TimeCorrection? = published.lastOrNull { it.method == method && date in it.from..it.to }
}

object PrayerTimes {
    /** Times of one day, or null where the sun does not rise or set that day (near the poles). */
    fun on(date: LocalDate, s: PrayerSettings): Map<Prayer, Instant>? {
        val times = calculate(date, s) ?: return null
        // The library counts days by longitude. Samoa, Tonga and a part of Kiribati are a day ahead of that.
        val day = s.zone?.let { times.getValue(Prayer.DHUHR).atZone(it).toLocalDate() } ?: date
        return if (day == date) times else calculate(date.plusDays(ChronoUnit.DAYS.between(day, date)), s)
    }

    private fun calculate(date: LocalDate, s: PrayerSettings): Map<Prayer, Instant>? {
        // The Umm al-Qura calendar has Isha two hours after Maghrib in Ramadan instead of an hour and a half.
        val ramadan = if (s.method == CalculationMethod.MAKKAH && Hijri.ummAlQura(date)?.month == Hijri.RAMADAN) 30 else 0
        val published = s.correction(date)?.minutes.orEmpty()
        fun minutes(p: Prayer) = (s.adjustments[p]?.takeIf { it != 0 } ?: published[p] ?: 0) + (if (p == Prayer.ISHA) ramadan else 0)
        val parameters = s.method.parameters.copy(
            madhab = if (s.asr == AsrRule.HANAFI) Madhab.HANAFI else Madhab.SHAFI,
            highLatitudeRule = s.highLatitude.rule,
            prayerAdjustments = PrayerAdjustments(
                fajr = minutes(Prayer.FAJR), sunrise = minutes(Prayer.SUNRISE), dhuhr = minutes(Prayer.DHUHR),
                asr = minutes(Prayer.ASR), maghrib = minutes(Prayer.MAGHRIB), isha = minutes(Prayer.ISHA),
            ),
        )
        fun times(p: CalculationParameters) = AdhanTimes(Coordinates(s.latitude, s.longitude), DateComponents(date.year, date.monthValue, date.dayOfMonth), p)
        val t: AdhanTimes
        val maghrib: kotlin.time.Instant
        try {
            t = times(parameters)
            // The library has Maghrib at sunset only. An angle after sunset is what it calculates for Isha.
            maghrib = s.method.maghribAngle?.let {
                times(parameters.copy(ishaAngle = it, prayerAdjustments = PrayerAdjustments(isha = minutes(Prayer.MAGHRIB)))).isha
            } ?: t.maghrib
        } catch (_: IllegalStateException) {
            return null
        }
        return mapOf(
            Prayer.FAJR to t.fajr, Prayer.SUNRISE to t.sunrise, Prayer.DHUHR to t.dhuhr,
            Prayer.ASR to t.asr, Prayer.MAGHRIB to maghrib, Prayer.ISHA to t.isha,
        ).mapValues { Instant.ofEpochMilli(it.value.toEpochMilliseconds()) }
    }
}

/** The prayers that begin on the day of [now] and the days beside it, in order; sunrise is not one. */
fun prayersAround(now: Instant, zone: ZoneId, s: PrayerSettings): List<Pair<Prayer, Instant>> {
    val today = now.atZone(zone).toLocalDate()
    return (-1L..1L).flatMap { PrayerTimes.on(today.plusDays(it), s).orEmpty().toList() }.filter { it.first != Prayer.SUNRISE }.sortedBy { it.second }
}

/** The prayer whose time runs at [now]; none between sunrise and Dhuhr. */
fun runningPrayer(now: Instant, zone: ZoneId, s: PrayerSettings): Prayer? {
    val today = now.atZone(zone).toLocalDate()
    return (-1L..0L).flatMap { PrayerTimes.on(today.plusDays(it), s).orEmpty().toList() }
        .filter { it.second <= now }.maxByOrNull { it.second }?.first?.takeIf { it != Prayer.SUNRISE }
}

/** The first prayer that begins after [now]. */
fun nextPrayer(now: Instant, zone: ZoneId, s: PrayerSettings): Pair<Prayer, Instant>? = prayersAround(now, zone, s).firstOrNull { it.second > now }
