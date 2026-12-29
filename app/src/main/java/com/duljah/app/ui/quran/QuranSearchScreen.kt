// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.R
import com.duljah.app.content.FoundAyah
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranRepository
import com.duljah.app.content.QuranSearch
import com.duljah.app.content.SearchIn
import com.duljah.app.content.SearchResult
import com.duljah.app.content.SearchScope
import com.duljah.app.content.SuraInfo
import com.duljah.app.content.splitBasmala
import com.duljah.app.data.ReaderPrefs
import com.duljah.app.data.ReaderSettings
import com.duljah.app.domain.Passage
import com.duljah.app.ui.components.BackButton
import com.duljah.app.ui.components.EmptyState
import com.duljah.app.ui.components.FormField
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.SideButton
import com.duljah.app.ui.digits
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val MOST = 100

private val PLACES = listOf(
    SearchIn.SURAS to R.string.library_in_names, SearchIn.ARABIC to R.string.library_in_arabic,
    SearchIn.BENGALI to R.string.library_in_bengali, SearchIn.ENGLISH to R.string.library_in_english,
)

/** Finds a sura, a place or words, all on the phone. */
@Composable
fun QuranSearchScreen(repo: QuranRepository, prefs: ReaderPrefs, start: String = "", onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(repo)
    val settings by prefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    Surface(Modifier.fillMaxSize()) { WithQuran(state) { data -> Search(data, settings, start, onBack, onOpen) } }
}

/** What was found, and for which question. */
private data class Answer(val query: String, val scope: SearchScope, val result: SearchResult)

@Composable
private fun Search(data: QuranData, settings: ReaderSettings, start: String, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val search = remember(data) { QuranSearch(data) }
    var text by rememberSaveable { mutableStateOf(start) }
    var place by rememberSaveable { mutableStateOf(SearchIn.ALL) }
    var sura by rememberSaveable { mutableStateOf<Int?>(null) }
    var picker by rememberSaveable { mutableStateOf(false) }
    val scope = SearchScope(place, sura)
    val answer by produceState<Answer?>(null, text, scope) {
        if (text.isBlank()) { value = null; return@produceState }
        delay(200)
        value = Answer(text, scope, withContext(Dispatchers.Default) { search.find(text, scope) })
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalFocusManager.current
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
    val list = rememberLazyListState()
    // Whoever looks through what was found needs the room of the keyboard.
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.collect { if (it) keyboard.clearFocus() } }
    fun everywhere() { place = SearchIn.ALL; sura = null }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = Space.edge).heightIn(min = 64.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                BackButton(onBack)
                Text(stringResource(R.string.library_search_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.snug())
            }
            SearchField(text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = Space.edge).focusRequester(focus)) { keyboard.clearFocus() }
            FlowRow(Modifier.padding(horizontal = Space.edge).padding(top = 8.dp, bottom = 4.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
                // Nothing chosen means everywhere; a second touch goes back to that.
                PLACES.forEach { (value, name) -> Limit(place == value, stringResource(name)) { place = if (place == value) SearchIn.ALL else value } }
                Limit(sura != null, sura?.let { suraName(data.index.suras[it - 1]) } ?: stringResource(R.string.library_filter_sura)) { if (sura != null) sura = null else { keyboard.clearFocus(); picker = true } }
            }
            val a = answer
            Box(Modifier.fillMaxWidth().height(2.dp)) {
                if (text.isNotBlank() && (a?.query != text || a.scope != scope)) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            when {
                text.isBlank() -> Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                    AyahFinder(data, settings, sura?.let { data.index.suras[it - 1] }, { keyboard.clearFocus(); picker = true }, onOpen)
                    // An example is looked for everywhere, also when a sura was chosen before.
                    Examples { everywhere(); text = it }
                }
                a == null -> Unit
                a.result.suras.isEmpty() && a.result.ayahs.isEmpty() -> EmptyState(stringResource(R.string.library_search_none), icon = R.drawable.ic_search) {
                    if (!a.scope.isEverything) SideButton(stringResource(R.string.library_search_everywhere), ::everywhere)
                }
                else -> Found(data, settings, a, list, onOpen)
            }
        }
    }
    if (picker) SuraPicker(data, emptyList(), { picker = false }) { sura = it.index; picker = false }
}

@Composable
private fun SearchField(text: String, onText: (String) -> Unit, modifier: Modifier, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val hint = stringResource(R.string.library_search_hint)
    OutlinedTextField(
        text, onText, modifier.semantics { contentDescription = hint }, singleLine = true, shape = CircleShape, placeholder = { Text(hint) }, textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp).snug(),
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.padding(start = 8.dp).size(24.dp), tint = c.primary) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = c.primary, unfocusedPlaceholderColor = c.onSurfaceVariant, focusedPlaceholderColor = c.onSurfaceVariant),
        trailingIcon = { if (text.isNotEmpty()) IconAction(R.drawable.ic_close, stringResource(R.string.library_search_clear), { onText("") }, tint = c.onSurface) },
    )
}

/** One kind of text, or one sura, to look in. The cross says that a second touch takes the limit off. */
@Composable
private fun Limit(on: Boolean, name: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    FilterChip(
        on, onClick, { Text(name, Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.bodyMedium.snug()) }, shape = CircleShape,
        trailingIcon = if (on) ({ Icon(painterResource(R.drawable.ic_close), null, Modifier.size(18.dp)) }) else null,
        colors = FilterChipDefaults.filterChipColors(labelColor = c.onSurface, selectedContainerColor = c.primary, selectedLabelColor = c.onPrimary, selectedTrailingIconColor = c.onPrimary),
        border = FilterChipDefaults.filterChipBorder(true, on, borderColor = c.outline),
    )
}

/**
 * A sura from the list and the number of an ayah, for whoever does not want to type a name. The ayah is shown at once.
 * The sura is the same one that limits the search for words above.
 */
@Composable
private fun AyahFinder(data: QuranData, settings: ReaderSettings, sura: SuraInfo?, onSura: () -> Unit, onOpen: (Opening) -> Unit) {
    val c = MaterialTheme.colorScheme
    var typed by rememberSaveable(sura?.index) { mutableStateOf("") }
    val number = remember { FocusRequester() }
    var before by rememberSaveable { mutableStateOf(sura?.index) }
    LaunchedEffect(sura) { if (sura != null && sura.index != before) number.requestFocus(); before = sura?.index }
    val found = sura?.ayahAt(typed)
    val open = { if (found != null) onOpen(Opening(found, side = true, ayah = true)) else if (sura != null && typed.isEmpty()) onOpen(Opening(sura.start, side = true)) }
    Column(
        Modifier.padding(horizontal = Space.edge).padding(top = 8.dp, bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surfaceContainerLow).padding(16.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.find_ayah), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        val choice = @Composable { m: Modifier ->
            Row(
                m.heightIn(min = 60.dp).clip(MaterialTheme.shapes.extraSmall).border(1.dp, c.outline, MaterialTheme.shapes.extraSmall)
                    .clickable(role = Role.Button, onClick = onSura).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    if (sura != null) Text(stringResource(R.string.find_sura), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
                    Text(sura?.let { suraName(it) } ?: stringResource(R.string.library_choose_sura), style = MaterialTheme.typography.bodyLarge.snug())
                }
                Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp).rotate(if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f), tint = c.onSurfaceVariant)
            }
        }
        val field = @Composable { m: Modifier ->
            FormField(typed, { typed = digits(it).take(3) }, stringResource(R.string.find_number), m.focusRequester(number), number = true, onGo = open)
        }
        if (LocalDensity.current.fontScale > 1.3f) { choice(Modifier.fillMaxWidth()); field(Modifier) }
        else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { choice(Modifier.weight(1.4f)); field(Modifier.weight(1f)) }
        if (sura != null) Text(
            stringResource(R.string.find_range, localNumber(1), localNumber(sura.ayas)), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall.snug(20.sp), color = if (typed.isNotEmpty() && found == null) c.error else c.onSurfaceVariant,
        )
        MainButton(
            if (found != null) stringResource(R.string.find_go, localNumber(data.index.ayaOf(found))) else stringResource(R.string.find_go_sura),
            { open() }, Modifier.fillMaxWidth(), enabled = found != null || (sura != null && typed.isEmpty()),
        )
    }
    if (found != null) PlaceCard(data, settings, found) { open() }
}

/** The ayah of this sura with the number that was typed; null when it has none. */
internal fun SuraInfo.ayahAt(typed: String): Int? = typed.toIntOrNull()?.takeIf { it in 1..ayas }?.let { start + it - 1 }

/** Before anything is typed: three questions the search can answer, ready to be touched. */
@Composable
private fun Examples(onTry: (String) -> Unit) = Column(Modifier.padding(top = 8.dp)) {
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
        if (r.place && r.ayahs.isNotEmpty()) {
            item(key = "place") { SectionTitle(stringResource(R.string.library_exact_place), modifier = Modifier.padding(top = 8.dp)) }
            items(r.ayahs, key = { it.index }) { f -> PlaceCard(data, settings, f.index) { onOpen(Opening(f.index, side = true, ayah = true)) } }
        }
        // For a place its sura is offered too.
        val suras = if (r.place && a.scope.sura == null) r.ayahs.map { data.index.suraOf(it.index) }.distinct() else r.suras
        if (suras.isNotEmpty()) item(key = "suras") { SectionTitle(stringResource(R.string.library_favorite_suras), modifier = Modifier.padding(top = 8.dp)) }
        itemsIndexed(suras, key = { _, s -> "s${s.index}" }) { i, s ->
            ListRow(localNumber(s.index), suraName(s), suraDetails(s), arabicName(s), line = i < suras.lastIndex) { onOpen(Opening(s.start, side = true)) }
        }
        if (r.place) return@LazyColumn
        if (r.ayahs.isNotEmpty()) item(key = "count") {
            SectionTitle(stringResource(R.string.library_search_count, localNumber(r.ayahs.size)), modifier = Modifier.padding(top = 8.dp))
            if (!r.ayahs.first().exact) Note(stringResource(R.string.library_search_close))
        }
        items(r.ayahs.take(MOST), key = { it.index }) { f -> FoundRow(data, settings, f, a.query) { onOpen(Opening(f.index, side = true, ayah = true)) } }
        if (r.ayahs.size > MOST) item(key = "more") { Note(stringResource(R.string.library_search_more, localNumber(MOST))) }
    }
}

/** The ayah that was asked for, whole. */
@Composable
private fun PlaceCard(data: QuranData, settings: ReaderSettings, i: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val aya = data.index.ayaOf(i)
    Column(
        Modifier.padding(horizontal = Space.edge).padding(bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(placeName(data.index, Passage(i, i)), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug())
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), tint = c.onSurfaceVariant)
        }
        QuranLines(remember(i) { listOf(splitBasmala(data.index.suraOf(i).index, aya, data.arabic[i]).second to aya) }, settings, scale = 24f / 26f)
    }
}

/** The place, the text as the Mushaf has it, and the translation with the words that were looked for. */
@Composable
private fun FoundRow(data: QuranData, settings: ReaderSettings, f: FoundAyah, query: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Space.inside, vertical = 14.dp), Arrangement.spacedBy(8.dp)) {
        Text(placeName(data.index, Passage(f.index, f.index)), style = MaterialTheme.typography.titleSmall, color = c.primary)
        val aya = data.index.ayaOf(f.index)
        QuranLines(remember(f) { listOf(splitBasmala(data.index.suraOf(f.index).index, aya, data.arabic[f.index]).second to aya) }, settings)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val words = data.translations.getValue(f.translation ?: shownTranslations(settings).first())[f.index]
            val marks = remember(f, query) { if (f.translation == null) emptyList() else QuranSearch.marks(words, query) }
            val style = SpanStyle(color = c.onSecondaryContainer, background = c.secondaryContainer, fontWeight = FontWeight.SemiBold)
            Text(
                buildAnnotatedString { append(words); marks.forEach { addStyle(style, it.first, it.last + 1) } },
                Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = c.outlineVariant)
}
