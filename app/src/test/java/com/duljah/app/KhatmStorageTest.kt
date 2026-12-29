// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.KhatmMath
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

    /** Creates a database exactly as an earlier app version did, from its saved schema. */
    private fun oldDatabase(version: Int, name: String, fill: (SQLiteDatabase) -> Unit) {
        val schema = File("schemas/com.duljah.app.data.db.UserDatabase/$version.json").readText()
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
            d.version = version
        }
    }

    @Test fun updatingFromVersion1KeepsDataAndCountsEarlierReading() = runBlocking {
        oldDatabase(1, "user.db") {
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
        oldDatabase(1, "user.db") {}
        assertNull(repo(UserDatabase.create(context)).khatm.first())
    }

    @Test fun updatingFromVersion2KeepsTheKhatmAndLearnsItsDays() = runBlocking {
        oldDatabase(2, "user.db") {
            it.execSQL("INSERT INTO amal VALUES(1, 'Istighfar', 'COUNTER', 100, 'PERSONAL', 1, 1, 0)")
            it.execSQL("INSERT INTO read_ayah VALUES('2026-12-10', 5), ('2026-12-16', 5), ('2026-12-17', 6)")
            it.execSQL("INSERT INTO khatm VALUES(3, '2026-12-15', NULL)")
            it.execSQL("INSERT INTO khatm_ayah VALUES(3, 5), (3, 6), (3, 7)")
        }
        val r = repo(UserDatabase.create(context))
        assertNull(r.activeAmal.first().single().reminderMinute)
        assertEquals(mapOf(5 to "2026-12-16", 6 to "2026-12-17", 7 to ""), r.khatm.first()!!.days)
    }

    @Test fun updatingFromVersion3KeepsEverythingAndAddsAnEmptyPrayerRecord() = runBlocking {
        oldDatabase(3, "user.db") {
            it.execSQL("INSERT INTO read_ayah VALUES('2026-12-16', 5)")
        }
        val r = repo(UserDatabase.create(context))
        assertEquals(setOf(5), r.ayahsReadOn("2026-12-16").first())
        val salah = com.duljah.app.data.SalahRepository(db!!)
        assertEquals(true, salah.isEmpty.first())
        val day = java.time.LocalDate.parse("2026-12-16")
        val mark = com.duljah.app.domain.SalahMark(com.duljah.app.domain.SalahState.LATE)
        salah.set(day, com.duljah.app.domain.Prayer.ASR, mark)
        assertEquals(mapOf(day to mapOf(com.duljah.app.domain.Prayer.ASR to mark)), salah.since(day).first())
    }

    @Test fun aKhatmCanStartFromAPosition() = runBlocking {
        val r = repo()
        r.startKhatm("2026-12-03", position = 10)
        assertEquals((0 until 10).toSet(), r.khatm.first()!!.ayahs)
        assertEquals(emptySet<Int>(), r.ayahsReadOn("2026-12-03").first())
    }

    @Test fun aPauseCanEndEarly() = runBlocking {
        val r = repo()
        val from = java.time.LocalDate.parse("2026-12-03")
        r.pause(GoalRepository.QURAN, from, from.plusDays(6))
        assertEquals(setOf(0L), r.pausedOn("2026-12-09").first())
        assertEquals(emptySet<Long>(), r.pausedOn("2026-12-10").first())
        r.unpause(GoalRepository.QURAN, "2026-12-05")
        assertEquals(setOf(0L), r.pausedOn("2026-12-04").first())
        assertEquals(emptySet<Long>(), r.pausedOn("2026-12-05").first())
    }

    @Test fun updatingFromVersion4KeepsEverythingAndBeginsAnEmptyHistory() = runBlocking {
        oldDatabase(4, "user.db") {
            it.execSQL("INSERT INTO read_ayah VALUES('2026-12-10', 5)")
            it.execSQL("INSERT INTO salah VALUES('2026-12-10', 'FAJR', 'DONE', NULL)")
        }
        val r = repo(UserDatabase.create(context))
        assertEquals(setOf(5), r.ayahsReadOn("2026-12-10").first())
        assertEquals(1, com.duljah.app.data.SalahRepository(db!!).since(java.time.LocalDate.parse("2026-12-10")).first().size)
        assertEquals(emptyList<Any>(), db!!.opened().all().first())
    }

    @Test fun updatingFromVersion5KeepsEverythingAndBeginsAnEmptyFastingRecord() = runBlocking {
        oldDatabase(5, "user.db") {
            it.execSQL("INSERT INTO amal VALUES(1, 'Istighfar', 'COUNTER', 100, 'PERSONAL', 1, 1, 0, NULL)")
            it.execSQL("INSERT INTO read_ayah VALUES('2026-12-10', 5)")
            it.execSQL("INSERT INTO salah VALUES('2026-12-10', 'FAJR', 'DONE', NULL)")
            it.execSQL("INSERT INTO opened VALUES(1, 1000, 36, NULL)")
        }
        val r = repo(UserDatabase.create(context))
        assertEquals("Istighfar", r.activeAmal.first().single().name)
        assertEquals(setOf(5), r.ayahsReadOn("2026-12-10").first())
        assertEquals(1, com.duljah.app.data.SalahRepository(db!!).since(java.time.LocalDate.parse("2026-12-10")).first().size)
        assertEquals(1, db!!.opened().all().first().size)
        val fasting = com.duljah.app.data.FastingRepository(db!!)
        assertEquals(true, fasting.isEmpty.first())
        val day = java.time.LocalDate.parse("2026-12-10")
        fasting.set(day, com.duljah.app.domain.FastMark.LATER)
        fasting.set(day, com.duljah.app.domain.FastMark.VOLUNTARY)
        assertEquals("a mark can be corrected", mapOf(day to com.duljah.app.domain.FastMark.VOLUNTARY), fasting.marks.first())
        fasting.set(day, null)
        assertEquals(true, fasting.isEmpty.first())
    }
}
