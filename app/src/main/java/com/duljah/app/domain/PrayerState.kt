// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.domain

import java.time.Instant

/** Where a prayer time of today stands. It speaks about the clock only, never about whether someone has prayed. */
enum class PrayerState {
    PASSED, NOW, NEXT, LATER;

    companion object {
        /** [times] are those of one day, sunrise included: the time of Fajr ends there, and until Dhuhr no prayer is "now". */
        fun of(now: Instant, times: Map<Prayer, Instant>): Map<Prayer, PrayerState> {
            val ordered = Prayer.entries.filter { it in times }
            val current = ordered.lastOrNull { times.getValue(it) <= now }
            val next = ordered.firstOrNull { it != Prayer.SUNRISE && times.getValue(it) > now }
            return ordered.filter { it != Prayer.SUNRISE }.associateWith {
                when {
                    it == current -> NOW
                    it == next -> NEXT
                    times.getValue(it) <= now -> PASSED
                    else -> LATER
                }
            }
        }
    }
}
