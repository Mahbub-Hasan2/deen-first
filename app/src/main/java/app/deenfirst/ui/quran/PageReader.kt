// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.ayahMarker
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.ReaderSettings
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Pause marks stand high above the letters. With less room they would touch the line above and look like its dots. */
internal const val QURAN_LINE_HEIGHT = 2.5f

/** Seconds a page stays open before it counts as read. */
private const val PAGE_SECONDS = 15
private const val IDLE_LIMIT_MS = 5 * 60_000L

/** One Mushaf page at a time, turned as in a printed Quran: the next page is on the left. */
@Composable
fun PageReader(data: QuranData, settings: ReaderSettings, goals: GoalRepository, start: Int, onPosition: (Int) -> Unit, onToggleBookmark: (Int) -> Unit) {
    val index = data.index
    val pager = rememberPagerState(initialPage = index.pageOf(start) - 1) { index.pageCount }
    val report by rememberUpdatedState(onPosition)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            // The exact ayah is kept while its own page is still open.
            if (index.pageOf(start) != page + 1) report(index.pageStart(page + 1)) else report(start)
        }
    }
    val scrolls = remember { HashMap<Int, androidx.compose.foundation.ScrollState>() }
    PageTracker(pager, scrolls, data, goals)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { p ->
            val scroll = rememberScrollState()
            scrolls[p] = scroll
            val first = index.pageStart(p + 1)
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp)) {
                index.pageRange(p + 1).groupBy { index.suraOf(it).index }.forEach { (sura, ayahs) ->
                    if (index.ayaOf(ayahs.first()) == 1) {
                        val outer = if (isRtlUi()) LayoutDirection.Rtl else LayoutDirection.Ltr
                        CompositionLocalProvider(LocalLayoutDirection provides outer) { SuraHeader(data, sura) }
                    }
                    Text(
                        ayahs.joinToString(" ") { data.arabic[it] + " " + ayahMarker(index.ayaOf(it)) },
                        Modifier.fillMaxWidth(),
                        fontFamily = QuranFont,
                        fontSize = settings.arabicSizeSp.sp,
                        lineHeight = (settings.arabicSizeSp * QURAN_LINE_HEIGHT).sp,
                        textAlign = TextAlign.Justify,
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.quran_page_n, localNumber(p + 1)), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    val marked = first in settings.bookmarks
                    IconButton(onClick = { onToggleBookmark(first) }) {
                        Icon(
                            painterResource(if (marked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border),
                            contentDescription = stringResource(if (marked) R.string.reader_bookmark_remove else R.string.reader_bookmark_add),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun isRtlUi(): Boolean =
    androidx.compose.ui.platform.LocalConfiguration.current.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL

/** Counts a page once it was open for a while and its end was in view; minutes as in the ayah view (C47). */
@Composable
private fun PageTracker(pager: PagerState, scrolls: Map<Int, androidx.compose.foundation.ScrollState>, data: QuranData, goals: GoalRepository) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(pager) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val counted = HashSet<Int>()
            var page = -1
            var scrolled = 0
            var open = 0
            var seconds = 0
            var touched = System.currentTimeMillis()
            try {
                while (true) {
                    delay(1_000)
                    val now = pager.settledPage
                    val scroll = scrolls[now]
                    if (now != page || scroll?.value != scrolled) {
                        if (now != page) open = 0
                        page = now
                        scrolled = scroll?.value ?: 0
                        touched = System.currentTimeMillis()
                    }
                    open++
                    if (System.currentTimeMillis() - touched <= IDLE_LIMIT_MS) seconds++
                    if (open >= PAGE_SECONDS && scroll?.canScrollForward == false && counted.add(page)) {
                        goals.markAyahsRead(data.index.pageRange(page + 1).toList())
                    }
                    if (seconds >= 5) { goals.addReadingSeconds(seconds); seconds = 0 }
                }
            } finally {
                withContext(NonCancellable) { goals.addReadingSeconds(seconds) }
            }
        }
    }
}
