// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import androidx.room.Room
import com.duljah.app.data.SalahRepository
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.Salah
import com.duljah.app.domain.SalahCompany
import com.duljah.app.domain.SalahMark
import com.duljah.app.domain.SalahPeriod
import com.duljah.app.domain.SalahState
import com.duljah.app.domain.SalahSummary
import com.duljah.app.domain.runningPrayer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SalahTest {
    private val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication() as Context, UserDatabase::class.java).build()
    private val salah = SalahRepository(db)
    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val inDhaka = PrayerSettings(23.81, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI, zone = dhaka)
    private val day = LocalDate.of(2026, 12, 24)
    private fun at(h: Int, m: Int, date: LocalDate = day, zone: ZoneId = dhaka): Instant = date.atTime(h, m).atZone(zone).toInstant()

    @After fun close() = db.close()

    @Test fun sunriseIsNotAPrayer() {
        assertEquals(listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"), Salah.PRAYERS.map { it.name })
        try { runBlocking { salah.set(day, Prayer.SUNRISE, SalahMark(SalahState.DONE)) }; fail("sunrise was marked") } catch (_: IllegalArgumentException) {}
    }

    @Test fun ishaAfterMidnightBelongsToTheEveningBefore() {
        assertEquals(day, Salah.day(at(23, 59), dhaka, inDhaka))
        assertEquals(day.minusDays(1), Salah.day(at(0, 0), dhaka, inDhaka))
        val fajr = PrayerTimes.on(day, inDhaka)!!.getValue(Prayer.FAJR)
        assertEquals(day.minusDays(1), Salah.day(fajr.minusSeconds(1), dhaka, inDhaka))
        assertEquals(day, Salah.day(fajr, dhaka, inDhaka))
    }

    @Test fun aPrayerRunsUntilTheNextAndFajrOnlyUntilSunrise() {
        val t = PrayerTimes.on(day, inDhaka)!!
        fun running(now: Instant) = runningPrayer(now, dhaka, inDhaka)
        assertEquals(Prayer.ISHA, running(at(0, 30)))
        assertEquals(Prayer.FAJR, running(t.getValue(Prayer.FAJR)))
        assertNull(running(t.getValue(Prayer.SUNRISE)))
        assertEquals(Prayer.DHUHR, running(t.getValue(Prayer.ASR).minusSeconds(1)))
        assertEquals(Prayer.ISHA, running(at(23, 59)))
    }

    @Test fun withoutAPlaceTheDayChangesAtMidnight() {
        assertEquals(day, Salah.day(at(0, 0), dhaka, null))
        assertEquals(day.minusDays(1), Salah.day(at(0, 0).minusSeconds(1), dhaka, null))
        // Tromso in December: no sunrise, so no times either.
        val oslo = ZoneId.of("Europe/Oslo")
        val polar = PrayerSettings(69.65, 18.96, CalculationMethod.MWL, AsrRule.STANDARD, zone = oslo)
        assertEquals(day, Salah.day(at(0, 30, zone = oslo), oslo, polar))
    }

    @Test fun theDayFollowsTheClockOfThePlace() {
        val now = at(3, 0)
        val york = ZoneId.of("America/New_York")
        assertEquals(day.minusDays(1), Salah.day(now, york, PrayerSettings(40.71, -74.01, CalculationMethod.ISNA, AsrRule.STANDARD, zone = york)))
        assertEquals("the night the clocks go forward has a day like any other", LocalDate.of(2026, 3, 29),
            Salah.day(at(12, 0, LocalDate.of(2026, 3, 29), ZoneId.of("Europe/London")), ZoneId.of("Europe/London"),
                PrayerSettings(51.51, -0.13, CalculationMethod.MOONSIGHTING, AsrRule.HANAFI, zone = ZoneId.of("Europe/London"))))
    }

    @Test fun futureDaysCannotBeMarkedAndPastDaysCan() {
        assertTrue(Salah.canMark(day, day))
        assertTrue(Salah.canMark(day.minusYears(1), day))
        assertFalse(Salah.canMark(day.plusDays(1), day))
    }

    @Test fun onlyTheUserMarksAndEveryMarkCanBeCorrected() = runBlocking {
        assertTrue(salah.since(day.minusYears(1)).first().isEmpty())
        salah.set(day, Prayer.FAJR, SalahMark(SalahState.DONE))
        salah.set(day.minusDays(9), Prayer.ISHA, SalahMark(SalahState.LATE, SalahCompany.ALONE))
        assertEquals(mapOf(Prayer.FAJR to SalahMark(SalahState.DONE)), salah.since(day).first()[day])
        salah.set(day, Prayer.FAJR, SalahMark(SalahState.ON_TIME, SalahCompany.JAMAAH))
        assertEquals(SalahMark(SalahState.ON_TIME, SalahCompany.JAMAAH), salah.since(day).first()[day]!![Prayer.FAJR])
        assertEquals(setOf(day.minusDays(9), day), salah.since(day.minusDays(9)).first().keys)
        salah.set(day, Prayer.FAJR, null)
        salah.set(day.minusDays(9), Prayer.ISHA, null)
        assertTrue(salah.isEmpty.first())
    }

    @Test fun weeksBeginOnSaturdayAndMonthsAreWhole() {
        val weeks = SalahPeriod.weeks(2, day)
        assertEquals(listOf(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 19)), weeks.map { it.from })
        assertEquals(LocalDate.of(2026, 12, 25), weeks.last().to)
        assertEquals(LocalDate.of(2026, 12, 26), SalahPeriod.weeks(1, LocalDate.of(2026, 12, 26)).single().from)
        val months = SalahPeriod.months(3, LocalDate.of(2027, 2, 14))
        assertEquals(listOf("2026-12-01", "2027-01-01", "2027-02-01"), months.map { it.from.toString() })
        assertEquals("2027-02-28", months.last().to.toString())
    }

    @Test fun aSummaryCountsOnlyWhatWasRecorded() {
        val marks = mapOf(
            day to mapOf(Prayer.FAJR to SalahMark(SalahState.ON_TIME, SalahCompany.JAMAAH), Prayer.ASR to SalahMark(SalahState.LATE, SalahCompany.ALONE)),
            day.minusDays(1) to mapOf(Prayer.FAJR to SalahMark(SalahState.DONE)),
            day.minusDays(30) to mapOf(Prayer.FAJR to SalahMark(SalahState.LATE)),
        )
        val s = SalahSummary.of(marks, SalahPeriod.weeks(1, day).single())
        assertEquals(SalahSummary(onTime = 1, late = 1, untimed = 1, jamaah = 1, alone = 1, perPrayer = mapOf(Prayer.FAJR to 2, Prayer.ASR to 1)), s)
        assertEquals(3, s.recorded)
        assertEquals(0, SalahSummary.of(emptyMap(), SalahPeriod.months(1, day).single()).recorded)
    }
}
