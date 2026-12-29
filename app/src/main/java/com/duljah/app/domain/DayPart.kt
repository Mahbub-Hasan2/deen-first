// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.domain

import java.time.Instant

/** Which sky the Today screen shows. It only follows the calculated prayer times; it is never a ruling about them. */
enum class DayPart {
    NIGHT, DAWN, DAY, AFTERNOON, DUSK;

    companion object {
        fun at(now: Instant, times: Map<Prayer, Instant>): DayPart {
            fun before(p: Prayer) = times[p]?.let { now < it } == true
            return when {
                before(Prayer.FAJR) -> NIGHT
                before(Prayer.SUNRISE) -> DAWN
                before(Prayer.ASR) -> DAY
                before(Prayer.MAGHRIB) -> AFTERNOON
                before(Prayer.ISHA) -> DUSK
                else -> NIGHT
            }
        }

        /** How far the day has come on its way from the first of [times] (0) to the last (1), with equal steps between them. */
        fun wayOf(now: Instant, times: List<Instant>): Float {
            val passed = times.indexOfLast { it <= now }
            if (passed < 0) return 0f
            if (passed == times.lastIndex) return 1f
            val step = (now.epochSecond - times[passed].epochSecond).toFloat() / (times[passed + 1].epochSecond - times[passed].epochSecond)
            return (passed + step) / times.lastIndex
        }

        /** Without a place there are no prayer times, so only the clock decides. */
        fun at(hour: Int): DayPart = when (hour) {
            5, 6 -> DAWN
            in 7..14 -> DAY
            15, 16 -> AFTERNOON
            17, 18 -> DUSK
            else -> NIGHT
        }
    }
}
