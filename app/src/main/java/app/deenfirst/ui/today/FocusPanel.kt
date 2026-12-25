// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.FocusState
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.hasOtherRules
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight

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
 * The lock on Today, as one quiet row below the goals. Switched off, it can be put aside; switched on, it says what is
 * true now, also when it cannot work yet. All about it stands on its own page.
 */
@Composable
fun FocusPanel(state: FocusState, s: LockSettings, status: LockStatus?, modifier: Modifier, onOpen: () -> Unit, onLater: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val off = state == FocusState.OFF
    // The line below says that nothing is held back; the name alone never claims that the lock works.
    val named = off || state == FocusState.NO_APPS || state == FocusState.NO_ACCESS
    // How many apps wait stands on the page of the lock.
    val lines = if (off) listOf(stringResource(R.string.focus_more)) else focusLines(state, s, status?.items.orEmpty()).take(2)
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.secondaryContainer) {
        Row(
            Modifier.clickable(role = Role.Button, onClick = onOpen).heightIn(min = 64.dp).padding(start = Space.inside, end = if (off) 4.dp else 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_lock), null, Modifier.padding(start = 8.dp, end = 24.dp).size(24.dp), tint = c.primary)
            Column(Modifier.weight(1f), tight()) {
                Text(if (named) stringResource(R.string.focus_name) else focusTitle(state), style = MaterialTheme.typography.titleMedium)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            if (off) IconAction(R.drawable.ic_close, stringResource(R.string.focus_later), onLater, tint = c.onSurfaceVariant)
            else Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 12.dp).size(20.dp), tint = c.onSurfaceVariant)
        }
    }
}
