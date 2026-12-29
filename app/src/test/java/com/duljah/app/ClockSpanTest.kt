// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.ui.clockSpan
import java.time.LocalTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClockSpanTest {
    private fun span(from: Int, to: Int, language: Locale, brief: Boolean = false, minute: Int = 0) =
        clockSpan(LocalTime.of(from, minute), LocalTime.of(to, 0), language, brief).toList().joinToString("|").replace('\u202F', ' ')

    @Test
    fun namesThePartOfTheDayOnce() {
        assertEquals("9:00|11:00 PM", span(21, 23, Locale.US))
        assertEquals("9|11 PM", span(21, 23, Locale.US, brief = true))
        assertEquals("9:30|11:00 PM", span(21, 23, Locale.US, brief = true, minute = 30))
    }

    @Test
    fun namesBothWhereTheyDiffer() {
        assertEquals("9:00 PM|6:00 AM", span(21, 6, Locale.US))
        // Both in the evening, but almost a whole day apart.
        assertEquals("11:00 PM|10:00 PM", span(23, 22, Locale.US))
    }

    @Test
    fun aClockOfTwentyFourHoursKeepsItsMinutes() = assertEquals("21:00|23:00", span(21, 23, Locale.GERMANY, brief = true))

    @Test
    fun bengaliNamesItBeforeTheFirstTime() {
        val (from, to) = clockSpan(LocalTime.of(21, 0), LocalTime.of(23, 0), Locale.forLanguageTag("bn"), brief = true)
        assertTrue(from, from.endsWith("৯") && from.length > 2)
        assertEquals("১১", to)
    }
}
