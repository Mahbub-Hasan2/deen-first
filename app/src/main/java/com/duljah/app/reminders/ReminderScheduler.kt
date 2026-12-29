// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.duljah.app.DuljahApp
import com.duljah.app.MainActivity
import com.duljah.app.R
import com.duljah.app.adhan.AdhanService
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.PrayerChoices
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.domain.AdhanMoment
import com.duljah.app.domain.Day
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.NextReminder
import com.duljah.app.domain.DoNotDisturb
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.ReminderKind
import com.duljah.app.domain.Reminders
import com.duljah.app.domain.SharedAmal
import com.duljah.app.domain.prayersAround
import com.duljah.app.domain.runningPrayer
import com.duljah.app.ui.amal.partName
import com.duljah.app.ui.clock
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.commaIn
import com.duljah.app.ui.quran.numberIn
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Keeps exactly one alarm: the next reminder. Works offline and without Google services. */
class ReminderScheduler(private val app: DuljahApp) {
    private val alarms = app.getSystemService(AlarmManager::class.java)

    fun canBeExact(): Boolean = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    suspend fun reschedule() {
        val days = days()
        val next = Reminders.next(ZonedDateTime.now(), app.reminderPrefs.settings.first(), ownTimes(), days::prayers, days::fast, days::ramadanFrom)
        // The same alarm also applies a rule change whose waiting time is over.
        val change = app.rules.pending.first().minOfOrNull { it.at }
        alarms.cancel(pending(null))
        // The widget shows the next prayer and today's goals, so it is drawn again when either is over. It must never cost a reminder.
        val widget = runCatching { app.widget.update() }.getOrNull()
        val at = listOfNotNull(next?.at?.toEpochMilli(), change, widget?.toEpochMilli()).minOrNull() ?: return
        val due = next?.takeIf { it.at.toEpochMilli() == at }
        val intent = pending(
            Intent().putExtra(EXTRA_AT, at)
                .putExtra(EXTRA_KINDS, due?.kinds.orEmpty().map { it.name }.toTypedArray())
                .putExtra(EXTRA_AMAL, due?.amal.orEmpty().toLongArray())
                .putExtra(EXTRA_SOON, due?.soon.orEmpty().map { it.name }.toTypedArray()),
        )
        try {
            if (canBeExact()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } catch (_: SecurityException) { // the permission was withdrawn just now
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    /** What the reminders ask of a day: its prayer times and, on the user's own calendar, whether it is in Ramadan. */
    private class Days(val choices: PrayerChoices, val hijri: HijriCalendar) {
        val place = choices.toSettings()
        fun prayers(date: LocalDate) = place?.let { PrayerTimes.on(date, it) }
        fun fast(date: LocalDate) = if (hijri.monthOf(date)?.month == Hijri.RAMADAN) choices.fastOn(date) else null
        fun ramadanFrom(date: LocalDate) = hijri.of(date)?.let { it.month == Hijri.RAMADAN && it.day == 1 } == true
    }

    private suspend fun days() = Days(app.prayerPrefs.choices.first(), app.settings.hijri.first())

    /** The minute of the day of every Amal with its own reminder. */
    private suspend fun ownTimes(): Map<Long, Int> = app.goals.activeAmal.first().mapNotNull { a -> a.reminderMinute?.let { a.id to it } }.toMap()

    /** Shows [due] and whatever else became due while Android held the alarm back, as far as it is still useful. */
    suspend fun showDue(due: NextReminder, now: ZonedDateTime = ZonedDateTime.now()) {
        val days = days()
        val from = maxOf(due.at, now.minus(Reminders.LATEST).toInstant()).atZone(now.zone)
        val missed = Reminders.missed(from, now, app.reminderPrefs.settings.first(), ownTimes(), days::prayers, days::fast, days::ramadanFrom)
        val running = days.place?.let { runningPrayer(now.toInstant(), days.choices.zone, it) }
        val useful = (listOf(due) + missed).mapNotNull { Reminders.useful(it, now, running) }
        val soon = useful.flatMap { it.soon }.distinct()
        if (soon.isNotEmpty()) showSoon(soon)
        show(useful.flatMap { it.kinds }.distinct(), useful.flatMap { it.amal }.distinct(), late = Duration.between(due.at, now.toInstant()))
    }

    private fun pending(extras: Intent?): PendingIntent {
        val intent = Intent(app, ReminderReceiver::class.java).setAction(ACTION_REMIND)
        extras?.let(intent::putExtras)
        return PendingIntent.getBroadcast(app, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Shows the reminders, leaving out goals that are already done. */
    suspend fun show(kinds: List<ReminderKind>, amal: List<Long> = emptyList(), late: Duration? = null) {
        val day = Day.key()
        val paused = app.goals.pausedOn(day).first()
        kinds.forEach { kind ->
            when (kind) {
                ReminderKind.QURAN ->
                    if (GoalRepository.QURAN !in paused && app.lockStatus.quranProgress(day).first()?.complete != true)
                        notify(kind, R.string.reminder_quran_text, MainActivity.OPEN_READER)
                ReminderKind.KHATM -> {
                    val plan = app.lockStatus.activePlan(day).first()?.today
                    if (plan != null && GoalRepository.QURAN !in paused && !plan.progress.complete) {
                        notify(kind, if (plan.behind > 0) R.string.reminder_khatm_behind else R.string.reminder_khatm_text, MainActivity.OPEN_PROGRESS)
                    }
                }
                ReminderKind.AMAL ->
                    if (!app.lockStatus.allAmalDone(day).first()) notify(kind, R.string.reminder_amal_text, MainActivity.OPEN_TODAY)
                ReminderKind.SUNRISE, ReminderKind.RAMADAN, ReminderKind.SUHOOR -> tellDay(kind)
                // Iftar and Maghrib at the same minute are one thing to say, unless the adhan plays and has its own notification.
                ReminderKind.IFTAR -> if (ReminderKind.MAGHRIB !in kinds) tellDay(kind)
                ReminderKind.MAGHRIB -> if (late == null || !callToPrayer(Prayer.MAGHRIB, late)) {
                    if (ReminderKind.IFTAR !in kinds || !tellDay(ReminderKind.IFTAR)) notify(kind, null, MainActivity.OPEN_PRAYER)
                } else if (ReminderKind.IFTAR in kinds) tellDay(ReminderKind.IFTAR)
                else -> if (late == null || !callToPrayer(kind.prayer!!, late)) notify(kind, null, MainActivity.OPEN_PRAYER)
            }
        }
        val counts = app.goals.amalLogs(day).first()
        val times = app.lockStatus.partTimes(day).first()
        app.goals.activeAmal.first()
            .filter { it.id in amal && it.id !in paused && (counts[it.id] ?: 0) < it.dailyTarget }
            .forEach { a ->
                // Of a shared Amal the part that is due is named; without one it is reminded of as any other.
                val part = times?.takeIf { a.inParts }?.let { SharedAmal(a.dailyTarget, counts[a.id] ?: 0, it) }?.let(::partDue)
                notify(ReminderKind.AMAL, R.string.reminder_amal_text, MainActivity.OPEN_TODAY, a, detail = part)
            }
    }

    /** Sunrise, Suhoor, Iftar and the evening before Ramadan. False when there is nothing to tell, e.g. when the end of Suhoor has passed. */
    private suspend fun tellDay(kind: ReminderKind): Boolean {
        val days = days()
        val zone = days.choices.zone
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()
        val c = ContextCompat.getContextForLanguage(app)
        fun time(at: Instant) = clock(at.atZone(zone).toLocalTime(), c.resources.configuration.locales[0])
        val (title, text) = when (kind) {
            ReminderKind.SUNRISE -> c.getString(R.string.prayer_sunrise) to c.getString(R.string.prayer_fajr_ends)
            ReminderKind.SUHOOR -> {
                val fast = listOf(today, today.plusDays(1)).firstNotNullOfOrNull { d -> days.fast(d)?.takeIf { it.suhoorEnds > now } } ?: return false
                c.getString(R.string.reminder_suhoor_title, time(fast.suhoorEnds)) to c.getString(R.string.reminder_suhoor_text, time(fast.fajr))
            }
            ReminderKind.IFTAR -> {
                val fast = days.fast(today) ?: return false
                c.getString(R.string.reminder_iftar_title) to c.getString(R.string.reminder_iftar_text, time(fast.maghrib))
            }
            else -> c.getString(R.string.reminder_ramadan_title) to c.getString(R.string.reminder_ramadan_text)
        }
        notify(kind, null, if (kind == ReminderKind.SUNRISE) MainActivity.OPEN_PRAYER else MainActivity.OPEN_RAMADAN, title = title, detail = text)
        return true
    }

    /** Lets the chosen adhan sound. False when it may not or cannot; then the ordinary notification comes. */
    private suspend fun callToPrayer(prayer: Prayer, late: Duration): Boolean {
        val s = app.reminderPrefs.settings.first()
        if (!s.adhanOn || !mayNotify()) return false // without a notification there would be nothing to stop it with
        val file = app.adhan.file(prayer, s)
        val audio = app.getSystemService(AudioManager::class.java)
        val moment = AdhanMoment(
            prayer = prayer, on = s.adhanOn, hasRecording = file != null, exact = canBeExact(), late = late, quietHours = s.isQuiet(LocalTime.now()),
            ringsAloud = audio.ringerMode == AudioManager.RINGER_MODE_NORMAL,
            doNotDisturb = doNotDisturb(), inCall = audio.mode != AudioManager.MODE_NORMAL, evenSilent = s.adhanFajrSilent,
        )
        return file != null && moment.mayPlay && AdhanService.start(app, prayer, file.name, s.adhanVolume)
    }

    /** Read only; the app never changes it and asks for no access to it. What cannot be read counts as silencing alarms. */
    private fun doNotDisturb(): DoNotDisturb {
        val manager = app.getSystemService(NotificationManager::class.java)
        return when (manager.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALL, NotificationManager.INTERRUPTION_FILTER_UNKNOWN -> DoNotDisturb.OFF
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> DoNotDisturb.LETS_ALARMS_THROUGH
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> {
                val alarms = when {
                    Build.VERSION.SDK_INT < 28 -> true // alarms could not be shut out yet
                    Build.VERSION.SDK_INT < 30 -> runCatching { manager.notificationPolicy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS != 0 }.getOrDefault(false)
                    else -> manager.consolidatedNotificationPolicy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS != 0
                }
                if (alarms) DoNotDisturb.LETS_ALARMS_THROUGH else DoNotDisturb.SILENCES_ALARMS
            }
            else -> DoNotDisturb.SILENCES_ALARMS
        }
    }

    /** The ordinary notification of a prayer time. */
    suspend fun tellPrayer(prayer: Prayer, silent: Boolean = false) =
        notify(ReminderKind.entries.first { it.prayer == prayer }, null, MainActivity.OPEN_PRAYER, silent = silent)

    private fun mayNotify() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Tells that a prayer time is near. Nothing is shown when the phone woke up too late for it. */
    suspend fun showSoon(prayers: List<Prayer>) {
        val choices = app.prayerPrefs.choices.first()
        val settings = choices.toSettings() ?: return
        val now = Instant.now()
        val near = prayersAround(now, choices.zone, settings).firstOrNull { it.second > now && it.first in prayers } ?: return
        if (near.second > now.plusSeconds(3_600)) return
        val c = ContextCompat.getContextForLanguage(app)
        val kind = ReminderKind.entries.first { it.prayer == near.first }
        notify(
            kind, null, MainActivity.OPEN_PRAYER,
            title = c.getString(R.string.reminder_soon_title, c.getString(nameOf(near.first))),
            detail = c.getString(R.string.reminder_soon_text, clock(near.second.atZone(choices.zone).toLocalTime(), c.resources.configuration.locales[0])),
        )
    }

    /** The kind of notification whose sound and vibration the user sets in Android. Returns its name there. */
    fun channel(forPrayers: Boolean): String {
        val c = ContextCompat.getContextForLanguage(app)
        val id = if (forPrayers) "prayer" else "goals"
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(id, c.getString(if (forPrayers) R.string.prayer_title else R.string.reminders_goals_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        return id
    }

    private fun partDue(shared: SharedAmal): String? {
        val now = Instant.now()
        if (!shared.isOpen(now)) return null
        val c = ContextCompat.getContextForLanguage(app)
        val locale = c.resources.configuration.locales[0]
        val left = shared.progress(now).let { it.target - it.done }
        val part = shared.open(now).let { if (it == 1) c.getString(partName(shared.part!!)) else c.getString(R.string.part_together, numberIn(locale, it)) }
        return part + commaIn(locale) + c.getString(R.string.hand_left, numberIn(locale, left))
    }

    private suspend fun notify(kind: ReminderKind, text: Int?, open: String, amal: AmalEntity? = null, title: String? = null, detail: String? = null, silent: Boolean = false) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val c = ContextCompat.getContextForLanguage(app)
        val quiet = app.reminderPrefs.settings.first().isQuiet(LocalTime.now())
        val channel = channel(forPrayers = kind.timed)
        val name = title ?: kind.prayer?.let { c.getString(R.string.reminder_prayer_title, c.getString(nameOf(it))) }
            ?: amal?.name
            ?: c.getString(
                when (kind) {
                    ReminderKind.QURAN -> R.string.today_quran_title
                    ReminderKind.KHATM -> R.string.khatm_title
                    else -> R.string.tab_amal
                },
            )
        val tap = PendingIntent.getActivity(
            app, 100 + kind.ordinal, MainActivity.intent(app, open), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(app, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(name)
            .setContentText(detail ?: text?.let(c::getString))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .setSilent(quiet || silent)
            .build()
        // One prayer notification at a time; the next prayer replaces it.
        NotificationManagerCompat.from(app).notify(
            when {
                amal != null -> 1_000 + (amal.id % 1_000_000).toInt()
                kind.prayer != null -> PRAYER_NOTIFICATION
                kind.timed -> 20 + kind.ordinal
                else -> kind.ordinal + 1
            },
            n,
        )
    }

    companion object {
        const val PRAYER_NOTIFICATION = 10
        const val ACTION_REMIND = "com.duljah.app.REMIND"
        const val EXTRA_AT = "at"
        const val EXTRA_KINDS = "kinds"
        const val EXTRA_AMAL = "amal"
        const val EXTRA_SOON = "soon"
    }
}

/** Shows a due reminder, and sets everything up again after a restart, an update or a clock change. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as DuljahApp
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (intent.action == ReminderScheduler.ACTION_REMIND) {
                    val kinds = intent.getStringArrayExtra(ReminderScheduler.EXTRA_KINDS).orEmpty()
                        .mapNotNull { n -> ReminderKind.entries.find { it.name == n } }
                    val soon = intent.getStringArrayExtra(ReminderScheduler.EXTRA_SOON).orEmpty().mapNotNull { n -> Prayer.entries.find { it.name == n } }
                    val at = Instant.ofEpochMilli(intent.getLongExtra(ReminderScheduler.EXTRA_AT, 0))
                    app.reminders.showDue(NextReminder(at, kinds, intent.getLongArrayExtra(ReminderScheduler.EXTRA_AMAL)?.toList().orEmpty(), soon))
                }
                app.rules.applyDue()
                app.dataReplaced()
            } finally {
                result.finish()
            }
        }
    }
}
