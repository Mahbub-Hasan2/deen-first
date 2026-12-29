// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.FastTimes
import com.duljah.app.domain.HighLatitude
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.HijriMethod
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.HijriSource
import com.duljah.app.domain.NextFastTime
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.RamadanState
import com.duljah.app.domain.ReminderKind
import com.duljah.app.domain.ReminderSettings
import com.duljah.app.domain.Reminders
import com.duljah.app.ui.today.hasTile
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val RAMADAN = HijriMonth(1448, 9)
private fun day(s: String) = LocalDate.parse(s)

class HijriCalendarTest {
    private val plain = HijriCalendar()

    /** Every month from [c] around Ramadan 1448 has 29 or 30 days, and each date belongs to exactly one of them. */
    private fun checkMonths(c: HijriCalendar) {
        for (k in -14..14) {
            val m = RAMADAN.plus(k)
            val days = c.days(m)!!
            assertTrue("$c $m ${days.size}", days.size in 29..30)
            days.forEachIndexed { i, d -> assertEquals("$c $d", Hijri(i + 1, m.month, m.year), c.of(d)) }
        }
    }

    @Test fun anAnnouncedDayMovesOnlyItsOwnMonth() {
        assertEquals(day("2027-02-08"), plain.start(RAMADAN))
        val c = plain.with(RAMADAN, day("2027-02-09"))
        assertEquals(Hijri(1, 9, 1448), c.of(day("2027-02-09")))
        assertEquals(HijriSource.SET_BY_USER, c.source(RAMADAN))
        assertEquals(HijriSource.CALCULATED, c.source(RAMADAN.plus(3)))
        assertEquals("a month later nothing is moved any more", plain.of(day("2027-06-01")), c.of(day("2027-06-01")))
        assertEquals(plain, c.with(RAMADAN, null))
    }

    @Test fun everyMonthKeepsItsLengthWhateverIsEntered() {
        for (method in HijriMethod.entries) for (offset in -2..2) {
            val c = HijriCalendar(method, offset)
            c.possibleStarts(RAMADAN).forEach { first ->
                val one = c.with(RAMADAN, first)
                checkMonths(one)
                val next = RAMADAN.plus(1)
                assertFalse(one.possibleStarts(next).isEmpty())
                one.possibleStarts(next).forEach { checkMonths(one.with(next, it)) }
            }
        }
    }

    @Test fun onlyPossibleDaysAreOffered() {
        assertEquals(listOf("2027-02-06", "2027-02-07", "2027-02-08", "2027-02-09", "2027-02-10").map(::day), plain.possibleStarts(RAMADAN))
        val c = plain.with(RAMADAN, day("2027-02-09"))
        assertEquals("29 or 30 days after the entered one", listOf(day("2027-03-10"), day("2027-03-11")), c.possibleStarts(RAMADAN.plus(1)))
    }

    @Test fun daysThatCannotBeTrueAreLeftOut() {
        val c = HijriCalendar(starts = mapOf(RAMADAN to day("2027-02-09"), RAMADAN.plus(1) to day("2027-03-15"), RAMADAN.plus(5) to day("1999-01-01")))
        assertEquals(day("2027-02-09"), c.start(RAMADAN))
        checkMonths(c)
    }

    @Test fun yearsWithoutATableAreEmpty() {
        assertNull(plain.of(day("1800-01-01")))
        assertNull(HijriCalendar(HijriMethod.TABULAR).days(HijriMonth(3000, 1)))
    }
}

class RamadanStateTest {
    private val c = HijriCalendar()
    private fun on(s: String, calendar: HijriCalendar = c) = RamadanState.on(day(s), calendar)

    @Test fun theDaysAreCountedToTheFirstDay() {
        assertEquals(RamadanState.Coming(RAMADAN, day("2027-02-08"), 45), on("2026-12-25"))
        assertEquals(1, (on("2027-02-07") as RamadanState.Coming).days)
        assertEquals(RamadanState.Running(RAMADAN, day("2027-02-08"), 1), on("2027-02-08"))
        assertEquals(5, (on("2027-02-12") as RamadanState.Running).day)
    }

    @Test fun anAnnouncementMovesTheCount() {
        val bangladesh = c.with(RAMADAN, day("2027-02-09"))
        assertEquals(46, (on("2026-12-25", bangladesh) as RamadanState.Coming).days)
        assertEquals(1, (on("2027-02-08", bangladesh) as RamadanState.Coming).days)
        assertEquals(1, (on("2027-02-09", bangladesh) as RamadanState.Running).day)
    }

    @Test fun theEndIsToldForTwoDaysOnlyThenTheNextOneIsCountedTo() {
        val last = c.days(RAMADAN)!!.last()
        assertTrue((RamadanState.on(last, c) as RamadanState.Running).mayEnd)
        for (i in 1L..2L) assertTrue(RamadanState.on(last.plusDays(i), c) is RamadanState.Ended)
        assertEquals(HijriMonth(1449, 9), (RamadanState.on(last.plusDays(3), c) as RamadanState.Coming).month)
    }

    /** The tile on Today: from sixty days before, not while Ramadan lasts, and on the first two days of Shawwal; every year. */
    @Test fun theTileOnTodayComesAndGoesEveryYear() {
        fun tile(day: LocalDate, calendar: HijriCalendar = c) = RamadanState.on(day, calendar)!!.hasTile()
        for (month in listOf(RAMADAN, HijriMonth(1449, 9))) {
            val days = c.days(month)!!
            assertEquals(listOf(false, true, true), listOf(61L, 60L, 1L).map { tile(days.first().minusDays(it)) })
            assertEquals(listOf(false, false), listOf(tile(days.first()), tile(days.last())))
            assertEquals(listOf(true, true, false), listOf(1L, 2L, 3L).map { tile(days.last().plusDays(it)) })
        }
        // By the calendar as the user corrected it.
        val later = c.with(RAMADAN, day("2027-02-09"))
        assertFalse(tile(day("2026-12-10"), later))
        assertTrue(tile(day("2026-12-11"), later))
    }

    @Test fun everyDayOfTwoYearsHasAState() {
        var before: RamadanState? = null
        for (i in 0L..730L) {
            val s = RamadanState.on(day("2026-12-25").plusDays(i), c)!!
            (before as? RamadanState.Coming)?.let { b -> if (b.days > 1) assertEquals(b.days - 1, (s as RamadanState.Coming).days) else assertTrue(s is RamadanState.Running) }
            before = s
        }
    }
}

class FastTimesTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val place = PrayerSettings(23.71, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI, zone = dhaka)
    private val date = day("2027-02-10")
    private val times = PrayerTimes.on(date, place)!!

    @Test fun withoutAChoiceTheyAreFajrAndMaghribThemselves() {
        val f = FastTimes.of(times, 0, 0)!!
        assertEquals(times[Prayer.FAJR], f.suhoorEnds)
        assertEquals(times[Prayer.MAGHRIB], f.iftar)
    }

    @Test fun careMovesThemAndLeavesThePrayerTimes() {
        val f = FastTimes.of(times, 2, 3)!!
        assertEquals(2, Duration.between(f.suhoorEnds, f.fajr).toMinutes())
        assertEquals(3, Duration.between(f.maghrib, f.iftar).toMinutes())
        assertEquals(times[Prayer.FAJR], f.fajr)
        assertEquals("never after Fajr", times[Prayer.FAJR], FastTimes.of(times, -5, -5)!!.suhoorEnds)
    }

    @Test fun whatComesNextFollowsTheDay() {
        val on = { d: LocalDate -> FastTimes.of(PrayerTimes.on(d, place)!!, 0, 0) }
        fun at(h: Int, m: Int = 0) = date.atTime(h, m).atZone(dhaka).toInstant()
        assertEquals(false to date, NextFastTime.after(at(3), date, on)!!.let { it.iftar to it.day })
        assertEquals(true to date, NextFastTime.after(at(12), date, on)!!.let { it.iftar to it.day })
        assertEquals(false to date.plusDays(1), NextFastTime.after(at(20), date, on)!!.let { it.iftar to it.day })
        assertNull("nothing after the last Iftar", NextFastTime.after(at(20), date) { if (it == date) on(it) else null })
    }

    /** The Islamic Foundation's times for Dhaka as printed in the newspapers: Fajr 5:21, Iftar 5:52 on 9 February 2027. */
    @Test fun theTimesForDhakaAreCloseToTheAnnouncedOnes() {
        val t = PrayerTimes.on(day("2027-02-09"), place)!!.mapValues { it.value.atZone(dhaka).toLocalTime() }
        assertTrue("${t[Prayer.FAJR]}", Duration.between(t[Prayer.FAJR], LocalTime.of(5, 21)).abs().toMinutes() <= 2)
        assertTrue("${t[Prayer.MAGHRIB]}", Duration.between(t[Prayer.MAGHRIB], LocalTime.of(5 + 12, 52)).abs().toMinutes() <= 2)
    }
}

class PlacesTest {
    private class City(val name: String, val lat: Double, val lon: Double, val zone: String)
    private val cities = listOf(
        City("Doha", 25.29, 51.53, "Asia/Qatar"), City("Dhaka", 23.81, 90.41, "Asia/Dhaka"), City("London", 51.51, -0.13, "Europe/London"),
        City("New York", 40.71, -74.01, "America/New_York"), City("Oslo", 59.91, 10.75, "Europe/Oslo"),
    )

    @Test fun everyMethodGivesOrderedTimesOnTheRightDayAllYear() {
        for (c in cities) for (m in CalculationMethod.entries) for (asr in AsrRule.entries) for (d in 0L until 365 step 9) {
            val zone = ZoneId.of(c.zone)
            val date = day("2027-01-01").plusDays(d)
            val t = PrayerTimes.on(date, PrayerSettings(c.lat, c.lon, m, asr, zone = zone))
            assertNotNull("${c.name} $m $date", t)
            val order = Prayer.entries.map { t!!.getValue(it) }
            assertEquals("${c.name} $m $asr $date", order.sorted(), order)
            for (p in listOf(Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB)) assertEquals("${c.name} $m $p", date, t!!.getValue(p).atZone(zone).toLocalDate())
        }
    }

    @Test fun hanafiAsrIsLater() = cities.forEach { c ->
        fun asr(r: AsrRule) = PrayerTimes.on(day("2027-03-20"), PrayerSettings(c.lat, c.lon, CalculationMethod.MWL, r))!!.getValue(Prayer.ASR)
        assertTrue(c.name, asr(AsrRule.HANAFI) > asr(AsrRule.STANDARD))
    }

    /** When the clocks change, the sun does not: midday moves by an hour on the clock and by seconds in fact. */
    @Test fun summerTimeMovesTheClockAndNotTheSun() {
        for ((c, change) in listOf(cities[2] to "2027-03-28", cities[2] to "2027-10-31", cities[3] to "2027-03-14", cities[3] to "2027-11-07")) {
            val zone = ZoneId.of(c.zone)
            fun noon(d: LocalDate) = PrayerTimes.on(d, PrayerSettings(c.lat, c.lon, CalculationMethod.ISNA, AsrRule.STANDARD, zone = zone))!!.getValue(Prayer.DHUHR)
            val before = noon(day(change).minusDays(1))
            val after = noon(day(change))
            assertTrue(Math.abs(Duration.between(before, after).toMinutes() - 24 * 60) <= 1)
            val clock = Duration.between(before.atZone(zone).toLocalTime(), after.atZone(zone).toLocalTime()).toMinutes()
            assertTrue("${c.name} $change $clock", Math.abs(clock) in 59..61)
        }
    }

    @Test fun theRuleForShortNightsChangesOnlyFajrAndIsha() {
        val oslo = PrayerSettings(59.91, 10.75, CalculationMethod.MWL, AsrRule.STANDARD)
        val all = HighLatitude.entries.map { PrayerTimes.on(day("2027-06-21"), oslo.copy(highLatitude = it))!! }
        assertNotEquals(all[0][Prayer.FAJR], all[1][Prayer.FAJR])
        assertNotEquals(all[1][Prayer.ISHA], all[2][Prayer.ISHA])
        for (p in listOf(Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB)) assertEquals(1, all.map { it[p] }.distinct().size)
        assertTrue(HighLatitude.matters(59.91, CalculationMethod.MWL))
        assertFalse(HighLatitude.matters(59.91, CalculationMethod.MOONSIGHTING))
        assertFalse(HighLatitude.matters(23.8, CalculationMethod.KARACHI))
    }

    @Test fun theCalculatedTimesStayKnownBesideTheUsersOwn() {
        val s = PrayerSettings(25.29, 51.53, CalculationMethod.QATAR, AsrRule.STANDARD, mapOf(Prayer.FAJR to -2))
        val date = day("2027-02-10")
        assertEquals(PrayerTimes.on(date, s.copy(adjustments = emptyMap())), PrayerTimes.on(date, s.calculated))
        assertEquals(-2, Duration.between(PrayerTimes.on(date, s.calculated)!![Prayer.FAJR], PrayerTimes.on(date, s)!![Prayer.FAJR]).toMinutes())
    }
}

class RamadanRemindersTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val place = PrayerSettings(23.71, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI, zone = zone)
    private val c = HijriCalendar()
    private val times = { d: LocalDate -> PrayerTimes.on(d, place) }
    private val fast = { d: LocalDate -> if (c.monthOf(d)?.month == Hijri.RAMADAN) FastTimes.of(times(d)!!, 3, 0) else null }
    private val first = { d: LocalDate -> c.of(d)?.let { it.month == 9 && it.day == 1 } == true }
    private fun next(s: ReminderSettings, at: String) = Reminders.next(java.time.LocalDateTime.parse(at).atZone(zone), s, prayerTimes = times, fast = fast, ramadanFrom = first)
    private fun Instant.clock() = atZone(zone).toLocalDateTime().withSecond(0).toString()

    @Test fun suhoorAndIftarComeOnlyInRamadan() {
        val s = ReminderSettings(suhoorOn = true, suhoorLead = 30, iftarOn = true)
        assertNull(next(s, "2027-01-10T01:00"))
        val suhoor = next(s, "2027-02-10T01:00")!!
        assertEquals(listOf(ReminderKind.SUHOOR), suhoor.kinds)
        assertEquals(Duration.ofMinutes(33), Duration.between(suhoor.at, times(day("2027-02-10"))!![Prayer.FAJR]))
        assertEquals(listOf(ReminderKind.IFTAR), next(s, "2027-02-10T12:00")!!.kinds)
        assertEquals("the first Suhoor is on the first day, not after the last", "2027-02-08", next(s, "2027-02-07T12:00")!!.at.clock().take(10))
        assertNull(next(s, c.days(RAMADAN)!!.last().toString() + "T20:00"))
    }

    @Test fun iftarAndMaghribShareOneMoment() {
        val n = next(ReminderSettings(prayersOn = true, iftarOn = true), "2027-02-10T17:00")!!
        assertEquals(setOf(ReminderKind.MAGHRIB, ReminderKind.IFTAR), n.kinds.toSet())
    }

    @Test fun theEveningBeforeRamadanIsToldOnce() {
        val s = ReminderSettings(ramadanOn = true)
        val n = next(s, "2027-02-06T12:00")!!
        assertEquals(listOf(ReminderKind.RAMADAN), n.kinds)
        assertEquals("2027-02-07", n.at.clock().take(10))
        assertNull(next(s, "2027-02-07T23:00"))
    }

    @Test fun sunriseIsToldOnlyWhenAskedForAndIsNoPrayer() {
        assertEquals(listOf(ReminderKind.SUNRISE), next(ReminderSettings(sunriseOn = true), "2027-01-10T01:00")!!.kinds)
        assertNull(ReminderKind.SUNRISE.prayer)
    }
}
