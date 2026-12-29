// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui

import android.content.Context
import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

/** A clock time in the UI language, with its own digits. Bengali names the part of the day, as people say it, instead of AM and PM. */
@Composable
fun localTime(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(time, locale) { clock(time, locale) }
}

/** The same for notifications and the widget, which are not drawn by Compose. */
fun clock(time: LocalTime, locale: Locale): String {
    if (locale.language == "bn") return bengaliClock(locale).format(Date(time.toSecondOfDay() * 1000L))
    return time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).withDecimalStyle(DecimalStyle.of(locale)))
}

/**
 * From one time to a later one. The part of the day is written once when it is the same for both;
 * [brief] also leaves out the minutes when both are full hours and the part of the day is named.
 */
fun clockSpan(from: LocalTime, to: LocalTime, locale: Locale, brief: Boolean = false): Pair<String, String> {
    fun part(s: String) = s.filterNot { it.isDigit() || it == ':' }.trim()
    var a = clock(from, locale)
    var b = clock(to, locale)
    val part = part(a)
    if (part.isEmpty() || part(b).isEmpty()) return a to b
    if (part == part(b) && from < to) {
        if (a.startsWith(part)) b = b.removePrefix(part).trim() else a = a.removeSuffix(part).trim()
    }
    if (brief && from.minute == 0 && to.minute == 0) {
        val minutes = Regex(":\\p{Nd}{2}")
        a = a.replace(minutes, ""); b = b.replace(minutes, "")
    }
    return a to b
}

/** Only hour and minute, where the name beside it already says which part of the day it is. */
@Composable
fun shortTime(time: LocalTime): String {
    return shortIn(time, LocalConfiguration.current.locales[0], LocalContext.current)
}

/** The same for the widget. */
internal fun shortIn(time: LocalTime, locale: Locale, context: Context): String {
    val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
    return time.format(DateTimeFormatter.ofPattern(pattern, locale).withDecimalStyle(DecimalStyle.of(locale)))
}

/** The names of the parts of the day come from Android itself (Unicode CLDR). */
internal fun bengaliClock(locale: Locale) = SimpleDateFormat("B h:mm", locale).apply { timeZone = TimeZone.getTimeZone("GMT") }

/** The day and the month, for a place where the year says nothing new. */
@Composable
fun localDay(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).withDecimalStyle(DecimalStyle.of(locale)))
}

/** Only the day and its month, for places where the weekday has no room. */
@Composable
fun localDayOfMonth(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale).withDecimalStyle(DecimalStyle.of(locale)))
}

/** A date in the UI language, with its own digits. */
@Composable
fun localDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).withDecimalStyle(DecimalStyle.of(locale)))
}
