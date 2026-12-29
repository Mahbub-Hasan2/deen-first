// SPDX-License-Identifier: GPL-3.0-or-later
// Ramadan on the user's own calendar, and the two times of a fasting day. Nothing here assumes that anyone fasts.
package com.duljah.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Where [LocalDate] stands to Ramadan. [month] is the Ramadan it speaks of, [first] its first day. */
sealed interface RamadanState {
    val month: HijriMonth
    val first: LocalDate

    data class Coming(override val month: HijriMonth, override val first: LocalDate, val days: Int) : RamadanState
    data class Running(override val month: HijriMonth, override val first: LocalDate, val day: Int) : RamadanState {
        /** A month has 29 or 30 days; which one is only known when the next moon is seen. */
        val mayEnd: Boolean get() = day >= 29
    }
    data class Ended(override val month: HijriMonth, override val first: LocalDate) : RamadanState

    companion object {
        /** For so many days of Shawwal the end of Ramadan is told; after that the next one is counted to. */
        private const val TOLD = 2

        fun on(date: LocalDate, calendar: HijriCalendar): RamadanState? {
            val h = calendar.of(date) ?: return null
            val month = HijriMonth(if (h.month > Hijri.RAMADAN + 1 || h.month == Hijri.RAMADAN + 1 && h.day > TOLD) h.year + 1 else h.year, Hijri.RAMADAN)
            val first = calendar.start(month) ?: return null
            return when {
                h.month == Hijri.RAMADAN -> Running(month, first, h.day)
                date > first -> Ended(month, first)
                else -> Coming(month, first, ChronoUnit.DAYS.between(date, first).toInt())
            }
        }
    }
}

/**
 * The beginning and end of a fasting day. Suhoor ends when Fajr begins and Iftar is at Maghrib, moved only by the minutes
 * of care that the user chose; both times are always there, so that the two can be shown apart.
 */
data class FastTimes(val fajr: Instant, val maghrib: Instant, val before: Int, val after: Int) {
    val suhoorEnds: Instant get() = fajr.minusSeconds(before * 60L)
    val iftar: Instant get() = maghrib.plusSeconds(after * 60L)

    companion object {
        val CARE = 0..30

        /** [times] are the shown prayer times of the day, with the user's own corrections. */
        fun of(times: Map<Prayer, Instant>, before: Int, after: Int): FastTimes? =
            FastTimes(times[Prayer.FAJR] ?: return null, times[Prayer.MAGHRIB] ?: return null, before.coerceIn(CARE), after.coerceIn(CARE))
    }
}

/** What comes next at [now]: the end of Suhoor or Iftar of today, or the end of Suhoor of tomorrow. */
data class NextFastTime(val iftar: Boolean, val at: Instant, val day: LocalDate) {
    companion object {
        fun after(now: Instant, today: LocalDate, on: (LocalDate) -> FastTimes?): NextFastTime? = listOf(today, today.plusDays(1)).firstNotNullOfOrNull { d ->
            val t = on(d) ?: return@firstNotNullOfOrNull null
            when {
                now < t.suhoorEnds -> NextFastTime(false, t.suhoorEnds, d)
                now < t.iftar -> NextFastTime(true, t.iftar, d)
                else -> null
            }
        }
    }
}
