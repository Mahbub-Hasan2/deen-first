// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.today

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.Change
import com.duljah.app.data.GoalRepository
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.QuranGoal
import com.duljah.app.ui.ChoiceRow
import com.duljah.app.ui.PauseRow
import com.duljah.app.ui.SwitchRow
import com.duljah.app.ui.components.FormField
import com.duljah.app.ui.components.FormSheet
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.digits
import com.duljah.app.ui.rememberRuleChange
import com.duljah.app.ui.theme.Space
import java.time.LocalDate

@Composable
fun GoalDialog(
    goal: QuranGoal,
    isLock: Boolean,
    paused: Boolean,
    onDismiss: () -> Unit,
    onPause: (LocalDate?) -> Unit,
    onSave: (QuranGoal, Boolean) -> Unit,
) {
    var unit by remember { mutableStateOf(goal.unit) }
    var amount by remember { mutableStateOf(goal.amount.toString()) }
    var lock by remember { mutableStateOf(isLock) }
    val parsed = amount.toIntOrNull()?.takeIf { it in 1..999 }
    FormSheet(
        stringResource(R.string.goal_dialog_title), onDismiss,
        canSave = parsed != null, onSave = { onSave(QuranGoal(unit, parsed!!), lock) },
    ) {
        listOf(
            GoalUnit.PAGES to R.string.goal_unit_pages,
            GoalUnit.JUZ to R.string.goal_unit_juz,
            GoalUnit.AYAHS to R.string.goal_unit_ayahs,
            GoalUnit.MINUTES to R.string.goal_unit_minutes,
        ).forEach { (u, label) -> ChoiceRow(stringResource(label), unit == u) { unit = u } }
        FormField(amount, { amount = digits(it).take(3) }, stringResource(R.string.goal_amount), Modifier.padding(horizontal = Space.inside, vertical = 8.dp), number = true)
        if (unit == GoalUnit.MINUTES) Note(stringResource(R.string.goal_minutes_note))
        SwitchRow(stringResource(R.string.goal_lock_target), lock) { lock = it }
        PauseRow(paused, onPause)
    }
}

/** The Quran goal, wherever it is changed from. */
@Composable
fun QuranGoalEditor(app: DuljahApp, onDismiss: () -> Unit) {
    val day = rememberToday()
    val change = rememberRuleChange(app)
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(null)
    val isLock by app.goals.quranGoalIsLockTarget.collectAsStateWithLifecycle(null)
    val paused by remember(day) { app.goals.pausedOn(day) }.collectAsStateWithLifecycle(null)
    GoalDialog(
        goal ?: return, isLock ?: return, GoalRepository.QURAN in (paused ?: return),
        onDismiss = onDismiss,
        onPause = { change(Change.pause(GoalRepository.QURAN, it)); onDismiss() },
    ) { g, lock -> change(Change.quranGoal(g, lock)); onDismiss() }
}
