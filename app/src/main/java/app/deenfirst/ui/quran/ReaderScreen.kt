// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranRepository
import app.deenfirst.content.Translation
import app.deenfirst.content.ayahMarker
import app.deenfirst.data.GoalRepository
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.ReaderTheme
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.BackButton
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.screens.SectionTitle
import app.deenfirst.ui.theme.ReaderColors
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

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
fun ReaderScreen(repo: QuranRepository, prefs: ReaderPrefs, goals: GoalRepository, startIndex: Int, onBack: () -> Unit) {
    val state = rememberQuran(repo)
    WithQuran(state) { data -> Reader(data, prefs, goals, startIndex, onBack) }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
private fun Reader(data: QuranData, prefs: ReaderPrefs, goals: GoalRepository, startIndex: Int, onBack: () -> Unit) {
    val loaded by prefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = loaded ?: return
    val scope = rememberCoroutineScope()
    /** The ayah being read, shared by both views, so that switching between them keeps the place. */
    var position by rememberSaveable { mutableIntStateOf(startIndex.coerceIn(0, data.index.total - 1)) }
    var showSettings by remember { mutableStateOf(false) }
    /** Only the page, without anything around it. A tap brings the menu back. */
    var full by rememberSaveable { mutableStateOf(false) }
    val onlyPage = full && settings.pageView
    BackHandler(onlyPage) { full = false }
    val toggleBookmark = { i: Int -> scope.launch { prefs.toggleBookmark(i) }; Unit }
    LaunchedEffect(Unit) {
        snapshotFlow { position }.distinctUntilChanged().debounce(800).collect { prefs.setLastIndex(it) }
    }

    ReaderColors(settings.theme) {
        Scaffold(
            topBar = {
                val s = data.index.suraOf(position)
                if (!onlyPage) TopAppBar(
                    title = {
                        Column(verticalArrangement = tight()) {
                            Text(if (isArabicUi()) s.name else s.transliteratedName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.quran_page_n, localNumber(data.index.pageOf(position))) + ", " +
                                    stringResource(R.string.quran_juz_n, localNumber(data.index.juzOf(position))),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = { BackButton(onBack) },
                    actions = {
                        IconAction(R.drawable.ic_text_size, stringResource(R.string.reader_settings), { showSettings = !showSettings }, tint = if (showSettings) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                    },
                )
            },
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize()) {
                if (!onlyPage) SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().align(Alignment.CenterHorizontally).padding(horizontal = Space.edge, vertical = 4.dp)) {
                    listOf(false to R.string.reader_with_translation, true to R.string.reader_only_quran).forEachIndexed { i, (page, name) ->
                        SegmentedButton(
                            selected = settings.pageView == page,
                            onClick = { scope.launch { prefs.setPageView(page) } },
                            shape = SegmentedButtonDefaults.itemShape(i, 2),
                            border = SegmentedButtonDefaults.borderStroke(MaterialTheme.colorScheme.outlineVariant),
                        ) { Text(stringResource(name)) }
                    }
                }
                AnimatedVisibility(showSettings && !onlyPage) { ReaderSettingsPanel(settings, prefs, scope) }
                if (settings.pageView) PageReader(data, settings, goals, position, onPosition = { position = it }, onToggleBookmark = toggleBookmark, onlyPage = onlyPage) { full = !full }
                else AyahReader(data, settings, goals, position, onPosition = { position = it }, onToggleBookmark = toggleBookmark)
            }
        }
    }
}

/** Ayah by ayah, with translations. */
@Composable
private fun AyahReader(data: QuranData, settings: ReaderSettings, goals: GoalRepository, start: Int, onPosition: (Int) -> Unit, onToggleBookmark: (Int) -> Unit) {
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
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        items(model.rows.size, key = { pos -> when (val r = model.rows[pos]) { is Row.SuraHeader -> "s${r.sura}"; is Row.Ayah -> "a${r.index}" } }) { pos ->
            when (val r = model.rows[pos]) {
                is Row.SuraHeader -> SuraHeader(data, r.sura)
                is Row.Ayah -> AyahItem(
                    data = data,
                    index = r.index,
                    settings = settings,
                    bookmarked = r.index in settings.bookmarks,
                    onToggleBookmark = { onToggleBookmark(r.index) },
                )
            }
        }
    }
}

@Composable
internal fun ReaderSettingsPanel(settings: ReaderSettings, prefs: ReaderPrefs, scope: kotlinx.coroutines.CoroutineScope) {
    Group(modifier = Modifier.padding(horizontal = Space.edge, vertical = 8.dp)) {
        if (settings.pageView) {
            SwitchRow(stringResource(R.string.reader_large_page), settings.largePage) { scope.launch { prefs.setLargePage(it) } }
        }
        if (!settings.pageView || settings.largePage) {
            SectionTitle(stringResource(R.string.reader_arabic_size))
            Slider(
                value = settings.arabicSizeSp,
                onValueChange = { v -> scope.launch { prefs.setArabicSize(v) } },
                valueRange = ReaderSettings.MIN_ARABIC_SP..ReaderSettings.MAX_ARABIC_SP,
                modifier = Modifier.padding(horizontal = Space.inside),
            )
        }
        if (settings.pageView) {
            Note(stringResource(R.string.reader_page_note))
        } else {
            SwitchRow(stringResource(R.string.reader_show_bn), settings.showBengali) { scope.launch { prefs.setShowBengali(it) } }
            SwitchRow(stringResource(R.string.reader_show_en), settings.showEnglish) { scope.launch { prefs.setShowEnglish(it) } }
        }
        SectionTitle(stringResource(R.string.reader_theme))
        FlowRow(Modifier.padding(horizontal = Space.inside), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ReaderTheme.APP to R.string.reader_theme_app, ReaderTheme.SEPIA to R.string.reader_theme_sepia, ReaderTheme.NIGHT to R.string.reader_theme_night)
                .forEach { (t, name) ->
                    FilterChip(selected = settings.theme == t, onClick = { scope.launch { prefs.setTheme(t) } }, label = { Text(stringResource(name)) })
                }
        }
    }
}

@Composable
internal fun SuraHeader(data: QuranData, sura: Int) {
    val s = data.index.suras[sura - 1]
    Surface(Modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = 12.dp), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(s.name, fontFamily = QuranFont, fontSize = 30.sp)
            Text("${localNumber(s.index)}. ${s.transliteratedName}, ${s.englishName}", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.quran_sura_ayahs, localNumber(s.ayas)) + ", " +
                    stringResource(if (s.type == "Meccan") R.string.quran_meccan else R.string.quran_medinan),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun AyahItem(
    data: QuranData,
    index: Int,
    settings: ReaderSettings,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit,
) {
    val q = data.index
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (q.isPageStart(index) && index != 0) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                Text(
                    pageSummary(q, q.pageOf(index)), Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                )
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${localNumber(q.suraOf(index).index)}:${localNumber(q.ayaOf(index))}",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    painterResource(if (bookmarked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border),
                    contentDescription = stringResource(if (bookmarked) R.string.reader_bookmark_remove else R.string.reader_bookmark_add),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        // The Quran is always right-to-left, whatever the app language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                data.arabic[index] + " " + ayahMarker(q.ayaOf(index)),
                Modifier.fillMaxWidth(),
                fontFamily = QuranFont,
                fontSize = settings.arabicSizeSp.sp,
                lineHeight = (settings.arabicSizeSp * QURAN_LINE_HEIGHT).sp,
                textAlign = TextAlign.Start,
            )
        }
        // Bengali and English are left-to-right even when the app itself is in Arabic.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            if (settings.showBengali) {
                Text(data.translations.getValue(Translation.BN_BENGALI)[index], Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
            }
            if (settings.showEnglish) {
                Text(data.translations.getValue(Translation.EN_SAHIH)[index], Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = MaterialTheme.colorScheme.outlineVariant)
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
