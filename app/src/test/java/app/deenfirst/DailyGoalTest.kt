// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.content.QuranIndex
import app.deenfirst.content.TanzilParsers
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.Day
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.QuranGoal
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyGoalTest {
    private val q = QuranIndex(TanzilParsers.parseMetadata(File("../content/assets/tanzil/quran-data.xml").readText()))

    @Test fun nothingReadMeansZero() {
        assertEquals(0, DailyGoalMath.pagesRead(q, emptySet()))
        assertFalse(DailyGoalMath.progress(QuranGoal(GoalUnit.PAGES, 1), q, emptySet(), 0).complete)
    }

    @Test fun aFullPageCountsAsOnePage() {
        val page2 = q.pageRange(2).toSet()
        assertEquals(1, DailyGoalMath.pagesRead(q, page2))
        assertTrue(DailyGoalMath.progress(QuranGoal(GoalUnit.PAGES, 1), q, page2, 0).complete)
    }

    @Test fun mostOfAPageIsEnoughButAFewAyahsAreNot() {
        val page3 = q.pageRange(3).toList()
        val most = page3.take(kotlin.math.ceil(page3.size * 0.8).toInt()).toSet()
        assertEquals(1, DailyGoalMath.pagesRead(q, most))
        assertEquals(0, DailyGoalMath.pagesRead(q, page3.take(2).toSet()))
    }

    @Test fun otherUnits() {
        val ayahs = (0 until 10).toSet()
        assertEquals(10, DailyGoalMath.progress(QuranGoal(GoalUnit.AYAHS, 5), q, ayahs, 0).done)
        assertEquals(3, DailyGoalMath.progress(QuranGoal(GoalUnit.MINUTES, 5), q, emptySet(), 200).done)
        assertEquals(20, DailyGoalMath.progress(QuranGoal(GoalUnit.JUZ, 1), q, emptySet(), 0).target)
    }

    @Test fun progressFractionIsCapped() {
        val p = DailyGoalMath.progress(QuranGoal(GoalUnit.AYAHS, 5), q, (0 until 50).toSet(), 0)
        assertEquals(1f, p.fraction)
    }

    @Test fun dayKeyIsTheLocalDate() {
        assertEquals("2026-12-17", Day.key(LocalDate.of(2026, 12, 17)))
    }
}
