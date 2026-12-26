// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranRepository
import app.deenfirst.data.QuranLibrary
import app.deenfirst.data.Shelf
import app.deenfirst.domain.OpenHistory
import app.deenfirst.domain.Passage
import app.deenfirst.domain.Visit
import app.deenfirst.domain.often
import app.deenfirst.domain.recent
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.localDay
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Space
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

private const val ROWS = 8

@Composable
internal fun openedOn(at: Long): String {
    val day = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (ChronoUnit.DAYS.between(day, LocalDate.now())) {
        0L -> stringResource(R.string.tab_today)
        1L -> stringResource(R.string.day_yesterday)
        else -> localDay(day)
    }
}

/** What was opened lately and most often. It never says that something was read. */
@Composable
fun QuranHistoryScreen(repo: QuranRepository, library: QuranLibrary, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(repo)
    val shelf by library.shelf.collectAsStateWithLifecycle(Shelf())
    val all by library.history.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    SubScreen(
        stringResource(R.string.library_history_title), onBack,
        actions = { if (all.isNotEmpty()) IconAction(R.drawable.ic_delete, stringResource(R.string.library_history_clear), { confirm = true }, tint = MaterialTheme.colorScheme.onSurface) },
    ) {
        val index = (state as? LoadState.Ready)?.data?.index
        if (index != null) Column(Modifier.outset(Space.inside)) {
            val recent = remember(all, shelf.places) { OpenHistory.recent(all) { shelf.places[it] }.take(ROWS) }
            val often = remember(all) { OpenHistory.often(all).take(ROWS) }
            @Composable fun name(v: Visit) = v.ayah?.let { placeName(index, Passage(it, it)) } ?: suraName(index.suras[v.sura - 1])
            if (recent.isEmpty()) Note(stringResource(R.string.library_history_empty) + " " + stringResource(R.string.library_history_note, localNumber(OpenHistory.SECONDS)))
            else SectionTitle(stringResource(R.string.library_recent))
            recent.forEachIndexed { i, (v, at) -> ListRow(localNumber(v.sura), name(v), openedOn(at), arabicName(index.suras[v.sura - 1]), line = i < recent.lastIndex) { onOpen(v.opening(index)) } }
            if (often.isNotEmpty()) SectionTitle(stringResource(R.string.library_often), modifier = Modifier.padding(top = 20.dp))
            often.forEachIndexed { i, (v, times) ->
                ListRow(localNumber(v.sura), name(v), null, "", line = i < often.lastIndex, trailing = {
                    Text(stringResource(R.string.library_times, localNumber(times)), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }) { onOpen(v.opening(index)) }
            }
            Spacer(Modifier.height(14.dp))
            RowLine()
            SwitchRow(stringResource(R.string.library_history_keep), shelf.keepHistory, stringResource(R.string.library_history_private, localNumber(90))) { on -> scope.launch { library.setKeepHistory(on) } }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.library_history_clear)) },
        text = { Text(stringResource(R.string.library_history_clear_text)) },
        confirmButton = { TextButton({ confirm = false; scope.launch { library.clearHistory() } }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ confirm = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
