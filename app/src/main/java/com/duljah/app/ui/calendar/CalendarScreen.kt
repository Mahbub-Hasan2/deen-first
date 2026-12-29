// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.SettingsRepository
import com.duljah.app.domain.HijriCalendar
import com.duljah.app.domain.HijriMethod
import com.duljah.app.domain.HijriMonth
import com.duljah.app.domain.HijriSource
import com.duljah.app.domain.HolidayCalendar
import com.duljah.app.ui.AdjustRow
import com.duljah.app.ui.ChoiceRow
import com.duljah.app.ui.components.ChoiceSheet
import com.duljah.app.ui.components.DayLook
import com.duljah.app.ui.components.DayView
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.MonthGrid
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.SheetTitle
import com.duljah.app.ui.hijriMonthName
import com.duljah.app.ui.hijriText
import com.duljah.app.ui.localDate
import com.duljah.app.ui.localDay
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.screens.CardScreen
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.rememberToday
import java.time.LocalDate
import kotlinx.coroutines.launch

/** The Hijri month beside the common calendar. Every month says what its first day rests on. */
@Composable
fun CalendarScreen(app: DuljahApp, onBack: () -> Unit, onFasting: () -> Unit) {
    val scope = rememberCoroutineScope()
    /** Saves a choice, then moves the reminders of Ramadan with it. */
    fun change(block: suspend () -> Unit) { scope.launch { block(); app.reminders.reschedule() } }
    val hijri by app.settings.hijri.collectAsStateWithLifecycle(null)
    val today = LocalDate.parse(rememberToday())
    CardScreen(stringResource(R.string.calendar_title), onBack) {
        val calendar = hijri ?: return@CardScreen
        val now = calendar.monthOf(today) ?: return@CardScreen
        // Kept as "months away", so that the page moves on by itself when a new month begins.
        var away by rememberSaveable { mutableIntStateOf(0) }
        var chosenDay by rememberSaveable { mutableLongStateOf(-1L) }
        val chosen = if (chosenDay < 0) today else LocalDate.ofEpochDay(chosenDay)
        val month = now.plus(away)
        val days = remember(month, calendar) { calendar.days(month) } ?: return@CardScreen
        Group {
            HijriHead(month, days, { away += it }) { calendar.days(month.plus(it)) != null }
            Spacer(Modifier.height(8.dp))
            MonthGrid(days.first(), days.size) { d ->
                val number = (d.toEpochDay() - days.first().toEpochDay()).toInt() + 1
                val open = d == chosen
                DayView(
                    localNumber(number), hijriLabel(d, number, month, d == today), if (open) DayLook.FULL else DayLook.PLAIN, localNumber(d.dayOfMonth),
                    ring = d == today && !open, strong = open || d == today, chosen = open,
                ) { chosenDay = d.toEpochDay() }
            }
            calendar.of(chosen)?.let {
                Column(
                    Modifier.padding(horizontal = Space.inside).padding(top = 16.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(22.dp))
                        .semantics(mergeDescendants = true) {}.padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Text(hijriText(it), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp).snug())
                    Text(localDay(chosen) + ", " + localNumber(chosen.year), style = MaterialTheme.typography.bodyMedium.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (away != 0 || chosen != today) TextButton({ away = 0; chosenDay = -1 }, Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.calendar_to_today), style = MaterialTheme.typography.titleSmall) }
        }
        var editStart by remember { mutableStateOf(false) }
        var how by rememberSaveable { mutableStateOf(false) }
        val name = hijriMonthName(month.month) + " " + localNumber(month.year)
        Group(stringResource(R.string.calendar_first_day)) {
            LineItem(name, text = sourceText(calendar, month), value = localDate(days.first()), onClick = { editStart = true })
            Note(stringResource(R.string.calendar_first_day_text))
            Spacer(Modifier.height(8.dp))
            RowLine()
            LineItem(stringResource(R.string.calendar_calculated), text = stringResource(nameOf(calendar.method)), icon = R.drawable.ic_info, onClick = { how = true })
            RowLine()
            LineItem(stringResource(R.string.fasting_title), text = stringResource(R.string.fasting_entry), icon = R.drawable.ic_adhkar, onClick = onFasting)
        }
        if (how) DetailSheet({ how = false }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                SheetTitle(stringResource(R.string.calendar_calculated), stringResource(R.string.calendar_calculated_text))
                HijriMethod.entries.forEachIndexed { i, m ->
                    if (i > 0) RowLine()
                    ChoiceRow(stringResource(nameOf(m)), m == calendar.method) { change { app.settings.setHijriMethod(m) } }
                }
                RowLine()
                AdjustRow(stringResource(R.string.settings_hijri), calendar.offsetDays, SettingsRepository.HIJRI_OFFSETS) { change { app.settings.setHijriOffset(it) } }
                Note(stringResource(if (calendar.offsetDays == 0) R.string.calendar_not_shifted else R.string.calendar_shifted))
            }
        }
        if (editStart) {
            ChoiceSheet(
                name, listOf<Pair<LocalDate?, String>>(null to stringResource(R.string.calendar_first_day_none)) + calendar.possibleStarts(month).map { it to localDay(it) },
                if (calendar.source(month) == HijriSource.SET_BY_USER) days.first() else null, { editStart = false },
            ) { change { app.settings.setHijriStart(month, it) } }
        }
    }
}

private fun nameOf(m: HijriMethod): Int = if (m == HijriMethod.UMM_AL_QURA) R.string.hijri_umm_al_qura else R.string.hijri_tabular

/** What a first day rests on, in words. */
@Composable
internal fun sourceText(c: HijriCalendar, month: HijriMonth): String = when (val s = c.source(month)) {
    HijriSource.ANNOUNCED -> c.announced[month]?.let { stringResource(if (it.source == HolidayCalendar.SOURCE) R.string.hijri_reported else R.string.hijri_announced, it.source, localDate(it.checked)) }.orEmpty()
    else -> stringResource(
        when (s) {
            HijriSource.SHIFTED -> R.string.hijri_shifted
            HijriSource.FOLLOWS -> R.string.hijri_follows
            HijriSource.SET_BY_USER -> R.string.hijri_set
            else -> R.string.hijri_calculated
        },
    )
}
