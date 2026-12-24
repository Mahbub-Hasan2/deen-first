// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.domain.DayPart
import app.deenfirst.domain.Prayer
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
}
