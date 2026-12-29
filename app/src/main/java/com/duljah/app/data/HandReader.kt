// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.duljah.app.DuljahApp
import com.duljah.app.MainActivity
import com.duljah.app.R
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.domain.HandReading
import com.duljah.app.domain.PhoneClock
import com.duljah.app.domain.UsageTime
import com.duljah.app.lock.LockController
import com.duljah.app.lock.UsageToday
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Reading with beads in the hand: the time runs on by itself, also while the app is closed. Only its start and its Amal are stored. */
class HandReader(private val app: DuljahApp) {
    val reading: Flow<HandReading?> get() = app.goals.handReading

    fun now() = PhoneClock(System.currentTimeMillis(), SystemClock.elapsedRealtime(), Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, 0), ZoneId.systemDefault())

    suspend fun start(amal: Long): Boolean = app.goals.startHand(HandReading(amal, now()))

    /** The seconds of [reading] that count. Android is asked only here how long a chosen app was in front, and nothing of it is kept. */
    suspend fun seconds(reading: HandReading, now: PhoneClock = now()): Int {
        val apps = app.lockPrefs.settings.first().packages
        val away = if (apps.isEmpty() || !LockController.access(app).usage) 0L else reading.counted(now).let { span ->
            // From the start on, so that an app opened before midnight is known to be open after it.
            runCatching { UsageTime.millis(apps, UsageToday.steps(app, minOf(reading.start.wall, span.first), span.last), span) }.getOrDefault(0L)
        }
        return reading.seconds(now, away)
    }

    /** Puts [number] into the [day], so many [aside] of the lock, and ends the [reading]; false when it had been ended before. */
    suspend fun finish(reading: HandReading, amal: AmalEntity, number: Int, aside: Int, day: String): Boolean {
        if (app.goals.handReading.first() != reading) return false
        app.goals.addToAmal(amal, number, day, aside)
        app.goals.endHand()
        return true
    }

    /** While a reading runs, a quiet notification leads back to it, if notifications are allowed. It never asks for that. */
    suspend fun follow() = reading.collect { r ->
        val amal = r?.let { app.goals.amal(it.amal) }
        val all = NotificationManagerCompat.from(app)
        if (amal == null) return@collect all.cancel(CHANNEL, NOTICE)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return@collect
        val c = ContextCompat.getContextForLanguage(app)
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, c.getString(R.string.hand_title), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(app, REQUEST, MainActivity.intent(app, MainActivity.counterOf(amal.id)), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        all.notify(
            CHANNEL, NOTICE,
            NotificationCompat.Builder(app, CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(amal.name).setContentText(c.getString(R.string.hand_notice))
                .setContentIntent(open).setOngoing(true).setSilent(true).setShowWhen(false).build(),
        )
    }

    private companion object {
        const val CHANNEL = "hand"
        const val NOTICE = 1
        const val REQUEST = 90
    }
}
