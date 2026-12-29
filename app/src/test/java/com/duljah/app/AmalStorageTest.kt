// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.duljah.app.content.QuranRepository
import com.duljah.app.data.BackupRepository
import com.duljah.app.data.Change
import com.duljah.app.data.ChangeKind
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.InvalidBackupException
import com.duljah.app.data.LockPrefs
import com.duljah.app.data.PendingChange
import com.duljah.app.data.RuleChanges
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.AmalLogEntity
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.HandReading
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.LoosenDelay
import com.duljah.app.domain.PhoneClock
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** What is stored for an Amal in parts and for a typed number, and that nothing older is lost by it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class AmalStorageTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private var db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
    private val goals get() = GoalRepository(context, db)
    private val backup get() = BackupRepository(context, db)
    private val day = "2026-12-27"
    private val durood = AmalEntity(id = 3, name = "Durood", kind = AmalKind.COUNTER, dailyTarget = 5000, lockTarget = true, shared = true)

    @After fun tidy() { runBlocking { backup.deleteEverything() }; db.close() }

    private val folder = File("schemas/com.duljah.app.data.db.UserDatabase")
    private val newest = folder.list()!!.maxOf { it.substringBefore('.').toInt() }

    /** A database exactly as version [v] of the app made it, with rows in every table. */
    private fun oldDatabase(v: Int): Map<String, List<List<String?>>> {
        val file = context.getDatabasePath("user.db").also { it.parentFile!!.mkdirs(); SQLiteDatabase.deleteDatabase(it) }
        return SQLiteDatabase.openOrCreateDatabase(file, null).use { d ->
            val root = JSONObject(File(folder, "$v.json").readText()).getJSONObject("database")
            val entities = root.getJSONArray("entities").let { a -> List(a.length()) { a.getJSONObject(it) } }
            entities.forEach { e ->
                val table = e.getString("tableName")
                d.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", table))
                val fields = e.getJSONArray("fields").let { a -> List(a.length()) { a.getJSONObject(it) } }
                repeat(if (table == "fast_older") 1 else 3) { row ->
                    d.execSQL("INSERT INTO $table(${fields.joinToString { it.getString("columnName") }}) VALUES(${fields.joinToString { value(table, it, row) }})")
                }
            }
            root.getJSONArray("setupQueries").let { a -> repeat(a.length()) { d.execSQL(a.getString(it)) } }
            d.version = v
            entities.associate { e -> e.getString("tableName") to d.rows(e.getString("tableName"), e.columns()) }
        }
    }

    private fun JSONObject.columns() = getJSONArray("fields").let { a -> List(a.length()) { a.getJSONObject(it).getString("columnName") } }

    private fun value(table: String, field: JSONObject, row: Int): String = when (val name = field.getString("columnName")) {
        "day", "startedDay", "createdDay" -> "'2026-12-1$row'"
        "completedDay" -> if (row == 2) "NULL" else "'2026-12-20'"
        "khatmId" -> "3"
        "kind" -> if (row == 1) "'CHECK'" else "'COUNTER'"
        "label" -> "'PERSONAL'"
        "type" -> "'REASON'"
        "prayer" -> "'ASR'"
        "state" -> "'DONE'"
        "mark" -> "'LATER'"
        "company", "reason" -> "NULL"
        "active", "lockTarget" -> "1"
        else -> if (field.getString("affinity") == "TEXT") "'$table $name $row'" else "${row + 1}"
    }

    private fun SQLiteDatabase.rows(table: String, columns: List<String>): List<List<String?>> =
        rawQuery("SELECT ${columns.joinToString()} FROM $table ORDER BY ${columns.joinToString()}", null).use { c ->
            List(c.count) { c.moveToPosition(it); List(columns.size) { i -> c.getString(i) } }
        }

    @Test fun everyOlderDatabaseKeepsEveryRow() = runBlocking {
        assertEquals("there is a test for each version", 7, newest)
        for (v in 1 until newest) {
            db.close()
            val before = oldDatabase(v)
            db = UserDatabase.create(context)
            assertEquals("version $v", 3, goals.activeAmal.first().size)
            assertTrue(goals.activeAmal.first().none { it.shared })
            val logs = db.amal().logsSince("2026-01-01").first()
            assertEquals(3, logs.size)
            assertTrue("everything read so far counts for the lock", logs.all { it.aside == 0 && it.forLock == it.count })
            db.close()
            val file = context.getDatabasePath("user.db")
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { d ->
                assertEquals(newest, d.version)
                val columns = JSONObject(File(folder, "$v.json").readText()).getJSONObject("database").getJSONArray("entities")
                    .let { a -> List(a.length()) { a.getJSONObject(it) } }.associate { it.getString("tableName") to it.columns() }
                before.forEach { (table, rows) -> assertEquals("version $v, $table", rows, d.rows(table, columns.getValue(table))) }
            }
            // A second start changes nothing more.
            db = UserDatabase.create(context)
            assertEquals(3, goals.activeAmal.first().size)
        }
    }

    // --- What of a count is for the lock -----------------------------------------------------------

    private suspend fun log(): AmalLogEntity = goals.amalDay(day).first().getValue(3)
    private suspend fun add(n: Int, aside: Int = 0) = goals.addToAmal(durood, n, day, aside)

    @Test fun aTypedNumberIsWrittenInTwoParts() = runBlocking {
        goals.saveAmal(durood)
        add(420)
        assertEquals(420, log().forLock)
        add(1000, aside = 260)
        assertEquals(AmalLogEntity(3, day, 1420, 260), log())
        assertEquals("the whole day", mapOf(3L to 1420), goals.amalLogs(day).first())
        assertEquals("for the lock", mapOf(3L to 1160), goals.amalForLock(day).first())
        add(-1000, aside = -260)
        assertEquals("taken back as it was entered", AmalLogEntity(3, day, 420, 0), log())
    }

    @Test fun takingBackTakesFromTheLockFirst() = runBlocking {
        add(3)
        add(5, aside = 5)
        repeat(3) { add(-1) }
        assertEquals(AmalLogEntity(3, day, 5, 5), log())
        add(-1)
        assertEquals("then from the rest", AmalLogEntity(3, day, 4, 4), log())
        repeat(9) { add(-1) }
        assertEquals("never below nothing", AmalLogEntity(3, day, 0, 0), log())
        add(1)
        assertEquals(1, log().forLock)
        // Taken back after others were taken away in between.
        add(10, aside = 4); add(-8); add(-10, aside = -4)
        assertEquals(AmalLogEntity(3, day, 0, 0), log())
    }

    @Test fun veryManyAndAtTheSameTime() = runBlocking {
        List(100) { i -> launch(Dispatchers.Default) { if (i % 2 == 0) add(1) else add(99_999, aside = 99_000) } }.joinAll()
        assertEquals(AmalLogEntity(3, day, 50 + 50 * 99_999, 50 * 99_000), log())
        add(Int.MAX_VALUE)
        assertEquals(Int.MAX_VALUE, log().count)
        assertTrue(log().aside in 0..log().count)
    }

    @Test fun anotherGoalDoesNotChangeWhatWasDone() = runBlocking {
        goals.saveAmal(durood)
        add(1000, aside = 260)
        goals.saveAmal(durood.copy(dailyTarget = 100, shared = false))
        assertEquals(AmalLogEntity(3, day, 1000, 260), log())
    }

    // --- Softer and stricter -----------------------------------------------------------------------

    private val lock = LockPrefs(context)
    private val now = ZonedDateTime.of(2026, 12, 27, 10, 0, 0, 0, ZoneId.of("Asia/Dhaka"))
    private fun rules() = RuleChanges(lock, goals, QuranRepository(context), backup) {}
    private suspend fun lockIn(mode: LockMode) { lock.setEnabled(true); lock.setChosen("a.video", true); lock.setMode(mode); lock.setDelay(LoosenDelay.ONE_HOUR) }

    @Test fun sharingIsSofterAndWaits() = runBlocking {
        for (mode in LockMode.entries) {
            goals.saveAmal(durood.copy(shared = false))
            lockIn(mode)
            val at = rules().request(Change.amal(durood), now)
            if (mode == LockMode.GENTLE) assertNull(at) else {
                assertEquals("$mode", now.plusHours(1).toInstant().toEpochMilli(), at)
                assertFalse(goals.amal(3)!!.shared)
                rules().applyDue(now.plusHours(1))
            }
            assertTrue("$mode", goals.amal(3)!!.shared)
            assertNull("$mode: back to any time is stricter", rules().request(Change.amal(durood.copy(shared = false)), now))
            assertFalse(goals.amal(3)!!.shared)
        }
    }

    @Test fun whatElseIsSofterStaysSo() = runBlocking {
        goals.saveAmal(durood)
        lockIn(LockMode.STRICT)
        assertNull("a larger goal in parts", rules().request(Change.amal(durood.copy(dailyTarget = 6000)), now))
        assertNull("a reminder", rules().request(Change.amal(durood.copy(dailyTarget = 6000, reminderMinute = 60)), now))
        assertNotNull("a smaller goal", rules().request(Change.amal(durood), now))
        assertNotNull("smaller, but at any time", rules().request(Change.amal(durood.copy(shared = false)), now))
        assertNotNull("no lock", rules().request(Change.amal(durood.copy(dailyTarget = 6000, lockTarget = false)), now))
        assertNotNull("another kind", rules().request(Change.amal(durood.copy(kind = AmalKind.CHECK, dailyTarget = 6000)), now))
        goals.saveAmal(durood.copy(id = 4, shared = false, lockTarget = false))
        assertNull("one that is not in the lock", rules().request(Change.amal(durood.copy(id = 4, lockTarget = false)), now))
        goals.saveAmal(durood.copy(id = 5, shared = false, dailyTarget = 3))
        assertNull("too small to be shared out", rules().request(Change.amal(durood.copy(id = 5, dailyTarget = 3)), now))
        assertFalse(goals.amal(5)!!.inParts)
    }

    @Test fun aChangeThatWaitsSinceAnOlderVersionMeansAnyTime() = runBlocking {
        goals.saveAmal(durood)
        val old = Change(ChangeKind.AMAL, "3", """{"name":"Durood","kind":"COUNTER","target":100,"label":"PERSONAL","lock":true,"order":2,"reminder":-1}""")
        lock.setPending(listOf(PendingChange(old, now.toInstant().toEpochMilli())))
        rules().applyDue(now)
        assertEquals(durood.copy(dailyTarget = 100, sortOrder = 2, shared = false), goals.amal(3))
        assertEquals(durood, Change.amalOf("3", Change.amal(durood).value))
    }

    // --- Backup --------------------------------------------------------------------------------------

    @Test fun aBackupBringsBothBack() = runBlocking {
        goals.saveAmal(durood)
        add(1000, aside = 260)
        val json = backup.export()
        backup.deleteEverything()
        backup.restore(json)
        assertEquals(durood, goals.activeAmal.first().single())
        assertEquals(AmalLogEntity(3, day, 1000, 260), log())
    }

    /** The file as the version before this one wrote it. */
    private fun older(json: String) = JSONObject(json).apply {
        for ((table, column) in listOf("amal" to "shared", "amal_log" to "aside")) getJSONObject("tables").getJSONObject(table).apply {
            val at = getJSONArray("columns").let { c -> (0 until c.length()).first { c.getString(it) == column } }
            getJSONArray("columns").remove(at)
            getJSONArray("rows").let { r -> repeat(r.length()) { r.getJSONArray(it).remove(at) } }
        }
    }.toString()

    @Test fun anOlderBackupMeansAnyTime() = runBlocking {
        goals.saveAmal(durood)
        add(1000, aside = 260)
        backup.restore(older(backup.export()))
        assertEquals(durood.copy(shared = false), goals.activeAmal.first().single())
        assertEquals(AmalLogEntity(3, day, 1000, 0), log())
    }

    @Test fun aWrongValueIsRefusedAndNothingIsLost() = runBlocking {
        goals.saveAmal(durood)
        add(1000, aside = 260)
        val good = backup.export()
        fun with(table: String, column: String, value: Any) = JSONObject(good).apply {
            getJSONObject("tables").getJSONObject(table).let { t ->
                val c: JSONArray = t.getJSONArray("columns")
                t.getJSONArray("rows").getJSONArray(0).put((0 until c.length()).first { c.getString(it) == column }, value)
            }
        }.toString()
        for (bad in listOf(with("amal", "shared", 2), with("amal", "shared", "yes"), with("amal", "shared", JSONObject.NULL), with("amal_log", "aside", -1), with("amal_log", "aside", 1001), with("amal_log", "aside", "x"))) {
            try { backup.restore(bad); fail("accepted: ${bad.take(300)}") } catch (_: InvalidBackupException) {}
        }
        backup.restore(with("amal_log", "aside", 1000))
        assertEquals(0, log().forLock)
        assertEquals(durood, goals.activeAmal.first().single())
    }

    // --- The reading that runs -------------------------------------------------------------------------

    private val reading = HandReading(3, PhoneClock(1_798_000_000_000, 5_000_000, 7, ZoneId.of("Asia/Dhaka")))

    @Test fun oneReadingAtATimeAndItSurvives() = runBlocking {
        assertNull(goals.handReading.first())
        assertTrue(goals.startHand(reading))
        assertFalse("one in the whole app", goals.startHand(reading.copy(amal = 4)))
        assertEquals("also for whoever looks later", reading, GoalRepository(context, db).handReading.first())
        goals.endHand()
        assertNull(goals.handReading.first())
        assertTrue(goals.startHand(reading.copy(amal = 4)))
    }

    @Test fun changingPausingOrDeletingTheAmalEndsIt() = runBlocking {
        val today = LocalDate.parse(day)
        val ends = listOf<suspend () -> Unit>({ goals.saveAmal(durood) }, { goals.archiveAmal(3) }, { goals.pause(3, today, today) }, { backup.deleteEverything() })
        for (end in ends) {
            goals.startHand(reading)
            goals.saveAmal(durood.copy(id = 9)); goals.archiveAmal(9); goals.pause(9, today, today)
            assertEquals("another Amal", reading, goals.handReading.first())
            end()
            assertNull(goals.handReading.first())
        }
        goals.startHand(reading)
        val json = backup.export()
        assertFalse("a moment, not a part of a backup", "hand_reading" in json)
        backup.restore(json)
        assertNull(goals.handReading.first())
    }
}
