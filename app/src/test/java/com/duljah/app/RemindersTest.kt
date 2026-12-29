// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.NextReminder
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.ReminderKind
import com.duljah.app.domain.ReminderSettings
import com.duljah.app.domain.Reminders
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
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

    @Test fun quietHoursCanCrossMidnight() {
        val s = ReminderSettings(quietOn = true, quietFrom = 23 * 60, quietTo = 6 * 60)
        assertEquals(
            listOf(false, true, true, true, false, false),
            listOf("22:59", "23:00", "00:00", "05:59", "06:00", "13:00").map { s.isQuiet(LocalTime.parse(it)) },
        )
        val noon = s.copy(quietFrom = 13 * 60, quietTo = 15 * 60)
        assertEquals(listOf(false, true, false), listOf("12:59", "13:00", "15:00").map { noon.isQuiet(LocalTime.parse(it)) })
        assertEquals(false, s.copy(quietOn = false).isQuiet(LocalTime.MIDNIGHT))
        assertEquals("the same time twice is no time at all", false, s.copy(quietTo = s.quietFrom).isQuiet(LocalTime.of(23, 0)))
    }

    private val evenly: (LocalDate) -> Map<Prayer, Instant>? = { d ->
        Prayer.entries.associateWith { d.atTime(5 + it.ordinal * 2, 0).atZone(dhaka).toInstant() }
    }

    /** Without permission for exact alarms Android may deliver an hour late. */
    @Test fun aLateReminderIsShownWhileItIsStillUseful() {
        val r = NextReminder(at(1, 9).toInstant(), listOf(ReminderKind.QURAN, ReminderKind.DHUHR), listOf(3))
        assertEquals(r, Reminders.useful(r, at(1, 9, 30), running = null))
        assertEquals(r, Reminders.useful(r, at(1, 10, 10), Prayer.DHUHR))
        assertEquals("another prayer has begun", listOf(ReminderKind.QURAN), Reminders.useful(r, at(1, 10, 10), Prayer.ASR)!!.kinds)
        assertNull("after a long sleep it is skipped", Reminders.useful(r, at(1, 10, 31), Prayer.DHUHR))
    }

    @Test fun aLateGoalReminderDoesNotMoveIntoTheNextDay() {
        val r = NextReminder(at(1, 23, 20).toInstant(), listOf(ReminderKind.QURAN, ReminderKind.ISHA), listOf(3))
        val late = Reminders.useful(r, at(2, 0, 10), Prayer.ISHA)!!
        assertEquals(listOf(ReminderKind.ISHA), late.kinds)
        assertEquals(emptyList<Long>(), late.amal)
    }

    @Test fun whatBecameDueWhileAndroidHeldTheAlarmIsNotForgotten() {
        val s = ReminderSettings(quranOn = true, quranMinute = 9 * 60 + 20, amalOn = true, amalMinute = 11 * 60, prayersOn = true)
        val missed = Reminders.missed(at(1, 9), at(1, 10), s, mapOf(7L to 9 * 60 + 40), evenly)
        assertEquals(listOf(at(1, 9, 20).toInstant(), at(1, 9, 40).toInstant()), missed.map { it.at })
        assertEquals(listOf(7L), missed[1].amal)
        assertEquals(emptyList<NextReminder>(), Reminders.missed(at(1, 9), at(1, 9, 10), s, prayerTimes = evenly))
    }
}
