// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.deenfirst.R
import app.deenfirst.domain.FocusState
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockItem

@Composable
internal fun nameOf(i: LockItem): String = i.name ?: stringResource(if (i.goal == LockGoal.KHATM) R.string.khatm_title else R.string.today_quran_title)

/** What the tile of the lock says: [state] at its end, [text] below the name. [holds] only when an app can really be held back. */
internal data class LockWords(val holds: Boolean, @param:StringRes val state: Int, @param:StringRes val text: Int) {
    companion object {
        /** With the goals done it does not say that the apps are open: the times and limits may still apply. */
        fun of(state: FocusState, apps: Int): LockWords = when (state) {
            FocusState.OFF -> LockWords(false, R.string.today_lock_set_up, R.string.today_lock_about)
            FocusState.NO_APPS, FocusState.NO_ACCESS, FocusState.NO_GOALS -> LockWords(false, R.string.today_lock_finish, R.string.focus_not_yet)
            FocusState.OPEN -> LockWords(true, R.string.focus_is_on, if (apps == 1) R.string.today_lock_waits_one else R.string.today_lock_waits)
            FocusState.DONE -> LockWords(true, R.string.focus_is_on, R.string.today_lock_done)
        }
    }
}
