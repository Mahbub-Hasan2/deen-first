// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.content.drawn
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.QuranLibrary
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.Shelf
import app.deenfirst.domain.Opened
import app.deenfirst.ui.components.Bar
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.Tabs
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun QuranHomeScreen(app: DeenFirstApp, onSearch: (Boolean) -> Unit, onHistory: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(app.quran)
    val settings by app.readerPrefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val shelf by app.library.shelf.collectAsStateWithLifecycle(initialValue = null)
    val opened by app.library.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val khatm by app.goals.khatm.collectAsStateWithLifecycle(initialValue = null)
    WithQuran(state) { data ->
        // Wait for the user's own shelf, rather than showing the suggestions for a moment.
        val s = settings
        val own = shelf
        if (s != null && own != null) QuranHome(data, s, own, opened, khatm?.takeIf { it.completedDay == null }?.ayahs?.size ?: 0, app.library, onSearch, onHistory, onOpen)
    }
}

@Composable
private fun QuranHome(
    data: QuranData, settings: ReaderSettings, shelf: Shelf, opened: List<Opened>, khatm: Int, library: QuranLibrary,
    onSearch: (Boolean) -> Unit, onHistory: () -> Unit, onOpen: (Opening) -> Unit,
) {
    val pager = rememberPagerState { 4 }
    val index = data.index
    val scope = rememberCoroutineScope()
    val plain = { i: Int -> onOpen(Opening(i)) }
    // Beside each other it slides; further away it would only rush past pages nobody asked for.
    fun go(to: Int) { scope.launch { if (abs(to - pager.currentPage) > 1) pager.scrollToPage(to) else pager.animateScrollToPage(to) } }
    Column(Modifier.fillMaxSize()) {
        Tabs(listOf(R.string.quran_tab_mine, R.string.quran_tab_suras, R.string.quran_tab_juz, R.string.quran_tab_bookmarks), pager.targetPage, ::go)
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                    when (page) {
                        0 -> LibraryTab(data, settings, shelf, opened, library, onOpen, onSearch, { go(1) }, { go(3) }, onHistory) {
                            // It moves with the page, so that a low screen has room for the rest.
                            val last = settings.lastIndex.coerceAtMost(index.total - 1)
                            Column(Modifier.padding(top = 16.dp)) {
                                ContinuePanel(index, last, khatm) { plain(if (last >= 0) last else 0) }
                                shelf.sidePlace?.takeIf { it in 0 until index.total }?.let { i -> LastOpened(index, i) { onOpen(Opening(i, side = true)) } }
                            }
                        }
                        1 -> SuraList(index, shelf.favoriteSuras, { s -> scope.launch { library.toggleFavorite(s) } }, onSearch, plain)
                        2 -> JuzList(data, plain)
                        else -> FavoritesTab(data, settings, shelf, library, onOpen)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SuraList(index: QuranIndex, favorites: List<Int> = emptyList(), onFavorite: ((Int) -> Unit)? = null, onSearch: ((Boolean) -> Unit)? = null, onOpen: (Int) -> Unit) = LazyColumn {
    if (onSearch != null) item(key = "search") { Box(Modifier.padding(bottom = 8.dp)) { SearchEntry(onSearch) } }
    items(index.suras, key = { it.index }) { s ->
        val ar = isArabicUi()
        ListRow(
            number = localNumber(s.index),
            title = suraName(s),
            subtitle = suraDetails(s),
            arabic = if (ar) "" else s.name,
            trailing = if (onFavorite == null) null else ({ Bookmark(s.index in favorites) { onFavorite(s.index) } }),
            onClick = { onOpen(s.start) },
        )
    }
}

@Composable
internal fun JuzList(data: QuranData, onOpen: (Int) -> Unit) = LazyColumn {
    items((1..data.index.juzCount).toList(), key = { it }) { j ->
        val start = data.index.juzStart(j)
        ListRow(
            number = localNumber(j),
            title = stringResource(R.string.quran_juz_n, localNumber(j)),
            subtitle = place(data.index, start),
            arabic = opening(data, start),
            onClick = { onOpen(start) },
        )
    }
}

@Composable
internal fun BookmarkList(data: QuranData, bookmarks: Set<Int>, onOpen: (Int) -> Unit) {
    if (bookmarks.isEmpty()) return EmptyState(stringResource(R.string.quran_no_bookmarks), icon = R.drawable.ic_bookmark_border)
    LazyColumn {
        items(bookmarks.sorted(), key = { it }) { i ->
            ListRow(
                number = localNumber(data.index.suraOf(i).index),
                title = place(data.index, i),
                subtitle = stringResource(R.string.quran_page_n, localNumber(data.index.pageOf(i))),
                arabic = opening(data, i),
                onClick = { onOpen(i) },
            )
        }
    }
}

@Composable
private fun place(index: QuranIndex, i: Int): String {
    val s = index.suraOf(i)
    return suraName(s) + " " + localNumber(index.ayaOf(i))
}

/** The first words of an ayah, never cut inside a word. */
internal fun opening(data: QuranData, i: Int): String {
    val text = splitBasmala(data.index.suraOf(i).index, data.index.ayaOf(i), data.arabic[i]).second
    val end = text.indexOf(' ', 16).takeIf { it >= 0 } ?: return drawn(text)
    return drawn(text.substring(0, end)) + " …"
}

/** Back to where the reading stopped, in one tap. The bar shows the place in the sura; it does not say that all before it was read. */
@Composable
private fun ContinuePanel(index: QuranIndex, last: Int, khatm: Int, onOpen: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val type = MaterialTheme.typography
    Surface(
        onOpen, Modifier.fillMaxWidth().padding(horizontal = Space.edge).padding(bottom = 4.dp).pressed(source),
        shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer, interactionSource = source,
    ) {
        if (last < 0) Row(Modifier.padding(horizontal = Space.inside, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), tight()) {
                Text(stringResource(R.string.quran_start), style = type.headlineSmall)
                Text(stringResource(R.string.today_quran_first), Modifier.padding(top = 6.dp), style = type.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_quran_fill), null, Modifier.padding(start = 16.dp).size(36.dp), tint = Palette.Mint)
        } else Column(Modifier.padding(horizontal = Space.inside, vertical = 20.dp)) {
            val sura = index.suraOf(last)
            val aya = index.ayaOf(last)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), tight()) {
                    Text(stringResource(R.string.quran_continue), style = type.bodyMedium)
                    Text(suraName(sura), style = type.headlineMedium)
                }
                // The name as the Mushaf writes it. In Arabic it already stands beside it.
                if (!isArabicUi()) Text(sura.name, Modifier.padding(start = 12.dp), fontFamily = QuranFont, fontSize = 36.sp, color = Palette.Mint, maxLines = 1)
                else Icon(painterResource(R.drawable.ic_quran_fill), null, Modifier.padding(start = 12.dp).size(32.dp), tint = Palette.Mint)
            }
            Bar(aya.toFloat() / sura.ayas, Modifier.padding(top = 16.dp, bottom = 10.dp), 4.dp, track = LocalContentColor.current.copy(alpha = 0.2f), color = Palette.Mint)
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(stringResource(R.string.quran_ayah_of, localNumber(aya), localNumber(sura.ayas)), Modifier.padding(end = 12.dp), style = type.labelLarge)
                Text(stringResource(R.string.quran_page_n, localNumber(index.pageOf(last))) + ", " + stringResource(R.string.quran_juz_n, localNumber(index.juzOf(last))), style = type.bodyMedium)
            }
            if (khatm > 0) Text(
                stringResource(R.string.khatm_title) + ": " + stringResource(R.string.khatm_ayahs, localNumber(khatm), localNumber(index.total)),
                Modifier.padding(top = 4.dp), style = type.bodySmall,
            )
        }
    }
}

/** The latest visit from the shelf. The place above it stays where the main reading stopped. */
@Composable
private fun LastOpened(index: QuranIndex, i: Int, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).heightIn(min = 48.dp).padding(horizontal = Space.edge + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.library_last_opened, place(index, i)), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun ListRow(number: String, title: String, subtitle: String, arabic: String, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 68.dp).padding(start = Space.edge, end = if (trailing == null) Space.edge else 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            number, Modifier.widthIn(min = 44.dp).padding(end = 12.dp), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        )
        Column(Modifier.weight(1f), tight()) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (arabic.isNotEmpty()) {
            Text(arabic, Modifier.padding(start = 12.dp), fontFamily = QuranFont, fontSize = 22.sp, maxLines = 1)
        }
        trailing?.invoke()
    }
    HorizontalDivider(Modifier.padding(start = 60.dp), color = MaterialTheme.colorScheme.outlineVariant)
}
