// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.amal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.AmalLabel
import app.deenfirst.ui.quran.localNumber
import kotlinx.coroutines.launch

@Composable
fun labelText(label: AmalLabel): String = stringResource(
    when (label) {
        AmalLabel.FARD -> R.string.label_fard
        AmalLabel.SUNNAH -> R.string.label_sunnah
        AmalLabel.MUSTAHAB -> R.string.label_mustahab
        AmalLabel.PERSONAL -> R.string.label_personal
    },
)

/** Quick-add suggestions. They are personal goals by default: no ruling or number is claimed (C12). */
private data class Suggestion(val name: Int, val kind: AmalKind, val target: Int)

private val suggestions = listOf(
    Suggestion(R.string.sugg_istighfar, AmalKind.COUNTER, 100),
    Suggestion(R.string.sugg_durood, AmalKind.COUNTER, 100),
    Suggestion(R.string.sugg_tasbih, AmalKind.COUNTER, 33),
    Suggestion(R.string.sugg_morning, AmalKind.CHECK, 1),
    Suggestion(R.string.sugg_evening, AmalKind.CHECK, 1),
)

@Composable
fun AmalScreen(goals: GoalRepository) {
    val scope = rememberCoroutineScope()
    val amal by goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    var editing by remember { mutableStateOf<AmalEntity?>(null) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    editing = AmalEntity(name = "", kind = AmalKind.COUNTER, dailyTarget = 33, sortOrder = amal.size)
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.amal_add)) }
                Text(stringResource(R.string.amal_suggestions), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { s ->
                        val name = stringResource(s.name)
                        SuggestionChip(onClick = {
                            editing = AmalEntity(name = name, kind = s.kind, dailyTarget = s.target, sortOrder = amal.size)
                        }, label = { Text(name) })
                    }
                }
            }
            HorizontalDivider()
        }
        items(amal, key = { it.id }) { a ->
            Row(
                Modifier.fillMaxWidth().clickable { editing = a }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(a.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        labelText(a.label) +
                            (if (a.kind == AmalKind.COUNTER) " · ${localNumber(a.dailyTarget)}" else "") +
                            (if (a.lockTarget) " · " + stringResource(R.string.amal_lock_badge) else ""),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            HorizontalDivider()
        }
    }

    editing?.let { a ->
        AmalDialog(
            initial = a,
            onDismiss = { editing = null },
            onSave = { scope.launch { goals.saveAmal(it) }; editing = null },
            onDelete = if (a.id != 0L) ({ scope.launch { goals.archiveAmal(a.id) }; editing = null }) else null,
        )
    }
}

@Composable
private fun AmalDialog(initial: AmalEntity, onDismiss: () -> Unit, onSave: (AmalEntity) -> Unit, onDelete: (() -> Unit)?) {
    var name by remember { mutableStateOf(initial.name) }
    var kind by remember { mutableStateOf(initial.kind) }
    var target by remember { mutableStateOf(initial.dailyTarget.toString()) }
    var label by remember { mutableStateOf(initial.label) }
    var lock by remember { mutableStateOf(initial.lockTarget) }
    val parsedTarget = if (kind == AmalKind.CHECK) 1 else target.toIntOrNull()?.takeIf { it in 1..99_999 }
    val valid = name.isNotBlank() && parsedTarget != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial.id == 0L) R.string.amal_add else R.string.amal_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text(stringResource(R.string.amal_name)) }, singleLine = true)
                listOf(AmalKind.COUNTER to R.string.amal_kind_counter, AmalKind.CHECK to R.string.amal_kind_check).forEach { (k, l) ->
                    RadioRow(stringResource(l), kind == k) { kind = k }
                }
                if (kind == AmalKind.COUNTER) {
                    OutlinedTextField(
                        target, { target = it.filter(Char::isDigit).take(5) },
                        label = { Text(stringResource(R.string.amal_target)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                    )
                }
                Text(stringResource(R.string.amal_label), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                AmalLabel.entries.forEach { RadioRow(labelText(it), label == it) { label = it } }
                Text(stringResource(R.string.amal_label_note), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.goal_lock_target), Modifier.weight(1f))
                    Switch(checked = lock, onCheckedChange = { lock = it })
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(initial.copy(name = name.trim(), kind = kind, dailyTarget = parsedTarget!!, label = label, lockTarget = lock))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Composable
private fun RadioRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text, Modifier.padding(start = 8.dp))
    }
}
