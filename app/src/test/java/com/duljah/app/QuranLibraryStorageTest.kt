// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.content.Context
import androidx.room.Room
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.QuranRepository
import com.duljah.app.data.BackupRepository
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.InvalidBackupException
import com.duljah.app.data.QuranLibrary
import com.duljah.app.data.ReaderPrefs
import com.duljah.app.data.Shelf
import com.duljah.app.data.db.UserDatabase
import com.duljah.app.domain.OpenHistory
import com.duljah.app.domain.Passage
import com.duljah.app.domain.SuraList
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

/** What the user puts on their shelf, on the real storage. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class QuranLibraryStorageTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).build()
    private val library = QuranLibrary(context, db)
    private val reader = ReaderPrefs(context)
    private val backup = BackupRepository(context, db)
    private val index: QuranIndex = runBlocking { QuranRepository(context).load().index }

    @After fun tidy() { runBlocking { backup.deleteEverything() }; db.close() }

    private suspend fun shelf() = library.shelf.first()
    private suspend fun last() = reader.settings.first().lastIndex

    @Test fun shortcutsAndFavoritesKeepTheirOrder(): Unit = runBlocking {
        assertEquals(SuraList.SUGGESTED, shelf().shortcuts)
        library.setShortcuts(emptyList())
        assertEquals("an emptied row stays empty", emptyList<Int>(), shelf().shortcuts)
        library.setShortcuts(listOf(67, 1))
        library.toggleFavorite(36); library.toggleFavorite(18); library.toggleFavorite(55); library.toggleFavorite(18)
        assertEquals(listOf(67, 1), shelf().shortcuts)
        assertEquals(listOf(36, 55), shelf().favoriteSuras)
        library.setFavorites(listOf(55, 36, 1))
        assertEquals(listOf(55, 36, 1), shelf().favoriteSuras)
    }

    @Test fun ayahsFromTheShelfAndTheReaderAreTheSameBookmarks(): Unit = runBlocking {
        reader.toggleBookmark(5)
        library.setBookmarked(Passage(10, 12), true)
        assertEquals(setOf(5, 10, 11, 12), reader.settings.first().bookmarks)
        reader.toggleBookmark(11)
        library.setBookmarked(Passage(10, 12), false)
        assertEquals(setOf(5), reader.settings.first().bookmarks)
    }

    @Test fun theDailyRecitationHoldsSurasAyahsAndRangesOnce(): Unit = runBlocking {
        val list = listOf(Passage(index.suras[66].start, index.suras[66].start + 29), Passage(261, 261), Passage(291, 292))
        list.forEach { library.addDaily(it) }
        library.addDaily(list[1])
        assertEquals(list, shelf().daily)
        library.setDaily(list.drop(1))
        assertEquals(list.drop(1), shelf().daily)
    }

    @Test fun aVisitFromTheShelfNeverLosesTheMainPlace(): Unit = runBlocking {
        val khatm = index.globalIndex(4, 100)
        val mulk = index.globalIndex(67, 5)
        library.setPosition(index, khatm, side = false)
        library.setPosition(index, mulk, side = true)
        assertEquals(khatm, last())
        assertEquals(mulk, shelf().sidePlace)
        library.setPosition(index, khatm + 1, side = false)
        assertEquals(khatm + 1, last())
        assertNull("reading on is the latest again", shelf().sidePlace)
    }

    @Test fun aLongSuraRemembersItsPlaceUntilItIsDone(): Unit = runBlocking {
        val midway = index.globalIndex(18, 60)
        library.setPosition(index, midway, side = true)
        assertEquals(midway, shelf().places[18])
        library.setPosition(index, index.globalIndex(112, 1), side = true)
        assertEquals("other suras do not matter", mapOf(18 to midway), shelf().places)
        library.setPosition(index, index.globalIndex(18, 110), side = true)
        assertTrue(shelf().places.isEmpty())
    }

    @Test fun comingBackSoonIsTheSameVisit(): Unit = runBlocking {
        val t = 1_800_000_000_000L
        library.addOpened(36, null, t)
        library.addOpened(36, null, t + OpenHistory.SAME_VISIT_MILLIS - 1)
        library.addOpened(36, 3710, t)
        library.addOpened(67, null, t + 5)
        library.addOpened(36, null, t + OpenHistory.SAME_VISIT_MILLIS)
        val all = library.history.first()
        assertEquals(listOf(36 to 2), OpenHistory.suras(all).often)
        assertEquals(1, OpenHistory.ayahs(all).recent.size)
        library.addOpened(1, null, t + OpenHistory.KEEP_MILLIS + 2 * OpenHistory.SAME_VISIT_MILLIS)
        assertEquals("old visits are forgotten", 1, library.history.first().size)
    }

    @Test fun theHistoryCanBeTurnedOffAndClearedAndIsNotReading(): Unit = runBlocking {
        val goals = GoalRepository(context, db)
        library.addOpened(36, null)
        assertNull("opening is not reading", goals.khatm.first())
        library.setKeepHistory(false)
        library.addOpened(67, null)
        assertEquals(listOf(36), library.history.first().map { it.sura })
        goals.markAyahsRead(listOf(1), "2026-12-01")
        library.clearHistory()
        assertTrue(library.history.first().isEmpty())
        assertEquals(setOf(1), goals.khatm.first()!!.ayahs)
    }

    @Test fun aBackupBringsTheShelfBack(): Unit = runBlocking {
        library.setShortcuts(listOf(67, 36)); library.toggleFavorite(18); library.addDaily(Passage(261, 261)); library.setSuggestAyahs(false)
        library.setPosition(index, index.globalIndex(4, 100), side = false)
        library.setPosition(index, index.globalIndex(18, 60), side = true)
        library.addOpened(36, null, 1_800_000_000_000L); library.addOpened(2, 261, 1_800_000_000_000L)
        val before = shelf()
        val history = library.history.first().toSet()
        val json = backup.export()
        backup.deleteEverything()
        assertEquals(Shelf(), shelf())
        assertTrue(library.history.first().isEmpty())
        backup.restore(json)
        assertEquals(before, shelf())
        assertEquals(history, library.history.first().toSet())
        listOf(",36,null]" to ",115,null]", ",2,261]" to ",2,6236]").forEach { (a, b) ->
            assertTrue(a in json)
            try { backup.restore(json.replace(a, b)); fail("accepted $b") } catch (_: InvalidBackupException) {}
        }
    }

    /** A backup made before the shelf existed: bookmarks and the reading place come back, the shelf begins with the suggestions. */
    @Test fun anOlderBackupStillWorks(): Unit = runBlocking {
        backup.restore("""{"app":"duljah","format":2,"tables":{},"settings":{"reader":{"bookmarks":["set",["261"]],"last_index":["int",500]}}}""")
        assertEquals(setOf(261), reader.settings.first().bookmarks)
        assertEquals(500, last())
        assertEquals(Shelf(), shelf())
    }
}
