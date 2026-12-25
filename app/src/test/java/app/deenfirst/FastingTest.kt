// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.domain.FastMark
import app.deenfirst.domain.FastSummary
import app.deenfirst.domain.Fasting
import app.deenfirst.domain.Hijri
import app.deenfirst.domain.HijriMonth
import app.deenfirst.domain.RamadanSummary
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HijriMonthTest {
    private val day = LocalDate.parse("2026-12-25")

    @Test fun everyDayOfAMonthHasItsOwnNumber() {
        for (offset in -2..2) {
            var m = HijriMonth.of(day, offset)!!
            repeat(24) {
                val days = m.days(offset)!!
                assertTrue(days.size in 29..30)
                days.forEachIndexed { i, d -> assertEquals(Hijri(i + 1, m.month, m.year), Hijri.of(d, offset)) }
                val next = m.plus(1)
                assertEquals("months follow each other without a gap", days.last().plusDays(1), next.days(offset)!!.first())
                m = next
            }
        }
    }

    @Test fun aShiftMovesTheWholeMonth() {
        val m = HijriMonth.of(day)!!
        assertEquals(m.days()!!.map { it.minusDays(1) }, m.days(1))
        assertEquals(m.days()!!.map { it.plusDays(1) }, m.days(-1))
    }

    @Test fun monthsCountOverTheYear() {
        assertEquals(HijriMonth(1449, 1), HijriMonth(1448, 12).plus(1))
        assertEquals(HijriMonth(1447, 12), HijriMonth(1448, 1).plus(-1))
        assertEquals(HijriMonth(1450, 3), HijriMonth(1448, 3).plus(24))
    }

    @Test fun aYearIsAllItsMonths() {
        val y = HijriMonth(1448, 5).yearDays(1)!!
        assertEquals(HijriMonth(1448, 1).days(1)!!.first(), y.start)
        assertEquals(HijriMonth(1449, 1).days(1)!!.first(), y.endInclusive.plusDays(1))
    }

    @Test fun yearsThatCannotBeCalculatedAreEmpty() = assertNull(HijriMonth(3000, 1).days())

    @Test fun theArabicNamesAreThoseOfTheTranslation() {
        val ar = File("src/main/res/values-ar/strings.xml").readText()
        HijriMonth.ARABIC.forEachIndexed { i, name -> assertTrue(name, "<string name=\"hijri_${i + 1}\">$name</string>" in ar) }
    }
}

class FastingTest {
    private val ramadan = HijriMonth(1447, 9).days()!!

    @Test fun nothingIsAssumed() {
        assertEquals(0, FastSummary.of(emptyMap(), ramadan.first()..ramadan.last()).fasted)
        assertEquals(emptyList<RamadanSummary>(), Fasting.ramadans(emptyMap(), 0))
        assertEquals(0, Fasting.left(emptyMap(), 0))
    }

    @Test fun aSummaryCountsOnlyItsDays() {
        val marks = mapOf(
            ramadan[0] to FastMark.RAMADAN, ramadan[1] to FastMark.LATER, ramadan[2] to FastMark.RAMADAN,
            ramadan.last().plusDays(5) to FastMark.VOLUNTARY,
        )
        val s = FastSummary.of(marks, ramadan.first()..ramadan.last())
        assertEquals(2, s.fasted)
        assertEquals(mapOf(FastMark.RAMADAN to 2, FastMark.LATER to 1), s.counts)
    }

    @Test fun makeUpFastsAreTakenFromWhatIsLeft() {
        val marks = mapOf(ramadan[0] to FastMark.LATER, ramadan[1] to FastMark.LATER, ramadan.last().plusDays(9) to FastMark.MAKE_UP)
        assertEquals(1, Fasting.left(marks, 0))
        assertEquals(6, Fasting.left(marks, 5))
        assertEquals("never below nothing", 0, Fasting.left(marks.filterValues { it == FastMark.MAKE_UP }, 0))
    }

    @Test fun eachRamadanStandsForItself() {
        val before = HijriMonth(1446, 9).days()!!
        val marks = mapOf(
            before[3] to FastMark.RAMADAN, ramadan[0] to FastMark.RAMADAN, ramadan[1] to FastMark.LATER, ramadan[2] to FastMark.VOLUNTARY,
            // The local month began a day before the calculated one.
            ramadan[0].minusDays(1) to FastMark.RAMADAN,
            ramadan.last().plusDays(20) to FastMark.LATER,
        )
        assertEquals(listOf(RamadanSummary(1447, 2, 1), RamadanSummary(1446, 1, 0)), Fasting.ramadans(marks, 0))
    }

    @Test fun aDayToComeCannotBeMarked() {
        assertTrue(Fasting.canMark(ramadan[0], ramadan[0]))
        assertFalse(Fasting.canMark(ramadan[1], ramadan[0]))
    }
}
