// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.domain

import java.time.Duration
import java.time.LocalTime

/** What the phone's Do Not Disturb leaves to an alarm. */
enum class DoNotDisturb { OFF, LETS_ALARMS_THROUGH, SILENCES_ALARMS }

/**
 * Whether the adhan may be heard now. It never sounds against what the phone or the user has set. Only for Fajr the user can
 * say that it sounds like an alarm ([evenSilent]): also on silent and in the app's quiet hours, but not where an alarm may not either.
 */
data class AdhanMoment(
    val prayer: Prayer,
    val on: Boolean,
    val hasRecording: Boolean,
    /** Without exact alarms it could sound at the wrong time, and Android would not let it start. */
    val exact: Boolean,
    val late: Duration,
    val quietHours: Boolean,
    /** The phone rings aloud: neither silent nor on vibrate. */
    val ringsAloud: Boolean,
    val doNotDisturb: DoNotDisturb,
    val inCall: Boolean,
    val evenSilent: Boolean = false,
) {
    val mayPlay: Boolean get() = on && hasRecording && exact && late <= LATEST && !inCall &&
        if (prayer == Prayer.FAJR && evenSilent) doNotDisturb != DoNotDisturb.SILENCES_ALARMS
        else !quietHours && ringsAloud && doNotDisturb == DoNotDisturb.OFF

    companion object {
        /** A call to prayer long after its time would mislead; then only the notification comes. */
        val LATEST: Duration = Duration.ofMinutes(3)

        /** Ears hear loudness by steps, so half on the slider should sound half as loud. */
        fun gain(percent: Int): Float = (percent.coerceIn(0, 100) / 100f).let { it * it }
    }
}

/** Whether the user's quiet hours keep the adhan of Fajr, which begins at [fajr], from being heard. */
fun ReminderSettings.quietCoversFajr(fajr: LocalTime): Boolean = !adhanFajrSilent && isQuiet(fajr)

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
