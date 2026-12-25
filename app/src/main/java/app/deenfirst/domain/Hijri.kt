// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.domain

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A calculated date (Umm al-Qura calendar). The local moon sighting can differ, so the user can shift it. */
data class Hijri(val day: Int, val month: Int, val year: Int) {
    companion object {
        fun of(date: LocalDate, offsetDays: Int = 0): Hijri? = runCatching {
            val h = HijrahDate.from(date.plusDays(offsetDays.toLong()))
            Hijri(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
        }.getOrNull()

        const val RAMADAN = 9
    }
}

/**
 * One month of the calculated calendar, moved by the user's own shift of [offsetDays].
 * It never says when a month was announced: only a local sighting or authority can.
 */
data class HijriMonth(val year: Int, val month: Int) {
    /** The days of the month in the common calendar; the first one is the 1st. Null outside the years Android can calculate. */
    fun days(offsetDays: Int = 0): List<LocalDate>? = runCatching {
        val first = HijrahDate.of(year, month, 1)
        val start = LocalDate.from(first).minusDays(offsetDays.toLong())
        List(first.lengthOfMonth()) { start.plusDays(it.toLong()) }
    }.getOrNull()

    fun plus(months: Int): HijriMonth = (year * 12 + (month - 1) + months).let { HijriMonth(Math.floorDiv(it, 12), Math.floorMod(it, 12) + 1) }

    /** The whole year, from its first to its last day. */
    fun yearDays(offsetDays: Int = 0): ClosedRange<LocalDate>? {
        val first = HijriMonth(year, 1).days(offsetDays) ?: return null
        val last = HijriMonth(year, 12).days(offsetDays) ?: return null
        return first.first()..last.last()
    }

    companion object {
        fun of(date: LocalDate, offsetDays: Int = 0): HijriMonth? = Hijri.of(date, offsetDays)?.let { HijriMonth(it.year, it.month) }

        /** The Arabic names, shown beside those of the app's language. The same words as in the Arabic translation; a test compares them. */
        val ARABIC = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
    }
}
