// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Standard mode: asks Android's usage access once a second which app is in front. Nothing is stored. */
class LockMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onCreate() {
        super.onCreate()
        val c = ContextCompat.getContextForLanguage(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, c.getString(R.string.lock_title), NotificationManager.IMPORTANCE_LOW),
        )
        val tap = PendingIntent.getActivity(
            this, 200, MainActivity.intent(this, MainActivity.OPEN_LOCK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(c.getString(R.string.lock_title))
            .setContentText(c.getString(R.string.lock_running))
            .setContentIntent(tap)
            .setOngoing(true)
            .build()
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, notification,
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
            )
        } catch (_: Exception) { // Android refused; opening the app tries again
            stopSelf()
            return
        }
        scope.launch { watch() }
    }

    private suspend fun watch() {
        val app = application as DeenFirstApp
        val guard = LockGuard(app, scope)
        val usage = getSystemService(UsageStatsManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        var from = System.currentTimeMillis() - 60_000
        var front: String? = null
        var ticks = 0
        while (true) {
            // The user may withdraw a permission at any time; then the lock says that it is off.
            if (++ticks % 30 == 0 && !LockController.access(this).works) LockController.sync(app)
            if (power.isInteractive) {
                val now = System.currentTimeMillis()
                if (from > now) from = now - 2_000 // the clock was moved back
                val events = usage.queryEvents(from, now)
                val e = UsageEvents.Event()
                while (events != null && events.getNextEvent(e)) {
                    @Suppress("DEPRECATION") // same value as ACTIVITY_RESUMED, which needs Android 10
                    if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) front = e.packageName
                }
                // Overlap a little: Android can deliver events slightly late.
                from = now - 1_500
                front?.let(guard::check)
            }
            delay(1_000)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "lock"
        const val NOTIFICATION_ID = 50
    }
}
