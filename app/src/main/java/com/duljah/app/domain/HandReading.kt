// SPDX-License-Identifier: GPL-3.0-or-later
// Reading with beads in the hand: the time it took, and how much of a typed number counts for the lock (pure Kotlin, unit-tested).
package com.duljah.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The clocks of the phone at one moment: [wall] can be changed by the user, [running] goes on since the phone was started for the [boot]th time. */
data class PhoneClock(val wall: Long, val running: Long, val boot: Int, val zone: ZoneId) {
    val day: LocalDate get() = Instant.ofEpochMilli(wall).atZone(zone).toLocalDate()
    val sinceMidnight: Long get() = wall - day.atStartOfDay(zone).toInstant().toEpochMilli()
}

/** A reading of one [amal] that runs since [start]. There is one at a time in the whole app. */
data class HandReading(val amal: Long, val start: PhoneClock) {
    /** What has passed and belongs to today, in milliseconds. After a restart only the time since then is known. */
    private fun passed(now: PhoneClock): Long {
        val all = if (now.boot == start.boot && now.running >= start.running) now.running - start.running else now.running
        return if (now.day == start.day) all else minOf(all, now.sinceMidnight.coerceAtLeast(0))
    }

    /** The time that is shown while reading, in milliseconds. */
    fun shown(now: PhoneClock): Long = passed(now).coerceAtMost(MOST)

    fun standsStill(now: PhoneClock): Boolean = passed(now) >= MOST

    /** Whether the time before midnight has just been left out. */
    fun beganBeforeToday(now: PhoneClock): Boolean = now.day != start.day

    /** The stretch of the user's clock that is counted. */
    fun counted(now: PhoneClock): LongRange = (now.wall - passed(now)).let { it..it + shown(now) }

    /** Whole seconds of reading, less the [away] milliseconds in which an app chosen for the lock was in front. */
    fun seconds(now: PhoneClock, away: Long): Int = ((shown(now) - away.coerceAtLeast(0)).coerceAtLeast(0) / 1000).toInt()

    companion object {
        /** After two hours the time stands still. */
        const val MOST = 2 * 60 * 60_000L

        /** Whoever has read longer than this is asked before the reading is left out. */
        const val ASK_FROM = 60_000L
    }
}

/** What an entered number does for the lock. */
enum class HandCredit {
    /** The lock is off, or this Amal does not belong to it: there is nothing to say about it. */
    NO_LOCK,
    /** Gentle: the user says whether it counts. */
    ASK,
    /** Balanced and Strict. */
    DAY_ONLY;

    companion object {
        /** For a number that was read before. */
        fun of(s: LockSettings, lockTarget: Boolean): HandCredit = when {
            !lockTarget || !s.isOn -> NO_LOCK
            s.mode == LockMode.GENTLE -> ASK
            else -> DAY_ONLY
        }
    }
}

object HandCount {
    /** For the lock at most so many count for each second of reading. */
    const val HAND_PER_SECOND = 1

    /** What can be entered. */
    val NUMBERS = 1..99_999

    /** How much of [number] counts for the lock after [seconds] of reading; the rest goes into the day only. */
    fun lockPart(number: Int, seconds: Int): Int = minOf(number.toLong(), seconds.toLong() * HAND_PER_SECOND).toInt().coerceAtLeast(0)
}
