// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.DayPart
import com.duljah.app.domain.Prayer
import com.duljah.app.ui.today.moonShare
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class DayPartTest {
    private val times = Prayer.entries.associateWith { Instant.ofEpochSecond((it.ordinal + 1) * 100L) }
    private fun at(second: Long) = DayPart.at(Instant.ofEpochSecond(second), times)

    @Test
    fun skyFollowsThePrayerTimes() {
        assertEquals(
            listOf(DayPart.NIGHT, DayPart.DAWN, DayPart.DAY, DayPart.DAY, DayPart.AFTERNOON, DayPart.DUSK, DayPart.NIGHT),
            (0..6).map { at(it * 100L + 50) },
        )
        assertEquals("a time itself already belongs to the next part", DayPart.DAWN, at(100))
    }

    @Test
    fun missingTimesNeverFail() {
        assertEquals(DayPart.NIGHT, DayPart.at(Instant.EPOCH, emptyMap()))
        (0..23).forEach { DayPart.at(it) }
        assertEquals(DayPart.NIGHT, DayPart.at(2))
        assertEquals(DayPart.DAY, DayPart.at(12))
    }

    @Test
    fun theDayWalksFromFajrToIshaInEqualSteps() {
        val at = listOf(100L, 200, 400, 500, 600).map(java.time.Instant::ofEpochSecond)
        fun way(second: Long) = DayPart.wayOf(java.time.Instant.ofEpochSecond(second), at)
        assertEquals(0f, way(50), 0f)
        assertEquals(0f, way(100), 0f)
        assertEquals(0.375f, way(300), 1e-4f)
        assertEquals(0.5f, way(400), 1e-4f)
        assertEquals(1f, way(600), 0f)
        assertEquals(1f, way(900), 0f)
    }

    @Test
    fun theMoonIsFullInTheMiddleOfTheMonth() {
        assertEquals(14.5, (1..30).filter { moonShare(it) > .98f }.average(), 1.0)
        assertEquals("growing", (1..14).map(::moonShare).sorted(), (1..14).map(::moonShare))
        assertEquals("shrinking", (15..29).map(::moonShare).sortedDescending(), (15..29).map(::moonShare))
        assert(moonShare(1) < .02f && moonShare(29) < .02f)
    }
}
