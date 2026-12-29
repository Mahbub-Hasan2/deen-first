// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.quran

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.duljah.app.R
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.splitBasmala
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.PageTurn
import com.duljah.app.data.ReaderSettings
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.QuranGoal
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.today.unitText
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Seconds a page stays open before it counts as read. */
private const val PAGE_SECONDS = 15
private const val IDLE_LIMIT_MS = 5 * 60_000L
/** Marks above the first line reach a little higher than the line. */
private val TOP = 6.dp
private val SIDE = 14.dp
private val MAX_PAGE = 560.dp

/** What the reader needs to know about the page on show, whether pages are turned or scrolled. */
private class OpenPage(val page: () -> Int, val moved: () -> Any?, val endSeen: () -> Boolean)

/** The Mushaf page by page. [onGoTo] opens the choice of another place. */
@Composable
fun PageReader(
    data: QuranData, settings: ReaderSettings, goals: GoalRepository, start: Int, onPosition: (Int) -> Unit,
    onlyPage: Boolean, onTap: () -> Unit, onGoTo: () -> Unit,
) {
    val index = data.index
    val report by rememberUpdatedState(onPosition)
    val from by rememberUpdatedState(start)
    // The exact ayah is kept while its own page is still open.
    val onPage = { page: Int -> report(if (index.pageOf(from) == page) from else index.pageStart(page)) }
    val still = lessMotion()
    if (settings.pageTurn == PageTurn.SCROLL) ScrolledPages(data, settings, goals, start, onPage, onlyPage, onTap)
    else TurnedPages(data, settings, goals, start, if (still && settings.pageTurn == PageTurn.FOLD) PageTurn.FADE else settings.pageTurn, still, onPage, onlyPage, onTap, onGoTo)
}

/** One page at a time, turned as in a printed Quran: the next page is on the left. */
@Composable
private fun TurnedPages(
    data: QuranData, settings: ReaderSettings, goals: GoalRepository, start: Int, style: PageTurn, still: Boolean,
    onPage: (Int) -> Unit, onlyPage: Boolean, onTap: () -> Unit, onGoTo: () -> Unit,
) {
    val index = data.index
    val reading = rememberReading(goals, index)
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = index.pageOf(start) - 1) { index.pageCount }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onPage(it + 1) } }
    val scrolls = remember { HashMap<Int, ScrollState>() }
    val open = remember(pager) { OpenPage({ pager.settledPage + 1 }, { scrolls[pager.settledPage]?.value }, { scrolls[pager.settledPage]?.canScrollForward == false }) }
    PageTracker(open, data, goals)
    val turn = tween<Float>(TURN_MILLIS, easing = FastOutSlowInEasing)
    // A press while a page is still turning is not saved up for later.
    fun turnTo(page: Int) {
        if (pager.isScrollInProgress || page !in 0 until index.pageCount) return
        scope.launch { if (still) pager.scrollToPage(page) else pager.animateScrollToPage(page, animationSpec = turn) }
    }
    val paper = MaterialTheme.colorScheme.surface
    val under = MaterialTheme.colorScheme.surfaceDim
    Column(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                pager, Modifier.weight(1f).fillMaxWidth(), key = { it },
                flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = turn, snapPositionalThreshold = 0.35f),
            ) { p ->
                val scroll = rememberScrollState()
                scrolls[p] = scroll
                BoxWithConstraints(Modifier.fillMaxSize().turning(style, pager, p, paper, under), contentAlignment = Alignment.TopCenter) {
                    val pageWidth = minOf(maxWidth - SIDE * 2, MAX_PAGE)
                    val pageHeight = maxHeight - TOP - if (onlyPage) RUNNING_LINE * 2 else 0.dp
                    Column(Modifier.fillMaxSize().openPage(onlyPage, onTap).verticalScroll(scroll).padding(top = TOP), horizontalAlignment = Alignment.CenterHorizontally) {
                        Page(data, settings, p + 1, pageWidth, pageHeight, running = onlyPage)
                    }
                }
            }
            if (!onlyPage) PageBar(index, pager.currentPage + 1, reading, onTurn = { turnTo(pager.currentPage + it) }, onGoTo)
        }
    }
}

/** All pages below each other, for those who would rather scroll. */
@Composable
private fun ScrolledPages(
    data: QuranData, settings: ReaderSettings, goals: GoalRepository, start: Int,
    onPage: (Int) -> Unit, onlyPage: Boolean, onTap: () -> Unit,
) {
    val index = data.index
    val list = rememberLazyListState(index.pageOf(start) - 1)
    // The page across the middle of the screen is the one being read.
    val open = remember(list) { OpenPage({ list.middlePage() + 1 }, { list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset }, { list.endInView() }) }
    LaunchedEffect(list) { snapshotFlow { list.middlePage() }.distinctUntilChanged().collect { onPage(it + 1) } }
    PageTracker(open, data, goals)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = minOf(maxWidth - SIDE * 2, MAX_PAGE)
            LazyColumn(Modifier.fillMaxSize().openPage(onlyPage, onTap), list, horizontalAlignment = Alignment.CenterHorizontally) {
                items(index.pageCount, key = { it }) { p ->
                    Column(Modifier.fillMaxWidth().padding(top = TOP), horizontalAlignment = Alignment.CenterHorizontally) { Page(data, settings, p + 1, width, null, running = true) }
                }
            }
        }
    }
}

private fun LazyListState.middlePage(): Int {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.lastOrNull { it.offset <= middle }?.index ?: firstVisibleItemIndex
}

private fun LazyListState.endInView(): Boolean {
    val page = middlePage()
    return layoutInfo.visibleItemsInfo.any { it.index == page && it.offset + it.size <= layoutInfo.viewportEndOffset }
}

@Composable
private fun Modifier.openPage(onlyPage: Boolean, onTap: () -> Unit): Modifier =
    clickable(null, null, onClickLabel = stringResource(if (onlyPage) R.string.reader_menu else R.string.reader_full), role = Role.Button, onClick = onTap)

private val RUNNING_LINE = 26.dp

/** One page. With [running] it carries its own sura, juz and number, as in print; otherwise the bars around it do. */
@Composable
private fun Page(data: QuranData, settings: ReaderSettings, page: Int, width: Dp, height: Dp?, running: Boolean) {
    val index = data.index
    val first = index.pageStart(page)
    Column(Modifier.widthIn(max = width).fillMaxWidth()) {
        if (running) {
            Row(Modifier.fillMaxWidth().heightIn(min = RUNNING_LINE), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                val s = index.suraOf(first)
                Quiet(suraName(s))
                Quiet(stringResource(R.string.quran_juz_n, localNumber(index.juzOf(first))))
            }
        }
        if (settings.largePage) LargePage(data, settings, page) else MushafPage(data, page, width, height)
        if (running) Box(Modifier.fillMaxWidth().heightIn(min = RUNNING_LINE), Alignment.Center) { Quiet(localNumber(page)) }
    }
}

@Composable
private fun Quiet(text: String) = Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Previous page on the right, next page on the left, and between them how far today's reading is. */
@Composable
private fun PageBar(index: QuranIndex, page: Int, reading: Pair<QuranGoal, GoalProgress>?, onTurn: (Int) -> Unit, onGoTo: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconAction(R.drawable.ic_forward, stringResource(R.string.reader_previous_page), { onTurn(-1) }, Modifier.rotate(180f), enabled = page > 1, tint = MaterialTheme.colorScheme.primary)
        CompositionLocalProvider(LocalLayoutDirection provides if (isRtlUi()) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.reader_go_to), role = Role.Button, onClick = onGoTo).padding(horizontal = 12.dp), Alignment.Center) {
                Text(
                    reading?.let { (goal, p) -> stringResource(R.string.reader_today, localNumber(p.done.coerceAtMost(p.target)), localNumber(p.target), unitText(goal.unit)) } ?: stringResource(R.string.quran_page_n, localNumber(page)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        }
        IconAction(R.drawable.ic_forward, stringResource(R.string.reader_next_page), { onTurn(1) }, enabled = page < index.pageCount, tint = MaterialTheme.colorScheme.primary)
    }
}

/** The page in letters of the size the user chose; it scrolls, and the lines differ from the printed ones. */
@Composable
private fun LargePage(data: QuranData, settings: ReaderSettings, page: Int) {
    val index = data.index
    val parts = remember(data, page) { index.pageRange(page).groupBy { index.suraOf(it).index }.toList() }
    parts.forEach { (sura, ayahs) ->
        val opens = index.ayaOf(ayahs.first()) == 1
        if (opens) {
            val outer = if (isRtlUi()) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides outer) { SuraHeader(data, sura, settings) }
        }
        val texts = remember(data, sura, page) { ayahs.map { splitBasmala(sura, index.ayaOf(it), data.arabic[it]).second to index.ayaOf(it) } }
        QuranLines(texts, settings, TextAlign.Justify)
    }
}

/** Quranic text in the size and line distance the user chose, always from right to left, and always all of it. */
@Composable
internal fun QuranLines(ayahs: List<Pair<String, Int>>, settings: ReaderSettings, align: TextAlign = TextAlign.Start, scale: Float = 1f) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            quranText(ayahs), Modifier.fillMaxWidth(), fontFamily = QuranFont, fontSize = (settings.arabicSizeSp * scale).sp,
            lineHeight = (settings.arabicSizeSp * scale * settings.lineSpacing.factor).sp, textAlign = align,
        )
    }
}

/** "Page 3 · 11 ayahs (2:6–2:16)": what the printed page holds. */
@Composable
internal fun pageSummary(index: QuranIndex, page: Int): String {
    val r = index.pageRange(page)
    @Composable fun at(i: Int) = "${localNumber(index.suraOf(i).index)}:${localNumber(index.ayaOf(i))}"
    val range = if (r.first == r.last) at(r.first) else "${at(r.first)} – ${at(r.last)}"
    return stringResource(R.string.quran_page_n, localNumber(page)) + " · " +
        stringResource(R.string.quran_sura_ayahs, localNumber(r.count())) + " · \u2068$range\u2069"
}

@Composable
private fun isRtlUi(): Boolean =
    androidx.compose.ui.platform.LocalConfiguration.current.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL

/** Counts a page once it was open for a while and its end was in view; minutes as in the ayah view (C47). */
@Composable
private fun PageTracker(open: OpenPage, data: QuranData, goals: GoalRepository) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(open) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val counted = HashSet<Int>()
            var page = -1
            var place: Any? = null
            var time = 0
            var seconds = 0
            var touched = System.currentTimeMillis()
            try {
                while (true) {
                    delay(1_000)
                    val now = open.page()
                    val moved = open.moved()
                    if (now != page || moved != place) {
                        if (now != page) time = 0
                        page = now
                        place = moved
                        touched = System.currentTimeMillis()
                    }
                    time++
                    if (System.currentTimeMillis() - touched <= IDLE_LIMIT_MS) seconds++
                    if (time >= PAGE_SECONDS && open.endSeen() && counted.add(page)) {
                        goals.markAyahsRead(data.index.pageRange(page).toList())
                    }
                    if (seconds >= 5) { goals.addReadingSeconds(seconds); seconds = 0 }
                }
            } finally {
                withContext(NonCancellable) { goals.addReadingSeconds(seconds) }
            }
        }
    }
}
