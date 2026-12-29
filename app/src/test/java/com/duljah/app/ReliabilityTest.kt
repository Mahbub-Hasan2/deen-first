// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.duljah.app.data.ThemeMode
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.settingsFile
import com.duljah.app.domain.Day
import com.duljah.app.domain.NextReminder
import com.duljah.app.domain.ReminderKind
import com.duljah.app.ui.theme.DuljahTheme
import com.duljah.app.ui.today.AmalCounter
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What must hold when things go less smoothly: fast fingers, late alarms, damaged files. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReliabilityTest {
    private val app = RuntimeEnvironment.getApplication() as DuljahApp

    @After fun tidy() = runBlocking { app.backup.deleteEverything(); app.db.close() }

    @Test fun fastTapsAreAllCounted(): Unit = runBlocking {
        app.goals.saveAmal(AmalEntity(name = "Tasbih", kind = AmalKind.COUNTER, dailyTarget = 100))
        val a = app.goals.activeAmal.first().single()
        List(200) { launch(Dispatchers.Default) { app.goals.addToAmal(a, 1) } }.joinAll()
        assertEquals(200, app.goals.amalLogs(Day.key()).first()[a.id])
    }

    @Test fun remindersThatAndroidHeldBackAreStillShown(): Unit = runBlocking {
        shadowOf(app as Application).grantPermissions("android.permission.POST_NOTIFICATIONS")
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java))
        val noon = LocalDate.now().atTime(12, 0).atZone(ZoneId.systemDefault())
        app.reminders.showDue(NextReminder(noon.minusMinutes(100).toInstant(), listOf(ReminderKind.QURAN)), noon)
        assertEquals("too old", 0, shown.size())
        app.goals.saveAmal(AmalEntity(name = "Tasbih", kind = AmalKind.COUNTER, dailyTarget = 100, reminderMinute = 11 * 60 + 50))
        app.reminders.showDue(NextReminder(noon.minusMinutes(40).toInstant(), listOf(ReminderKind.QURAN)), noon)
        assertEquals("the late one, and the one that became due meanwhile", 2, shown.size())
    }

    @Test fun aDamagedSettingsFileStartsEmptyInsteadOfStoppingTheApp(): Unit = runBlocking {
        File(app.filesDir, "datastore/damaged.preferences_pb").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(64) { 0x7f }) }
        val key = stringPreferencesKey("k")
        assertNull(app.damaged.data.first()[key])
        app.damaged.edit { it[key] = "v" }
        assertEquals("v", app.damaged.data.first()[key])
    }

    /** Every file of settings must be opened by [settingsFile]. */
    @Test fun noSettingsFileIsOpenedInAnotherWay() {
        val users = File("src/main/java").walkTopDown().filter { it.extension == "kt" && "preferencesDataStore(" in it.readText() }.map { it.name }.toList()
        assertEquals(listOf("SettingsFile.kt"), users)
    }

    @Test fun aCounterWhoseAmalIsGoneStillHasAWayBack() {
        var back = 0
        val screen = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        screen.setContent { DuljahTheme(ThemeMode.LIGHT) { AmalCounter(app, id = 999) { back++ } } }
        shadowOf(Looper.getMainLooper()).idle()
        val time = SystemClock.uptimeMillis()
        val at = 28 * screen.resources.displayMetrics.density
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            screen.window.decorView.dispatchTouchEvent(MotionEvent.obtain(time, time + action * 40L, action, at, at, 0))
            shadowOf(Looper.getMainLooper()).idleFor(50, TimeUnit.MILLISECONDS)
        }
        assertEquals(1, back)
    }
}

private val Context.damaged by settingsFile("damaged")
