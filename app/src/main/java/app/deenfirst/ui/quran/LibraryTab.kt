// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import app.deenfirst.domain.Visit
import app.deenfirst.domain.moved
import app.deenfirst.domain.recent
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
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

/** The user's own shelf below the open book: what was opened lately, the suras they know, and their daily recitation. */
@Composable
internal fun LibraryTab(
    data: QuranData, shelf: Shelf, opened: List<Opened>, library: QuranLibrary, onOpen: (Opening) -> Unit, onHistory: () -> Unit, top: @Composable () -> Unit,
) {
    val index = data.index
    val scope = rememberCoroutineScope()
    val openSura = rememberSuraOpener(index, shelf, onOpen)
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    var rangeIn by rememberSaveable { mutableStateOf<Int?>(null) }
    val recent = remember(opened, shelf) { recentVisits(index, shelf, opened) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "top") { top() }
        if (recent.isNotEmpty() || !shelf.keepHistory) item(key = "recent") {
            SectionTitle(stringResource(R.string.library_recent), stringResource(if (shelf.keepHistory) R.string.library_see_all else R.string.library_history), Modifier.padding(top = 10.dp), onHistory)
            if (recent.isEmpty()) Note(stringResource(R.string.library_history_empty))
            FlowRow(Modifier.padding(horizontal = Space.edge), Arrangement.spacedBy(8.dp)) {
                recent.forEach { v -> PlaceChip(suraName(index.suras[v.sura - 1]) + v.ayah?.let { " " + localNumber(index.ayaOf(it)) }.orEmpty()) { onOpen(v.opening(index)) } }
            }
        }
        item(key = "shortcuts") {
            SectionTitle(stringResource(R.string.library_shortcuts), stringResource(R.string.library_edit), Modifier.padding(top = 16.dp)) { sheet = Sheet.SHORTCUTS }
            if (shelf.shortcuts.isEmpty()) Note(stringResource(R.string.library_shortcuts_empty))
            SuraTiles(shelf.shortcuts.map { index.suras[it - 1] }, 3, openSura)
        }
        item(key = "daily") {
            val empty = shelf.daily.isEmpty()
            SectionTitle(stringResource(R.string.library_daily), if (empty) null else stringResource(R.string.library_edit), Modifier.padding(top = 20.dp)) { sheet = Sheet.DAILY }
            if (empty) LineItem(stringResource(R.string.library_daily_begin), text = stringResource(R.string.library_daily_empty), icon = R.drawable.ic_add, onClick = { sheet = Sheet.ADD_DAILY })
            shelf.daily.forEachIndexed { i, p ->
                if (i > 0) RowLine()
                val whole = p == index.suraOf(p.first).passage()
                DailyRow(index, p, if (whole) shelf.places[index.suraOf(p.first).index]?.takeIf { it in p } else null) { if (whole) openSura(index.suraOf(p.first)) else onOpen(Opening(p.first, side = true, ayah = true)) }
            }
        }
    }

    when (sheet) {
        Sheet.SHORTCUTS -> ArrangeSheet(
            stringResource(R.string.library_shortcuts), shelf.shortcuts.map { suraName(index.suras[it - 1]) }, { sheet = null },
            onMove = { i, by -> scope.launch { library.setShortcuts(shelf.shortcuts.moved(i, by)) } },
            onRemove = { i -> scope.launch { library.setShortcuts(shelf.shortcuts - shelf.shortcuts[i]) } }, onAdd = { sheet = Sheet.ADD_SHORTCUT },
        )
        Sheet.ADD_SHORTCUT -> SuraPicker(data, shelf.shortcuts, { sheet = null }) { s -> scope.launch { library.setShortcuts(shelf.shortcuts + s.index) }; sheet = Sheet.SHORTCUTS }
        Sheet.DAILY -> ArrangeSheet(
            stringResource(R.string.library_daily), shelf.daily.map { placeName(index, it) }, { sheet = null },
            onMove = { i, by -> scope.launch { library.setDaily(shelf.daily.moved(i, by)) } },
            onRemove = { i -> scope.launch { library.setDaily(shelf.daily - shelf.daily[i]) } }, onAdd = { sheet = Sheet.ADD_DAILY },
        )
        Sheet.ADD_DAILY -> SuraPicker(data, emptyList(), { sheet = null }) { s -> rangeIn = s.index; sheet = null }
        null -> Unit
    }
    rangeIn?.let { sura -> RangeSheet(index.suras[sura - 1], { rangeIn = null }) { p -> scope.launch { library.addDaily(p) }; rangeIn = null } }
}

/** At most three places for the shelf. The latest visit from it is kept apart from the history, so it is there without one too. */
internal fun recentVisits(index: QuranIndex, shelf: Shelf, opened: List<Opened>): List<Visit> {
    val side = shelf.sidePlace?.takeIf { it in 0 until index.total }?.let { Visit(index.suraOf(it).index, it) }
    val before = if (shelf.keepHistory) OpenHistory.recent(opened) { shelf.places[it] }.map { it.first } else emptyList()
    return (listOfNotNull(side) + before).distinctBy { it.sura to (it.ayah ?: index.suras[it.sura - 1].start) }.take(3)
}

internal fun Visit.opening(index: QuranIndex) = Opening(ayah ?: index.suras[sura - 1].start, side = true, ayah = asked)

@Composable
private fun PlaceChip(name: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(vertical = 2.dp), Alignment.Center) {
        Text(
            name, Modifier.border(1.dp, c.surfaceContainerHighest, CircleShape).heightIn(min = 44.dp).wrapContentHeight().padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = FontWeight.Medium,
        )
    }
}

/** A sura or some ayahs for every day. The ring shows how far the sura is open; it does not say that it was read. */
@Composable
private fun DailyRow(index: QuranIndex, p: Passage, at: Int?, onClick: () -> Unit) {
    val sura = index.suraOf(p.first)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(horizontal = Space.edge, vertical = 10.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        RoundShare(if (at == null) 0f else index.ayaOf(at).toFloat() / sura.ayas, 44.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f), 4.dp) {
            Text(localNumber(sura.index), style = MaterialTheme.typography.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(suraName(sura), style = MaterialTheme.typography.rowName.snug())
            Text(
                if (p != sura.passage()) ayahsOf(index, p) else if (at == null) stringResource(R.string.library_from_start) else stringResource(R.string.library_go_on, localNumber(index.ayaOf(at))),
                style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!isArabicUi()) ArabicName(sura.name, 24.sp, Modifier.widthIn(max = 120.dp))
    }
}

@Composable
internal fun LibraryAyahSheet(data: QuranData, settings: ReaderSettings, shelf: Shelf, library: QuranLibrary, p: Passage, onDismiss: () -> Unit, onOpen: (() -> Unit)?) {
    val scope = rememberCoroutineScope()
    AyahSheet(data, settings, p, shelf.daily, onDismiss, { on -> scope.launch { library.setBookmarked(p, on) } }, { scope.launch { library.addDaily(p) } }, onOpen)
}

/** Looks like the field it opens. */
@Composable
internal fun SearchEntry(onSearch: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.edge).padding(top = 8.dp, bottom = 6.dp).clip(CircleShape).background(c.surfaceContainerLow)
            .clickable(role = Role.Button, onClick = onSearch).heightIn(min = 50.dp).padding(horizontal = 18.dp, vertical = 6.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), null, Modifier.size(23.dp), tint = c.primary)
        Text(stringResource(R.string.library_search_hint), style = MaterialTheme.typography.bodyLarge.snug(), color = c.onSurfaceVariant)
    }
}

/** Saved ayahs by name and place, never by a part of their text. A touch shows the whole of it, with everything that can be done. */
@Composable
internal fun AyahRows(index: QuranIndex, passages: List<Passage>, onShow: (Passage) -> Unit) {
    passages.forEachIndexed { i, p ->
        ListRow(localNumber(index.suraOf(p.first).index), ayahName(index, p), ayahPlace(index, p), "", line = i < passages.lastIndex, trailing = {
            Box(Modifier.size(48.dp), Alignment.Center) { Icon(painterResource(R.drawable.ic_more), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }) { onShow(p) }
    }
}

private fun isKursi(index: QuranIndex, p: Passage) = p.size == 1 && p.first == index.globalIndex(2, 255)

/** The name of an ayah that has one, otherwise its sura and number. */
@Composable
internal fun ayahName(index: QuranIndex, p: Passage): String = if (isKursi(index, p)) stringResource(R.string.library_kursi) else placeName(index, p)

/** Its page, and the place as well for an ayah with a name of its own. */
@Composable
internal fun ayahPlace(index: QuranIndex, p: Passage): String =
    (if (isKursi(index, p)) placeName(index, p) + ", " else "") + stringResource(R.string.quran_page_n, localNumber(index.pageOf(p.first)))

/** Smaller than what the user saved, always marked as suggestions, and gone when saved or hidden. A touch shows the text. */
@Composable
internal fun Suggestions(index: QuranIndex, settings: ReaderSettings, shelf: Shelf, onHide: () -> Unit, onShow: (Passage) -> Unit) {
    val left = suggestedPassages(index).filter { p -> !(p.first..p.last).all { it in settings.bookmarks } }
    if (!shelf.suggestAyahs || left.isEmpty()) return
    val c = MaterialTheme.colorScheme
    Row(Modifier.padding(start = Space.edge, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.library_suggested), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant)
        IconAction(R.drawable.ic_close, stringResource(R.string.library_hide_suggestions), onHide, tint = c.onSurfaceVariant)
    }
    FlowRow(Modifier.padding(horizontal = Space.edge), Arrangement.spacedBy(8.dp)) {
        left.forEach { p -> SuggestionChip({ onShow(p) }, { Text(ayahName(index, p)) }, shape = CircleShape, border = BorderStroke(1.dp, c.outlineVariant)) }
    }
}

/** All favorites: whole suras, then ayahs. */
@Composable
internal fun FavoritesTab(data: QuranData, settings: ReaderSettings, shelf: Shelf, library: QuranLibrary, onOpen: (Opening) -> Unit) {
    val index = data.index
    val scope = rememberCoroutineScope()
    val openSura = rememberSuraOpener(index, shelf, onOpen)
    var ayahs by remember { mutableStateOf<Passage?>(null) }
    var arrange by rememberSaveable { mutableStateOf(false) }
    var add by rememberSaveable { mutableStateOf(false) }
    val favorites = remember(settings.bookmarks) { favoritePassages(index, settings.bookmarks) }
    val none = favorites.isEmpty() && shelf.favoriteSuras.isEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)) {
        if (none) item {
            EmptyState(stringResource(R.string.library_favorites_none) + "\n" + stringResource(R.string.library_favorites_how), Modifier.padding(top = 24.dp), R.drawable.ic_bookmark_border) {
                SideButton(stringResource(R.string.library_choose_sura), { add = true })
            }
        } else item {
            SectionTitle(stringResource(R.string.library_favorite_suras), stringResource(if (shelf.favoriteSuras.isEmpty()) R.string.library_add else R.string.library_edit)) { if (shelf.favoriteSuras.isEmpty()) add = true else arrange = true }
            SuraTiles(shelf.favoriteSuras.map { index.suras[it - 1] }, 2, openSura)
        }
        if (favorites.isNotEmpty()) item {
            SectionTitle(stringResource(R.string.library_favorite_ayahs), modifier = Modifier.padding(top = 22.dp))
            AyahRows(index, favorites) { ayahs = it }
        }
        item { Suggestions(index, settings, shelf, { scope.launch { library.setSuggestAyahs(false) } }) { ayahs = it } }
    }
    ayahs?.let { p -> LibraryAyahSheet(data, settings, shelf, library, p, { ayahs = null }) { onOpen(Opening(p.first, side = true, ayah = true)) } }
    if (arrange) ArrangeSheet(
        stringResource(R.string.library_favorite_suras), shelf.favoriteSuras.map { suraName(index.suras[it - 1]) }, { arrange = false },
        onMove = { i, by -> scope.launch { library.setFavorites(shelf.favoriteSuras.moved(i, by)) } },
        onRemove = { i -> scope.launch { library.setFavorites(shelf.favoriteSuras - shelf.favoriteSuras[i]) } }, onAdd = { arrange = false; add = true },
    )
    if (add) SuraPicker(data, shelf.favoriteSuras, { add = false }) { s -> scope.launch { library.setFavorites(shelf.favoriteSuras + s.index) }; add = false }
}
