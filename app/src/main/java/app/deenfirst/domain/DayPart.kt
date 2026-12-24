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
