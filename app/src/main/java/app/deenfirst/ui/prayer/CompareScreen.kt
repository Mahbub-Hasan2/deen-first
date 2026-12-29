// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.domain.CalculationMethod
import app.deenfirst.domain.RegionalProfile
import app.deenfirst.domain.TimeDifference
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.localDate
import app.deenfirst.ui.screens.CardScreen
import app.deenfirst.ui.shortTime
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import kotlinx.coroutines.launch

/** Today's times by the chosen method beside those of another one. Looking changes nothing. */
@Composable
fun CompareScreen(app: DeenFirstApp, onBack: () -> Unit) {
    val choices by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    val now = rememberNow()
    var picked by rememberSaveable { mutableStateOf<CalculationMethod?>(null) }
    var choosing by remember { mutableStateOf(false) }
    CardScreen(stringResource(R.string.compare_title), onBack) {
        val c = choices ?: return@CardScreen
        val settings = c.toSettings() ?: return@CardScreen Notice(null, stringResource(R.string.prayer_place_needed), icon = R.drawable.ic_place)
        val usual = RegionalProfile.methodIn(c.country)
        val other = picked?.takeIf { it != c.method } ?: listOf(usual, CalculationMethod.MAKKAH, CalculationMethod.MWL).first { it != c.method }
        val today = now.atZone(c.zone).toLocalDate()
        val rows = remember(settings, other, today) { TimeDifference.between(today, settings, other) }
        Group {
            LineItem(stringResource(nameOf(c.method)), text = stringResource(R.string.compare_yours) + "\n" + methodText(c.method))
            RowLine()
            LineItem(stringResource(nameOf(other)), text = stringResource(R.string.compare_other) + "\n" + methodText(other), onClick = { choosing = true })
        }
        if (rows == null) Notice(null, stringResource(R.string.prayer_unavailable), icon = R.drawable.ic_info)
        else Group(listOfNotNull(c.placeName, localDate(today)).joinToString()) {
            Line {
                val style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("", Modifier.weight(1.3f))
                listOf(R.string.compare_yours_short, R.string.compare_other_short).forEach { Text(stringResource(it), Modifier.weight(0.9f), style = style, textAlign = TextAlign.End) }
                Text(stringResource(R.string.compare_difference), Modifier.weight(1.3f), style = style, textAlign = TextAlign.End)
            }
            rows.forEach { r ->
                RowLine()
                Line {
                    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug()
                    Text(stringResource(nameOf(r.prayer)), Modifier.weight(1.3f), style = style)
                    listOf(r.selected, r.other).forEach { Text(shortTime(it.atZone(c.zone).toLocalTime()), Modifier.weight(0.9f), style = style, textAlign = TextAlign.End) }
                    Text(
                        if (r.minutes == 0) stringResource(R.string.compare_same) else stringResource(R.string.compare_minutes, signed(r.minutes)),
                        Modifier.weight(1.3f), style = style, textAlign = TextAlign.End, fontWeight = if (r.minutes == 0) null else FontWeight.SemiBold,
                    )
                }
            }
            Note(stringResource(R.string.compare_note), Modifier.padding(top = 8.dp))
        }
        SideButton(
            stringResource(R.string.compare_use),
            { scope.launch { app.prayerPrefs.setMethod(other.takeIf { it != usual }); picked = c.method; app.reminders.reschedule() } },
            Modifier.fillMaxWidth(),
        )
        if (choosing) {
            val names = CalculationMethod.entries.filter { it != c.method }.map { it to stringResource(nameOf(it)) }
            ChoiceSheet(stringResource(R.string.compare_other), names, other, { choosing = false }) { picked = it; choosing = false }
        }
    }
}

@Composable
private fun Line(content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 52.dp).padding(horizontal = Space.inside, vertical = 6.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content,
)
