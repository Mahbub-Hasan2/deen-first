// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.domain.Prayer
import app.deenfirst.domain.ReminderKind
import app.deenfirst.domain.ReminderSettings
import app.deenfirst.domain.Reminders
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemindersTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private fun at(day: Int, h: Int, m: Int = 0) = ZonedDateTime.of(2026, 12, day, h, m, 0, 0, dhaka)
    private val none: (LocalDate) -> Map<Prayer, Instant>? = { null }

    @Test fun nothingIsScheduledUntilTheUserTurnsSomethingOn() {
        assertNull(Reminders.next(at(1, 8), ReminderSettings(), prayerTimes = none))
    }

    @Test fun laterTodayOtherwiseTomorrow() {
        val s = ReminderSettings(quranOn = true, quranMinute = 21 * 60)
        assertEquals(at(1, 21).toInstant(), Reminders.next(at(1, 8), s, prayerTimes = none)!!.at)
        assertEquals(at(2, 21).toInstant(), Reminders.next(at(1, 21), s, prayerTimes = none)!!.at)
    }

    @Test fun remindersAtTheSameMomentComeTogether() {
        val s = ReminderSettings(quranOn = true, quranMinute = 420, amalOn = true, amalMinute = 420)
        assertEquals(listOf(ReminderKind.QURAN, ReminderKind.AMAL), Reminders.next(at(1, 0), s, prayerTimes = none)!!.kinds)
    }

    @Test fun prayersAreIncludedButSunriseIsNot() {
        val times: (LocalDate) -> Map<Prayer, Instant>? = { d ->
            Prayer.entries.associateWith { d.atTime(5 + it.ordinal * 2, 0).atZone(dhaka).toInstant() }
        }
        val next = Reminders.next(at(1, 6), ReminderSettings(prayersOn = true), prayerTimes = times)!!
        assertEquals(listOf(ReminderKind.DHUHR), next.kinds)
        assertEquals(at(1, 9).toInstant(), next.at)
    }

    @Test fun aPrayerCanBeAnnouncedAFewMinutesBefore() {
        val times: (LocalDate) -> Map<Prayer, Instant>? = { d ->
            Prayer.entries.associateWith { d.atTime(5 + it.ordinal * 2, 0).atZone(dhaka).toInstant() }
        }
        val s = ReminderSettings(prayersOn = true, prayersBefore = 10, mutedPrayers = setOf(Prayer.ASR))
        val first = Reminders.next(at(1, 6), s, prayerTimes = times)!!
        assertEquals(at(1, 8, 50).toInstant(), first.at)
        assertEquals(listOf(Prayer.DHUHR), first.soon)
        assertEquals(emptyList<ReminderKind>(), first.kinds)
        val second = Reminders.next(at(1, 8, 50), s, prayerTimes = times)!!
        assertEquals(listOf(ReminderKind.DHUHR), second.kinds)
        assertEquals(emptyList<Prayer>(), second.soon)
        assertEquals("a muted prayer is silent before its time too", listOf(Prayer.MAGHRIB), Reminders.next(at(1, 9), s, prayerTimes = times)!!.soon)
    }

    @Test fun mutedPrayersAreLeftOut() {
        val times: (LocalDate) -> Map<Prayer, Instant>? = { d ->
            Prayer.entries.associateWith { d.atTime(5 + it.ordinal * 2, 0).atZone(dhaka).toInstant() }
        }
        val s = ReminderSettings(prayersOn = true, mutedPrayers = setOf(Prayer.DHUHR))
        assertEquals(listOf(ReminderKind.ASR), Reminders.next(at(1, 6), s, prayerTimes = times)!!.kinds)
    }

    @Test fun anAmalCanHaveItsOwnReminder() {
        val s = ReminderSettings(khatmOn = true, khatmMinute = 600)
        val next = Reminders.next(at(1, 6), s, mapOf(4L to 540, 5L to 600), none)!!
        assertEquals(listOf(4L), next.amal)
        assertEquals(emptyList<ReminderKind>(), next.kinds)
        val later = Reminders.next(at(1, 9), s, mapOf(4L to 540, 5L to 600), none)!!
        assertEquals(listOf(ReminderKind.KHATM), later.kinds)
        assertEquals(listOf(5L), later.amal)
    }
}
