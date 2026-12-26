// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.adhan

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.R
import app.deenfirst.domain.Prayer
import app.deenfirst.reminders.ReminderScheduler
import app.deenfirst.ui.prayer.nameOf
import kotlinx.coroutines.launch

/** Plays the adhan while its notification offers to stop it, and ends by itself. Started only by the exact alarm of a prayer time. */
class AdhanService : Service() {
    private var prayer: Prayer? = null
    private val player by lazy { AdhanPlayer(this) { end() } }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { end(); return START_NOT_STICKY }
        val p = Prayer.entries.find { it.name == intent?.getStringExtra(EXTRA_PRAYER) }
        val app = application as DeenFirstApp
        val file = app.adhan.file(intent?.getStringExtra(EXTRA_FILE))
        prayer = p
        val shown = try {
            ServiceCompat.startForeground(
                this, ReminderScheduler.PRAYER_NOTIFICATION, notification(p ?: Prayer.FAJR),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
            )
            true
        } catch (_: Exception) { // Android refused
            false
        }
        if (!shown || p == null || file == null || !player.start(file, intent?.getIntExtra(EXTRA_VOLUME, 100) ?: 100)) {
            // The prayer must still be told, with the ordinary sound.
            prayer = null
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            if (p != null) app.scope.launch { app.reminders.tellPrayer(p) }
        }
        return START_NOT_STICKY
    }

    /** The notification stays, now without anything to stop. */
    private fun end() {
        player.stop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        val app = application as DeenFirstApp
        prayer?.let { p -> app.scope.launch { app.reminders.tellPrayer(p, silent = true) } }
        prayer = null
        stopSelf()
    }

    override fun onDestroy() {
        player.stop()
        super.onDestroy()
    }

    private fun notification(p: Prayer): Notification {
        val c = ContextCompat.getContextForLanguage(this)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val stop = PendingIntent.getService(this, 300, Intent(this, AdhanService::class.java).setAction(ACTION_STOP), flags)
        return NotificationCompat.Builder(this, (application as DeenFirstApp).reminders.channel(forPrayers = true))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(c.getString(R.string.reminder_prayer_title, c.getString(nameOf(p))))
            .setContentText(c.getString(R.string.adhan_playing))
            .setContentIntent(PendingIntent.getActivity(this, 301, MainActivity.intent(this, MainActivity.OPEN_PRAYER), flags))
            .setDeleteIntent(stop)
            .addAction(0, c.getString(R.string.adhan_stop), stop)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        private const val ACTION_STOP = "app.deenfirst.STOP_ADHAN"
        private const val EXTRA_PRAYER = "prayer"
        private const val EXTRA_FILE = "file"
        private const val EXTRA_VOLUME = "volume"

        /** False when Android does not allow it now. */
        fun start(context: Context, prayer: Prayer, file: String, volume: Int): Boolean = try {
            ContextCompat.startForegroundService(
                context, Intent(context, AdhanService::class.java).putExtra(EXTRA_PRAYER, prayer.name).putExtra(EXTRA_FILE, file).putExtra(EXTRA_VOLUME, volume),
            )
            true
        } catch (_: IllegalStateException) { // ForegroundServiceStartNotAllowedException, from Android 12
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
