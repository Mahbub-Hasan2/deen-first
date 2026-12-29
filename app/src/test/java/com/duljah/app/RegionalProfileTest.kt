// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.Cities
import com.duljah.app.data.Place
import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.HighLatitude
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.RegionalProfile
import com.duljah.app.domain.TimeDifference
import com.duljah.app.ui.prayer.zoneText
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class RegionalProfileTest {
    private val qatar = ZoneId.of("Asia/Qatar")
    private val christmas = LocalDate.of(2026, 12, 25)
    private fun clock(date: LocalDate, s: PrayerSettings) = PrayerTimes.on(date, s)!!.mapValues { it.value.atZone(s.zone!!).toLocalTime() }

    /** What Google showed for "Qatar" on 25 December 2026, based on Umm al-Qura. A case for comparison, not an official timetable. */
    private val google = listOf("04:54", "06:18", "11:35", "14:33", "16:52", "18:22").map(LocalTime::parse)

    /** The page named the country and no city. With one point for the whole country, the same method gives the same six times. */
    @Test fun theTimesOfGoogleComeFromTheMiddleOfTheCountryAndUmmAlQura() {
        val middle = PrayerSettings(25.354826, 51.183884, CalculationMethod.MAKKAH, AsrRule.STANDARD, zone = qatar)
        assertEquals(google, clock(christmas, middle).values.toList())
        // In Doha the sun is earlier; the method of Qatar differs from Umm al-Qura at Fajr only.
        val doha = middle.copy(latitude = 25.29, longitude = 51.53)
        assertEquals(listOf("04:53", "06:17", "11:34", "14:31", "16:51", "18:21").map(LocalTime::parse), clock(christmas, doha).values.toList())
        assertEquals(listOf("04:55", "06:17", "11:34", "14:31", "16:51", "18:21").map(LocalTime::parse), clock(christmas, doha.copy(method = CalculationMethod.QATAR)).values.toList())
    }

    @Test fun whatTheAppSaysAboutAComparisonIsTrue() {
        val countries = mapOf("Ankara" to "TR", "Doha" to "QA", "Dubai" to "AE", "Jakarta" to "ID", "Melaka" to "MY", "Kuwait City" to "KW", "London" to "GB", "Makkah" to "SA", "Singapore" to "SG")
        val lines = File("src/test/resources/published-prayer-times.csv").readLines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split(",") }
        val found = lines.groupBy { countries.getValue(it[0]) }
        found.forEach { (country, all) ->
            val profile = RegionalProfile.of(country)!!
            val check = profile.check!!
            val days = all.filter { it[6].startsWith("${check.year}-") }
            assertEquals(country, check.days, days.size)
            val largest = days.maxOf { c ->
                val date = LocalDate.parse(c[6])
                assertEquals(country, profile.method.name, c[4])
                val times = clock(date, PrayerSettings(c[1].toDouble(), c[2].toDouble(), profile.method, AsrRule.valueOf(c[5]), zone = ZoneId.of(c[3])))
                val later = Prayer.entries.associateWith { Duration.between(times.getValue(it), LocalTime.parse(c[7 + it.ordinal])).toMinutes().toInt() }
                if (check.published.isNotEmpty()) assertEquals(country, check.published, later.filterValues { it != 0 })
                later.values.maxOf { abs(it) }
            }
            assertEquals(country, check.minutes, largest)
        }
        // Bangladesh has one day from the newspapers, tested in FastTimesTest.
        assertEquals(found.keys + "BD", RegionalProfile.countries.filter { RegionalProfile.of(it)!!.check != null }.toSet())
    }

    @Test fun qatarHasItsOwnMethodAndUmmAlQuraStaysAChoice() {
        val q = RegionalProfile.of("QA")!!
        assertEquals(CalculationMethod.QATAR, q.method)
        assertEquals(18.0, q.method.fajrAngle, 0.0)
        assertEquals(90, q.method.ishaMinutes)
        assertEquals(18.5, CalculationMethod.MAKKAH.fajrAngle, 0.0)
        val doha = PrayerSettings(25.29, 51.53, q.method, q.asr, mapOf(Prayer.FAJR to 9), qatar)
        for (day in 0L until 365) {
            val d = TimeDifference.between(LocalDate.of(2026, 1, 1).plusDays(day), doha, CalculationMethod.MAKKAH)!!.associate { it.prayer to it.minutes }
            assertTrue("$d", d.getValue(Prayer.FAJR) in -3..-1) // the user's own nine minutes are not in it
            listOf(Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB).forEach { assertEquals("$it", 0, d[it]) }
            assertTrue("$d", d[Prayer.ISHA] == 0 || d[Prayer.ISHA] == 30) // Ramadan
        }
    }

    /** The two methods with Maghrib after sunset, as AlAdhan gave them for Doha on this day (rounding may differ by a minute). */
    @Test fun maghribCanGoByAnAngle() {
        val s = PrayerSettings(25.29, 51.53, CalculationMethod.JAFARI, AsrRule.STANDARD, zone = qatar)
        val expected = mapOf(
            CalculationMethod.JAFARI to listOf("05:04", "06:17", "11:34", "14:31", "17:06", "17:54"),
            CalculationMethod.TEHRAN to listOf("04:56", "06:17", "11:34", "14:31", "17:09", "17:54"),
        )
        expected.forEach { (m, times) ->
            val all = clock(christmas, s.copy(method = m)).values.toList()
            all.zip(times.map(LocalTime::parse)).forEach { (a, b) -> assertTrue("$m $all", abs(Duration.between(a, b).toMinutes()) <= 1) }
        }
        val own = clock(christmas, s.copy(adjustments = mapOf(Prayer.MAGHRIB to 5)))
        assertEquals(5, Duration.between(clock(christmas, s)[Prayer.MAGHRIB], own[Prayer.MAGHRIB]).toMinutes())
    }

    /** Hanafi instead of the standard rule is the only setting that moves Asr alone, by three quarters of an hour. */
    @Test fun hanafiMovesOnlyAsr() {
        val s = PrayerSettings(25.29, 51.53, CalculationMethod.QATAR, AsrRule.STANDARD, zone = qatar)
        val a = clock(christmas, s)
        val b = clock(christmas, s.copy(asr = AsrRule.HANAFI))
        assertEquals(LocalTime.of(14, 31), a[Prayer.ASR])
        assertTrue("${b[Prayer.ASR]}", b.getValue(Prayer.ASR) in LocalTime.of(15, 14)..LocalTime.of(15, 16))
        assertEquals(a - Prayer.ASR, b - Prayer.ASR)
    }

    @Test fun anUnknownCountryGetsNoRegionalClaim() {
        assertNull(RegionalProfile.of(null))
        assertNull(RegionalProfile.of("FR"))
        assertEquals(CalculationMethod.MWL, RegionalProfile.methodIn("FR"))
    }

    @Test fun theZoneIsSaidWithItsSummerTime() {
        assertTrue(zoneText(ZoneId.of("Europe/London"), Instant.parse("2026-07-01T12:00:00Z")).contains("UTC+01:00"))
        assertTrue(zoneText(ZoneId.of("Europe/London"), Instant.parse("2026-12-01T12:00:00Z")).contains("UTC+00:00"))
        assertTrue(zoneText(qatar, Instant.parse("2026-12-01T12:00:00Z")).startsWith("Asia/Qatar"))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RegionalChoiceTest {
    private val app get() = RuntimeEnvironment.getApplication() as DuljahApp
    private suspend fun choices() = app.prayerPrefs.choices.first()

    @After fun tidy(): Unit = runBlocking { app.backup.deleteEverything() }

    @Test fun coordinatesFindTheProfileOfTheirRegion() = runBlocking {
        val cities = Cities.load(app)
        val expected = mapOf(
            (25.29 to 51.53) to CalculationMethod.QATAR, (25.29 to 51.42) to CalculationMethod.QATAR, (25.17 to 51.60) to CalculationMethod.QATAR,
            (23.81 to 90.41) to CalculationMethod.KARACHI, (51.51 to -0.13) to CalculationMethod.MOONSIGHTING, (40.71 to -74.01) to CalculationMethod.ISNA,
        )
        expected.forEach { (at, method) ->
            app.prayerPrefs.setPlace(cities.placeAt(at.first, at.second))
            assertEquals(method, choices().method)
            assertTrue(choices().isUsual)
        }
    }

    @Test fun aChosenMethodStaysAfterAMoveUntilTheUserRestores() = runBlocking {
        app.prayerPrefs.setPlace(Place(23.81, 90.41, "Dhaka", "BD", "Asia/Dhaka"))
        app.prayerPrefs.setMethod(CalculationMethod.MAKKAH)
        app.prayerPrefs.setAsr(AsrRule.HANAFI)
        app.prayerPrefs.setAdjustments(mapOf(Prayer.FAJR to 2))
        app.prayerPrefs.setHighLatitude(HighLatitude.SEVENTH)
        app.prayerPrefs.setSuhoorBefore(5)
        app.prayerPrefs.setPlace(Place(25.29, 51.53, "Doha", "QA", "Asia/Qatar"))
        assertEquals(CalculationMethod.MAKKAH, choices().method)
        assertFalse(choices().isUsual)
        // Suhoor and Iftar go by the same method as the prayers.
        val day = LocalDate.of(2027, 2, 10)
        assertEquals(PrayerTimes.on(day, choices().toSettings()!!)!![Prayer.FAJR], choices().fastOn(day)!!.fajr)
        app.prayerPrefs.restoreUsual()
        with(choices()) {
            assertEquals(CalculationMethod.QATAR, method)
            assertEquals(AsrRule.STANDARD, asr)
            assertTrue(isUsual)
            assertEquals("Doha", placeName)
            assertEquals(5, suhoorBefore)
        }
    }

    @Test fun aChoiceFromAnotherCountryIsSaidOnceAndOnlyTheUserDecides() = runBlocking {
        app.prayerPrefs.setPlace(Place(23.81, 90.41, "Dhaka", "BD", "Asia/Dhaka"))
        app.prayerPrefs.setAsr(AsrRule.HANAFI)
        assertNull("usual there", choices().worthAsking)
        app.prayerPrefs.setPlace(Place(25.29, 51.53, "Doha", "QA", "Asia/Qatar"))
        assertEquals("QA", choices().worthAsking?.country)
        assertEquals("nothing changes by itself", AsrRule.HANAFI, choices().asr)
        app.prayerPrefs.keepChoice(choices())
        assertNull(choices().worthAsking)
        assertEquals(AsrRule.HANAFI, choices().asr)
        app.prayerPrefs.setPlace(Place(21.42, 39.83, "Makkah", "SA", "Asia/Riyadh"))
        assertEquals("another country, asked again", "SA", choices().worthAsking?.country)
        app.prayerPrefs.setAdjustments(mapOf(Prayer.FAJR to 2))
        app.prayerPrefs.followCountry()
        assertEquals(AsrRule.STANDARD, choices().asr)
        assertEquals(mapOf(Prayer.FAJR to 2), choices().adjustments)
        assertNull(choices().worthAsking)
    }

    @Test fun aPlaceWithoutACountryIsNotGivenThePhonesCountry() = runBlocking {
        app.prayerPrefs.setPlace(Place(-40.0, -120.0, null, null, null))
        assertNull(choices().country)
        assertEquals(CalculationMethod.MWL, choices().method)
    }
}
