// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.content.QuranRepository
import app.deenfirst.content.drawn
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.ui.components.EmptyState
import app.deenfirst.ui.components.Tabs
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight

@Composable
fun QuranHomeScreen(repo: QuranRepository, prefs: ReaderPrefs, onOpen: (Int) -> Unit) {
    val state = rememberQuran(repo)
    val settings by prefs.settings.collectAsStateWithLifecycle(initialValue = ReaderSettings())
    WithQuran(state) { data -> QuranHome(data, settings, onOpen) }
}

@Composable
private fun QuranHome(data: QuranData, settings: ReaderSettings, onOpen: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val index = data.index
    Column(Modifier.fillMaxSize()) {
        val last = settings.lastIndex
        ContinuePanel(index, last) { onOpen(if (last >= 0) last else 0) }
        Tabs(listOf(R.string.quran_tab_suras, R.string.quran_tab_juz, R.string.quran_tab_bookmarks), tab) { tab = it }
        when (tab) {
            0 -> SuraList(index, onOpen)
            1 -> JuzList(data, onOpen)
            else -> BookmarkList(data, settings.bookmarks, onOpen)
        }
    }
}

@Composable
internal fun SuraList(index: QuranIndex, onOpen: (Int) -> Unit) = LazyColumn {
    items(index.suras, key = { it.index }) { s ->
        val ar = isArabicUi()
        ListRow(
            number = localNumber(s.index),
            title = if (ar) s.name else s.transliteratedName,
            subtitle = (if (ar) "" else s.englishName + ", ") + stringResource(R.string.quran_sura_ayahs, localNumber(s.ayas)) +
                ", " + stringResource(if (s.type == "Meccan") R.string.quran_meccan else R.string.quran_medinan),
            arabic = if (ar) "" else s.name,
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
    return (if (isArabicUi()) s.name else s.transliteratedName) + " " + localNumber(index.ayaOf(i))
}

/** The first words of an ayah, never cut inside a word. */
private fun opening(data: QuranData, i: Int): String {
    val text = splitBasmala(data.index.suraOf(i).index, data.index.ayaOf(i), data.arabic[i]).second
    val end = text.indexOf(' ', 16).takeIf { it >= 0 } ?: return drawn(text)
    return drawn(text.substring(0, end)) + " …"
}

/** Back to where the reading stopped, in one tap. */
@Composable
private fun ContinuePanel(index: QuranIndex, last: Int, onOpen: () -> Unit) {
    Surface(onClick = onOpen, Modifier.fillMaxWidth().padding(horizontal = Space.edge).padding(top = 4.dp, bottom = 12.dp), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
        Row(Modifier.padding(horizontal = Space.inside, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), tight()) {
                if (last >= 0) {
                    val sura = index.suraOf(last)
                    Text(stringResource(R.string.quran_continue), style = MaterialTheme.typography.bodyMedium)
                    Text(if (isArabicUi()) sura.name else sura.transliteratedName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        listOf(
                            stringResource(R.string.quran_ayah_n, localNumber(index.ayaOf(last))),
                            stringResource(R.string.quran_page_n, localNumber(index.pageOf(last))),
                            stringResource(R.string.quran_juz_n, localNumber(index.juzOf(last))),
                        ).joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else Text(stringResource(R.string.quran_start), style = MaterialTheme.typography.titleLarge)
            }
            Icon(painterResource(R.drawable.ic_quran_fill), null, Modifier.padding(start = 12.dp).size(32.dp), tint = Palette.Mint)
        }
    }
}

@Composable
private fun ListRow(number: String, title: String, subtitle: String, arabic: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 68.dp).padding(horizontal = Space.edge, vertical = 8.dp),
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
    }
    HorizontalDivider(Modifier.padding(start = 60.dp), color = MaterialTheme.colorScheme.outlineVariant)
}
