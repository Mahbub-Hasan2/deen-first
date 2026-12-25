// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.domain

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

        /**
         * Where the sun stands on its way: 0 at sunrise, 1 at Maghrib, and between them as far as the clock has come.
         * From Fajr to sunrise it goes from -1 to 0, from Maghrib to Isha from 1 to 2. Null when a time is missing.
         */
        fun sunAt(now: Instant, times: Map<Prayer, Instant>): Float? {
            val marks = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.MAGHRIB, Prayer.ISHA).map { times[it]?.epochSecond ?: return null }
            if (marks.zipWithNext().any { (a, b) -> a >= b }) return null
            val at = now.epochSecond.coerceIn(marks.first(), marks.last())
            val passed = marks.indexOfLast { it <= at }.coerceAtMost(2)
            return passed - 1 + (at - marks[passed]).toFloat() / (marks[passed + 1] - marks[passed])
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
