// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.QuranIndex
import com.duljah.app.content.TanzilParsers
import com.duljah.app.domain.Day
import com.duljah.app.domain.KhatmMath
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KhatmMathTest {
    private val q = QuranIndex(TanzilParsers.parseMetadata(File("../content/assets/tanzil/quran-data.xml").readText()))

    @Test fun totalMatchesTheQuran() {
        assertEquals(q.total, KhatmMath.TOTAL_AYAHS)
    }

    @Test fun juzRangesCoverEveryAyahExactlyOnce() {
        assertEquals((0 until q.total).toList(), (1..q.juzCount).flatMap { q.juzRange(it).toList() })
    }

    @Test fun percentNeverShowsHundredBeforeTheEnd() {
        assertEquals(0, KhatmMath.percent(0))
        assertEquals(99, KhatmMath.percent(q.total - 1))
        assertEquals(100, KhatmMath.percent(q.total))
    }

    @Test fun juzProgressCountsOnlyItsOwnAyahs() {
        val juz = KhatmMath.juzProgress(q, q.juzRange(2).toSet())
        assertEquals(30, juz.size)
        assertEquals(0, juz[0].done)
        assertTrue(juz[1].complete)
        assertEquals(0, juz[2].done)
    }

    @Test fun nextUnreadContinuesFromTheReadingPosition() {
        assertEquals(103, KhatmMath.nextUnread(setOf(100, 101, 102), from = 100))
    }

    @Test fun nextUnreadWrapsAroundToSkippedAyahs() {
        val allButTheFifth = (0 until q.total).toSet() - 5
        assertEquals(5, KhatmMath.nextUnread(allButTheFifth, from = 6000))
    }

    @Test fun nextUnreadStartsAtTheBeginningWhenNothingWasOpened() {
        assertEquals(0, KhatmMath.nextUnread(emptySet(), from = -1))
    }

    @Test fun nextUnreadStaysInsideTheGivenRange() {
        val juz3 = q.juzRange(3)
        assertEquals(juz3.first, KhatmMath.nextUnread(emptySet(), from = 0, within = juz3))
    }

    @Test fun nothingIsNextWhenEverythingWasRead() {
        assertNull(KhatmMath.nextUnread((0 until q.total).toSet(), from = 0))
    }

    @Test fun lastDaysEndTodayAndCrossMonths() {
        val days = Day.last(3, LocalDate.of(2026, 3, 1))
        assertEquals(listOf("2026-02-27", "2026-02-28", "2026-03-01"), days.map { Day.key(it) })
    }
}
