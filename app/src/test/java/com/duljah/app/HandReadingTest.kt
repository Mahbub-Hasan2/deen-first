// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.HandCount
import com.duljah.app.domain.HandCredit
import com.duljah.app.domain.HandReading
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.PhoneClock
import com.duljah.app.domain.UsageStep
import com.duljah.app.domain.UsageStep.Kind.CLOSED
import com.duljah.app.domain.UsageStep.Kind.OPENED
import com.duljah.app.domain.UsageStep.Kind.PHONE_SLEEPS
import com.duljah.app.domain.UsageTime
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The time of a reading with beads in the hand, and what of a number counts for the lock. */
class HandReadingTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private fun wall(hour: Int, minute: Int = 0, second: Int = 0, day: Int = 27) = LocalDateTime.of(2026, 12, day, hour, minute, second).atZone(zone).toInstant().toEpochMilli()
    private val start = PhoneClock(wall(12), 50_000_000, 3, zone)
    private val reading = HandReading(1, start)
    private fun after(seconds: Long, clock: Long = 0) = PhoneClock(start.wall + (seconds + clock) * 1000, start.running + seconds * 1000, 3, zone)
    private fun seconds(now: PhoneClock, away: Long = 0) = reading.seconds(now, away)

    @Test fun atMostOneCountsForEachSecond() {
        for (s in listOf(0, 1, 740, 7200)) {
            assertEquals(s, seconds(after(s.toLong())))
            assertEquals("above", s, HandCount.lockPart(s + 1, s))
            assertEquals("at", s, HandCount.lockPart(s, s))
            assertEquals("below", (s - 1).coerceAtLeast(0), HandCount.lockPart((s - 1).coerceAtLeast(0), s))
        }
        assertEquals(740, HandCount.lockPart(1000, 740))
        assertEquals(7200, HandCount.lockPart(99_999, 7200))
        assertEquals(1, HandCount.HAND_PER_SECOND)
    }

    @Test fun afterTwoHoursTheTimeStandsStill() {
        assertFalse(reading.standsStill(after(7199)))
        assertTrue(reading.standsStill(after(7200)))
        assertEquals(7200, seconds(after(7201)))
        assertEquals(7200, seconds(after(9 * 3600)))
        assertEquals(HandReading.MOST, reading.shown(after(9 * 3600)))
    }

    @Test fun changingThePhonesClockGainsNothing() {
        assertEquals(60, seconds(after(60, clock = 3 * 3600)))
        assertEquals("back on the same day", 60, seconds(after(60, clock = -3 * 3600)))
        assertEquals("into the next day", 60, seconds(after(60, clock = 24 * 3600)))
        assertTrue("into the day before", seconds(after(60, clock = -24 * 3600)) <= 60)
        assertEquals("just after midnight", 0, seconds(PhoneClock(wall(0, day = 28), start.running + 60_000, 3, zone)))
    }

    @Test fun whatWasBeforeMidnightBelongsToTheDayBefore() {
        val late = HandReading(1, PhoneClock(wall(23, 50), 1_000_000, 3, zone))
        fun later(minutes: Long) = PhoneClock(wall(23, 50) + minutes * 60_000, 1_000_000 + minutes * 60_000, 3, zone)
        assertEquals(9 * 60, late.seconds(later(9), 0))
        assertFalse(late.beganBeforeToday(later(9)))
        assertEquals("midnight", 0, late.seconds(later(10), 0))
        assertTrue(late.beganBeforeToday(later(10)))
        assertEquals(5 * 60, late.seconds(later(15), 0))
        assertEquals("only the time after midnight is looked at", wall(0, day = 28)..wall(0, 5, day = 28), late.counted(later(15)))
        assertEquals(7200, late.seconds(later(3 * 60), 0))
    }

    @Test fun afterARestartOnlyTheTimeSinceThenCounts() {
        assertEquals(120, seconds(PhoneClock(wall(12, 30), 120_000, 4, zone)))
        assertEquals(7200, seconds(PhoneClock(wall(23), 60_000_000, 4, zone)))
        assertEquals("a phone that does not say how often it was started", 120, seconds(PhoneClock(wall(12, 30), 120_000, 3, zone)))
    }

    @Test fun theTimeInAChosenAppIsTakenOff() {
        assertEquals("a part of it", 540, seconds(after(740), away = 200_000))
        assertEquals("all of it", 0, seconds(after(740), away = 740_000))
        assertEquals(0, seconds(after(740), away = 900_000))
        assertEquals("no permission, nothing known", 740, seconds(after(740), away = 0))
        assertEquals(start.wall..start.wall + 740_000, reading.counted(after(740)))
        assertEquals("beyond two hours nothing is looked at", start.wall..start.wall + HandReading.MOST, reading.counted(after(10_000)))
    }

    private fun step(second: Long, app: String, kind: UsageStep.Kind) = UsageStep(second * 1000, app, "A", kind)

    @Test fun severalChosenAppsAreCountedOnce() {
        val apps = setOf("v", "w")
        val steps = listOf(step(0, "deen", OPENED), step(100, "v", OPENED), step(150, "w", OPENED), step(151, "v", CLOSED), step(200, "w", CLOSED), step(300, "v", OPENED), step(320, "", PHONE_SLEEPS))
        assertEquals(120_000L, UsageTime.millis(apps, steps, 0L..1_000_000))
        assertEquals("only within the reading", 30_000L, UsageTime.millis(apps, steps, 120_000L..150_000))
        assertEquals("one that is still open", 50_000L, UsageTime.millis(apps, steps.take(2), 0L..150_000))
        assertEquals("open since before", 100_000L, UsageTime.millis(apps, steps.take(2), 200_000L..300_000))
        assertEquals("stale: another one of them left", 100_000L, UsageTime.millis(apps, steps.filterNot { it.app == "v" && it.kind == CLOSED }.take(4), 0L..1_000_000))
        assertEquals(0L, UsageTime.millis(apps, emptyList(), 0L..1_000_000))
    }

    @Test fun whatANumberReadBeforeDoesForTheLock() {
        val on = LockSettings(enabled = true, packages = setOf("v"))
        fun credit(s: LockSettings, belongs: Boolean = true) = HandCredit.of(s, belongs)
        assertEquals(HandCredit.ASK, credit(on.copy(mode = LockMode.GENTLE)))
        assertEquals(HandCredit.DAY_ONLY, credit(on.copy(mode = LockMode.BALANCED)))
        assertEquals(HandCredit.DAY_ONLY, credit(on.copy(mode = LockMode.STRICT)))
        for (mode in LockMode.entries) {
            assertEquals("lock off", HandCredit.NO_LOCK, credit(on.copy(mode = mode, enabled = false)))
            assertEquals("no app chosen", HandCredit.NO_LOCK, credit(on.copy(mode = mode, packages = emptySet())))
            assertEquals("not in the lock", HandCredit.NO_LOCK, credit(on.copy(mode = mode), belongs = false))
        }
    }
}
