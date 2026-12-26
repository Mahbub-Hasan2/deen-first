// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.content.SuraInfo
import app.deenfirst.data.QuranLibrary
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.Shelf
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.KhatmMath
import app.deenfirst.domain.Opened
import app.deenfirst.domain.Passage
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.StarNumber
import app.deenfirst.ui.components.Tabs
import app.deenfirst.ui.components.veryLarge
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun QuranHomeScreen(app: DeenFirstApp, onSearch: () -> Unit, onHistory: () -> Unit, onProgress: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(app.quran)
    val settings by app.readerPrefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val shelf by app.library.shelf.collectAsStateWithLifecycle(initialValue = null)
    val opened by app.library.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val khatm by app.goals.khatm.collectAsStateWithLifecycle(initialValue = null)
    WithQuran(state) { data ->
        // Wait for the user's own shelf, rather than showing the suggestions for a moment.
        val s = settings
        val own = shelf
        if (s != null && own != null) QuranHome(data, s, own, opened, khatm?.ayahs.orEmpty(), rememberReading(app.goals, data.index), app.library, onSearch, onHistory, onProgress, onOpen)
    }
}

@Composable
private fun QuranHome(
    data: QuranData, settings: ReaderSettings, shelf: Shelf, opened: List<Opened>, read: Set<Int>, reading: Pair<QuranGoal, GoalProgress>?, library: QuranLibrary,
    onSearch: () -> Unit, onHistory: () -> Unit, onProgress: () -> Unit, onOpen: (Opening) -> Unit,
) {
    val pager = rememberPagerState { 4 }
    val index = data.index
    val scope = rememberCoroutineScope()
    val last = settings.lastIndex.coerceAtMost(index.total - 1)
    val juz = remember(read) { KhatmMath.juzProgress(index, read) }
    val plain = { i: Int -> onOpen(Opening(i)) }
    // Beside each other it slides; further away it would only rush past pages nobody asked for.
    fun go(to: Int) { scope.launch { if (abs(to - pager.currentPage) > 1) pager.scrollToPage(to) else pager.animateScrollToPage(to) } }
    Column(Modifier.fillMaxSize()) {
        Tabs(listOf(R.string.quran_tab_mine, R.string.quran_tab_suras, R.string.quran_tab_juz, R.string.quran_tab_bookmarks), pager.targetPage, onSelect = ::go)
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                    when (page) {
                        0 -> LibraryTab(data, shelf, opened, library, onOpen, onHistory) {
                            Column(Modifier.padding(top = 8.dp)) {
                                BookPanel(data, last, { plain(last.coerceAtLeast(0)) }) { go(1) }
                                // Someone who has not begun sees where to begin, and no empty bars.
                                if (last >= 0 || read.isNotEmpty()) Amounts(reading, read.size, juz, onProgress)
                            }
                        }
                        1 -> SuraTab(index, last, onSearch, plain)
                        2 -> JuzDoors(data, read, if (last >= 0) index.juzOf(last) else 1, plain)
                        else -> FavoritesTab(data, settings, shelf, library, onOpen)
                    }
                }
            }
        }
    }
}

/** All suras, with the way to the search above them. The one being read stands out and leads back to its ayah. */
@Composable
private fun SuraTab(index: QuranIndex, last: Int, onSearch: () -> Unit, onOpen: (Int) -> Unit) {
    var ask by remember { mutableStateOf(false) }
    val now = if (last >= 0) index.suraOf(last) else null
    if (ask && now != null) WhereSheet(index, now, last, { ask = false }, onOpen)
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "search") { SearchEntry(onSearch) }
        items(index.suras, key = { it.index }) { s ->
            if (s == now) SuraNow(s, index.ayaOf(last)) { if (last == s.start) onOpen(last) else ask = true }
            else ListRow(localNumber(s.index), suraName(s), suraDetails(s), arabicName(s), line = s.index != index.suras.size && s.index + 1 != now?.index) { onOpen(s.start) }
        }
    }
}

@Composable
private fun SuraNow(s: SuraInfo, aya: Int, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).clip(shape).background(c.surfaceContainerLow).border(2.dp, c.primary, shape)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 68.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        StarNumber(localNumber(s.index))
        Column(Modifier.weight(1f)) {
            Text(suraName(s), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug())
            Text(stringResource(R.string.quran_you_are_at, localNumber(aya), localNumber(s.ayas)), style = MaterialTheme.typography.bodySmall.snug())
        }
        if (!isArabicUi()) ArabicName(s.name, 27.sp, Modifier.widthIn(max = 130.dp))
    }
}

@Composable
internal fun SuraList(index: QuranIndex, onOpen: (Int) -> Unit) = LazyColumn {
    items(index.suras, key = { it.index }) { s -> ListRow(localNumber(s.index), suraName(s), suraDetails(s), arabicName(s)) { onOpen(s.start) } }
}

@Composable
internal fun JuzList(data: QuranData, onOpen: (Int) -> Unit) = LazyColumn {
    items((1..data.index.juzCount).toList(), key = { it }) { j ->
        val start = data.index.juzStart(j)
        ListRow(
            number = localNumber(j),
            title = stringResource(R.string.quran_juz_n, localNumber(j)),
            subtitle = place(data.index, start) + ", " + stringResource(R.string.quran_page_n, localNumber(data.index.pageOf(start))),
            arabic = arabicName(data.index.suraOf(start)),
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
                title = ayahName(data.index, Passage(i, i)),
                subtitle = ayahPlace(data.index, Passage(i, i)),
                arabic = arabicName(data.index.suraOf(i)),
                onClick = { onOpen(i) },
            )
        }
    }
}

/** "Al-Kahf 60", or only the name where no ayah is known. */
@Composable
internal fun place(index: QuranIndex, i: Int): String {
    val s = index.suraOf(i)
    return suraName(s) + " " + localNumber(index.ayaOf(i))
}

/** One row of the Quran pages: a number in a star, a name, a quieter line, and the Arabic name at the end. */
@Composable
internal fun ListRow(number: String, title: String, subtitle: String?, arabic: String, line: Boolean = true, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 64.dp).padding(horizontal = Space.edge, vertical = 10.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        StarNumber(number)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowName.snug())
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (arabic.isNotEmpty() && veryLarge()) ArabicName(arabic, 24.sp)
        }
        if (arabic.isNotEmpty() && !veryLarge()) ArabicName(arabic, 24.sp, Modifier.widthIn(max = 120.dp))
        trailing?.invoke()
    }
    if (line) RowLine()
}
