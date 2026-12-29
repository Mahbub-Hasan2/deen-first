// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranIndex
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.Passage
import com.duljah.app.ui.components.EmptyState
import com.duljah.app.ui.components.GreenTabs
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.StarNumber
import com.duljah.app.ui.components.veryLarge
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.cardTones
import kotlin.math.abs
import kotlinx.coroutines.launch

/** The four pages of the Quran under one green top. */
@Composable
fun QuranHomeScreen(app: DuljahApp, onSearch: () -> Unit, onSettings: () -> Unit, onHistory: () -> Unit, onProgress: () -> Unit, onOpen: (Opening) -> Unit) {
    val state = rememberQuran(app.quran)
    val settings by app.readerPrefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val shelf by app.library.shelf.collectAsStateWithLifecycle(initialValue = null)
    val opened by app.library.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val khatm by app.goals.khatm.collectAsStateWithLifecycle(initialValue = null)

    val pager = rememberPagerState { 4 }
    val lists = List(4) { rememberLazyListState() }
    val top = remember { GreenTop() }
    // Between two pages the tabs stand between the places they have on each.
    val moved = {
        val at = pager.currentPage + pager.currentPageOffsetFraction
        val from = at.toInt().coerceIn(0, 3)
        lerp(top.moved(lists[from]), top.moved(lists[(from + 1).coerceAtMost(3)]), (at - from).coerceIn(0f, 1f))
    }
    val scope = rememberCoroutineScope()
    // Beside each other it slides; further away it would only rush past pages nobody asked for.
    fun go(to: Int) { scope.launch { if (abs(to - pager.currentPage) > 1) pager.scrollToPage(to) else pager.animateScrollToPage(to) } }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        GreenFrame(
            top, lists[pager.currentPage], moved, { GreenHead(R.string.tab_quran, onSearch, onSettings) },
            { GreenTabs(listOf(R.string.quran_tab_mine, R.string.quran_tab_suras, R.string.quran_tab_juz, R.string.quran_tab_bookmarks), pager.targetPage, ::go) },
        ) {
            HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
                val list = lists[page]
                val s = settings
                val own = shelf
                val data = (state as? LoadState.Ready)?.data
                // Wait for the user's own shelf, rather than showing the suggestions for a moment.
                if (data == null || s == null || own == null) {
                    val hero = page == 0 && state != LoadState.Failed
                    GreenPage(top, list, moved, { if (hero) BookHero(null, -1, top) {} else GreenGround(top) }) {
                        item { Box(OnSheet.heightIn(min = 80.dp), Alignment.Center) { if (data == null) WithQuran(state) {} } }
                    }
                } else {
                    val index = data.index
                    val read = khatm?.ayahs.orEmpty()
                    val last = s.lastIndex.coerceAtMost(index.total - 1)
                    val plain = { i: Int -> onOpen(Opening(i)) }
                    when (page) {
                        0 -> {
                            val reading = rememberReading(app.goals, index)
                            val juz = remember(read) { KhatmMath.juzProgress(index, read) }
                            LibraryTab(data, own, opened, app.library, onOpen, onHistory, top, list, moved, { BookHero(data, last, top) { plain(last.coerceAtLeast(0)) } }) {
                                Amounts(reading, read.size, juz, onProgress)
                            }
                        }
                        1 -> SuraTab(index, last, top, list, moved, plain)
                        2 -> JuzTab(data, read, if (last >= 0) index.juzOf(last) else 1, top, list, moved, plain)
                        else -> FavoritesTab(data, s, own, app.library, top, list, moved, onOpen)
                    }
                }
            }
        }
    }
}

/** The sheet of a page is as wide as its words can be read well. */
internal val OnSheet = Modifier.widthIn(max = Space.maxWidth)

/** All suras. The one being read stands out and leads back to its ayah. */
@Composable
private fun SuraTab(index: QuranIndex, last: Int, top: GreenTop, list: LazyListState, moved: () -> Float, onOpen: (Int) -> Unit) {
    var ask by remember { mutableStateOf(false) }
    val now = if (last >= 0) index.suraOf(last) else null
    if (ask && now != null) WhereSheet(index, now, last, { ask = false }, onOpen)
    GreenPage(top, list, moved) {
        items(index.suras, key = { it.index }) { s ->
            Column(OnSheet) {
                val here = s == now
                SheetRow(
                    localNumber(s.index), suraName(s), if (here) stringResource(R.string.quran_you_are_at, localNumber(index.ayaOf(last))) else suraDetails(s), arabicName(s), here, line = s.index != index.suras.size,
                ) { if (!here) onOpen(s.start) else if (last == s.start) onOpen(last) else ask = true }
            }
        }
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
            subtitle = place(data.index, start) + comma() + stringResource(R.string.quran_page_n, localNumber(data.index.pageOf(start))),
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

/** One row on the sheet of the Quran tab. The number of the sura that is being read stands [here], on a filled field; the words say it too. */
@Composable
internal fun SheetRow(number: String, title: String, subtitle: String, arabic: String, here: Boolean = false, line: Boolean = true, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 68.dp).padding(horizontal = Space.edge, vertical = 8.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Box(
            // It grows a little with large letters, so that three digits stay inside.
            Modifier.size(40.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).background(if (here) c.primary else cardTones().card, RoundedCornerShape(14.dp)), Alignment.Center,
        ) { Text(number, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug(), color = if (here) c.onPrimary else c.primary, maxLines = 1, softWrap = false) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowName.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug())
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(), color = c.onSurfaceVariant)
            if (arabic.isNotEmpty() && veryLarge()) ArabicName(arabic, 25.sp)
        }
        if (arabic.isNotEmpty() && !veryLarge()) ArabicName(arabic, 25.sp, Modifier.widthIn(max = 120.dp))
        trailing?.invoke()
    }
    if (line) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = c.outlineVariant)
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
