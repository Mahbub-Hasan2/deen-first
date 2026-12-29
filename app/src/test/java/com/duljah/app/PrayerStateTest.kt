// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerState
import com.duljah.app.domain.PrayerState.LATER
import com.duljah.app.domain.PrayerState.NEXT
import com.duljah.app.domain.PrayerState.NOW
import com.duljah.app.domain.PrayerState.PASSED
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerStateTest {
    private val times = Prayer.entries.withIndex().associate { (i, p) -> p to Instant.ofEpochSecond(100L * (i + 1)) }

    /** Fajr, Dhuhr, Asr, Maghrib and Isha; sunrise is at 200 and is not shown. */
    private fun at(second: Long) = PrayerState.of(Instant.ofEpochSecond(second), times).values.toList()

    @Test
    fun beforeFajrNothingHasBegun() = assertEquals(listOf(NEXT, LATER, LATER, LATER, LATER), at(50))

    @Test
    fun aPrayerBeginsExactlyAtItsTime() {
        assertEquals(listOf(NOW, NEXT, LATER, LATER, LATER), at(100))
        assertEquals(listOf(PASSED, PASSED, NOW, NEXT, LATER), at(499))
        assertEquals(listOf(PASSED, PASSED, PASSED, NOW, NEXT), at(500))
    }

    @Test
    fun fajrEndsAtSunrise() = assertEquals(listOf(PASSED, NEXT, LATER, LATER, LATER), at(200))

    @Test
    fun afterIshaTheNextPrayerIsNotOnThisDay() = assertEquals(listOf(PASSED, PASSED, PASSED, PASSED, NOW), at(900))
}
