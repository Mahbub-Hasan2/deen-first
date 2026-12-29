// SPDX-License-Identifier: GPL-3.0-or-later
// The user's own record of the five daily prayers. Only the user writes in it: nothing is ever marked,
// guessed or called missed because a time has passed.
package com.duljah.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** [DONE] says that a prayer was prayed and nothing about when. A prayer without a mark is simply not marked. */
enum class SalahState { DONE, ON_TIME, LATE }

enum class SalahCompany { JAMAAH, ALONE }

data class SalahMark(val state: SalahState, val company: SalahCompany? = null)

/** The marks of each day. Days without a mark are absent. */
typealias SalahMarks = Map<LocalDate, Map<Prayer, SalahMark>>

object Salah {
    /** The five daily prayers. Sunrise is an event in the sky, not a prayer. */
    val PRAYERS: List<Prayer> = Prayer.entries - Prayer.SUNRISE

    /**
     * The day whose prayers are being prayed at [now]: until Fajr begins, Isha still belongs to the evening before.
     * Without a place, or where the times cannot be calculated, the day changes at midnight.
     */
    fun day(now: Instant, zone: ZoneId, settings: PrayerSettings?): LocalDate {
        val date = now.atZone(zone).toLocalDate()
        val fajr = settings?.let { PrayerTimes.on(date, it) }?.get(Prayer.FAJR) ?: return date
        return if (now < fajr) date.minusDays(1) else date
    }

    /** Past days can always be corrected; a day that has not come cannot be marked. */
    fun canMark(day: LocalDate, today: LocalDate): Boolean = day <= today
}

/** A week (from Saturday, as in the calendar) or a month. */
data class SalahPeriod(val from: LocalDate, val to: LocalDate) {
    companion object {
        /** The last [n] weeks, oldest first; the last one holds [today]. */
        fun weeks(n: Int, today: LocalDate): List<SalahPeriod> {
            val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
            return (n - 1L downTo 0).map { start.minusWeeks(it).let { s -> SalahPeriod(s, s.plusDays(6)) } }
        }

        fun months(n: Int, today: LocalDate): List<SalahPeriod> =
            (n - 1L downTo 0).map { YearMonth.from(today).minusMonths(it).let { m -> SalahPeriod(m.atDay(1), m.atEndOfMonth()) } }
    }
}

/** What was recorded in a period. It counts marks only; it never says how many are missing. */
data class SalahSummary(
    val onTime: Int = 0,
    val late: Int = 0,
    /** Prayed, without a word about when. */
    val untimed: Int = 0,
    val jamaah: Int = 0,
    val alone: Int = 0,
    val perPrayer: Map<Prayer, Int> = emptyMap(),
) {
    val recorded: Int get() = onTime + late + untimed

    companion object {
        fun of(marks: SalahMarks, period: SalahPeriod): SalahSummary {
            val all = marks.filterKeys { it >= period.from && it <= period.to }.values.flatMap { it.entries }
            fun state(s: SalahState) = all.count { it.value.state == s }
            fun company(c: SalahCompany) = all.count { it.value.company == c }
            return SalahSummary(
                onTime = state(SalahState.ON_TIME), late = state(SalahState.LATE), untimed = state(SalahState.DONE),
                jamaah = company(SalahCompany.JAMAAH), alone = company(SalahCompany.ALONE),
                perPrayer = all.groupingBy { it.key }.eachCount(),
            )
        }
    }
}
