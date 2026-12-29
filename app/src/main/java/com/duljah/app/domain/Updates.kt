// SPDX-License-Identifier: GPL-3.0-or-later
// What the app may learn from the internet: announced first days of Hijri months, and corrections of prayer times.
package com.duljah.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The first day of [month] in [country], as [source] announced or reported it. [checked]: when it was read there. */
data class Announcement(val country: String, val month: HijriMonth, val first: LocalDate, val source: String, val checked: LocalDate)

/** By how many [minutes] the times that [source] publishes in [country] differ from [method], on the days from [from] to [to]. */
data class TimeCorrection(
    val country: String,
    val method: CalculationMethod,
    val from: LocalDate,
    val to: LocalDate,
    val minutes: Map<Prayer, Int>,
    val source: String,
    val checked: LocalDate,
)

/** Everything of one file. What cannot be true is left out: a damaged or wrong entry must never move a prayer far. */
class Updates(val updated: LocalDate, months: List<Announcement>, times: List<TimeCorrection>) {
    val months: List<Announcement> = months.filter { a ->
        val calculated = HijriMethod.UMM_AL_QURA.start(a.month)
        calculated != null && Math.abs(ChronoUnit.DAYS.between(calculated, a.first)) <= DAYS && a.source.isNotBlank()
    }
    val times: List<TimeCorrection> = times.filter { c ->
        c.minutes.isNotEmpty() && c.minutes.values.all { it in MINUTES } && c.source.isNotBlank() &&
            ChronoUnit.DAYS.between(c.from, c.to) in 0..LONGEST
    }

    fun monthsIn(country: String?): Map<HijriMonth, Announcement> = months.filter { it.country == country }.associateBy { it.month }
    fun timesIn(country: String?): List<TimeCorrection> = times.filter { it.country == country }

    companion object {
        val NONE = Updates(LocalDate.MIN, emptyList(), emptyList())
        private const val DAYS = 2L
        private const val LONGEST = 400L
        private val MINUTES = -10..10
    }
}
