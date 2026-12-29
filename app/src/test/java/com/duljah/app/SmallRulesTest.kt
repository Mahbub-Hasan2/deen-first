// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.Cities
import com.duljah.app.domain.DayState
import com.duljah.app.domain.DayStates
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.UsageStep
import com.duljah.app.domain.UsageStep.Kind.CLOSED
import com.duljah.app.domain.UsageStep.Kind.OPENED
import com.duljah.app.domain.UsageStep.Kind.PHONE_SLEEPS
import com.duljah.app.domain.UsageTime
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmallRulesTest {
    private fun step(second: Int, app: String, screen: String, kind: UsageStep.Kind) = UsageStep(second * 1000L, app, screen, kind)

    @Test fun movingBetweenScreensOfOneAppIsOneVisit() {
        val steps = listOf(step(0, "v", "A", OPENED), step(10, "v", "A", CLOSED), step(10, "v", "B", OPENED), step(40, "v", "B", CLOSED))
        assertEquals(40, UsageTime.seconds("v", steps, 100_000))
    }

    @Test fun timeStopsWhenThePhoneSleepsOrAnotherAppOpens() {
        val steps = listOf(
            step(0, "v", "A", OPENED), step(30, "", "", PHONE_SLEEPS), step(50, "v", "A", OPENED), step(60, "w", "X", OPENED), step(90, "v", "A", OPENED),
        )
        assertEquals(30 + 10 + 10, UsageTime.seconds("v", steps, 100_000))
        assertEquals(30, UsageTime.seconds("w", steps, 100_000))
        assertEquals(0, UsageTime.seconds("z", steps, 100_000))
    }

    @Test fun hijriDatesFollowTheCalculatedCalendar() {
        assertEquals(Hijri(1, 9, 1447), Hijri.ummAlQura(LocalDate.of(2026, 2, 18)))
        assertEquals(Hijri(30, 8, 1447).month, HijriCalendar(offsetDays = -1).of(LocalDate.of(2026, 2, 18))!!.month)
        assertEquals(Hijri(2, 9, 1447), HijriCalendar(offsetDays = 1).of(LocalDate.of(2026, 2, 18)))
    }

    @Test fun aDayIsNeverCalledFailed() {
        val done = GoalProgress(1, 1)
        val open = GoalProgress(0, 1)
        assertEquals(DayState.COMPLETE, DayStates.of(listOf(done, done), anyActivity = true, paused = false))
        assertEquals(DayState.PARTIAL, DayStates.of(listOf(done, open), anyActivity = true, paused = false))
        assertEquals(DayState.EMPTY, DayStates.of(emptyList(), anyActivity = false, paused = false))
        assertEquals(DayState.PAUSED, DayStates.of(emptyList(), anyActivity = false, paused = true))
    }

    private val cities by lazy { File("../content/assets/cities/cities.tsv").useLines { Cities.parse(it) } }

    @Test fun aPlaceIsFoundInAnyUsualSpelling() {
        fun first(text: String) = cities.search(text).first()
        assertEquals("BD", first("rajshahi").country)
        assertEquals("BD", first("গাজীপুর").country)
        assertEquals(first("Chittagong"), first("chattogram"))
        assertEquals("কুমিল্লা", first("cumilla").name("bn"))
        assertEquals("SA", first("Mecca").country)
        assertTrue(cities.search("a").isEmpty())
        assertTrue(cities.search("zzzzzz").isEmpty())
    }

    /** The 64 districts of Bangladesh, where most first users live, can all be typed in Bengali. */
    @Test fun everyDistrictOfBangladeshIsThere() {
        val bengali = File("../content/assets/cities/cities.tsv").readLines().filter { it.contains("\tBD\t") && it.substringBefore('\t').any { c -> c in '\u0980'..'\u09FF' } }
        assertEquals(64, bengali.size)
        bengali.forEach { line ->
            val (_, _, lat, lon) = line.split('\t')
            assertTrue(line, lat.toDouble() in 20.5..26.7 && lon.toDouble() in 88.0..92.7)
        }
    }
}
