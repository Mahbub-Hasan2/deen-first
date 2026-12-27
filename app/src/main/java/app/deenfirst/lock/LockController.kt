// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.lock

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.R
import app.deenfirst.data.PendingChange
import app.deenfirst.data.PrayerChoices
import app.deenfirst.domain.Hold
import app.deenfirst.domain.LockRules
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.UsageStep
import app.deenfirst.domain.UsageTime
import app.deenfirst.domain.prayersAround
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the user has allowed. The lock needs either [reliable], or both [usage] and [overlay]. */
data class LockAccess(val usage: Boolean, val overlay: Boolean, val reliable: Boolean) {
    val works: Boolean get() = reliable || (usage && overlay)
}

object LockController {
    /** Only in the fdroid build (see src/fdroid); absent from the Google Play build. */
    private const val RELIABLE_SERVICE = "app.deenfirst.lock.LockAccessibilityService"

    fun reliableModeExists(context: Context): Boolean = runCatching {
        context.packageManager.getServiceInfo(ComponentName(context.packageName, RELIABLE_SERVICE), 0)
    }.isSuccess

    fun access(context: Context): LockAccess {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION") // the replacement needs Android 10
        val usage = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        val services = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val mine = ComponentName(context.packageName, RELIABLE_SERVICE)
        return LockAccess(
            usage = usage == AppOpsManager.MODE_ALLOWED,
            overlay = Settings.canDrawOverlays(context),
            reliable = services.split(':').any { ComponentName.unflattenFromString(it) == mine },
        )
    }

    /** Starts or stops the monitor to match the user's settings and permissions. Safe to call at any time. */
    suspend fun sync(app: DeenFirstApp) {
        val s = app.lockPrefs.settings.first()
        val access = access(app)
        val intent = Intent(app, LockMonitorService::class.java)
        if (s.enabled && s.packages.isNotEmpty() && access.works && !access.reliable) {
            // Android may refuse a start from the background; opening the app starts it again.
            runCatching { ContextCompat.startForegroundService(app, intent) }
        } else {
            app.stopService(intent)
        }
        tellWhenOff(app, s.enabled && s.packages.isNotEmpty() && !access.works)
    }

    /** A lasting note when the lock cannot work because a permission is missing (PRD 4.8). */
    private fun tellWhenOff(app: DeenFirstApp, off: Boolean) {
        val manager = NotificationManagerCompat.from(app)
        if (!off) return manager.cancel(OFF_ID)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val c = ContextCompat.getContextForLanguage(app)
        manager.createNotificationChannel(
            NotificationChannel(OFF_CHANNEL, c.getString(R.string.lock_off_title), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val tap = PendingIntent.getActivity(
            app, 201, MainActivity.intent(app, MainActivity.OPEN_LOCK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            OFF_ID,
            NotificationCompat.Builder(app, OFF_CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(c.getString(R.string.lock_off_title))
                .setContentText(c.getString(R.string.lock_off_text))
                .setContentIntent(tap)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build(),
        )
    }

    private const val OFF_CHANNEL = "lock_off"
    private const val OFF_ID = 51
}

/** Shared by both ways of noticing the app in front. Looks only at its package name. */
class LockGuard(private val app: DeenFirstApp, scope: CoroutineScope) {
    @Volatile private var settings = LockSettings()
    @Volatile private var status: LockStatus? = null
    @Volatile private var pending: List<PendingChange> = emptyList()
    @Volatile private var place: PrayerChoices? = null
    private var never = SafeApps.of(app)
    private var shownFor: String? = null
    private var shownAt = 0L
    private var warnedFor = 0L
    private val usage = UsageToday(app)

    init {
        scope.launch { app.lockPrefs.settings.collect { settings = it; never = SafeApps.of(app) } }
        scope.launch { app.lockStatus.today.collect { status = it } }
        scope.launch { app.rules.pending.collect { pending = it } }
        scope.launch { app.prayerPrefs.choices.collect { place = it } }
        scope.launch {
            // Changes that waited apply on time even while the app itself is closed.
            while (true) {
                if (pending.any { it.at <= System.currentTimeMillis() }) app.rules.applyDue()
                delay(5_000)
            }
        }
    }

    fun check(packageName: String) {
        val s = settings
        val time = ZonedDateTime.now()
        val used = if (packageName in s.packages && packageName in s.limits) usage.seconds(packageName) else 0
        val prayers = if (packageName in s.packages) prayersFor(s, time.toInstant()) else emptyList()
        // A part of a shared Amal is due from the second its prayer time begins, whenever the state was read.
        val status = status?.at(time.toInstant())
        warnBeforeEnd(packageName, s, time.toInstant().toEpochMilli(), LockRules.reason(packageName, s, status, time, used, prayers))
        val held = LockRules.hold(packageName, s, status, time, used, never, prayers)
        if (held == null) LockRules.partSoon(packageName, s, status, time, never)?.let(::warnOnce)
        val hold = held ?: pause(packageName, s, time.toInstant().toEpochMilli()) ?: return
        val now = SystemClock.elapsedRealtime()
        if (shownFor == packageName && now - shownAt < 2_000) return // the screen is already on its way
        shownFor = packageName
        shownAt = now
        app.startActivity(GateActivity.intent(app, packageName, hold))
    }

    private var counted: Triple<PrayerChoices, LocalDate, List<Instant>>? = null

    /** The prayer times around now, calculated once for a day and a place. */
    private fun prayersFor(s: LockSettings, now: Instant): List<Instant> {
        val choices = place ?: return emptyList()
        val settings = choices.toSettings()
        if (s.prayerFocus == 0 || settings == null) return emptyList()
        val date = now.atZone(choices.zone).toLocalDate()
        counted?.let { (c, d, times) -> if (c == choices && d == date) return times }
        return prayersAround(now, choices.zone, settings).map { it.second }.also { counted = Triple(choices, date, it) }
    }

    /** The short pause at opening an app. While the app stays in front it counts as in use, and nothing interrupts it. */
    private fun pause(packageName: String, s: LockSettings, now: Long): Hold? {
        if (!s.pauseFirst) {
            app.openPauses.clear()
            return null
        }
        if (packageName !in s.packages || status == null) return null
        val at = SystemClock.elapsedRealtime()
        if (LockRules.pausesFirst(packageName, s, status, now, never) && app.openPauses.due(packageName, at)) return Hold.PAUSE
        app.openPauses.used(packageName, at)
        return null
    }

    /** Half a minute's notice, once, before the Deen First screen comes back. */
    private fun warnBeforeEnd(packageName: String, s: LockSettings, now: Long, next: Hold?) {
        if (next == null || packageName !in s.packages || packageName in never) return
        val end = LockRules.openUntil(packageName, s, now) ?: return
        if (end - now <= LockRules.WARNING_MILLIS) warnOnce(end)
    }

    private fun warnOnce(end: Long) {
        if (warnedFor == end) return
        warnedFor = end
        Toast.makeText(app, ContextCompat.getContextForLanguage(app).getString(R.string.lock_ending_soon), Toast.LENGTH_LONG).show()
    }
}

/** Reads from Android how long an app was in front today. Needs usage access; without it the answer is 0. */
class UsageToday(private val context: Context) {
    private var cached: Triple<String, Long, Int>? = null

    fun seconds(app: String): Int {
        val now = System.currentTimeMillis()
        cached?.let { (name, at, value) -> if (name == app && now - at in 0..10_000) return value }
        val midnight = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return UsageTime.seconds(app, steps(context, midnight, now), now).also { cached = Triple(app, now, it) }
    }

    companion object {
        /** UsageEvents.Event.SCREEN_NON_INTERACTIVE, sent from Android 9 on. */
        private const val SCREEN_OFF = 16

        /** What Android knows about the use of all apps in this time. */
        fun steps(context: Context, from: Long, until: Long): List<UsageStep> {
            val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, until)
            val steps = mutableListOf<UsageStep>()
            val e = UsageEvents.Event()
            while (events != null && events.getNextEvent(e)) {
                @Suppress("DEPRECATION") // same values as ACTIVITY_RESUMED and ACTIVITY_PAUSED, which need Android 10
                val kind = when (e.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageStep.Kind.OPENED
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageStep.Kind.CLOSED
                    SCREEN_OFF -> UsageStep.Kind.PHONE_SLEEPS
                    else -> null
                }
                if (kind != null) steps += UsageStep(e.timeStamp, e.packageName.orEmpty(), e.className.orEmpty(), kind)
            }
            return steps
        }
    }
}
