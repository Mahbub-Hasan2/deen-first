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
        assertNull(Reminders.next(at(1, 8), ReminderSettings(), none))
    }

    @Test fun laterTodayOtherwiseTomorrow() {
        val s = ReminderSettings(quranOn = true, quranMinute = 21 * 60)
        assertEquals(at(1, 21).toInstant(), Reminders.next(at(1, 8), s, none)!!.at)
        assertEquals(at(2, 21).toInstant(), Reminders.next(at(1, 21), s, none)!!.at)
    }

    @Test fun remindersAtTheSameMomentComeTogether() {
        val s = ReminderSettings(quranOn = true, quranMinute = 420, amalOn = true, amalMinute = 420)
        assertEquals(listOf(ReminderKind.QURAN, ReminderKind.AMAL), Reminders.next(at(1, 0), s, none)!!.kinds)
    }

    @Test fun prayersAreIncludedButSunriseIsNot() {
        val times: (LocalDate) -> Map<Prayer, Instant>? = { d ->
            Prayer.entries.associateWith { d.atTime(5 + it.ordinal * 2, 0).atZone(dhaka).toInstant() }
        }
        val next = Reminders.next(at(1, 6), ReminderSettings(prayersOn = true), times)!!
        assertEquals(listOf(ReminderKind.DHUHR), next.kinds)
        assertEquals(at(1, 9).toInstant(), next.at)
    }
}
