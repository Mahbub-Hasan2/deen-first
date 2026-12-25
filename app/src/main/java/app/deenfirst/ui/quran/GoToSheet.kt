// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Tabs
import app.deenfirst.ui.digits
import app.deenfirst.ui.theme.Space
import kotlin.math.roundToInt

/** Any place of the Quran in a few taps: by page, sura, juz or bookmark. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoToSheet(data: QuranData, bookmarks: Set<Int>, position: Int, onDismiss: () -> Unit, onGo: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val go = { i: Int -> onDismiss(); onGo(i) }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Tabs(listOf(R.string.reader_tab_page, R.string.quran_tab_suras, R.string.quran_tab_juz, R.string.quran_tab_bookmarks), tab) { tab = it }
        Column(if (tab == 0) Modifier else Modifier.fillMaxHeight(0.8f)) {
            when (tab) {
                0 -> PageChoice(data, data.index.pageOf(position)) { go(data.index.pageStart(it)) }
                1 -> SuraList(data.index, onOpen = go)
                2 -> JuzList(data, go)
                else -> BookmarkList(data, bookmarks, go)
            }
        }
    }
}

@Composable
private fun PageChoice(data: QuranData, open: Int, onGo: (Int) -> Unit) {
    val index = data.index
    var page by rememberSaveable { mutableIntStateOf(open) }
    var typed by rememberSaveable { mutableStateOf("") }
    val sura = index.suraOf(index.pageStart(page))
    Column(Modifier.fillMaxWidth().padding(Space.inside), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Text(if (isArabicUi()) sura.name else sura.transliteratedName, style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.quran_juz_n, localNumber(index.juzOf(index.pageStart(page)))) + ", " + pageSummary(index, page),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        // The first page is on the right, as in the book.
        val label = stringResource(R.string.reader_tab_page)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Slider(
                page.toFloat(), { page = it.roundToInt(); typed = "" }, Modifier.semantics { contentDescription = label },
                valueRange = 1f..index.pageCount.toFloat(),
            )
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            OutlinedTextField(
                typed,
                { t -> typed = digits(t).take(3); typed.toIntOrNull()?.takeIf { it in 1..index.pageCount }?.let { page = it } },
                Modifier.width(120.dp), singleLine = true, label = { Text(localNumber(1) + " – " + localNumber(index.pageCount)) },
                isError = typed.isNotEmpty() && typed.toInt() !in 1..index.pageCount,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { onGo(page) }),
            )
            MainButton(stringResource(R.string.reader_go_page, localNumber(page)), { onGo(page) }, Modifier.weight(1f))
        }
    }
}
