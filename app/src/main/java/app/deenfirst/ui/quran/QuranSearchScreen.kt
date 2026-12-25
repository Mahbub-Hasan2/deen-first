// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranRepository
import app.deenfirst.content.QuranSearch
import app.deenfirst.content.SearchResult
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.domain.Passage
import app.deenfirst.ui.components.BackButton
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val MOST = 100

/** Finds a sura, a place or words, all on the phone. */
@Composable
fun QuranSearchScreen(repo: QuranRepository, prefs: ReaderPrefs, start: String = "", onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(repo)
    val settings by prefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    Surface(Modifier.fillMaxSize()) { WithQuran(state) { data -> Search(data, settings, start, onBack, onOpen) } }
}

@Composable
private fun Search(data: QuranData, settings: ReaderSettings, start: String, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val search = remember(data) { QuranSearch(data) }
    var text by rememberSaveable { mutableStateOf(start) }
    val result by produceState<SearchResult?>(null, text) {
        if (text.isBlank()) { value = null; return@produceState }
        delay(200)
        value = withContext(Dispatchers.Default) { search.find(text) }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = Space.edge, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            OutlinedTextField(
                text, { text = it }, Modifier.weight(1f).focusRequester(focus), singleLine = true, shape = MaterialTheme.shapes.extraLarge,
                placeholder = { Text(stringResource(R.string.library_search_hint)) }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                trailingIcon = if (text.isEmpty()) null else ({ IconAction(R.drawable.ic_close, stringResource(R.string.library_search_clear), { text = "" }) }),
            )
        }
        val r = result
        when {
            text.isBlank() -> Note(stringResource(R.string.library_search_help))
            r == null -> Unit
            r.suras.isEmpty() && r.ayahs.isEmpty() -> Note(stringResource(R.string.library_search_none))
            else -> LazyColumn {
                items(r.suras, key = { "s${it.index}" }) { s ->
                    ListRow(localNumber(s.index), suraName(s), suraDetails(s), if (isArabicUi()) "" else s.name) { onOpen(Opening(s.start, side = true)) }
                }
                if (r.ayahs.isNotEmpty()) item(key = "count") {
                    Column(Modifier.padding(top = 8.dp)) {
                        Note(stringResource(R.string.library_search_count, localNumber(r.ayahs.size)))
                        if (!r.ayahs.first().exact) Note(stringResource(R.string.library_search_close))
                    }
                }
                items(r.ayahs.take(MOST), key = { it.index }) { f ->
                    val s = data.index.suraOf(f.index)
                    Column(
                        Modifier.fillMaxWidth().clickable { onOpen(Opening(f.index, side = true, ayah = true)) }.padding(horizontal = Space.edge, vertical = 12.dp),
                        Arrangement.spacedBy(6.dp),
                    ) {
                        Text(passageTitle(data.index, Passage(f.index, f.index)), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val aya = data.index.ayaOf(f.index)
                        QuranLines(remember(f) { listOf(splitBasmala(s.index, aya, data.arabic[f.index]).second to aya) }, settings)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            val t = f.translation ?: shownTranslations(settings).first()
                            Text(data.translations.getValue(t)[f.index], Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, maxLines = 6, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = Space.edge), color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (r.ayahs.size > MOST) item(key = "more") { Note(stringResource(R.string.library_search_more, localNumber(MOST))) }
            }
        }
    }
}
