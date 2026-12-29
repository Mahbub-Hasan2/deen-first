// SPDX-License-Identifier: GPL-3.0-or-later
// The one place where Hijri dates come from: the home screen, the calendar, the fasting record and Ramadan all ask here.
package com.duljah.app.domain

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

data class Hijri(val day: Int, val month: Int, val year: Int) {
    companion object {
        const val RAMADAN = 9

        /** The date in the Umm al-Qura calendar itself, without any choice of the user. */
        fun ummAlQura(date: LocalDate): Hijri? = runCatching {
            val h = HijrahDate.from(date)
            Hijri(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
        }.getOrNull()
    }
}

/** A month of a Hijri year. When it begins is for a [HijriCalendar] to say. */
data class HijriMonth(val year: Int, val month: Int) : Comparable<HijriMonth> {
    internal val index: Int get() = year * 12 + month - 1

    fun plus(months: Int): HijriMonth = at(index + months)
    override fun compareTo(other: HijriMonth): Int = index.compareTo(other.index)

    companion object {
        internal fun at(index: Int) = HijriMonth(Math.floorDiv(index, 12), Math.floorMod(index, 12) + 1)

        /** The Arabic names, shown beside those of the app's language. The same words as in the Arabic translation; a test compares them. */
        val ARABIC = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
    }
}

/** How the first day of a month is calculated, before the user's own changes. Null outside the years a calendar covers. */
enum class HijriMethod {
    /** The table of the official calendar of Saudi Arabia, as Android has it. */
    UMM_AL_QURA {
        override fun start(m: HijriMonth): LocalDate? = runCatching { LocalDate.from(HijrahDate.of(m.year, m.month, 1)) }.getOrNull()
    },

    /** The arithmetic calendar: months of 30 and 29 days in turn and 11 leap days in 30 years, from 16 July 622 (Julian). */
    TABULAR {
        override fun start(m: HijriMonth): LocalDate? {
            if (m.year !in 1300..1600) return null
            val days = (m.year - 1) * 354L + Math.floorDiv(3 + 11L * m.year, 30L) + (59L * (m.month - 1) + 1) / 2
            return EPOCH.plusDays(days)
        }
    };

    internal abstract fun start(m: HijriMonth): LocalDate?

    companion object {
        /** 16 July 622 in the Julian calendar is 19 July 622 in the common one. */
        private val EPOCH = LocalDate.of(622, 7, 19)
    }
}

/**
 * What the first day of a month rests on. [ANNOUNCED] always comes with the name of who announced or reported it; [FOLLOWS] is a
 * calculated month that an announcement beside it moved.
 */
enum class HijriSource { CALCULATED, SHIFTED, FOLLOWS, ANNOUNCED, SET_BY_USER }

/**
 * A calculated calendar with the user's own changes. [offsetDays] moves every month, for a country that is usually ahead
 * or behind. [starts] are the first days that the user entered after an announcement; each holds for its month only,
 * and the months beside it follow so that every month keeps 29 or 30 days. [announced] works the same way, for the
 * country of the user; where the two cannot both be true, what the user entered counts.
 */
data class HijriCalendar(
    val method: HijriMethod = HijriMethod.UMM_AL_QURA,
    val offsetDays: Int = 0,
    val starts: Map<HijriMonth, LocalDate> = emptyMap(),
    val announced: Map<HijriMonth, Announcement> = emptyMap(),
) {
    /** The entered days in order, without any that cannot be true together, e.g. from a damaged file. */
    private val own: List<Pair<HijriMonth, LocalDate>> = buildList {
        starts.toSortedMap().forEach { (m, day) ->
            val near = method.start(m)?.let { Math.abs(ChronoUnit.DAYS.between(it, day)) <= FARTHEST } == true
            if (near && (isEmpty() || day in range(last(), m))) add(m to day)
        }
    }

    /** Those of the user, and the announced ones that fit between them. */
    private val fixed: List<Pair<HijriMonth, LocalDate>> = announced.toSortedMap().entries.fold(own) { all, (m, a) ->
        if (all.any { it.first == m } || a.first.within(m, all) != a.first) all else (all + (m to a.first)).sortedBy { it.first }
    }

    /** The first day of [m], or null outside the years that can be calculated. */
    fun start(m: HijriMonth): LocalDate? {
        fixed.find { it.first == m }?.let { return it.second }
        return (method.start(m) ?: return null).minusDays(offsetDays.toLong()).within(m, fixed)
    }

    fun days(m: HijriMonth): List<LocalDate>? {
        val first = start(m) ?: return null
        val next = start(m.plus(1)) ?: return null
        return List(ChronoUnit.DAYS.between(first, next).toInt()) { first.plusDays(it.toLong()) }
    }

    fun monthOf(date: LocalDate): HijriMonth? {
        // Close to the right month by the table; then the one that has begun last.
        val near = Hijri.ummAlQura(date)?.let { HijriMonth(it.year, it.month) } ?: return null
        return (1 downTo -1).map(near::plus).firstOrNull { m -> start(m)?.let { it <= date } == true }?.takeIf { start(it.plus(1)) != null }
    }

    fun of(date: LocalDate): Hijri? = monthOf(date)?.let { m -> Hijri(ChronoUnit.DAYS.between(start(m), date).toInt() + 1, m.month, m.year) }

    /** The whole year, from its first to its last day. */
    fun yearDays(year: Int): ClosedRange<LocalDate>? {
        val first = start(HijriMonth(year, 1)) ?: return null
        val last = start(HijriMonth(year + 1, 1)) ?: return null
        return first..last.minusDays(1)
    }

    fun source(m: HijriMonth): HijriSource = when {
        own.any { it.first == m } -> HijriSource.SET_BY_USER
        fixed.any { it.first == m } -> HijriSource.ANNOUNCED
        start(m) != copy(announced = emptyMap()).start(m) -> HijriSource.FOLLOWS
        start(m) != method.start(m) -> HijriSource.SHIFTED
        else -> HijriSource.CALCULATED
    }

    /** The days on which [m] can have begun: at most two from the calculated one, and possible beside the other months that the user entered. */
    fun possibleStarts(m: HijriMonth): List<LocalDate> {
        val middle = method.start(m) ?: return emptyList()
        val others = copy(starts = own.toMap() - m, announced = emptyMap())
        return (-CHOICES..CHOICES).map { middle.plusDays(it) }.filter { it.within(m, others.fixed) == it }
    }

    /** The same calendar with the first day of [m] entered, or with [day] null calculated again. */
    fun with(m: HijriMonth, day: LocalDate?): HijriCalendar = copy(starts = own.toMap().let { if (day == null) it - m else it + (m to day) })

    /** Bounds that grow by 29 and 30 days a month keep every month between them at 29 or 30 days as well. */
    private fun LocalDate.within(m: HijriMonth, among: List<Pair<HijriMonth, LocalDate>>): LocalDate {
        var day = this
        among.lastOrNull { it.first < m }?.let { day = day.coerceIn(range(it, m)) }
        among.firstOrNull { it.first > m }?.let { day = day.coerceIn(range(it, m)) }
        return day
    }

    private fun range(from: Pair<HijriMonth, LocalDate>, to: HijriMonth): ClosedRange<LocalDate> {
        val months = (to.index - from.first.index).toLong()
        return if (months >= 0) from.second.plusDays(29 * months)..from.second.plusDays(30 * months)
        else from.second.plusDays(30 * months)..from.second.plusDays(29 * months)
    }

    companion object {
        private const val CHOICES = 2L
        private const val FARTHEST = 3L
    }
}
