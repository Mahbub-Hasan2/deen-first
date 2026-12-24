// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.PauseRow
import app.deenfirst.ui.digits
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goal_dialog_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                listOf(
                    GoalUnit.PAGES to R.string.goal_unit_pages,
                    GoalUnit.JUZ to R.string.goal_unit_juz,
                    GoalUnit.AYAHS to R.string.goal_unit_ayahs,
                    GoalUnit.MINUTES to R.string.goal_unit_minutes,
                ).forEach { (u, label) ->
                    Row(
                        Modifier.fillMaxWidth().selectable(unit == u, role = Role.RadioButton) { unit = u },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = unit == u, onClick = null)
                        Text(stringResource(label), Modifier.padding(start = 8.dp))
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = digits(it).take(3) },
                    label = { Text(stringResource(R.string.goal_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (unit == GoalUnit.MINUTES) {
                    Text(stringResource(R.string.goal_minutes_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.goal_lock_target), Modifier.weight(1f))
                    Switch(checked = lock, onCheckedChange = { lock = it })
                }
                PauseRow(paused, onPause)
            }
        },
        confirmButton = {
            TextButton(enabled = parsed != null, onClick = { onSave(QuranGoal(unit, parsed!!), lock) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
