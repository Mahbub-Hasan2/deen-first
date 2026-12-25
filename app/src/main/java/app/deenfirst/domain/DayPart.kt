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

        /** How far the day has come on its way from the first of [times] (0) to the last (1), with equal steps between them. */
        fun wayOf(now: Instant, times: List<Instant>): Float {
            val passed = times.indexOfLast { it <= now }
            if (passed < 0) return 0f
            if (passed == times.lastIndex) return 1f
            val step = (now.epochSecond - times[passed].epochSecond).toFloat() / (times[passed + 1].epochSecond - times[passed].epochSecond)
            return (passed + step) / times.lastIndex
        }

        /** Where Fajr, Dhuhr, Asr, Maghrib and Isha stand on the frame of the door: shares of its length. */
        val ON_DOOR = floatArrayOf(0f, .318f, .5f, .682f, 1f)

        /** The same place as [way] (from [wayOf]), on the frame of the door. Between two prayers it still moves evenly. */
        fun onDoor(way: Float): Float {
            val steps = way.coerceIn(0f, 1f) * (ON_DOOR.size - 1)
            val n = steps.toInt().coerceAtMost(ON_DOOR.size - 2)
            return ON_DOOR[n] + (ON_DOOR[n + 1] - ON_DOOR[n]) * (steps - n)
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
