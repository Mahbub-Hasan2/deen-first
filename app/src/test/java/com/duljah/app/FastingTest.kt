// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.domain.FastMark
import com.duljah.app.domain.FastSummary
import com.duljah.app.domain.Fasting
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.RamadanSummary
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HijriMonthTest {
    private val day = LocalDate.parse("2026-12-25")
    private val plain = HijriCalendar()

    @Test fun everyDayOfAMonthHasItsOwnNumber() {
        for (offset in -2..2) {
            val c = HijriCalendar(offsetDays = offset)
            var m = c.monthOf(day)!!
            repeat(24) {
                val days = c.days(m)!!
                assertTrue(days.size in 29..30)
                days.forEachIndexed { i, d -> assertEquals(Hijri(i + 1, m.month, m.year), c.of(d)) }
                val next = m.plus(1)
                assertEquals("months follow each other without a gap", days.last().plusDays(1), c.days(next)!!.first())
                m = next
            }
        }
    }

    @Test fun aShiftMovesTheWholeMonth() {
        val m = plain.monthOf(day)!!
        assertEquals(plain.days(m)!!.map { it.minusDays(1) }, HijriCalendar(offsetDays = 1).days(m))
        assertEquals(plain.days(m)!!.map { it.plusDays(1) }, HijriCalendar(offsetDays = -1).days(m))
    }

    @Test fun monthsCountOverTheYear() {
        assertEquals(HijriMonth(1449, 1), HijriMonth(1448, 12).plus(1))
        assertEquals(HijriMonth(1447, 12), HijriMonth(1448, 1).plus(-1))
        assertEquals(HijriMonth(1450, 3), HijriMonth(1448, 3).plus(24))
    }

    @Test fun aYearIsAllItsMonths() {
        val y = plain.yearDays(1448)!!
        assertEquals(plain.start(HijriMonth(1448, 1)), y.start)
        assertEquals(plain.start(HijriMonth(1449, 1)), y.endInclusive.plusDays(1))
    }

    @Test fun yearsThatCannotBeCalculatedAreEmpty() = assertNull(plain.days(HijriMonth(3000, 1)))

    @Test fun theArabicNamesAreThoseOfTheTranslation() {
        val ar = File("src/main/res/values-ar/strings.xml").readText()
        HijriMonth.ARABIC.forEachIndexed { i, name -> assertTrue(name, "<string name=\"hijri_${i + 1}\">$name</string>" in ar) }
    }
}

class FastingTest {
    private val ramadan = HijriCalendar().days(HijriMonth(1447, 9))!!

    @Test fun nothingIsAssumed() {
        assertEquals(0, FastSummary.of(emptyMap(), ramadan.first()..ramadan.last()).fasted)
        assertEquals(emptyList<RamadanSummary>(), Fasting.ramadans(emptyMap(), HijriCalendar()))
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
        val before = HijriCalendar().days(HijriMonth(1446, 9))!!
        val marks = mapOf(
            before[3] to FastMark.RAMADAN, ramadan[0] to FastMark.RAMADAN, ramadan[1] to FastMark.LATER, ramadan[2] to FastMark.VOLUNTARY,
            // The local month began a day before the calculated one.
            ramadan[0].minusDays(1) to FastMark.RAMADAN,
            ramadan.last().plusDays(20) to FastMark.LATER,
        )
        assertEquals(listOf(RamadanSummary(1447, 2, 1), RamadanSummary(1446, 1, 0)), Fasting.ramadans(marks, HijriCalendar()))
    }

    @Test fun aDayToComeCannotBeMarked() {
        assertTrue(Fasting.canMark(ramadan[0], ramadan[0]))
        assertFalse(Fasting.canMark(ramadan[1], ramadan[0]))
    }
}
