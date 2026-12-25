// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.calendar

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.SettingsRepository
import app.deenfirst.domain.Hijri
import app.deenfirst.domain.HijriMonth
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.localDay
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.today.rememberToday
import java.time.LocalDate
import kotlinx.coroutines.launch

/** The Hijri month beside the common calendar. Everything here is calculated and says so. */
@Composable
fun CalendarScreen(app: DeenFirstApp, onBack: () -> Unit, onFasting: () -> Unit) {
    val scope = rememberCoroutineScope()
    val shift by app.settings.hijriOffset.collectAsStateWithLifecycle(null)
    val today = LocalDate.parse(rememberToday())
    SubScreen(stringResource(R.string.calendar_title), onBack) {
        val offset = shift ?: return@SubScreen
        val now = HijriMonth.of(today, offset) ?: return@SubScreen
        // Kept as "months away", so that the page moves on by itself when a new month begins.
        var away by rememberSaveable { mutableIntStateOf(0) }
        var chosenDay by rememberSaveable { mutableLongStateOf(-1L) }
        val chosen = if (chosenDay < 0) today else LocalDate.ofEpochDay(chosenDay)
        val month = now.plus(away)
        val days = remember(month, offset) { month.days(offset) } ?: return@SubScreen
        Group {
            HijriGrid(month, days, today, { away += it }, { month.plus(it).days(offset) != null }) { d ->
                DayView(chosen = d == chosen) { chosenDay = d.toEpochDay() }
            }
            if (away != 0 || chosen != today) TextButton({ away = 0; chosenDay = -1 }, Modifier.padding(horizontal = 12.dp)) { Text(stringResource(R.string.calendar_to_today)) }
            RowLine()
            Hijri.of(chosen, offset)?.let { LineItem(hijriText(it), text = localDay(chosen) + ", " + localNumber(chosen.year), icon = R.drawable.ic_calendar) }
        }
        Group(stringResource(R.string.calendar_calculated)) {
            Note(stringResource(R.string.calendar_calculated_text), color = MaterialTheme.colorScheme.onSurface)
            AdjustRow(stringResource(R.string.settings_hijri), offset, SettingsRepository.HIJRI_OFFSETS) { scope.launch { app.settings.setHijriOffset(it) } }
            Note(stringResource(if (offset == 0) R.string.calendar_not_shifted else R.string.calendar_shifted))
        }
        Group { LineItem(stringResource(R.string.fasting_title), text = stringResource(R.string.fasting_entry), icon = R.drawable.ic_today, onClick = onFasting) }
    }
}
