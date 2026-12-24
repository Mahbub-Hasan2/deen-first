// SPDX-License-Identifier: GPL-3.0-or-later
// Decides which reminder comes next (pure Kotlin, unit-tested).
package app.deenfirst.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class ReminderKind(val prayer: Prayer? = null) {
    QURAN, AMAL, KHATM,
    FAJR(Prayer.FAJR), DHUHR(Prayer.DHUHR), ASR(Prayer.ASR), MAGHRIB(Prayer.MAGHRIB), ISHA(Prayer.ISHA),
}

/** Every reminder is off until the user turns it on. Times are minutes after midnight. */
data class ReminderSettings(
    val quranOn: Boolean = false,
    val quranMinute: Int = 21 * 60,
    val amalOn: Boolean = false,
    val amalMinute: Int = 7 * 60,
    val khatmOn: Boolean = false,
    val khatmMinute: Int = 20 * 60,
    val prayersOn: Boolean = false,
    /** Prayers without a notification while [prayersOn]. */
    val mutedPrayers: Set<Prayer> = emptySet(),
) {
    val anyOn: Boolean get() = quranOn || amalOn || khatmOn || prayersOn
}

/** [amal] holds the Amal whose own reminder is due. */
data class NextReminder(val at: Instant, val kinds: List<ReminderKind>, val amal: List<Long> = emptyList())

object Reminders {
    /**
     * The first reminder after [now]; several can share one moment. Null when nothing is turned on.
     * [amal]: minute of the day per Amal with its own reminder.
     */
    fun next(
        now: ZonedDateTime,
        s: ReminderSettings,
        amal: Map<Long, Int> = emptyMap(),
        prayerTimes: (LocalDate) -> Map<Prayer, Instant>?,
    ): NextReminder? {
        val all = (-1L..2L).flatMap { offset ->
            val date = now.toLocalDate().plusDays(offset)
            fun at(minute: Int) = date.atTime(LocalTime.ofSecondOfDay(minute * 60L)).atZone(now.zone).toInstant()
            buildList {
                if (s.quranOn) add(Due(at(s.quranMinute), ReminderKind.QURAN))
                if (s.amalOn) add(Due(at(s.amalMinute), ReminderKind.AMAL))
                if (s.khatmOn) add(Due(at(s.khatmMinute), ReminderKind.KHATM))
                amal.forEach { (id, minute) -> add(Due(at(minute), null, id)) }
                if (s.prayersOn) prayerTimes(date)?.let { times ->
                    ReminderKind.entries.forEach { k -> k.prayer?.takeIf { it !in s.mutedPrayers }?.let { add(Due(times.getValue(it), k)) } }
                }
            }
        }.filter { it.at > now.toInstant() }
        val at = all.minOfOrNull { it.at } ?: return null
        val due = all.filter { it.at == at }
        return NextReminder(at, due.mapNotNull { it.kind }.distinct(), due.mapNotNull { it.amal }.distinct())
    }

    private class Due(val at: Instant, val kind: ReminderKind?, val amal: Long? = null)
}
