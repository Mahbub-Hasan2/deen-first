// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.domain.DayPart
import app.deenfirst.domain.Prayer
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun theSunIsUpFromSunriseToMaghrib() {
        // Fajr 100, sunrise 200, Dhuhr 300, Asr 400, Maghrib 500, Isha 600
        fun sun(second: Long) = DayPart.sunAt(Instant.ofEpochSecond(second), times)!!
        assertEquals(listOf(-1f, -1f, -0.5f, 0f, 0.5f, 1f, 1.5f, 2f, 2f), listOf(50L, 100, 150, 200, 350, 500, 550, 600, 900).map(::sun))
        assertEquals(1f / 3, sun(300), 1e-4f)
    }

    @Test
    fun withoutTheFourTimesThereIsNoWayOfTheSun() {
        assertNull(DayPart.sunAt(Instant.EPOCH, times - Prayer.SUNRISE))
        assertNull("times in a wrong order", DayPart.sunAt(Instant.EPOCH, times + (Prayer.ISHA to Instant.ofEpochSecond(500))))
    }
}
