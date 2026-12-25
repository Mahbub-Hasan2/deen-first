// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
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
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.localDay
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Space
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch

private const val ROWS = 8

@Composable
internal fun openedOn(at: Long): String = localDay(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate())

/** What was opened lately and most often. It never says that something was read. */
@Composable
fun QuranHistoryScreen(repo: QuranRepository, library: QuranLibrary, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(repo)
    val shelf by library.shelf.collectAsStateWithLifecycle(Shelf())
    val all by library.history.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    SubScreen(stringResource(R.string.library_history_title), onBack) {
        Group {
            SwitchRow(stringResource(R.string.library_history_keep), shelf.keepHistory, stringResource(R.string.library_history_private)) { on -> scope.launch { library.setKeepHistory(on) } }
            Note(stringResource(R.string.library_history_note, localNumber(OpenHistory.SECONDS)))
            if (all.isNotEmpty()) TextButton({ confirm = true }, Modifier.padding(horizontal = Space.inside - 12.dp)) { Text(stringResource(R.string.library_history_clear)) }
        }
        val index = (state as? LoadState.Ready)?.data?.index ?: return@SubScreen
        if (all.isEmpty()) { Note(stringResource(R.string.library_history_empty)); return@SubScreen }
        val suras = remember(all) { OpenHistory.suras(all) }
        val ayahs = remember(all) { OpenHistory.ayahs(all) }

        @Composable fun part(title: Int, kind: Int, rows: List<Triple<Opening, String, String>>) {
            if (rows.isEmpty()) return
            Group(stringResource(title) + ": " + stringResource(kind)) { rows.forEach { (to, name, text) -> LineItem(name, text = text, onClick = { onOpen(to) }) } }
        }
        fun sura(i: Int) = Opening(index.suras[i - 1].start, side = true)
        fun ayah(i: Int) = Opening(i, side = true, ayah = true)
        part(R.string.library_often, R.string.library_favorite_suras, suras.often.take(ROWS).map { (s, n) -> Triple(sura(s), suraName(index.suras[s - 1]), stringResource(R.string.library_times, localNumber(n))) })
        part(R.string.library_recent, R.string.library_favorite_suras, suras.recent.take(ROWS).map { (s, at) -> Triple(sura(s), suraName(index.suras[s - 1]), openedOn(at)) })
        part(R.string.library_often, R.string.library_favorite_ayahs, ayahs.often.take(ROWS).map { (a, n) -> Triple(ayah(a), passageTitle(index, Passage(a, a)), stringResource(R.string.library_times, localNumber(n))) })
        part(R.string.library_recent, R.string.library_favorite_ayahs, ayahs.recent.take(ROWS).map { (a, at) -> Triple(ayah(a), passageTitle(index, Passage(a, a)), openedOn(at)) })
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringResource(R.string.library_history_clear)) },
        text = { Text(stringResource(R.string.library_history_clear_text)) },
        confirmButton = { TextButton({ confirm = false; scope.launch { library.clearHistory() } }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ confirm = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
