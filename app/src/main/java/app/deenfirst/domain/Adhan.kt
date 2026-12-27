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

/** What the adhan cannot do without, in the order in which it is asked for. Exact alarms are not among them: without those the notification still comes. */
enum class AdhanNeed {
    PLACE, NOTIFICATIONS;

    companion object {
        fun first(hasPlace: Boolean, mayNotify: Boolean): AdhanNeed? = if (!hasPlace) PLACE else if (!mayNotify) NOTIFICATIONS else null
    }
}

/** What every switch for the adhan shows. It says on only while the adhan can come. */
fun ReminderSettings.adhanIsOn(hasRecording: Boolean, need: AdhanNeed?): Boolean = adhanOn && prayersOn && hasRecording && need == null

/** What every switch for the adhan changes. On brings the prayer reminders with it; off leaves them as they are. [recording] is the one to use from now on. */
fun ReminderSettings.withAdhan(on: Boolean, recording: String): ReminderSettings = copy(adhanOn = on, prayersOn = prayersOn || on, adhanFile = recording)
