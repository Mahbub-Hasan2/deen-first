// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.Change
import app.deenfirst.data.GoalRepository
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.PauseRow
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.digits
import app.deenfirst.ui.rememberRuleChange
import app.deenfirst.ui.theme.Space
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
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = digits(it).take(3) },
            label = { Text(stringResource(R.string.goal_amount)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 8.dp),
        )
        if (unit == GoalUnit.MINUTES) Note(stringResource(R.string.goal_minutes_note))
        SwitchRow(stringResource(R.string.goal_lock_target), lock) { lock = it }
        PauseRow(paused, onPause)
    }
}

/** The Quran goal, wherever it is changed from. */
@Composable
fun QuranGoalEditor(app: DeenFirstApp, onDismiss: () -> Unit) {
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
