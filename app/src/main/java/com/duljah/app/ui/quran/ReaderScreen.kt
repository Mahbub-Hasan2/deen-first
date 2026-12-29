// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.quran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.duljah.app.R
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.QuranRepository
import com.duljah.app.content.Translation
import com.duljah.app.content.drawn
import com.duljah.app.content.splitBasmala
import com.duljah.app.data.GoalRepository
import com.duljah.app.data.QuranLibrary
import com.duljah.app.data.ReaderPrefs
import com.duljah.app.data.ReaderSettings
import com.duljah.app.data.Shelf
import com.duljah.app.domain.OpenClock
import com.duljah.app.domain.OpenHistory
import com.duljah.app.domain.Passage
import com.duljah.app.ui.components.BackButton
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.Tabs
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.theme.ReaderColors
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A row of the continuous reader: a sura header or one ayah. */
private sealed interface Row {
    data class SuraHeader(val sura: Int) : Row
    data class Ayah(val index: Int) : Row
}

private class ReaderRows(data: QuranData) {
    val rows: List<Row>
    /** Row position of each global ayah index. */
    val rowOfAyah: IntArray

    init {
        val out = ArrayList<Row>(data.index.total + data.index.suras.size)
        val pos = IntArray(data.index.total)
        for (s in data.index.suras) {
            out += Row.SuraHeader(s.index)
            for (a in 0 until s.ayas) {
                pos[s.start + a] = out.size
                out += Row.Ayah(s.start + a)
            }
        }
        rows = out
        rowOfAyah = pos
    }
}

@Composable
fun ReaderScreen(repo: QuranRepository, prefs: ReaderPrefs, library: QuranLibrary, goals: GoalRepository, start: Opening, onBack: () -> Unit) {
    val state = rememberQuran(repo)
    WithQuran(state) { data -> Reader(data, prefs, library, goals, start, onBack) }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
private fun Reader(data: QuranData, prefs: ReaderPrefs, library: QuranLibrary, goals: GoalRepository, start: Opening, onBack: () -> Unit) {
    val loaded by prefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = loaded ?: return
    val scope = rememberCoroutineScope()
    /** The ayah being read, shared by all views, so that switching between them keeps the place. */
    var position by rememberSaveable { mutableIntStateOf(start.index.coerceIn(0, data.index.total - 1)) }
    /** Goes up with every jump, so that the open view begins anew at [position]. */
    var jumps by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showGoTo by remember { mutableStateOf(false) }
    /** Only the page, without anything around it. A tap brings the menu back. */
    var full by rememberSaveable { mutableStateOf(false) }
    val onlyPage = full && settings.pageView
    BackHandler(onlyPage) { full = false }
    val toggleBookmark = { i: Int -> scope.launch { prefs.toggleBookmark(i) }; Unit }
    LaunchedEffect(Unit) {
        try {
            snapshotFlow { position }.distinctUntilChanged().debounce(800).collect { library.setPosition(data.index, it, start.side) }
        } finally {
            // Leaving right after a page was turned must not lose that page.
            withContext(NonCancellable) { library.setPosition(data.index, position, start.side) }
        }
    }
    OpenRecorder({ data.index.suraOf(position).index }, start.index.takeIf { start.ayah && it in 0 until data.index.total }, data.index, library)
    val shelf by library.shelf.collectAsStateWithLifecycle(Shelf())
    var chosen by remember { mutableStateOf<Int?>(null) }
    var showPageAyahs by remember { mutableStateOf(false) }
    // With translations the bar makes room while reading on, and comes back with the first move upwards.
    val bar = TopAppBarDefaults.enterAlwaysScrollBehavior(canScroll = { !settings.pageView })
    LaunchedEffect(settings.pageView, jumps) { bar.state.heightOffset = 0f }

    ReaderColors(settings.theme) {
        Scaffold(
            Modifier.nestedScroll(bar.nestedScrollConnection),
            topBar = {
                if (!onlyPage) TopAppBar(
                    title = { PlaceTitle(data, position) { showGoTo = true } },
                    navigationIcon = { BackButton(onBack) },
                    actions = {
                        // Every ayah of the open page, with its bookmark and all that can be done with it.
                        val any = data.index.pageRange(data.index.pageOf(position)).any { it in settings.bookmarks }
                        IconAction(
                            if (any) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border, stringResource(R.string.library_page_ayahs), { showPageAyahs = true },
                            tint = if (any) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        IconAction(R.drawable.ic_text_size, stringResource(R.string.reader_settings), { showSettings = true }, tint = MaterialTheme.colorScheme.onSurface)
                    },
                    scrollBehavior = bar,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface, scrolledContainerColor = MaterialTheme.colorScheme.surface),
                )
            },
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                // The printed page needs the height; there the choice stands in the settings.
                if (!settings.pageView) ViewSwitch(false) { scope.launch { prefs.setPageView(it) } }
                key(jumps) {
                    if (settings.pageView) PageReader(data, settings, goals, position, { position = it }, onlyPage, { full = !full }) { showGoTo = true }
                    else AyahReader(data, settings, goals, position, onPosition = { position = it }, onMore = { chosen = it })
                }
            }
        }
        if (showSettings) ReaderSettingsSheet(settings, prefs, scope) { showSettings = false }
        if (showPageAyahs) PageAyahs(data, settings, data.index.pageOf(position), { showPageAyahs = false }, toggleBookmark) { chosen = it }
        chosen?.let { i -> LibraryAyahSheet(data, settings, shelf, library, Passage(i, i), { chosen = null }, onOpen = null) }
        if (showGoTo) GoToSheet(data, settings.bookmarks, position, { showGoTo = false }) { position = it; jumps++ }
    }
}

/** Where the reading is; a tap leads to any other place. */
@Composable
private fun PlaceTitle(data: QuranData, position: Int, onClick: () -> Unit) {
    val s = data.index.suraOf(position)
    Row(
        Modifier.padding(end = 8.dp).outset(10.dp).clip(RoundedCornerShape(4.dp)).clickable(onClickLabel = stringResource(R.string.reader_go_to), role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Room for the signs above and below the letters, which the bar would cut off; so would rounder corners.
        Column(Modifier.padding(vertical = 4.dp)) {
            Text(suraName(s), style = MaterialTheme.typography.section.snug())
            Text(
                stringResource(R.string.quran_page_n, localNumber(data.index.pageOf(position))) + comma() +
                    stringResource(R.string.quran_juz_n, localNumber(data.index.juzOf(position))),
                style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** With translation, or only the Quran. */
@Composable
internal fun ViewSwitch(pageView: Boolean, onSelect: (Boolean) -> Unit) =
    Tabs(listOf(R.string.reader_with_translation, R.string.reader_only_quran), if (pageView) 1 else 0, ground = MaterialTheme.colorScheme.secondaryContainer) { onSelect(it == 1) }

/**
 * Writes down which suras stayed open for a while, and the ayah that was asked for. Only while the reader is in front,
 * and separate from what counts as reading.
 */
@Composable
private fun OpenRecorder(sura: () -> Int, ayah: Int?, index: QuranIndex, library: QuranLibrary) {
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        val clock = OpenClock()
        var seconds = 0
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                kotlinx.coroutines.delay(1000)
                val now = sura()
                if (clock.second(now)) library.addOpened(now, null)
                if (ayah != null && index.suraOf(ayah).index == now && ++seconds == OpenHistory.SECONDS) library.addOpened(now, ayah)
            }
        }
    }
}

/** The ayahs of the open page, each with its bookmark, for the view that shows only the page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageAyahs(data: QuranData, settings: ReaderSettings, page: Int, onDismiss: () -> Unit, onToggle: (Int) -> Unit, onChoose: (Int) -> Unit) {
    DetailSheet(onDismiss) {
        SheetTitle(stringResource(R.string.library_page_ayahs))
        LazyColumn {
            items(data.index.pageRange(page).toList(), key = { it }) { i ->
                ListRow(
                    localNumber(data.index.ayaOf(i)), ayahName(data.index, Passage(i, i)), ayahPlace(data.index, Passage(i, i)), arabicName(data.index.suraOf(i)),
                    trailing = { Bookmark(i in settings.bookmarks) { onToggle(i) } },
                ) { onDismiss(); onChoose(i) }
            }
        }
    }
}

@Composable
internal fun Bookmark(on: Boolean, onClick: () -> Unit) {
    val touch = LocalHapticFeedback.current
    IconAction(
        if (on) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border,
        stringResource(if (on) R.string.reader_bookmark_remove else R.string.reader_bookmark_add),
        { touch.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn); onClick() },
        tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Ayah by ayah, with translations. */
@Composable
private fun AyahReader(data: QuranData, settings: ReaderSettings, goals: GoalRepository, start: Int, onPosition: (Int) -> Unit, onMore: (Int) -> Unit) {
    val model = remember(data) { ReaderRows(data) }
    val listState = rememberSaveable(saver = LazyListState.Saver) {
        val row = model.rowOfAyah[start]
        // Opening a sura at its first ayah shows its header card too.
        LazyListState(firstVisibleItemIndex = if (data.index.ayaOf(start) == 1) row - 1 else row)
    }
    val report by rememberUpdatedState(onPosition)
    // The ayah at the top of the screen = current reading position.
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { first ->
            when (val r = model.rows.getOrNull(first)) {
                is Row.Ayah -> report(r.index)
                is Row.SuraHeader -> report(data.index.suras[r.sura - 1].start)
                null -> Unit
            }
        }
    }
    ReadingTracker(listState, model.rows, goals)
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        items(model.rows.size, key = { pos -> when (val r = model.rows[pos]) { is Row.SuraHeader -> "s${r.sura}"; is Row.Ayah -> "a${r.index}" } }) { pos ->
            when (val r = model.rows[pos]) {
                is Row.SuraHeader -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val start = data.index.suras[r.sura - 1].start
                    if (start != 0 && data.index.isPageStart(start)) Box(Modifier.widthIn(max = Space.maxWidth).padding(horizontal = 20.dp)) { PageLine(data.index, start) }
                    SuraHeader(data, r.sura, settings)
                }
                is Row.Ayah -> AyahItem(
                    data = data,
                    index = r.index,
                    settings = settings,
                    bookmarked = r.index in settings.bookmarks,
                    onMore = { onMore(r.index) },
                )
            }
        }
        // Room below the last ayah, so that a short sura at the end of the Quran can stand at the top like any other.
        item(key = "end") { Spacer(Modifier.fillParentMaxHeight(0.9f)) }
    }
}

/** The name of a sura as the Mushaf writes it, with its kind and length, and the basmala on a line of its own. */
@Composable
internal fun SuraHeader(data: QuranData, sura: Int, settings: ReaderSettings) {
    val s = data.index.suras[sura - 1]
    val c = MaterialTheme.colorScheme
    val name = suraName(s)
    Column(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.edge).padding(top = 12.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().background(c.secondaryContainer, RoundedCornerShape(22.dp)).padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicName(s.name, 38.sp, Modifier.semantics { heading(); contentDescription = name }, c.primary)
            Text(suraDetails(s), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSecondaryContainer, textAlign = TextAlign.Center)
        }
        val basmala = remember(data, sura) { splitBasmala(sura, 1, data.arabic[s.start]).first }
        if (basmala != null) {
            Text(
                drawn(basmala), Modifier.padding(top = 4.dp), fontFamily = QuranFont, fontSize = (settings.arabicSizeSp * 0.9f).sp,
                lineHeight = (settings.arabicSizeSp * 2f).sp, textAlign = TextAlign.Center,
            )
        }
    }
}

/** Where a page of the printed book begins. */
@Composable
private fun PageLine(q: QuranIndex, index: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            pageSummary(q, q.pageOf(index)), Modifier.padding(horizontal = 12.dp),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AyahItem(
    data: QuranData,
    index: Int,
    settings: ReaderSettings,
    bookmarked: Boolean,
    onMore: () -> Unit,
) {
    val q = data.index
    val sura = q.suraOf(index)
    val aya = q.ayaOf(index)
    Column(
        Modifier.widthIn(max = Space.maxWidth).fillMaxWidth()
            .clickable(null, LocalIndication.current, onClickLabel = stringResource(R.string.library_more), role = Role.Button, onClick = onMore).padding(horizontal = Space.edge),
    ) {
        // Where a sura begins a page, the line stands above its name.
        if (aya > 1 && q.isPageStart(index)) PageLine(q, index)
        val text = remember(data, index) { listOf(splitBasmala(sura.index, aya, data.arabic[index]).second to aya) }
        Box(Modifier.padding(top = 14.dp)) { QuranLines(text, settings) }
        // Bengali and English are left-to-right even when the app itself is in Arabic.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.padding(top = 4.dp, bottom = 16.dp)) {
                val size = settings.translationSizeSp
                val style = MaterialTheme.typography.bodyLarge.copy(fontSize = size.sp, lineHeight = (size * 1.6f).sp)
                Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
                    if (settings.showBengali) Text(data.translations.getValue(Translation.BN_BENGALI)[index], Modifier.fillMaxWidth(), style = style)
                    if (settings.showEnglish) {
                        Text(
                            data.translations.getValue(Translation.EN_SAHIH)[index], Modifier.fillMaxWidth(), style = style,
                            color = if (settings.showBengali) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (bookmarked) Icon(painterResource(R.drawable.ic_bookmark), stringResource(R.string.library_favorite_in), Modifier.padding(start = 12.dp, top = 2.dp).size(22.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (aya < sura.ayas) { if (!q.isPageStart(index + 1)) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
        else {
            val by = listOfNotNull(Translation.BN_BENGALI.takeIf { settings.showBengali }, Translation.EN_SAHIH.takeIf { settings.showEnglish }).map { translatorName(it) }
            if (by.isNotEmpty()) Text(
                stringResource(R.string.library_translation_by, by.joinToString(", ")), Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Counts reading honestly-but-simply (PRD 3.1, C47):
 * - an ayah counts as seen after it has been on screen (mostly visible) for 3 seconds in total;
 * - reading minutes count only while the reader is in front, the screen is on, and the user
 *   scrolled or touched within the last 5 minutes.
 * The app still cannot know whether the user truly read; this is a gentle measure, not a judgement.
 */
@Composable
private fun ReadingTracker(listState: LazyListState, rows: List<Row>, goals: GoalRepository) {
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { lastInteraction = System.currentTimeMillis() }
    }
    LaunchedEffect(listState) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            val dwell = HashMap<Int, Int>()
            val pending = HashSet<Int>()
            val done = HashSet<Int>()
            var pendingSeconds = 0
            var tick = 0
            try {
                while (true) {
                    kotlinx.coroutines.delay(1000)
                    val info = listState.layoutInfo
                    val viewport = info.viewportEndOffset - info.viewportStartOffset
                    info.visibleItemsInfo.forEach { item ->
                        val r = rows.getOrNull(item.index) as? Row.Ayah ?: return@forEach
                        val top = maxOf(item.offset, info.viewportStartOffset)
                        val bottom = minOf(item.offset + item.size, info.viewportEndOffset)
                        val visible = (bottom - top).coerceAtLeast(0)
                        if (visible >= item.size * 0.9 || visible >= viewport * 0.5) {
                            val d = (dwell[r.index] ?: 0) + 1
                            dwell[r.index] = d
                            if (d >= 3 && done.add(r.index)) pending.add(r.index)
                        }
                    }
                    if (System.currentTimeMillis() - lastInteraction <= 5 * 60_000) pendingSeconds++
                    if (++tick % 5 == 0) {
                        goals.markAyahsRead(pending.toList()); pending.clear()
                        goals.addReadingSeconds(pendingSeconds); pendingSeconds = 0
                    }
                }
            } finally {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    goals.markAyahsRead(pending.toList())
                    goals.addReadingSeconds(pendingSeconds)
                }
            }
        }
    }
}
