// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.AmalParts
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.FocusTime
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.Hold
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.PartTimes
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.SharedAmal
import com.duljah.app.domain.prayersAround
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What is due of an Amal that is shared out over the five prayers. */
class AmalPartsTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val day = LocalDate.of(2026, 12, 27)
    private val prayers = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
    private fun at(hour: Int, minute: Int = 0, second: Int = 0, on: LocalDate = day): Instant = on.atTime(hour, minute, second).atZone(dhaka).toInstant()
    private val times = PartTimes.of(day, dhaka, prayers.zip(listOf(at(5, 20), at(12, 0), at(14, 33), at(17, 20), at(18, 40))).toMap() + (Prayer.SUNRISE to at(6, 40)))
    private fun shared(done: Int, target: Int = 5000) = SharedAmal(target, done, times)

    @Test fun aGoalIsSharedOutWithoutLosingOne() {
        assertEquals(listOf(7, 7, 6, 7, 6), AmalParts.sizes(33))
        assertEquals(List(5) { 1000 }, AmalParts.sizes(5000))
        assertEquals(List(5) { 1 }, AmalParts.sizes(5))
        assertEquals(listOf(2, 1, 1, 1, 1), AmalParts.sizes(6))
        assertEquals(List(5) { 20 }, AmalParts.sizes(100))
        assertEquals(listOf(20_000, 20_000, 20_000, 20_000, 19_999), AmalParts.sizes(99_999))
        for (target in 5..2_000) AmalParts.sizes(target).let { assertEquals(target, it.sum()); assertTrue("$target", it.min() >= 1 && it.max() - it.min() <= 1) }
    }

    @Test fun aPartIsDueExactlyWhenItsPrayerTimeBegins() {
        for (target in listOf(5, 6, 33, 100, 5000, 99_999)) {
            val s = shared(0, target)
            assertEquals("midnight", 0, s.due(at(0)))
            times.begins.forEachIndexed { i, begin ->
                assertEquals("$target, a second before part ${i + 1}", AmalParts.end(target, i), s.due(begin.minusSeconds(1)))
                assertEquals("$target, part ${i + 1}", AmalParts.end(target, i + 1), s.due(begin))
            }
            assertEquals("the last second of the day", target, s.due(at(23, 59, 59)))
        }
        assertEquals("sunrise begins no part", shared(0).due(at(6, 39)), shared(0).due(at(6, 41)))
    }

    @Test fun whoReadsMoreIsAhead() {
        assertFalse("one part", shared(1000).isOpen(at(11, 59, 59)))
        assertTrue(shared(1000).isOpen(at(12)))
        assertEquals(Prayer.DHUHR to at(12), shared(1000).next(at(6)))
        val three = shared(3000)
        assertFalse("three parts at Fajr hold until Maghrib", three.isOpen(at(17, 19, 59)))
        assertTrue(three.isOpen(at(17, 20)))
        assertEquals(Prayer.MAGHRIB to at(17, 20), three.next(at(6)))
        assertTrue(three.isAhead(at(6)))
        assertFalse("the whole day", shared(5000).isOpen(at(23, 59, 59)))
        assertNull(shared(5000).next(at(6)))
        assertNull(shared(5000).part)
        assertFalse(shared(6200).isOpen(at(23)))
    }

    @Test fun whatIsLeftIsAddedToTheNextPart() {
        assertEquals("one part", GoalProgress(420, 1000), shared(420).progress(at(6)))
        assertEquals(1, shared(420).open(at(6)))
        assertEquals("two parts", GoalProgress(420, 2000), shared(420).progress(at(13)))
        val three = shared(1420)
        assertEquals("three parts together, 2580 left", GoalProgress(420, 3000), three.progress(at(17, 30)))
        assertEquals(3, three.open(at(17, 30)))
        assertEquals("then open until Isha", Prayer.ISHA to at(18, 40), three.next(at(17, 30)))
        assertNull("nothing more comes after Isha", three.next(at(19)))
        assertEquals(0, shared(2000).open(at(13)))
        assertTrue(shared(2000).progress(at(13)).complete)
        assertFalse(shared(1999).progress(at(13)).complete)
        assertTrue("before Fajr nothing is due", shared(0).progress(at(3)).complete)
    }

    @Test fun takingOneBackBelowABorderLocksAgain() {
        assertFalse(shared(2000).isOpen(at(13)))
        assertTrue(shared(1999).isOpen(at(13)))
        assertEquals(1, shared(1999).part)
        assertEquals(2, shared(2000).part)
    }

    @Test fun aTimeAfterMidnightOrWithoutAnswerBeginsWithTheOneBefore() {
        val all = prayers.zip(listOf(at(2, 50), at(13), at(17), at(21, 40), at(0, 20, on = day.plusDays(1)))).toMap()
        assertEquals("Isha after midnight", listOf(at(2, 50), at(13), at(17), at(21, 40), at(21, 40)), PartTimes.of(day, dhaka, all).begins)
        assertEquals("exactly at midnight", at(21, 40), PartTimes.of(day, dhaka, all + (Prayer.ISHA to at(0, on = day.plusDays(1)))).begins.last())
        assertEquals("no Fajr", at(0), PartTimes.of(day, dhaka, all - Prayer.FAJR).begins.first())
        assertEquals("no Asr", at(13), PartTimes.of(day, dhaka, all - Prayer.ASR).begins[2])
        val none = SharedAmal(5000, 0, PartTimes.of(day, dhaka, null))
        assertEquals("without any time the whole goal is due", 5000, none.due(at(0)))
        assertEquals("the user's own minutes can turn two times round", listOf(at(5), at(12), at(16, 50), at(16, 50), at(19)),
            PartTimes.of(day, dhaka, prayers.zip(listOf(at(5), at(12), at(17), at(16, 50), at(19))).toMap()).begins)
    }

    private val london = PrayerSettings(51.5, -0.13, CalculationMethod.MWL, AsrRule.STANDARD, zone = ZoneId.of("Europe/London"))
    private val capital = PrayerSettings(23.81, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI, zone = dhaka)

    @Test fun theTimesAreThoseOfTheApp() {
        val own = capital.copy(adjustments = mapOf(Prayer.ASR to 7))
        val parts = PartTimes.of(day, dhaka, own)
        assertEquals(prayersAround(at(9), dhaka, own).filter { it.second.atZone(dhaka).toLocalDate() == day }.map { it.second }, parts.begins)
        assertEquals(parts.begins[2], PartTimes.of(day, dhaka, capital).begins[2].plusSeconds(7 * 60))
        assertFalse("another method, other times", parts == PartTimes.of(day, dhaka, own.copy(method = CalculationMethod.MAKKAH)))
    }

    @Test fun theDaysOnWhichTheClockIsChanged() {
        val zone = london.zone!!
        for (date in listOf(LocalDate.of(2027, 3, 28), LocalDate.of(2027, 10, 31))) {
            val parts = PartTimes.of(date, zone, london)
            assertEquals(prayers.map { PrayerTimes.on(date, london)!!.getValue(it) }, parts.begins)
            val s = SharedAmal(100, 0, parts)
            assertEquals(0, s.due(date.atStartOfDay(zone).toInstant()))
            assertEquals(100, s.due(date.plusDays(1).atStartOfDay(zone).toInstant().minusSeconds(1)))
        }
    }

    @Test fun anotherTimeZoneOfThePhone() {
        // The phone is taken along, the place stays: the prayer times are the same moments, only the day of the phone begins at another one.
        val east = ZoneId.of("Asia/Tokyo")
        assertEquals(PartTimes.of(day, dhaka, capital).begins, PartTimes.of(day, east, capital).begins)
        // Fajr in Dhaka is still the evening before in New York: then its part is due from midnight on.
        val west = ZoneId.of("America/New_York")
        val parts = PartTimes.of(day, west, capital)
        assertEquals(day.atStartOfDay(west).toInstant(), parts.begins.first())
        assertEquals(parts.begins.sorted(), parts.begins)
    }

    @Test fun whereTheSunDoesNotRise() {
        val north = PrayerSettings(78.2, 15.6, CalculationMethod.MWL, AsrRule.STANDARD, zone = ZoneId.of("Arctic/Longyearbyen"))
        assertEquals(List(5) { day.atStartOfDay(north.zone!!).toInstant() }, PartTimes.of(day, north.zone!!, north).begins)
    }

    // --- The lock ---------------------------------------------------------------------------------

    private val settings = LockSettings(enabled = true, packages = setOf("video"))
    private fun hold(status: LockStatus, now: Instant, s: LockSettings = settings, never: Set<String> = emptySet()) =
        LockRules.hold("video", s, status.at(now), now.atZone(dhaka), 0, never)
    private fun item(done: Int) = LockItem(LockGoal.AMAL, "Durood", GoalProgress(done, 5000), shared(done))

    @Test fun theLockFollowsTheParts() {
        val one = LockStatus(listOf(item(1000)))
        assertNull(hold(one, at(4)))
        assertNull(hold(one, at(11, 59, 59)))
        assertEquals("the next part locks at once", Hold.GOALS, hold(one, at(12)))
        assertNull("never what may not be blocked", hold(one, at(12), never = setOf("video")))
        assertNull(hold(LockStatus(listOf(item(2000))), at(12)))
    }

    @Test fun otherGoalsAndRulesStayAsTheyAre() {
        val quran = LockItem(LockGoal.QURAN, null, GoalProgress(0, 1))
        assertEquals("another goal still comes first", Hold.GOALS, hold(LockStatus(listOf(quran, item(5000))), at(13)))
        val done = LockStatus(listOf(quran.copy(progress = GoalProgress(1, 1)), item(2000)))
        assertNull(hold(done, at(13)))
        assertEquals(Hold.FOCUS, hold(done, at(13), settings.copy(focus = listOf(FocusTime(12 * 60, 14 * 60)))))
        assertEquals("a goal that is not shared does not change with the time", done.items[0], done.at(at(20)).items[0])
        val plain = LockStatus(listOf(quran))
        assertTrue(plain.at(at(20)) === plain)
        assertNull(plain.next(at(1)))
    }

    @Test fun theNextTimeIsTheFirstOfAll() {
        val two = LockStatus(listOf(item(4000), item(2000)))
        assertEquals(Prayer.ASR to at(14, 33), two.next(at(12, 30)))
        assertNull(LockStatus(listOf(item(5000))).next(at(1)))
    }

    @Test fun halfAMinuteBeforeTheNextPartTheUserIsTold() {
        val noon = at(12).toEpochMilli()
        fun soon(now: Instant, status: LockStatus = LockStatus(listOf(item(1000))), s: LockSettings = settings, never: Set<String> = emptySet(), app: String = "video") =
            LockRules.partSoon(app, s, status, now.atZone(dhaka), never)
        assertNull(soon(at(11, 59, 29)))
        assertEquals(noon, soon(at(11, 59, 30)))
        assertEquals(noon, soon(at(11, 59, 59)))
        assertNull("it has begun", soon(at(12)))
        assertNull("ahead", soon(at(11, 59, 45), LockStatus(listOf(item(2000)))))
        assertNull("held already", soon(at(11, 59, 45), LockStatus(listOf(item(999)))))
        assertNull("not a chosen app", soon(at(11, 59, 45), app = "maps"))
        assertNull("never the phone or the messages", soon(at(11, 59, 45), never = setOf("video")))
        assertNull("the lock is off", soon(at(11, 59, 45), s = settings.copy(enabled = false)))
        assertNull("an unlock goes on", soon(at(11, 59, 45), s = settings.copy(emergencyUntil = noon + 60_000)))
        assertEquals("an unlock ends before", noon, soon(at(11, 59, 45), s = settings.copy(emergencyUntil = noon - 5_000)))
        assertNull(LockRules.partSoon("video", settings, null, at(11, 59, 45).atZone(dhaka), emptySet()))
        assertNull(soon(at(11, 59, 45), LockStatus(emptyList())))
    }
}
