// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.calendar

import java.time.format.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import app.deenfirst.R
import app.deenfirst.domain.Hijri
import app.deenfirst.domain.HijriMonth
import app.deenfirst.ui.components.MonthHead
import app.deenfirst.ui.hijriMonthName
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.localNumber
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
