// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.AsrRule
import com.duljah.app.domain.CalculationMethod
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerSettings
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.RegionalProfile
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesTest {
    /** Kept from the app's first release, so that a library update cannot move the times unnoticed
     * (Malaysia and Indonesia were later fitted to the published timetables). Minutes after 00:00 UTC. */
    private val reference = """
Dhaka,23.81,90.41,KARACHI,HANAFI,2026-03-20,-72,3,366,628,729,805
Dhaka,23.81,90.41,KARACHI,HANAFI,2026-06-21,-136,-48,360,641,768,856
Dhaka,23.81,90.41,KARACHI,HANAFI,2026-12-24,-43,38,358,582,678,759
Makkah,21.42,39.83,MAKKAH,STANDARD,2026-03-20,129,205,568,773,932,1022
Makkah,21.42,39.83,MAKKAH,STANDARD,2026-06-21,71,159,562,762,966,1056
Makkah,21.42,39.83,MAKKAH,STANDARD,2026-12-24,154,235,560,744,885,975
Cairo,30.04,31.24,EGYPT,STANDARD,2026-03-20,152,239,603,810,966,1044
Cairo,30.04,31.24,EGYPT,STANDARD,2026-06-21,68,174,597,812,1019,1113
Cairo,30.04,31.24,EGYPT,STANDARD,2026-12-24,195,288,595,763,901,984
NewYork,40.71,-74.01,ISNA,STANDARD,2026-03-20,584,659,1023,1230,1388,1464
NewYork,40.71,-74.01,ISNA,STANDARD,2026-06-21,465,565,1018,1258,1471,1571
NewYork,40.71,-74.01,ISNA,STANDARD,2026-12-24,656,738,1016,1156,1293,1376
Jakarta,-6.21,106.85,MWL,STANDARD,2026-03-20,-132,-63,300,490,663,728
Jakarta,-6.21,106.85,MWL,STANDARD,2026-06-21,-134,-59,294,496,647,718
Jakarta,-6.21,106.85,MWL,STANDARD,2026-12-24,-159,-83,292,499,667,738
London,51.51,-0.13,MWL,HANAFI,2026-03-20,250,363,728,976,1094,1201
London,51.51,-0.13,MWL,HANAFI,2026-06-21,91,223,722,1060,1222,1347
London,51.51,-0.13,MWL,HANAFI,2026-12-24,361,485,720,849,955,1073
KualaLumpur,3.14,101.69,MALAYSIA,STANDARD,2026-03-20,-110,-43,323,508,685,754
KualaLumpur,3.14,101.69,MALAYSIA,STANDARD,2026-06-21,-129,-55,317,523,685,761
KualaLumpur,3.14,101.69,MALAYSIA,STANDARD,2026-12-24,-120,-47,315,518,672,747
Jakarta,-6.21,106.85,INDONESIA,STANDARD,2026-03-20,-137,-67,304,493,667,736
Jakarta,-6.21,106.85,INDONESIA,STANDARD,2026-06-21,-139,-63,298,499,651,725
Jakarta,-6.21,106.85,INDONESIA,STANDARD,2026-12-24,-165,-87,296,502,671,746
Rabat,34.01,-6.83,MOROCCO,STANDARD,2026-03-20,303,388,760,963,1124,1198
Rabat,34.01,-6.83,MOROCCO,STANDARD,2026-06-21,205,313,754,974,1187,1280
Rabat,34.01,-6.83,MOROCCO,STANDARD,2026-12-24,356,447,752,906,1049,1128
Istanbul,41.01,28.95,TURKEY,STANDARD,2026-03-20,156,241,617,822,983,1063
Istanbul,41.01,28.95,TURKEY,STANDARD,2026-06-21,24,145,611,851,1067,1178
Istanbul,41.01,28.95,TURKEY,STANDARD,2026-12-24,228,320,609,747,888,974
Doha,25.29,51.53,QATAR,STANDARD,2026-03-20,82,158,521,728,885,975
Doha,25.29,51.53,QATAR,STANDARD,2026-06-21,15,104,516,718,927,1017
Doha,25.29,51.53,QATAR,STANDARD,2026-12-24,115,196,513,691,830,920
Amman,31.96,35.95,JORDAN,STANDARD,2026-03-20,139,220,584,791,953,1029
Amman,31.96,35.95,JORDAN,STANDARD,2026-06-21,50,151,578,798,1010,1106
Amman,31.96,35.95,JORDAN,STANDARD,2026-12-24,186,274,576,739,883,965
London,51.51,-0.13,MOONSIGHTING,STANDARD,2026-03-20,270,363,733,927,1097,1171
London,51.51,-0.13,MOONSIGHTING,STANDARD,2026-06-21,103,223,727,985,1225,1302
London,51.51,-0.13,MOONSIGHTING,STANDARD,2026-12-24,384,485,725,819,958,1053
Moscow,55.75,37.62,RUSSIA,STANDARD,2026-03-20,101,212,577,770,943,1047
Moscow,55.75,37.62,RUSSIA,STANDARD,2026-06-21,-59,45,571,843,1098,1195
Moscow,55.75,37.62,RUSSIA,STANDARD,2026-12-24,232,359,569,647,779,898
Sydney,-33.87,151.21,MWL,STANDARD,2026-03-20,-326,-242,124,330,487,565
Sydney,-33.87,151.21,MWL,STANDARD,2026-06-21,-270,-180,118,276,414,498
Sydney,-33.87,151.21,MWL,STANDARD,2026-12-24,-422,-318,116,340,547,644
    """.trim().lines()

    @Test fun agreesWithAnEstablishedLibraryToTheMinute() {
        reference.forEach { line ->
            val c = line.trim().split(",")
            val date = LocalDate.parse(c[5])
            val s = PrayerSettings(c[1].toDouble(), c[2].toDouble(), CalculationMethod.valueOf(c[3]), AsrRule.valueOf(c[4]))
            val times = PrayerTimes.on(date, s)!!
            Prayer.entries.forEachIndexed { i, p ->
                val minutes = Duration.between(date.atStartOfDay().toInstant(ZoneOffset.UTC), times.getValue(p)).toMinutes()
                assertTrue("$line $p: $minutes", abs(minutes - c[6 + i].toLong()) <= 1)
            }
        }
    }

    /** The timetables that the authorities themselves publish, on the clock of the place, with its summer time. */
    @Test fun agreesWithPublishedTimetables() {
        val off = java.io.File("src/test/resources/published-prayer-times.csv").readLines().filter { it.isNotBlank() && !it.startsWith("#") }.flatMap { line ->
            val c = line.split(",")
            val zone = java.time.ZoneId.of(c[3])
            val date = LocalDate.parse(c[6])
            val times = PrayerTimes.on(date, PrayerSettings(c[1].toDouble(), c[2].toDouble(), CalculationMethod.valueOf(c[4]), AsrRule.valueOf(c[5]), zone = zone))!!
            Prayer.entries.mapIndexedNotNull { i, p ->
                val minutes = Duration.between(date.atTime(java.time.LocalTime.parse(c[7 + i])).atZone(zone).toInstant(), times.getValue(p)).toMinutes()
                if (abs(minutes) <= 2) null else "${c[0]} $date $p: $minutes"
            }
        }
        assertEquals("", off.joinToString("\n"))
    }

    @Test fun theUsersOwnMinutesAreAdded() {
        val s = PrayerSettings(23.81, 90.41, CalculationMethod.KARACHI, AsrRule.HANAFI)
        val date = LocalDate.of(2026, 12, 24)
        val before = PrayerTimes.on(date, s)!!
        val after = PrayerTimes.on(date, s.copy(adjustments = mapOf(Prayer.ISHA to 7, Prayer.FAJR to -3)))!!
        assertEquals(7L, Duration.between(before.getValue(Prayer.ISHA), after.getValue(Prayer.ISHA)).toMinutes())
        assertEquals(-3L, Duration.between(before.getValue(Prayer.FAJR), after.getValue(Prayer.FAJR)).toMinutes())
        assertEquals(before.getValue(Prayer.ASR), after.getValue(Prayer.ASR))
    }

    @Test fun timesAreAlwaysInOrder() {
        for (day in 0L until 365 step 5) for (lat in listOf(-45.0, 0.0, 23.8, 51.5, 58.0)) {
            val t = PrayerTimes.on(LocalDate.of(2026, 1, 1).plusDays(day), PrayerSettings(lat, 90.0, CalculationMethod.MWL, AsrRule.HANAFI))!!
            assertEquals(Prayer.entries.toList(), Prayer.entries.sortedBy { t.getValue(it) })
        }
    }

    @Test fun noTimesAreInventedWhereTheSunDoesNotSet() {
        val tromso = PrayerSettings(69.65, 18.96, CalculationMethod.MWL, AsrRule.STANDARD)
        assertNull(PrayerTimes.on(LocalDate.of(2026, 6, 21), tromso))
        assertNotNull(PrayerTimes.on(LocalDate.of(2026, 3, 21), tromso))
    }

    @Test fun ishaIsLaterInRamadanInTheMakkahCalendar() {
        val s = PrayerSettings(21.42, 39.83, CalculationMethod.MAKKAH, AsrRule.STANDARD)
        fun gap(d: LocalDate) = PrayerTimes.on(d, s)!!.let { Duration.between(it.getValue(Prayer.MAGHRIB), it.getValue(Prayer.ISHA)).toMinutes() }
        assertEquals(120L, gap(LocalDate.of(2026, 3, 1)))
        assertEquals(90L, gap(LocalDate.of(2026, 12, 24)))
    }

    @Test fun theStartingMethodFollowsTheCountry() {
        assertEquals(CalculationMethod.KARACHI, RegionalProfile.methodIn("BD"))
        assertEquals(CalculationMethod.MAKKAH, RegionalProfile.methodIn("SA"))
        assertEquals(CalculationMethod.MALAYSIA, RegionalProfile.methodIn("MY"))
        assertEquals(CalculationMethod.MWL, RegionalProfile.methodIn(null))
        assertEquals(AsrRule.HANAFI, RegionalProfile.asrIn("BD"))
        assertEquals(AsrRule.STANDARD, RegionalProfile.asrIn("SA"))
    }

    /** Midday must be near 12 on the city's own clock: a wrong time zone in the list would show at once. */
    @Test fun everyCityHasTheClockOfItsPlace() {
        val date = LocalDate.of(2026, 12, 24)
        java.io.File("../content/assets/cities/cities.tsv").forEachLine { line ->
            val (_, _, lat, lon, zone) = line.split('	')
            val s = PrayerSettings(lat.toDouble(), lon.toDouble(), CalculationMethod.MWL, AsrRule.STANDARD, zone = java.time.ZoneId.of(zone))
            val noon = (PrayerTimes.on(date, s) ?: return@forEachLine).getValue(Prayer.DHUHR).atZone(java.time.ZoneId.of(zone))
            assertTrue("$line: $noon", noon.toLocalDate() == date && noon.hour * 60 + noon.minute in 10 * 60 + 45..15 * 60 + 15)
        }
    }
}
