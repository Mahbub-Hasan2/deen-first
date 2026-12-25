// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.Day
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
}
