// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.content.SuraInfo
import app.deenfirst.data.QuranLibrary
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.Shelf
import app.deenfirst.domain.OpenHistory
import app.deenfirst.domain.Opened
import app.deenfirst.domain.Passage
import app.deenfirst.domain.moved
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import kotlinx.coroutines.launch

/** Well-known places to begin with: 2:255, 2:285–286 and 59:22–24. Only a hint; nothing is saved until the user does. */
internal fun suggestedPassages(index: QuranIndex): List<Passage> = listOf(
    Passage(index.globalIndex(2, 255), index.globalIndex(2, 255)),
    Passage(index.globalIndex(2, 285), index.globalIndex(2, 286)),
    Passage(index.globalIndex(59, 22), index.globalIndex(59, 24)),
)

internal fun favoritePassages(index: QuranIndex, bookmarks: Set<Int>): List<Passage> =
    Passage.group(bookmarks.filter { it in 0 until index.total }.toSet()) { index.ayaOf(it) == 1 }

/** Opens a sura at once, or asks where when it was left in the middle. */
@Composable
internal fun rememberSuraOpener(index: QuranIndex, shelf: Shelf, onOpen: (Opening) -> Unit): (SuraInfo) -> Unit {
    var ask by remember { mutableStateOf<SuraInfo?>(null) }
    ask?.let { s -> WhereSheet(index, s, shelf.places.getValue(s.index), { ask = null }) { onOpen(Opening(it, side = true)) } }
    return { s -> if (shelf.places[s.index]?.let { it in s.passage() } == true) ask = s else onOpen(Opening(s.start, side = true)) }
}

private enum class Sheet { SHORTCUTS, ADD_SHORTCUT, DAILY, ADD_DAILY }

/** The user's own shelf: what they open often, their daily recitation, favorites and what was open lately. */
@Composable
internal fun LibraryTab(
    data: QuranData, settings: ReaderSettings, shelf: Shelf, opened: List<Opened>, library: QuranLibrary,
    onOpen: (Opening) -> Unit, onSearch: () -> Unit, onFavorites: () -> Unit, onHistory: () -> Unit, top: @Composable () -> Unit,
) {
    val index = data.index
    val scope = rememberCoroutineScope()
    val openSura = rememberSuraOpener(index, shelf, onOpen)
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    var rangeIn by rememberSaveable { mutableStateOf<Int?>(null) }
    var ayahs by remember { mutableStateOf<Passage?>(null) }
    val recent = remember(opened) { OpenHistory.suras(opened).recent.take(3) }
    val favorites = remember(settings.bookmarks) { favoritePassages(index, settings.bookmarks) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "top") { top() }
        item(key = "search") { SearchEntry(onSearch) }
        item(key = "shortcuts") {
            SectionTitle(stringResource(R.string.library_shortcuts), stringResource(R.string.library_edit)) { sheet = Sheet.SHORTCUTS }
            if (shelf.shortcuts.isEmpty()) Note(stringResource(R.string.library_shortcuts_empty))
            SuraCards(shelf.shortcuts.map { index.suras[it - 1] }, shelf.favoriteSuras, openSura)
        }
        item(key = "daily") {
            SectionTitle(stringResource(R.string.library_daily), stringResource(if (shelf.daily.isEmpty()) R.string.library_add else R.string.library_edit)) {
                sheet = if (shelf.daily.isEmpty()) Sheet.ADD_DAILY else Sheet.DAILY
            }
            Group(modifier = Modifier.padding(horizontal = Space.edge)) {
                if (shelf.daily.isEmpty()) Note(stringResource(R.string.library_daily_empty))
                shelf.daily.forEachIndexed { i, p ->
                    if (i > 0) RowLine()
                    val sura = index.suraOf(p.first)
                    val whole = p == sura.passage()
                    LineItem(
                        suraName(sura),
                        text = when {
                            whole -> stringResource(R.string.quran_sura_ayahs, localNumber(p.size))
                            p.size == 1 -> stringResource(R.string.quran_ayah_n, localNumber(index.ayaOf(p.first)))
                            else -> stringResource(R.string.library_range, localNumber(index.ayaOf(p.first)), localNumber(index.ayaOf(p.last)))
                        },
                        onClick = { if (whole) openSura(sura) else onOpen(Opening(p.first, side = true, ayah = true)) },
                    )
                }
            }
        }
        item(key = "favorites") {
            SectionTitle(stringResource(R.string.library_favorites), stringResource(R.string.library_all_favorites), onFavorites)
            if (shelf.favoriteSuras.isNotEmpty()) SuraCards(shelf.favoriteSuras.take(4).map { index.suras[it - 1] }, emptyList(), openSura)
            Group(modifier = Modifier.padding(horizontal = Space.edge).padding(top = if (shelf.favoriteSuras.isEmpty()) 0.dp else 8.dp)) {
                AyahRows(index, favorites.take(4), { onOpen(Opening(it.first, side = true, ayah = true)) }) { ayahs = it }
                if (favorites.isEmpty()) Note(stringResource(R.string.library_no_favorite_ayahs))
                Suggestions(index, settings, shelf, onHide = { scope.launch { library.setSuggestAyahs(false) } }, onOpen) { ayahs = it }
            }
        }
        if (shelf.keepHistory && recent.isNotEmpty()) item(key = "recent") {
            SectionTitle(stringResource(R.string.library_recent), stringResource(R.string.library_history), onHistory)
            Group(modifier = Modifier.padding(horizontal = Space.edge)) {
                recent.forEachIndexed { i, (sura, at) ->
                    if (i > 0) RowLine()
                    val s = index.suras[sura - 1]
                    LineItem(suraName(s), text = openedOn(at), onClick = { openSura(s) })
                }
            }
        } else item(key = "history") {
            TextButton(onHistory, Modifier.padding(horizontal = Space.edge - 4.dp, vertical = 8.dp)) { Text(stringResource(R.string.library_history_title)) }
        }
    }

    ayahs?.let { p -> LibraryAyahSheet(data, settings, shelf, library, p, { ayahs = null }) { onOpen(Opening(p.first, side = true, ayah = true)) } }
    when (sheet) {
        Sheet.SHORTCUTS -> ArrangeSheet(
            stringResource(R.string.library_shortcuts), shelf.shortcuts.map { suraName(index.suras[it - 1]) }, { sheet = null },
            onMove = { i, by -> scope.launch { library.setShortcuts(shelf.shortcuts.moved(i, by)) } },
            onRemove = { i -> scope.launch { library.setShortcuts(shelf.shortcuts - shelf.shortcuts[i]) } }, onAdd = { sheet = Sheet.ADD_SHORTCUT },
        )
        Sheet.ADD_SHORTCUT -> SuraPicker(data, shelf.shortcuts, { sheet = null }) { s -> scope.launch { library.setShortcuts(shelf.shortcuts + s.index) }; sheet = Sheet.SHORTCUTS }
        Sheet.DAILY -> ArrangeSheet(
            stringResource(R.string.library_daily), shelf.daily.map { passageTitle(index, it) }, { sheet = null },
            onMove = { i, by -> scope.launch { library.setDaily(shelf.daily.moved(i, by)) } },
            onRemove = { i -> scope.launch { library.setDaily(shelf.daily - shelf.daily[i]) } }, onAdd = { sheet = Sheet.ADD_DAILY },
        )
        Sheet.ADD_DAILY -> SuraPicker(data, emptyList(), { sheet = null }) { s -> rangeIn = s.index; sheet = null }
        null -> Unit
    }
    rangeIn?.let { sura -> RangeSheet(index.suras[sura - 1], { rangeIn = null }) { p -> scope.launch { library.addDaily(p) }; rangeIn = null } }
}

@Composable
internal fun LibraryAyahSheet(data: QuranData, settings: ReaderSettings, shelf: Shelf, library: QuranLibrary, p: Passage, onDismiss: () -> Unit, onOpen: (() -> Unit)?) {
    val scope = rememberCoroutineScope()
    AyahSheet(data, settings, p, shelf.daily, onDismiss, { on -> scope.launch { library.setBookmarked(p, on) } }, { scope.launch { library.addDaily(p) } }, onOpen)
}

@Composable
private fun SearchEntry(onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(onClick, Modifier.fillMaxWidth().padding(horizontal = Space.edge).padding(top = 12.dp), shape = MaterialTheme.shapes.extraLarge, color = c.surfaceContainerHighest) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(22.dp), tint = c.onSurfaceVariant)
            Text(stringResource(R.string.library_search), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
        }
    }
}

/** Saved ayahs: a touch opens the place, the dots show the text with everything else. */
@Composable
internal fun AyahRows(index: QuranIndex, passages: List<Passage>, onOpen: (Passage) -> Unit, onMore: (Passage) -> Unit) {
    passages.forEachIndexed { i, p ->
        if (i > 0) RowLine()
        LineItem(
            passageTitle(index, p).let { if (p.first == index.globalIndex(2, 255) && p.size == 1) stringResource(R.string.library_kursi) + " " + passageRef(index, p) else it },
            text = stringResource(R.string.quran_page_n, localNumber(index.pageOf(p.first))), onClick = { onOpen(p) },
            trailing = { IconAction(R.drawable.ic_more, stringResource(R.string.library_more), { onMore(p) }, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        )
    }
}

/** Shown until they are saved or hidden, and always marked as suggestions. */
@Composable
internal fun Suggestions(index: QuranIndex, settings: ReaderSettings, shelf: Shelf, onHide: () -> Unit, onOpen: (Opening) -> Unit, onMore: (Passage) -> Unit) {
    val left = suggestedPassages(index).filter { p -> !(p.first..p.last).all { it in settings.bookmarks } }
    if (!shelf.suggestAyahs || left.isEmpty()) return
    RowLine()
    Column(verticalArrangement = tight()) {
        Text(stringResource(R.string.library_suggested), Modifier.padding(horizontal = Space.inside).padding(top = 10.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AyahRows(index, left, { onOpen(Opening(it.first, side = true, ayah = true)) }, onMore)
        TextButton(onHide, Modifier.padding(horizontal = 8.dp)) { Text(stringResource(R.string.library_hide_suggestions)) }
    }
}

/** All favorites: whole suras, then ayahs. */
@Composable
internal fun FavoritesTab(data: QuranData, settings: ReaderSettings, shelf: Shelf, library: QuranLibrary, onOpen: (Opening) -> Unit) {
    val index = data.index
    val scope = rememberCoroutineScope()
    val openSura = rememberSuraOpener(index, shelf, onOpen)
    var ayahs by remember { mutableStateOf<Passage?>(null) }
    val favorites = remember(settings.bookmarks) { favoritePassages(index, settings.bookmarks) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            SectionTitle(stringResource(R.string.library_favorite_suras))
            if (shelf.favoriteSuras.isEmpty()) Note(stringResource(R.string.library_no_favorite_suras), Modifier.padding(horizontal = 4.dp))
            SuraCards(shelf.favoriteSuras.map { index.suras[it - 1] }, emptyList(), openSura)
        }
        item {
            SectionTitle(stringResource(R.string.library_favorite_ayahs))
            Group(modifier = Modifier.padding(horizontal = Space.edge)) {
                if (favorites.isEmpty()) Note(stringResource(R.string.library_no_favorite_ayahs))
                AyahRows(index, favorites, { onOpen(Opening(it.first, side = true, ayah = true)) }) { ayahs = it }
                Suggestions(index, settings, shelf, { scope.launch { library.setSuggestAyahs(false) } }, onOpen) { ayahs = it }
            }
        }
    }
    ayahs?.let { p -> LibraryAyahSheet(data, settings, shelf, library, p, { ayahs = null }) { onOpen(Opening(p.first, side = true, ayah = true)) } }
}
