// SPDX-License-Identifier: GPL-3.0-or-later
// Where the starting point for prayer times in a country comes from, and how far it was checked.
package com.duljah.app.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * A comparison of the calculation with times that [source] published for [year]: [days] days, at most [minutes] apart.
 * [published]: for a single day, how many minutes later the published times were. The app says it and never adds it by itself.
 */
data class TimesCheck(val source: String, val year: Int, val days: Int, val minutes: Int, val published: Map<Prayer, Int> = emptyMap())

/**
 * The usual calculation of a country. It is always a calculation on the phone, never an official timetable.
 * [check] is null when nothing published there could be compared.
 */
data class RegionalProfile(val country: String, val method: CalculationMethod, val asr: AsrRule = AsrRule.STANDARD, val check: TimesCheck? = null) {
    companion object {
        /** The day on which the comparisons were last made. */
        val CHECKED: LocalDate = LocalDate.of(2026, 12, 25)

        private val hanafi = setOf("BD", "IN", "PK", "AF", "NP", "MM", "UZ", "KZ", "KG", "TJ", "TM")
        private val checks = mapOf(
            "QA" to TimesCheck("islam.gov.qa", 2026, 1, 2, mapOf(Prayer.FAJR to -1, Prayer.MAGHRIB to 2, Prayer.ISHA to 2)),
            "SA" to TimesCheck("ummulqura.org.sa", 2016, 12, 1),
            "AE" to TimesCheck("awqaf.gov.ae", 2026, 5, 2),
            "KW" to TimesCheck("Kuwait timetable", 2016, 12, 2),
            "TR" to TimesCheck("Diyanet", 2019, 12, 2),
            "SG" to TimesCheck("muis.gov.sg", 2020, 12, 1),
            "MY" to TimesCheck("JAKIM", 2026, 12, 1),
            "ID" to TimesCheck("Kemenag", 2026, 12, 1),
            "GB" to TimesCheck("moonsighting.com", 2016, 12, 1),
            "BD" to TimesCheck("Islamic Foundation Bangladesh", 2027, 1, 2, mapOf(Prayer.FAJR to 2, Prayer.MAGHRIB to 2)),
        )
        private val all = listOf(
            CalculationMethod.KARACHI to "BD IN PK AF NP LK BT MM",
            CalculationMethod.MAKKAH to "SA YE BH",
            CalculationMethod.DUBAI to "AE OM",
            CalculationMethod.KUWAIT to "KW",
            CalculationMethod.QATAR to "QA",
            CalculationMethod.JORDAN to "JO PS",
            CalculationMethod.EGYPT to "EG SD SS LY SY LB IQ",
            CalculationMethod.TURKEY to "TR CY",
            CalculationMethod.MOROCCO to "MA EH",
            CalculationMethod.ALGERIA to "DZ",
            CalculationMethod.TUNISIA to "TN",
            CalculationMethod.SINGAPORE to "SG BN",
            CalculationMethod.MALAYSIA to "MY",
            CalculationMethod.INDONESIA to "ID",
            CalculationMethod.ISNA to "US CA",
            CalculationMethod.MOONSIGHTING to "GB IE",
            CalculationMethod.RUSSIA to "RU",
            CalculationMethod.TEHRAN to "IR",
        ).flatMap { (method, countries) -> countries.split(' ').map { RegionalProfile(it, method, asrIn(it), checks[it]) } }.associateBy { it.country }

        val countries: Set<String> get() = all.keys

        /** Null when this app knows no usual method for the country (ISO code), or when the country is not known. */
        fun of(country: String?): RegionalProfile? = all[country]

        /** The usual method there; elsewhere a widely used one, which the app then says is no regional choice. */
        fun methodIn(country: String?): CalculationMethod = of(country)?.method ?: CalculationMethod.MWL

        /** Starting point only: Hanafi where that time is the one in common use. */
        fun asrIn(country: String?): AsrRule = if (country in hanafi) AsrRule.HANAFI else AsrRule.STANDARD
    }
}

/** One line of a comparison: both times, and how many minutes the second is later. */
data class TimeDifference(val prayer: Prayer, val selected: Instant, val other: Instant) {
    val minutes: Int get() = Duration.between(selected, other).toMinutes().toInt()

    companion object {
        /** Both calculated for the same place, day and Asr rule, without the user's own minutes. Null where the sun does not rise or set. */
        fun between(date: LocalDate, s: PrayerSettings, other: CalculationMethod): List<TimeDifference>? {
            val a = PrayerTimes.on(date, s.calculated) ?: return null
            val b = PrayerTimes.on(date, s.calculated.copy(method = other)) ?: return null
            return Prayer.entries.map { TimeDifference(it, a.getValue(it), b.getValue(it)) }
        }
    }
}
