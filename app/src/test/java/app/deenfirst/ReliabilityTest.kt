// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.app.Application
import android.app.NotificationManager
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.Day
import app.deenfirst.domain.NextReminder
import app.deenfirst.domain.ReminderKind
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What must hold when things go less smoothly: fast fingers, late alarms, damaged files. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReliabilityTest {
    private val app = RuntimeEnvironment.getApplication() as DeenFirstApp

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
}
