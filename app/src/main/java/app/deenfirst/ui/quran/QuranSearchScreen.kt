// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.content.FoundAyah
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranRepository
import app.deenfirst.content.QuranSearch
import app.deenfirst.content.SearchIn
import app.deenfirst.content.SearchResult
import app.deenfirst.content.SearchScope
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.domain.Passage
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.components.BackButton
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val MOST = 100

private val PLACES = listOf(
    SearchIn.ALL to R.string.library_in_all, SearchIn.SURAS to R.string.library_in_names, SearchIn.ARABIC to R.string.library_in_arabic,
    SearchIn.BENGALI to R.string.library_in_bengali, SearchIn.ENGLISH to R.string.library_in_english,
)

/** Finds a sura, a place or words, all on the phone. [choose]: begins with the choice of where to look. */
@Composable
fun QuranSearchScreen(repo: QuranRepository, prefs: ReaderPrefs, start: String = "", choose: Boolean = false, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(repo)
    val settings by prefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    Surface(Modifier.fillMaxSize()) { WithQuran(state) { data -> Search(data, settings, start, choose, onBack, onOpen) } }
}

/** What was found, and for which question. */
private data class Answer(val query: String, val scope: SearchScope, val result: SearchResult)

@Composable
private fun Search(data: QuranData, settings: ReaderSettings, start: String, choose: Boolean, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val search = remember(data) { QuranSearch(data) }
    var text by rememberSaveable { mutableStateOf(start) }
    var place by rememberSaveable { mutableStateOf(SearchIn.ALL) }
    var sura by rememberSaveable { mutableStateOf<Int?>(null) }
    var filter by rememberSaveable { mutableStateOf(choose) }
    var picker by rememberSaveable { mutableStateOf(false) }
    val scope = SearchScope(place, sura)
    val answer by produceState<Answer?>(null, text, scope) {
        if (text.isBlank()) { value = null; return@produceState }
        delay(200)
        value = Answer(text, scope, withContext(Dispatchers.Default) { search.find(text, scope) })
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalFocusManager.current
    LaunchedEffect(Unit) { if (text.isEmpty() && !choose) focus.requestFocus() }
    val list = rememberLazyListState()
    // Whoever looks through what was found needs the room of the keyboard.
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.collect { if (it) keyboard.clearFocus() } }
    fun everywhere() { place = SearchIn.ALL; sura = null }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = Space.edge, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                SearchField(text, { text = it }, !scope.isEverything, { keyboard.clearFocus(); filter = true }, Modifier.weight(1f).focusRequester(focus)) { keyboard.clearFocus() }
            }
            if (!scope.isEverything) FlowRow(Modifier.padding(horizontal = Space.edge), Arrangement.spacedBy(8.dp)) {
                if (place != SearchIn.ALL) Limit(stringResource(PLACES.first { it.first == place }.second)) { place = SearchIn.ALL }
                sura?.let { Limit(suraName(data.index.suras[it - 1])) { sura = null } }
            }
            val a = answer
            Box(Modifier.fillMaxWidth().height(2.dp)) {
                if (text.isNotBlank() && (a?.query != text || a.scope != scope)) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            when {
                text.isBlank() -> Examples { text = it }
                a == null -> Unit
                a.result.suras.isEmpty() && a.result.ayahs.isEmpty() -> EmptyState(stringResource(R.string.library_search_none), icon = R.drawable.ic_search) {
                    if (!a.scope.isEverything) SideButton(stringResource(R.string.library_search_everywhere), ::everywhere)
                }
                else -> Found(data, settings, a, list, onOpen)
            }
        }
    }
    if (filter) FilterSheet(place, sura?.let { suraName(data.index.suras[it - 1]) }, { filter = false }, { place = it }, onSura = { filter = false; picker = true }, onAllSuras = { sura = null })
    if (picker) SuraPicker(data, emptyList(), { picker = false }) { sura = it.index; picker = false }
}

@Composable
private fun SearchField(text: String, onText: (String) -> Unit, limited: Boolean, onFilter: () -> Unit, modifier: Modifier, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    OutlinedTextField(
        text, onText, modifier, singleLine = true, shape = MaterialTheme.shapes.extraLarge,
        placeholder = { Text(stringResource(R.string.library_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = c.surfaceContainerLow, focusedContainerColor = c.surfaceContainerLow, unfocusedBorderColor = c.outlineVariant),
        trailingIcon = {
            Row {
                if (text.isNotEmpty()) IconAction(R.drawable.ic_close, stringResource(R.string.library_search_clear), { onText("") })
                IconAction(R.drawable.ic_filter, stringResource(R.string.library_filter), onFilter, tint = if (limited) c.primary else c.onSurfaceVariant)
            }
        },
    )
}

/** A limit that is on, and the way to take it off. */
@Composable
private fun Limit(name: String, onRemove: () -> Unit) = InputChip(
    true, onRemove, { Text(name) },
    trailingIcon = { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.library_remove), Modifier.size(18.dp)) },
)

/** Before anything is typed: three questions the search can answer, ready to be touched. */
@Composable
private fun Examples(onTry: (String) -> Unit) = Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
    Text(stringResource(R.string.library_search_try), Modifier.padding(horizontal = Space.inside, vertical = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Group(modifier = Modifier.padding(horizontal = Space.edge)) {
        listOf(
            R.string.library_try_name to R.string.library_try_name_what, R.string.library_try_place to R.string.library_try_place_what,
            R.string.library_try_word to R.string.library_try_word_what,
        ).forEachIndexed { i, (example, what) ->
            if (i > 0) RowLine()
            val words = stringResource(example)
            LineItem(words, text = stringResource(what), trailing = {}, onClick = { onTry(words) })
        }
    }
}

@Composable
private fun Found(data: QuranData, settings: ReaderSettings, a: Answer, list: LazyListState, onOpen: (Opening) -> Unit) {
    val r = a.result
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
        if (r.suras.isNotEmpty()) item(key = "suras") { SectionTitle(stringResource(R.string.library_favorite_suras)) }
        items(r.suras, key = { "s${it.index}" }) { s ->
            ListRow(localNumber(s.index), suraName(s), suraDetails(s), if (isArabicUi()) "" else s.name) { onOpen(Opening(s.start, side = true)) }
        }
        if (r.ayahs.isNotEmpty()) item(key = "count") {
            SectionTitle(stringResource(R.string.library_search_count, localNumber(r.ayahs.size)))
            if (!r.ayahs.first().exact) Note(stringResource(R.string.library_search_close))
        }
        items(r.ayahs.take(MOST), key = { it.index }) { f -> FoundRow(data, settings, f, a.query, only = r.ayahs.size == 1) { onOpen(Opening(f.index, side = true, ayah = true)) } }
        if (r.ayahs.size > MOST) item(key = "more") { Note(stringResource(R.string.library_search_more, localNumber(MOST))) }
    }
}

/** The place, the text as the Mushaf has it, and the translation with the words that were looked for. */
@Composable
private fun FoundRow(data: QuranData, settings: ReaderSettings, f: FoundAyah, query: String, only: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Space.inside, vertical = 14.dp), Arrangement.spacedBy(8.dp)) {
        Text(passageTitle(data.index, Passage(f.index, f.index)), style = MaterialTheme.typography.titleSmall, color = c.primary)
        val aya = data.index.ayaOf(f.index)
        QuranLines(remember(f) { listOf(splitBasmala(data.index.suraOf(f.index).index, aya, data.arabic[f.index]).second to aya) }, settings,
            // Found by its translation, the beginning is enough to know it by; the whole ayah is one touch away.
            maxLines = if (only || f.translation == null) Int.MAX_VALUE else 2)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val words = data.translations.getValue(f.translation ?: shownTranslations(settings).first())[f.index]
            val marks = remember(f, query) { if (f.translation == null) emptyList() else QuranSearch.marks(words, query) }
            val style = SpanStyle(color = c.onSecondaryContainer, background = c.secondaryContainer, fontWeight = FontWeight.SemiBold)
            Text(
                buildAnnotatedString { append(words); marks.forEach { addStyle(style, it.first, it.last + 1) } },
                // A long ayah is cut, but never before the word it was found by.
                Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, maxLines = if (only || (marks.firstOrNull()?.last ?: 0) > 150) Int.MAX_VALUE else 6, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = c.outlineVariant)
}

/** Where to look: a kind of text, and one sura or all. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(place: SearchIn, sura: String?, onDismiss: () -> Unit, onPlace: (SearchIn) -> Unit, onSura: () -> Unit, onAllSuras: () -> Unit) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        FilterChoices(place, sura, onPlace, onSura, onAllSuras, onDismiss)
    }
}

@Composable
internal fun FilterChoices(place: SearchIn, sura: String?, onPlace: (SearchIn) -> Unit, onSura: () -> Unit, onAllSuras: () -> Unit, onDone: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        SheetTitle(stringResource(R.string.library_filter))
        Column(Modifier.selectableGroup()) { PLACES.forEach { (value, name) -> ChoiceRow(stringResource(name), value == place) { onPlace(value) } } }
        RowLine()
        LineItem(stringResource(R.string.library_filter_sura), value = sura ?: stringResource(R.string.library_filter_all_suras), onClick = onSura)
        if (sura != null) TextButton(onAllSuras, Modifier.padding(horizontal = Space.inside - 12.dp)) { Text(stringResource(R.string.library_filter_all_suras)) }
        MainButton(stringResource(R.string.library_filter_done), onDone, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 8.dp))
    }
}
