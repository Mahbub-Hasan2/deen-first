// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.FocusState
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.hasOtherRules
import app.deenfirst.ui.components.Door
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space

@Composable
internal fun nameOf(i: LockItem): String = i.name ?: stringResource(if (i.goal == LockGoal.KHATM) R.string.khatm_title else R.string.today_quran_title)

/** What the lock does at this moment, in words; the same on Today and on its own page. */
@Composable
internal fun focusTitle(state: FocusState): String = stringResource(
    when (state) {
        FocusState.OFF -> R.string.focus_off_state
        FocusState.NO_APPS, FocusState.NO_ACCESS -> R.string.focus_no_access_title
        FocusState.NO_GOALS, FocusState.OPEN -> R.string.focus_on
        FocusState.DONE -> R.string.focus_done
    },
)

@Composable
internal fun focusLines(state: FocusState, s: LockSettings, items: List<LockItem>): List<String> = when (state) {
    FocusState.OFF -> listOf(stringResource(R.string.focus_off_state_text))
    FocusState.NO_APPS -> listOf(stringResource(R.string.focus_no_apps))
    FocusState.NO_ACCESS -> listOf(stringResource(R.string.focus_no_access))
    FocusState.NO_GOALS -> listOfNotNull(stringResource(R.string.focus_no_goals), if (s.hasOtherRules) stringResource(R.string.focus_open_rules) else null)
    FocusState.DONE -> listOfNotNull(stringResource(R.string.focus_open), if (s.hasOtherRules) stringResource(R.string.focus_open_rules) else null)
    FocusState.OPEN -> listOf(
        stringResource(R.string.focus_count, localNumber(items.count { it.progress.complete }), localNumber(items.size)),
        stringResource(R.string.focus_next, nameOf(items.first { !it.progress.complete })),
        stringResource(R.string.focus_waiting, localNumber(s.packages.size)),
    )
}

/** The light in the door: the share of the goals that come first. */
internal fun focusLight(state: FocusState, items: List<LockItem>): Float = when (state) {
    FocusState.OPEN -> items.count { it.progress.complete }.toFloat() / items.size
    FocusState.DONE -> 1f
    else -> 0f
}

/**
 * The lock on Today. Switched off, it says what it could do and can be put aside; switched on, it says what is true now,
 * also when it cannot work yet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusPanel(state: FocusState, s: LockSettings, status: LockStatus?, modifier: Modifier, onOpen: () -> Unit, onLater: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val items = status?.items.orEmpty()
    val off = state == FocusState.OFF
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.secondaryContainer) {
        Column(Modifier.clickable(role = Role.Button, onClick = onOpen).padding(top = 18.dp, bottom = 10.dp)) {
            Row(Modifier.padding(horizontal = Space.inside), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 16.dp), Arrangement.spacedBy(2.dp)) {
                    if (off) Text(stringResource(R.string.focus_name), style = MaterialTheme.typography.titleSmall, color = c.primary)
                    Text(if (off) stringResource(R.string.focus_off_title) else focusTitle(state), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    if (off) Text(stringResource(R.string.focus_off_text), style = MaterialTheme.typography.bodyMedium)
                    else focusLines(state, s, items).forEachIndexed { i, line ->
                        // What to do next is the line that matters.
                        val strong = state == FocusState.OPEN && i == 1
                        Text(line, style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = if (strong) c.primary else c.onSecondaryContainer)
                    }
                }
                Door(focusLight(state, items), Modifier.size(56.dp, 78.dp), light = Palette.Gold, line = 2.5.dp) {
                    if (state != FocusState.DONE) Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(20.dp), tint = c.primary)
                }
            }
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 8.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                if (off) {
                    FilledTonalButton(
                        onOpen, Modifier.padding(start = 12.dp, bottom = 8.dp).heightIn(min = 52.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(c.surfaceContainerLow, c.primary),
                    ) { Text(stringResource(R.string.focus_set_up)) }
                    TextButton(onLater, Modifier.heightIn(min = 52.dp)) { Text(stringResource(R.string.focus_later)) }
                } else {
                    val unready = state == FocusState.NO_APPS || state == FocusState.NO_ACCESS || state == FocusState.NO_GOALS
                    TextButton(onOpen, Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (unready) R.string.focus_finish else R.string.focus_view)) }
                }
            }
        }
    }
}
