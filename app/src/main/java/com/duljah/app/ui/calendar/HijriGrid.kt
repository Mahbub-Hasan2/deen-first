// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.calendar

import java.time.format.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.duljah.app.R
import com.duljah.app.domain.Hijri
import com.duljah.app.domain.HijriMonth
import com.duljah.app.ui.components.MonthHead
import com.duljah.app.ui.hijriMonthName
import com.duljah.app.ui.hijriText
import com.duljah.app.ui.localDate
import com.duljah.app.ui.quran.localNumber
import java.time.LocalDate
import java.time.YearMonth

/** One month of the Hijri calendar, with the months of the common calendar it lies in below its name. */
@Composable
internal fun HijriHead(month: HijriMonth, days: List<LocalDate>, onMove: (Int) -> Unit, canMove: (Int) -> Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    val common = days.map { YearMonth.from(it) }.distinct().map { it.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " " + localNumber(it.year) }
    MonthHead(hijriMonthName(month.month) + " " + localNumber(month.year), common.joinToString(", "), canMove(-1), canMove(1), onMove = onMove)
}

/** What a screen reader says about day [number] of [month]: both dates, and [said] about it. */
@Composable
internal fun hijriLabel(date: LocalDate, number: Int, month: HijriMonth, isToday: Boolean, said: String? = null): String = listOfNotNull(
    if (isToday) stringResource(R.string.tab_today) else null, hijriText(Hijri(number, month.month, month.year)), localDate(date), said,
).joinToString(", ")
