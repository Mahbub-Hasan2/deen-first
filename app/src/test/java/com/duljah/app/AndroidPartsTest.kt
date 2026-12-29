// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.Application
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Looper
import android.os.Process
import com.duljah.app.data.Change
import com.duljah.app.data.Place
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.domain.Day
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.ReminderKind
import com.duljah.app.domain.ReminderSettings
import com.duljah.app.lock.GateActivity
import com.duljah.app.lock.LockController
import com.duljah.app.lock.LockMonitorService
import com.duljah.app.lock.SafeApps
import com.duljah.app.ui.prayer.isElsewhere
import com.duljah.app.widget.TodayWidget
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidPartsTest {
    private val app = RuntimeEnvironment.getApplication() as DuljahApp
    private val shadow = shadowOf(app as Application)

    @After fun tidy() = runBlocking { app.backup.deleteEverything(); app.db.close() }

    /** Lets the lock's background flows run until [done], at most about ten seconds. */
    private fun waitFor(done: () -> Boolean): Boolean {
        repeat(200) {
            if (done()) return true
            shadowOf(Looper.getMainLooper()).idleFor(200, TimeUnit.MILLISECONDS)
            Thread.sleep(50)
        }
        return done()
    }

    /** The finished app, libraries included, may ask for these and nothing else. INTERNET is for UpdateSource alone. */
    @Test fun theAppAsksOnlyForKnownPermissions() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toSet()
        assertEquals(
            setOf(
                "POST_NOTIFICATIONS", "RECEIVE_BOOT_COMPLETED", "SCHEDULE_EXACT_ALARM", "ACCESS_COARSE_LOCATION", "VIBRATE",
                "PACKAGE_USAGE_STATS", "SYSTEM_ALERT_WINDOW", "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_SPECIAL_USE",
                "FOREGROUND_SERVICE_MEDIA_PLAYBACK", "WAKE_LOCK", "INTERNET", "ACCESS_NETWORK_STATE",
            ).map { "android.permission.$it" }.toSet(),
            asked.filterNot { it.endsWith("DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") }.toSet(),
        )
    }

    @Test fun oneAlarmFollowsTheSettings() = runBlocking {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        app.reminders.reschedule()
        assertNull(alarms.peekNextScheduledAlarm())
        app.reminderPrefs.set(ReminderSettings(quranOn = true, amalOn = true))
        app.reminders.reschedule()
        app.reminders.reschedule()
        assertEquals(1, alarms.scheduledAlarms.size)
        app.reminderPrefs.set(ReminderSettings())
        app.reminders.reschedule()
        assertEquals(0, alarms.scheduledAlarms.size)
    }

    @Test fun remindersSkipGoalsThatAreDone() = runBlocking {
        shadow.grantPermissions("android.permission.POST_NOTIFICATIONS")
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java))
        app.goals.setQuranGoal(QuranGoal(GoalUnit.AYAHS, 2))
        app.goals.markAyahsRead(listOf(0, 1))
        app.reminders.show(listOf(ReminderKind.QURAN, ReminderKind.AMAL))
        assertEquals(0, shown.size())
        app.goals.saveAmal(AmalEntity(name = "Istighfar", kind = AmalKind.COUNTER, dailyTarget = 3))
        app.reminders.show(listOf(ReminderKind.QURAN, ReminderKind.AMAL, ReminderKind.FAJR))
        assertEquals(2, shown.size())
    }

    @Test fun quietHoursSilenceAReminderButStillShowIt(): Unit = runBlocking {
        shadow.grantPermissions("android.permission.POST_NOTIFICATIONS")
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java))
        app.reminders.show(listOf(ReminderKind.FAJR))
        assertFalse(shown.allNotifications.single().isSilent())
        val now = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
        app.reminderPrefs.set(ReminderSettings(prayersOn = true, quietOn = true, quietFrom = (now + 1380) % 1440, quietTo = (now + 60) % 1440))
        app.reminders.show(listOf(ReminderKind.DHUHR))
        assertEquals("the next prayer replaces the last", 1, shown.size())
        assertTrue(shown.allNotifications.single().isSilent())
        app.reminderPrefs.set(ReminderSettings())
    }

    private fun android.app.Notification.isSilent() = groupAlertBehavior != android.app.Notification.GROUP_ALERT_ALL

    @Test fun thePlaceIsLookedForAtMostOnceAnHour() = runBlocking {
        val hour = 3_600_000L
        assertTrue(app.prayerPrefs.mayLookForPlace(10 * hour))
        assertFalse(app.prayerPrefs.mayLookForPlace(11 * hour - 1))
        assertTrue(app.prayerPrefs.mayLookForPlace(11 * hour - 1, always = true))
        assertFalse(app.prayerPrefs.mayLookForPlace(11 * hour))
        assertTrue(app.prayerPrefs.mayLookForPlace(12 * hour))
        assertTrue("a clock that was set back does not block it", app.prayerPrefs.mayLookForPlace(hour))
    }

    @Test fun aChosenPlaceIsNeverMovedByFollowing() = runBlocking {
        val dhaka = Place(23.81, 90.41, "Dhaka", "BD", "Asia/Dhaka")
        app.prayerPrefs.setFollowPlace(true)
        app.prayerPrefs.setPlace(dhaka.copy(here = true))
        assertTrue(app.prayerPrefs.choices.first().followPlace)
        app.prayerPrefs.setPlace(dhaka)
        val c = app.prayerPrefs.choices.first()
        assertFalse(c.followPlace)
        val zone = java.time.ZoneId.of("Asia/Dhaka")
        assertFalse(isElsewhere(c, 23.85, 90.40, zone))
        assertTrue(isElsewhere(c, 22.36, 91.78, zone))
        assertTrue(isElsewhere(c, 23.81, 90.41, java.time.ZoneId.of("Asia/Riyadh")))
    }

    /** The widget says the same as Today, and the one alarm wakes it when the next prayer begins or the day ends. */
    @Test fun theWidgetShowsTheNextPrayerAndTodaysGoals() = runBlocking {
        val manager = shadowOf(android.appwidget.AppWidgetManager.getInstance(app))
        assertNull("no widget, no work", app.widget.update())
        val id = manager.createWidget(TodayWidget::class.java, R.layout.widget_today)
        app.goals.setQuranGoal(QuranGoal(GoalUnit.AYAHS, 1))
        app.goals.saveAmal(AmalEntity(name = "Istighfar", kind = AmalKind.COUNTER, dailyTarget = 3))
        app.goals.markAyahsRead(listOf(0), Day.key())
        fun text(view: Int) = manager.getViewFor(id).findViewById<android.widget.TextView>(view).text.toString()
        val midnight = app.widget.update()!!
        assertEquals(app.getString(R.string.today_done_of, "1", "2"), text(R.id.widget_goals))
        assertEquals(android.view.View.GONE, manager.getViewFor(id).findViewById<android.view.View>(R.id.widget_prayer).visibility)
        app.prayerPrefs.setPlace(Place(23.7, 90.4, "Dhaka", "BD", "Asia/Dhaka"))
        val next = app.widget.update()!!
        assertTrue(next <= midnight)
        assertTrue(text(R.id.widget_name).isNotEmpty())
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        app.reminders.reschedule()
        assertEquals(1, alarms.scheduledAlarms.size)
    }

    private fun install(name: String, action: String, category: String? = null) {
        val component = ComponentName(name, "$name.Main")
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(component, IntentFilter(action).apply { category?.let(::addCategory); addCategory(Intent.CATEGORY_DEFAULT) })
        }
    }

    @Test fun launcherAndSettingsCannotBeChosen() {
        install("a.launcher", Intent.ACTION_MAIN, Intent.CATEGORY_HOME)
        install("a.launcher", Intent.ACTION_MAIN, Intent.CATEGORY_LAUNCHER)
        install("a.settings", android.provider.Settings.ACTION_SETTINGS)
        install("a.settings", Intent.ACTION_MAIN, Intent.CATEGORY_LAUNCHER)
        install("a.video", Intent.ACTION_MAIN, Intent.CATEGORY_LAUNCHER)
        val names = SafeApps.choosable(app).map { it.packageName }
        assertTrue(names.toString(), "a.video" in names)
        assertFalse("a.launcher" in names)
        assertFalse("a.settings" in names)
        assertFalse(app.packageName in names)
    }

    private fun allowStandardMode() {
        shadowOf(app.getSystemService(AppOpsManager::class.java))
            .setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, AppOpsManager.MODE_ALLOWED)
        org.robolectric.shadows.ShadowSettings.setCanDrawOverlays(true)
    }

    @Test fun theMonitorRunsOnlyWhenTheLockIsOnAndAllowed() = runBlocking {
        app.lockPrefs.setEnabled(true)
        app.lockPrefs.setChosen("a.video", true)
        LockController.sync(app)
        assertNull("not allowed yet", shadow.nextStartedService)
        allowStandardMode()
        LockController.sync(app)
        assertEquals(LockMonitorService::class.java.name, shadow.nextStartedService?.component?.className)
        app.lockPrefs.setEnabled(false)
        LockController.sync(app)
        assertNull(shadow.nextStartedService)
        assertNotNull(shadow.nextStoppedService)
    }

    private fun bringToFront(name: String) =
        shadowOf(app.getSystemService(UsageStatsManager::class.java))
            .addEvent(name, System.currentTimeMillis(), UsageEvents.Event.ACTIVITY_RESUMED)

    private fun gateShown(): Boolean = shadow.nextStartedActivity?.component?.className == GateActivity::class.java.name

    @Test fun aChosenAppMeetsTheDuljahScreenUntilTheGoalIsDone() {
        runBlocking {
            app.goals.setQuranGoal(QuranGoal(GoalUnit.AYAHS, 1))
            app.lockPrefs.setEnabled(true)
            app.lockPrefs.setChosen("a.video", true)
        }
        val service = Robolectric.buildService(LockMonitorService::class.java).create()
        bringToFront("a.maps")
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS); Thread.sleep(50) }
        assertFalse(gateShown())
        bringToFront("a.video")
        assertTrue(waitFor(::gateShown))

        runBlocking { app.goals.markAyahsRead(listOf(0), Day.key()); assertTrue(app.lockStatus.on(Day.key()).first()!!.complete) }
        Thread.sleep(300)
        repeat(10) { shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS); Thread.sleep(20) }
        while (shadow.nextStartedActivity != null) Unit
        bringToFront("a.video")
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS); Thread.sleep(20) }
        assertFalse(gateShown())
        service.destroy()
    }

    /** After the goals: a pause at opening, none during use or when coming back soon, and one again later. */
    @Test fun aShortPauseComesOnlyWhenAnAppIsOpened() {
        runBlocking {
            app.goals.setQuranGoal(QuranGoal(GoalUnit.AYAHS, 1))
            app.goals.markAyahsRead(listOf(0), Day.key())
            app.lockPrefs.setEnabled(true)
            app.lockPrefs.setChosen("a.video", true)
            app.lockPrefs.setPauseFirst(true)
        }
        val service = Robolectric.buildService(LockMonitorService::class.java).create()
        fun quiet(): Boolean {
            while (shadow.nextStartedActivity != null) Unit
            repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(500, TimeUnit.MILLISECONDS); Thread.sleep(20) }
            return !gateShown()
        }
        bringToFront("a.maps")
        assertTrue(quiet())
        bringToFront("a.video")
        var shown: Intent? = null
        assertTrue(waitFor { shadow.nextStartedActivity?.also { shown = it } != null })
        assertEquals("PAUSE", shown!!.getStringExtra("hold"))
        app.openPauses.used("a.video", android.os.SystemClock.elapsedRealtime()) // what "Open" does
        assertTrue("in use", quiet())
        bringToFront("a.maps")
        assertTrue(quiet())
        bringToFront("a.video")
        assertTrue("back soon", quiet())
        bringToFront("a.maps")
        assertTrue(quiet())
        shadowOf(Looper.getMainLooper()).idleFor(11, TimeUnit.MINUTES)
        bringToFront("a.video")
        assertTrue(waitFor(::gateShown))
        service.destroy()
    }

    @Test fun aChangeThatWaitsHasItsOwnAlarm() = runBlocking {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        app.lockPrefs.setEnabled(true)
        app.lockPrefs.setChosen("a.video", true)
        app.lockPrefs.setMode(LockMode.STRICT)
        val at = app.rules.request(Change.lock(false))
        assertNotNull(at)
        assertEquals(at, alarms.peekNextScheduledAlarm()!!.triggerAtTime)
    }

    @Test fun theUserIsToldWhenTheLockCannotWork() = runBlocking {
        shadow.grantPermissions("android.permission.POST_NOTIFICATIONS")
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java))
        app.lockPrefs.setEnabled(true)
        app.lockPrefs.setChosen("a.video", true)
        LockController.sync(app)
        assertEquals(1, shown.size())
        allowStandardMode()
        LockController.sync(app)
        assertEquals(0, shown.size())
    }

    @Test fun cameraAndClockCannotBeChosen() {
        listOf("a.camera" to android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA, "a.clock" to android.provider.AlarmClock.ACTION_SHOW_ALARMS).forEach { (name, action) ->
            install(name, action)
            install(name, Intent.ACTION_MAIN, Intent.CATEGORY_LAUNCHER)
            shadowOf(app.packageManager).getInternalMutablePackageInfo(name).applicationInfo!!.flags = android.content.pm.ApplicationInfo.FLAG_SYSTEM
        }
        val names = SafeApps.choosable(app).map { it.packageName }
        assertFalse(names.toString(), "a.camera" in names || "a.clock" in names)
    }
}
