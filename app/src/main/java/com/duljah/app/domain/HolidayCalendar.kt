// SPDX-License-Identifier: GPL-3.0-or-later
// First days of Hijri months, read out of a public holiday calendar.
package com.duljah.app.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Google's public holiday calendar of a country says "tentative" beside an Islamic day until the moon was sighted. From the
 * days without that word follows when their month began. It is not an authority, and the app never calls it one.
 *
 * Compared with other records (Mauritania did not agree and is left out) in docs/ONLINE_OFFLINE_SYNC_ARCHITECTURE.md. Left out are the names that some countries use for
 * a day off on another date, such as "Isra and Mi'raj" in Oman.
 */
object HolidayCalendar {
    const val SOURCE = "Google Calendar"

    /** Country to the name of its calendar. Only those that were looked at: "sa" is South Africa. */
    private val names = mapOf(
        "BD" to "bd", "PK" to "pk", "IN" to "indian", "LK" to "lk", "SG" to "singapore",
        "SA" to "saudiarabian", "QA" to "qa", "AE" to "ae", "KW" to "kw", "BH" to "bh", "OM" to "om", "YE" to "ye",
        "IQ" to "iq", "JO" to "jo", "LB" to "lb", "SY" to "sy", "TR" to "turkish",
        "EG" to "eg", "LY" to "ly", "TN" to "tn", "DZ" to "dz", "MA" to "ma", "SD" to "sd",
    )

    /** What a name says: the month, and which day of it. */
    private val days: Map<String, Pair<Int, Int>> = buildMap {
        listOf("ramadan start", "ramadan begins").forEach { put(it, 9 to 1) }
        listOf("eid al-fitr", "eid ul-fitr", "eid-ul-fitr", "eid el fitr", "ramadan feast", "hari raya puasa").forEach { put(it, 10 to 1) }
        listOf("eid al-adha", "eid al-adha (feast of sacrifice)", "bakrid", "sacrifice feast", "hari raya haji").forEach { put(it, 12 to 10) }
        listOf("muharram", "muharram (muslim new year)", "islamic new year", "hijra new year").forEach { put(it, 1 to 1) }
        listOf("ashura", "muharram/ashura").forEach { put(it, 1 to 10) }
        // These names are used in Bangladesh and Pakistan only, where they stand on the day itself.
        listOf("eid e-milad-un nabi", "eid milad un-nabi").forEach { put(it, 3 to 12) }
        listOf("shab-e-meraj", "shab e-meraj").forEach { put(it, 7 to 27) }
        put("shab e-barat", 8 to 15)
    }

    /** Older days were not compared with anything. */
    private val EARLIEST = LocalDate.of(2025, 1, 1)

    /** The name of the calendar for [country], or null if there is none that the app knows. */
    fun nameFor(country: String?): String? = names[country]

    /** The months of [country] that [text], an iCalendar file, is sure about on [today]. Throws if it is no such file. */
    fun read(text: String, country: String, today: LocalDate): List<Announcement> {
        require(text.startsWith("BEGIN:VCALENDAR") && text.trimEnd().endsWith("END:VCALENDAR")) { "No whole calendar" }
        val lines = text.replace("\r\n", "\n").replace("\n ", "").replace("\n\t", "")
        val found = lines.split("BEGIN:VEVENT\n").drop(1).mapNotNull { month(it.lines(), today) }
        return found.groupBy({ it.first }, { it.second }).mapNotNull { (month, firsts) ->
            // Two days that do not agree about the month: nobody can say which one is right.
            firsts.distinct().singleOrNull()?.let { Announcement(country, month, it, SOURCE, today) }
        }.sortedBy { it.month }
    }

    private fun month(event: List<String>, today: LocalDate): Pair<HijriMonth, LocalDate>? {
        fun value(key: String) = event.firstOrNull { it.startsWith("$key:") || it.startsWith("$key;") }?.substringAfter(':')
        fun date(key: String) = value(key)?.take(8)?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }
        if (event.any { "tentative" in it.lowercase() }) return null
        val (month, day) = days[value("SUMMARY")?.trim()?.lowercase()] ?: return null
        val first = (date("DTSTART") ?: return null).minusDays(day - 1L)
        if (first < EARLIEST) return null
        // The moon is looked for on the evening before. What was last touched earlier is still a forecast, until the month is here.
        val sighted = date("LAST-MODIFIED")?.let { it >= first.minusDays(1) } == true
        if (today < first.minusDays(1) || (today < first && !sighted)) return null
        val near = Hijri.ummAlQura(first) ?: return null
        val m = (-1..1).map { HijriMonth(near.year, near.month).plus(it) }.firstOrNull { it.month == month } ?: return null
        val calculated = HijriMethod.UMM_AL_QURA.start(m) ?: return null
        return (m to first).takeIf { Math.abs(ChronoUnit.DAYS.between(calculated, first)) <= 2 }
    }
}
