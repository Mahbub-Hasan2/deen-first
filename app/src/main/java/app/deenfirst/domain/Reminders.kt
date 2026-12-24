// SPDX-License-Identifier: GPL-3.0-or-later
// Decides which reminder comes next (pure Kotlin, unit-tested).
package app.deenfirst.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class ReminderKind(val prayer: Prayer? = null) {
    QURAN, AMAL,
    FAJR(Prayer.FAJR), DHUHR(Prayer.DHUHR), ASR(Prayer.ASR), MAGHRIB(Prayer.MAGHRIB), ISHA(Prayer.ISHA),
}

/** Every reminder is off until the user turns it on. Times are minutes after midnight. */
data class ReminderSettings(
    val quranOn: Boolean = false,
    val quranMinute: Int = 21 * 60,
    val amalOn: Boolean = false,
    val amalMinute: Int = 7 * 60,
    val prayersOn: Boolean = false,
)

data class NextReminder(val at: Instant, val kinds: List<ReminderKind>)

object Reminders {
    /** The first reminder after [now]; several can share one moment. Null when nothing is turned on. */
    fun next(now: ZonedDateTime, s: ReminderSettings, prayerTimes: (LocalDate) -> Map<Prayer, Instant>?): NextReminder? {
        val all = (-1L..2L).flatMap { offset ->
            val date = now.toLocalDate().plusDays(offset)
            fun at(minute: Int) = date.atTime(LocalTime.ofSecondOfDay(minute * 60L)).atZone(now.zone).toInstant()
            buildList {
                if (s.quranOn) add(at(s.quranMinute) to ReminderKind.QURAN)
                if (s.amalOn) add(at(s.amalMinute) to ReminderKind.AMAL)
                if (s.prayersOn) prayerTimes(date)?.let { times ->
                    ReminderKind.entries.forEach { k -> k.prayer?.let { add(times.getValue(it) to k) } }
                }
            }
        }.filter { it.first > now.toInstant() }
        val at = all.minOfOrNull { it.first } ?: return null
        return NextReminder(at, all.filter { it.first == at }.map { it.second }.distinct())
    }
}
