// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.FocusState
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem
import app.deenfirst.domain.LockStatus
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem

@Composable
internal fun nameOf(i: LockItem): String = i.name ?: stringResource(if (i.goal == LockGoal.KHATM) R.string.khatm_title else R.string.today_quran_title)

/** What the lock does at this moment, in words. */
@Composable
private fun focusTitle(state: FocusState): String = stringResource(
    when (state) {
        FocusState.OFF -> R.string.focus_off_state
        FocusState.NO_APPS, FocusState.NO_ACCESS -> R.string.focus_no_access_title
        FocusState.NO_GOALS, FocusState.OPEN -> R.string.focus_on
        FocusState.DONE -> R.string.focus_done
    },
)

/**
 * The lock on Today, in one row: what is true now and the next step. Switched off, it says what it could do and can be put aside.
 * Everything else about it stands on its own page.
 */
@Composable
internal fun FocusRow(state: FocusState, status: LockStatus?, modifier: Modifier, onOpen: () -> Unit, onLater: () -> Unit) {
    val title = when (state) {
        FocusState.OFF -> stringResource(R.string.focus_off_title)
        FocusState.DONE -> stringResource(R.string.focus_name)
        else -> focusTitle(state)
    }
    val text = when (state) {
        FocusState.OFF -> stringResource(R.string.focus_set_up)
        FocusState.DONE -> stringResource(R.string.focus_done)
        FocusState.OPEN -> status?.items?.firstOrNull { !it.progress.complete }?.let { stringResource(R.string.focus_next, nameOf(it)) }
        FocusState.NO_APPS, FocusState.NO_ACCESS, FocusState.NO_GOALS -> stringResource(R.string.focus_finish)
    }
    Group(modifier = modifier) {
        if (state == FocusState.OFF) LineItem(title, text = text, icon = R.drawable.ic_lock, strong = true, onClick = onOpen) {
            IconAction(R.drawable.ic_close, stringResource(R.string.focus_later), onLater, Modifier.offset(x = 14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LineItem(title, text = text, icon = R.drawable.ic_lock, strong = true, onClick = onOpen)
    }
}
