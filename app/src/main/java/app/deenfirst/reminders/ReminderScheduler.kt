// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.R
import app.deenfirst.domain.Day
import app.deenfirst.domain.PrayerTimes
import app.deenfirst.domain.ReminderKind
import app.deenfirst.domain.Reminders
import app.deenfirst.lock.LockController
import app.deenfirst.ui.prayer.nameOf
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Keeps exactly one alarm: the next reminder. Works offline and without Google services. */
class ReminderScheduler(private val app: DeenFirstApp) {
    private val alarms = app.getSystemService(AlarmManager::class.java)

    fun canBeExact(): Boolean = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    suspend fun reschedule() {
        val settings = app.reminderPrefs.settings.first()
        val place = app.prayerPrefs.choices.first().toSettings()
        val next = Reminders.next(ZonedDateTime.now(), settings) { date -> place?.let { PrayerTimes.on(date, it) } }
        alarms.cancel(pending(null))
        if (next == null) return
        val at = next.at.toEpochMilli()
        val intent = pending(Intent().putExtra(EXTRA_AT, at).putExtra(EXTRA_KINDS, next.kinds.map { it.name }.toTypedArray()))
        try {
            if (canBeExact()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } catch (_: SecurityException) { // the permission was withdrawn just now
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    private fun pending(extras: Intent?): PendingIntent {
        val intent = Intent(app, ReminderReceiver::class.java).setAction(ACTION_REMIND)
        extras?.let(intent::putExtras)
        return PendingIntent.getBroadcast(app, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Shows the reminders, leaving out goals that are already done. */
    suspend fun show(kinds: List<ReminderKind>) {
        val day = Day.key()
        kinds.forEach { kind ->
            when (kind) {
                ReminderKind.QURAN ->
                    if (app.lockStatus.quranProgress(day).first()?.complete != true)
                        notify(kind, R.string.reminder_quran_text, MainActivity.OPEN_READER)
                ReminderKind.AMAL ->
                    if (!app.lockStatus.allAmalDone(day).first()) notify(kind, R.string.reminder_amal_text, MainActivity.OPEN_TODAY)
                else -> notify(kind, null, MainActivity.OPEN_PRAYER)
            }
        }
    }

    private fun notify(kind: ReminderKind, text: Int?, open: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val c = ContextCompat.getContextForLanguage(app)
        val channel = if (kind.prayer == null) "goals" else "prayer"
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                channel,
                c.getString(if (kind.prayer == null) R.string.reminders_goals_channel else R.string.prayer_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val title = kind.prayer?.let { c.getString(R.string.reminder_prayer_title, c.getString(nameOf(it))) }
            ?: c.getString(if (kind == ReminderKind.QURAN) R.string.today_quran_title else R.string.tab_amal)
        val tap = PendingIntent.getActivity(
            app, 100 + kind.ordinal, MainActivity.intent(app, open), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(app, channel)
            .setSmallIcon(if (kind == ReminderKind.QURAN) R.drawable.ic_quran else R.drawable.ic_today)
            .setContentTitle(title)
            .apply { text?.let { setContentText(c.getString(it)) } }
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        // One prayer notification at a time; the next prayer replaces it.
        NotificationManagerCompat.from(app).notify(if (kind.prayer == null) kind.ordinal + 1 else 10, n)
    }

    companion object {
        const val ACTION_REMIND = "app.deenfirst.REMIND"
        const val EXTRA_AT = "at"
        const val EXTRA_KINDS = "kinds"
        /** After a long power-off or sleep an old reminder is skipped instead of coming hours late. */
        const val LATE_MILLIS = 30 * 60_000L
    }
}

/** Shows a due reminder, and sets everything up again after a restart, an update or a clock change. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as DeenFirstApp
        val result = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (intent.action == ReminderScheduler.ACTION_REMIND) {
                    val late = System.currentTimeMillis() - intent.getLongExtra(ReminderScheduler.EXTRA_AT, 0)
                    val kinds = intent.getStringArrayExtra(ReminderScheduler.EXTRA_KINDS).orEmpty()
                        .mapNotNull { n -> ReminderKind.entries.find { it.name == n } }
                    if (late <= ReminderScheduler.LATE_MILLIS) app.reminders.show(kinds)
                }
                app.reminders.reschedule()
                LockController.sync(app)
            } finally {
                result.finish()
            }
        }
    }
}
