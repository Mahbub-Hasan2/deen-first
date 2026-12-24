// SPDX-License-Identifier: GPL-3.0-or-later
// Prayer times from the Adhan library (MIT), with the user's own choices.
package app.deenfirst.domain

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import com.batoulapps.adhan2.CalculationMethod as AdhanMethod
import com.batoulapps.adhan2.PrayerTimes as AdhanTimes

enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** Published conventions. The user chooses; the app does not say which one is right. */
enum class CalculationMethod(internal val adhan: AdhanMethod) {
    KARACHI(AdhanMethod.KARACHI),
    MWL(AdhanMethod.MUSLIM_WORLD_LEAGUE),
    EGYPT(AdhanMethod.EGYPTIAN),
    ISNA(AdhanMethod.NORTH_AMERICA),
    MAKKAH(AdhanMethod.UMM_AL_QURA),
}

/** Asr when an object's shadow is as long as the object (standard) or twice as long (Hanafi), plus its noon shadow. */
enum class AsrRule { STANDARD, HANAFI }

data class PrayerSettings(
    val latitude: Double,
    val longitude: Double,
    val method: CalculationMethod,
    val asr: AsrRule,
    /** The user's own correction in minutes, e.g. to match the local mosque. */
    val adjustments: Map<Prayer, Int> = emptyMap(),
)

object PrayerTimes {
    /** Times of one day, or null where the sun does not rise or set that day (near the poles). */
    fun on(date: LocalDate, s: PrayerSettings): Map<Prayer, Instant>? {
        fun minutes(p: Prayer) = s.adjustments[p] ?: 0
        val parameters = s.method.adhan.parameters.copy(
            madhab = if (s.asr == AsrRule.HANAFI) Madhab.HANAFI else Madhab.SHAFI,
            // Where twilight lasts very long, the angle-based share of the night is used.
            highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE,
            prayerAdjustments = PrayerAdjustments(
                fajr = minutes(Prayer.FAJR), sunrise = minutes(Prayer.SUNRISE), dhuhr = minutes(Prayer.DHUHR),
                asr = minutes(Prayer.ASR), maghrib = minutes(Prayer.MAGHRIB), isha = minutes(Prayer.ISHA),
            ),
        )
        val t = try {
            AdhanTimes(Coordinates(s.latitude, s.longitude), DateComponents(date.year, date.monthValue, date.dayOfMonth), parameters)
        } catch (_: IllegalStateException) {
            return null
        }
        return mapOf(
            Prayer.FAJR to t.fajr, Prayer.SUNRISE to t.sunrise, Prayer.DHUHR to t.dhuhr,
            Prayer.ASR to t.asr, Prayer.MAGHRIB to t.maghrib, Prayer.ISHA to t.isha,
        ).mapValues { Instant.ofEpochMilli(it.value.toEpochMilliseconds()) }
    }
}
