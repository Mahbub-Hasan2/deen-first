// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.KhatmMath
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Runs the real database on the PC. Guards the user's saved reading and Amal across app updates. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class KhatmStorageTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private var db: UserDatabase? = null

    private fun repo(database: UserDatabase = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()): GoalRepository {
        db = database
        return GoalRepository(context, database)
    }

    @After fun close() { db?.close() }

    private val all = 0 until KhatmMath.TOTAL_AYAHS

    @Test fun readingStartsAKhatmAndCountsEachAyahOnce() = runBlocking {
        val r = repo()
        assertNull(r.khatm.first())
        r.markAyahsRead(listOf(1, 2), "2026-12-01")
        r.markAyahsRead(listOf(2, 3), "2026-12-02")
        val k = r.khatm.first()!!
        assertEquals("2026-12-01", k.startedDay)
        assertNull(k.completedDay)
        assertEquals(setOf(1, 2, 3), k.ayahs)
    }

    @Test fun readingEveryAyahCompletesTheKhatm() = runBlocking {
        val r = repo()
        r.markAyahsRead(all.drop(1), "2026-12-01")
        assertNull(r.khatm.first()!!.completedDay)
        r.markAyahsRead(listOf(0), "2026-12-09")
        assertEquals("2026-12-09", r.khatm.first()!!.completedDay)
        assertEquals(1, r.completedKhatms.first())
    }

    @Test fun aCompletedKhatmStaysUntilTheUserStartsANewOne() = runBlocking {
        val r = repo()
        r.markAyahsRead(all.toList(), "2026-12-01")
        r.markAyahsRead(listOf(7), "2026-12-02")
        assertEquals("2026-12-01", r.khatm.first()!!.completedDay)

        r.startKhatm("2026-12-03")
        val k = r.khatm.first()!!
        assertEquals("2026-12-03", k.startedDay)
        assertNull(k.completedDay)
        assertEquals(emptySet<Int>(), k.ayahs)
        assertEquals(1, r.completedKhatms.first())
    }

    @Test fun startingAgainMidwayKeepsTheDailyReadingLog() = runBlocking {
        val r = repo()
        r.markAyahsRead(listOf(1, 2), "2026-12-01")
        r.startKhatm("2026-12-01")
        assertEquals(emptySet<Int>(), r.khatm.first()!!.ayahs)
        assertEquals(setOf(1, 2), r.ayahsReadOn("2026-12-01").first())
        assertEquals(0, r.completedKhatms.first())
    }

    @Test fun historyIsGroupedByDayFromTheGivenDay() = runBlocking {
        val r = repo()
        r.markAyahsRead(listOf(1), "2026-12-01")
        r.markAyahsRead(listOf(1, 2), "2026-12-02")
        r.addReadingSeconds(60, "2026-12-01")
        r.addReadingSeconds(90, "2026-12-02")
        assertEquals(mapOf("2026-12-02" to setOf(1, 2)), r.ayahsReadSince("2026-12-02").first())
        assertEquals(mapOf("2026-12-02" to 90), r.secondsSince("2026-12-02").first())
    }

    /** Creates a version 1 database exactly as the first app version did, from its saved schema. */
    private fun version1Database(name: String, fill: (SQLiteDatabase) -> Unit) {
        val schema = File("schemas/app.deenfirst.data.db.UserDatabase/1.json").readText()
        val file = context.getDatabasePath(name).also { it.parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { d ->
            val root = org.json.JSONObject(schema).getJSONObject("database")
            val entities = root.getJSONArray("entities")
            for (i in 0 until entities.length()) entities.getJSONObject(i).let {
                d.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", it.getString("tableName")))
            }
            val setup = root.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) d.execSQL(setup.getString(i))
            fill(d)
            d.version = 1
        }
    }

    @Test fun updatingFromVersion1KeepsDataAndCountsEarlierReading() = runBlocking {
        version1Database("user.db") {
            it.execSQL("INSERT INTO amal VALUES(1, 'Istighfar', 'COUNTER', 100, 'PERSONAL', 1, 1, 0)")
            it.execSQL("INSERT INTO amal_log VALUES(1, '2026-12-17', 40)")
            it.execSQL("INSERT INTO read_ayah VALUES('2026-12-16', 5), ('2026-12-17', 5), ('2026-12-17', 6)")
        }
        val r = repo(UserDatabase.create(context))
        assertEquals("Istighfar", r.activeAmal.first().single().name)
        assertEquals(mapOf(1L to 40), r.amalLogs("2026-12-17").first())
        assertEquals(setOf(5, 6), r.ayahsReadOn("2026-12-17").first())
        val k = r.khatm.first()
        assertNotNull(k)
        assertEquals("2026-12-16", k!!.startedDay)
        assertEquals(setOf(5, 6), k.ayahs)
    }

    @Test fun updatingFromVersion1WithoutReadingStartsNoKhatm() = runBlocking {
        version1Database("user.db") {}
        assertNull(repo(UserDatabase.create(context)).khatm.first())
    }
}
