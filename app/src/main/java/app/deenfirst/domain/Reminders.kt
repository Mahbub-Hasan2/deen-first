// SPDX-License-Identifier: GPL-3.0-or-later
// Decides which reminder comes next (pure Kotlin, unit-tested).
package app.deenfirst.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class ReminderKind(val prayer: Prayer? = null) {
    QURAN, AMAL, KHATM,
    FAJR(Prayer.FAJR), DHUHR(Prayer.DHUHR), ASR(Prayer.ASR), MAGHRIB(Prayer.MAGHRIB), ISHA(Prayer.ISHA),
    SUNRISE, SUHOOR, IFTAR, RAMADAN;

    /** Belongs to a time of the day's prayers and not to a goal. */
    val timed: Boolean get() = prayer != null || this in setOf(SUNRISE, SUHOOR, IFTAR, RAMADAN)
}

/** Every reminder is off until the user turns it on. Times are minutes after midnight. */
data class ReminderSettings(
    val quranOn: Boolean = false,
    val quranMinute: Int = 21 * 60,
    val amalOn: Boolean = false,
    val amalMinute: Int = 7 * 60,
    val khatmOn: Boolean = false,
    val khatmMinute: Int = 20 * 60,
    val prayersOn: Boolean = false,
    /** Prayers without a notification while [prayersOn]. */
    val mutedPrayers: Set<Prayer> = emptySet(),
    /** Also tell this many minutes before a prayer time (C19); 0 is off. */
    val prayersBefore: Int = 0,
    /** Not a prayer: the time of Fajr ends. */
    val sunriseOn: Boolean = false,
    /** In Ramadan only: [suhoorLead] minutes before Suhoor ends, at Iftar, and on the evening before the first day. */
    val suhoorOn: Boolean = false,
    val suhoorLead: Int = 30,
    val iftarOn: Boolean = false,
    val ramadanOn: Boolean = false,
    /** Between these minutes of the day, reminders still come, but without sound or vibration. */
    val quietOn: Boolean = false,
    val quietFrom: Int = 23 * 60,
    val quietTo: Int = 6 * 60,
    /** Play the recording [adhanFile] when a prayer begins; [adhanFajr] is another one for Fajr, or says that only the notification comes. Both are names of the AdhanLibrary. */
    val adhanOn: Boolean = false,
    val adhanFile: String? = null,
    val adhanFajr: String? = null,
    val adhanVolume: Int = 80,
    /** The adhan of Fajr also sounds when the phone is silent, like an alarm. */
    val adhanFajrSilent: Boolean = false,
) {
    fun isQuiet(time: LocalTime): Boolean {
        val minute = time.hour * 60 + time.minute
        return quietOn && if (quietFrom <= quietTo) minute in quietFrom until quietTo else minute >= quietFrom || minute < quietTo
    }

    val anyOn: Boolean get() = quranOn || amalOn || khatmOn || prayersOn || sunriseOn || fastingOn
    val fastingOn: Boolean get() = suhoorOn || iftarOn || ramadanOn

    /** How many of the switches for a reminder are on, as the page of the reminders has them. */
    val countOn: Int get() = listOf(quranOn, amalOn, khatmOn, prayersOn, sunriseOn, suhoorOn, iftarOn, ramadanOn).count { it }
}

/** [amal] holds the Amal whose own reminder is due, [soon] the prayers that begin in a few minutes. */
data class NextReminder(val at: Instant, val kinds: List<ReminderKind>, val amal: List<Long> = emptyList(), val soon: List<Prayer> = emptyList())

object Reminders {
    /**
     * The first reminder after [now]; several can share one moment. Null when nothing is turned on.
     * [amal]: minute of the day per Amal with its own reminder. [fast]: the fasting times of a day of Ramadan, otherwise null.
     * [ramadanFrom]: whether Ramadan is expected to begin on a day.
     */
    fun next(
        now: ZonedDateTime,
        s: ReminderSettings,
        amal: Map<Long, Int> = emptyMap(),
        prayerTimes: (LocalDate) -> Map<Prayer, Instant>?,
        fast: (LocalDate) -> FastTimes? = { null },
        ramadanFrom: (LocalDate) -> Boolean = { false },
    ): NextReminder? {
        val all = (-1L..2L).flatMap { offset ->
            val date = now.toLocalDate().plusDays(offset)
            fun at(minute: Int) = date.atTime(LocalTime.ofSecondOfDay(minute * 60L)).atZone(now.zone).toInstant()
            buildList {
                if (s.quranOn) add(Due(at(s.quranMinute), ReminderKind.QURAN))
                if (s.amalOn) add(Due(at(s.amalMinute), ReminderKind.AMAL))
                if (s.khatmOn) add(Due(at(s.khatmMinute), ReminderKind.KHATM))
                amal.forEach { (id, minute) -> add(Due(at(minute), null, id)) }
                if (s.prayersOn) prayerTimes(date)?.let { times ->
                    ReminderKind.entries.forEach { k -> k.prayer?.takeIf { it !in s.mutedPrayers }?.let {
                        add(Due(times.getValue(it), k))
                        if (s.prayersBefore > 0) add(Due(times.getValue(it).minusSeconds(s.prayersBefore * 60L), null, soon = it))
                    } }
                }
                if (s.sunriseOn) prayerTimes(date)?.get(Prayer.SUNRISE)?.let { add(Due(it, ReminderKind.SUNRISE)) }
                if (s.suhoorOn || s.iftarOn) fast(date)?.let { f ->
                    if (s.suhoorOn) add(Due(f.suhoorEnds.minusSeconds(s.suhoorLead * 60L), ReminderKind.SUHOOR))
                    if (s.iftarOn) add(Due(f.iftar, ReminderKind.IFTAR))
                }
                // A little after Maghrib, when the moon is looked for.
                if (s.ramadanOn && ramadanFrom(date.plusDays(1))) prayerTimes(date)?.get(Prayer.MAGHRIB)?.let { add(Due(it.plusSeconds(EVE), ReminderKind.RAMADAN)) }
            }
        }.filter { it.at > now.toInstant() }
        val at = all.minOfOrNull { it.at } ?: return null
        val due = all.filter { it.at == at }
        return NextReminder(at, due.mapNotNull { it.kind }.distinct(), due.mapNotNull { it.amal }.distinct(), due.mapNotNull { it.soon }.distinct())
    }

    private const val EVE = 15 * 60L

    /** Up to this delay a reminder is shown as if it came in time. */
    val PROMPT: Duration = Duration.ofMinutes(30)
    /** Without permission for exact alarms Android may take an hour and sometimes a little more. Later than this, an old reminder is skipped. */
    val LATEST: Duration = Duration.ofMinutes(90)

    /** Everything after [from] and up to [now]: while Android held one reminder back, others may have become due. */
    fun missed(
        from: ZonedDateTime, now: ZonedDateTime, s: ReminderSettings, amal: Map<Long, Int> = emptyMap(), prayerTimes: (LocalDate) -> Map<Prayer, Instant>?,
        fast: (LocalDate) -> FastTimes? = { null }, ramadanFrom: (LocalDate) -> Boolean = { false },
    ): List<NextReminder> = generateSequence(next(from, s, amal, prayerTimes, fast, ramadanFrom)) { next(it.at.atZone(now.zone), s, amal, prayerTimes, fast, ramadanFrom) }
        .takeWhile { it.at <= now.toInstant() }.toList()

    /** What is still worth telling of [r] at [now]: goals on their own day, a prayer while its time runs ([running]). */
    fun useful(r: NextReminder, now: ZonedDateTime, running: Prayer?): NextReminder? {
        val late = Duration.between(r.at, now)
        if (late > LATEST) return null
        if (late <= PROMPT) return r
        val sameDay = r.at.atZone(now.zone).toLocalDate() == now.toLocalDate()
        return r.copy(kinds = r.kinds.filter { if (it.prayer == null) sameDay else it.prayer == running }, amal = if (sameDay) r.amal else emptyList())
    }

    private class Due(val at: Instant, val kind: ReminderKind?, val amal: Long? = null, val soon: Prayer? = null)
}
