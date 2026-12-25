// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.domain

import java.time.Duration

/** Whether the adhan may be heard now. It never sounds against what the phone or the user has set. */
data class AdhanMoment(
    val on: Boolean,
    val hasRecording: Boolean,
    /** Without exact alarms it could sound at the wrong time, and Android would not let it start. */
    val exact: Boolean,
    val late: Duration,
    val quietHours: Boolean,
    /** The phone rings aloud: neither silent nor on vibrate. */
    val ringsAloud: Boolean,
    val doNotDisturb: Boolean,
    val inCall: Boolean,
) {
    val mayPlay: Boolean get() = on && hasRecording && exact && late <= LATEST && !quietHours && ringsAloud && !doNotDisturb && !inCall

    companion object {
        /** A call to prayer long after its time would mislead; then only the notification comes. */
        val LATEST: Duration = Duration.ofMinutes(3)

        /** Ears hear loudness by steps, so half on the slider should sound half as loud. */
        fun gain(percent: Int): Float = (percent.coerceIn(0, 100) / 100f).let { it * it }
    }
}
