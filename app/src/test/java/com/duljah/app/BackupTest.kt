// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import androidx.room.Room
import com.duljah.app.data.BackupRepository
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.InvalidBackupException
import com.duljah.app.data.LineSpacing
import com.duljah.app.data.PageTurn
import com.duljah.app.data.FastingRepository
import com.duljah.app.data.BackupCrypto
import com.duljah.app.data.ReaderPrefs
import com.duljah.app.data.Record
import com.duljah.app.data.SalahRepository
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.FastMark
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.SalahCompany
import com.duljah.app.domain.SalahMark
import com.duljah.app.domain.SalahState
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BackupTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
    private val goals = GoalRepository(context, db)
    private val reader = ReaderPrefs(context)
    private val backup = BackupRepository(context, db)

    @After fun tidy() { runBlocking { backup.deleteEverything() }; db.close() }

    private suspend fun fill() {
        goals.saveAmal(AmalEntity(id = 4, name = "ইস্তিগফার \"১০০\"", kind = AmalKind.COUNTER, dailyTarget = 100, lockTarget = true))
        goals.addToAmal(goals.activeAmal.first().single(), 7, "2026-12-01")
        goals.markAyahsRead(listOf(1, 2), "2026-12-01")
        goals.addReadingSeconds(120, "2026-12-01")
        goals.setQuranGoal(QuranGoal(GoalUnit.AYAHS, 20))
        reader.toggleBookmark(55)
        reader.setArabicSize(31.5f)
        reader.setLineSpacing(LineSpacing.WIDE)
        reader.setTranslationSize(21f)
        reader.setPageTurn(PageTurn.FOLD)
    }

    @Test fun aBackupBringsEverythingBack() = runBlocking {
        fill()
        val json = backup.export()
        backup.deleteEverything()
        backup.restore(json)
        val amal = goals.activeAmal.first().single()
        assertEquals("ইস্তিগফার \"১০০\"", amal.name)
        assertTrue(amal.lockTarget)
        assertEquals(mapOf(4L to 7), goals.amalLogs("2026-12-01").first())
        assertEquals(setOf(1, 2), goals.khatm.first()!!.ayahs)
        assertNull(goals.khatm.first()!!.completedDay)
        assertEquals(120, goals.secondsOn("2026-12-01").first())
        assertEquals(QuranGoal(GoalUnit.AYAHS, 20), goals.quranGoal.first())
        assertEquals(setOf(55), reader.settings.first().bookmarks)
        assertEquals(31.5f, reader.settings.first().arabicSizeSp)
        assertEquals(LineSpacing.WIDE, reader.settings.first().lineSpacing)
        assertEquals(21f, reader.settings.first().translationSizeSp)
        assertEquals(PageTurn.FOLD, reader.settings.first().pageTurn)
    }

    @Test fun deletingRemovesEverything() = runBlocking {
        fill()
        backup.deleteEverything()
        assertTrue(goals.activeAmal.first().isEmpty())
        assertNull(goals.khatm.first())
        assertTrue(goals.ayahsReadOn("2026-12-01").first().isEmpty())
        assertEquals(QuranGoal.DEFAULT, goals.quranGoal.first())
        assertTrue(reader.settings.first().bookmarks.isEmpty())
    }

    @Test fun aBadFileIsRefusedAndNothingIsLost() = runBlocking {
        fill()
        val good = backup.export()
        val bad = listOf(
            "", "hello", "{}", "[]",
            good.replace("\"duljah\"", "\"other\""),
            good.replace("\"format\":2", "\"format\":3"),
            good.replace("COUNTER", "SOMETHING"),
            good.replace("2026-12-01", "yesterday"),
            good.dropLast(20),
            good.replace("[\"int\",20]", "[\"string\",\"20\"]"),
        )
        assertTrue(bad.drop(4).none { it == good })
        bad.forEach {
            try { backup.restore(it); fail("accepted: ${it.take(60)}") } catch (_: InvalidBackupException) {}
        }
        assertEquals(1, goals.activeAmal.first().size)
        assertEquals(setOf(1, 2), goals.khatm.first()!!.ayahs)
    }

    @Test fun thePrayerRecordIsSavedOnlyWithConsent() = runBlocking {
        val salah = SalahRepository(db)
        val day = LocalDate.parse("2026-12-01")
        val mark = SalahMark(SalahState.ON_TIME, SalahCompany.JAMAAH)
        salah.set(day, Prayer.FAJR, mark)
        salah.set(day, Prayer.ASR, SalahMark(SalahState.DONE))
        val with = backup.export()
        val without = backup.export(Record.entries.toSet() - Record.SALAH)
        assertTrue("ON_TIME" in with)
        assertTrue("ON_TIME" !in without && "FAJR" !in without)

        salah.set(day, Prayer.ISHA, SalahMark(SalahState.LATE))
        backup.restore(without)
        assertEquals("a file without the record leaves this one", 3, salah.since(day).first().getValue(day).size)
        backup.restore(with)
        assertEquals(mapOf(Prayer.FAJR to mark, Prayer.ASR to SalahMark(SalahState.DONE)), salah.since(day).first()[day])

        listOf("FAJR" to "SUNRISE", "ON_TIME" to "MISSED", "JAMAAH" to "x").forEach { (a, b) ->
            try { backup.restore(with.replace(a, b)); fail("accepted $b") } catch (_: InvalidBackupException) {}
        }
        backup.deleteEverything()
        assertTrue(salah.isEmpty.first())
    }

    @Test fun theFastingRecordIsSavedOnlyWithConsent() = runBlocking {
        val fasting = FastingRepository(db)
        val day = LocalDate.parse("2026-12-01")
        fasting.set(day, FastMark.VOLUNTARY)
        fasting.setOlder(4)
        val with = backup.export()
        val without = backup.export(setOf(Record.SALAH))
        assertTrue("VOLUNTARY" in with && "VOLUNTARY" !in without && "fast" !in without)

        fasting.set(day.plusDays(1), FastMark.LATER)
        fasting.setOlder(2)
        backup.restore(without)
        assertEquals("a file without the record leaves this one", 2, fasting.marks.first().size)
        assertEquals(2, fasting.older.first())
        backup.restore(with)
        assertEquals(mapOf(day to FastMark.VOLUNTARY), fasting.marks.first())
        assertEquals(4, fasting.older.first())
        try { backup.restore(with.replace("VOLUNTARY", "MISSED")); fail("accepted") } catch (_: InvalidBackupException) {}
        backup.deleteEverything()
        assertTrue(fasting.isEmpty.first())
    }

    @Test fun aLockedBackupBringsEverythingBack() = runBlocking {
        fill()
        val locked = BackupCrypto.encrypt(backup.export(), "a good password".toCharArray(), 100_000)
        try { backup.restore(locked); fail("restored without its password") } catch (_: InvalidBackupException) {}
        assertEquals("a refused file changes nothing", 1, goals.activeAmal.first().size)
        backup.deleteEverything()
        backup.restore(BackupCrypto.decrypt(locked, "a good password".toCharArray()))
        assertEquals(1, goals.activeAmal.first().size)
        assertEquals(setOf(55), reader.settings.first().bookmarks)
    }

    /** A file from the version before lock modes: the newer columns are absent and get their defaults. */
    @Test fun aBackupFromTheEarlierVersionStillWorks() = runBlocking {
        backup.restore(
            """{"app":"duljah","format":1,"settings":{},"tables":{
              "amal":{"columns":["id","name","kind","dailyTarget","label","lockTarget","active","sortOrder"],
                "rows":[[1,"Durood","COUNTER",100,"PERSONAL",0,1,0]]},
              "khatm":{"columns":["id","startedDay","completedDay"],"rows":[[1,"2026-12-01",null]]},
              "khatm_ayah":{"columns":["khatmId","ayah"],"rows":[[1,9]]}}}""",
        )
        assertNull(goals.activeAmal.first().single().reminderMinute)
        assertEquals(setOf(9), goals.khatm.first()!!.ayahs)
    }

    @Test fun runningUnlocksAreNotPartOfABackup() = runBlocking {
        val lock = com.duljah.app.data.LockPrefs(context)
        lock.startEmergency()
        lock.startPass("a.video")
        val json = backup.export()
        backup.deleteEverything()
        backup.restore(json)
        assertEquals(0L, lock.settings.first().emergencyUntil)
        assertNull(lock.settings.first().passApp)
    }

    /** Every setting must be known to the backup with its real type, or its own backups would be refused. */
    @Test fun everySettingSurvivesABackup() = runBlocking {
        val names = mapOf("boolean" to "bool", "int" to "int", "long" to "long", "float" to "float", "string" to "string", "stringSet" to "set")
        val keys = File("src/main/java").walk().filter { it.extension == "kt" }.flatMap { f ->
            Regex("""(\w+)PreferencesKey\("(\w+)"\)""").findAll(f.readText()).map { it.groupValues[2] to names.getValue(it.groupValues[1]) }
        }.toMap()
        assertTrue(keys.size > 15)
        val value = mapOf("bool" to "true", "int" to "1", "long" to "1", "float" to "1.5", "string" to "\"x\"", "set" to "[]")
        val all = keys.entries.joinToString { (k, t) -> "\"$k\":[\"$t\",${value[t]}]" }
        backup.restore("""{"app":"duljah","format":1,"tables":{},"settings":{"goals":{$all}}}""")
    }

    /** Guards against a new settings file or table that backup and "delete everything" would forget. */
    @Test fun everyStoreAndTableIsCovered() = runBlocking {
        val src = File("src/main/java").walk().filter { it.extension == "kt" }.map { it.readText() }.toList()
        val declared = src.flatMap { s -> Regex("""by settingsFile\("(\w+)"\)""").findAll(s).map { it.groupValues[1] } }.toSet()
        val json = org.json.JSONObject(backup.export())
        assertEquals(declared, json.getJSONObject("settings").keys().asSequence().toSet())
        val tables = src.flatMap { s -> Regex("""tableName = "(\w+)\"""").findAll(s).map { it.groupValues[1] } }.toSet()
        assertEquals(tables, json.getJSONObject("tables").keys().asSequence().toSet())
    }
}
