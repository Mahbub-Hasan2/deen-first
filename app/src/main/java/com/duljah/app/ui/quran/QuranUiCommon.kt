// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.quran

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.duljah.app.R
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranRepository
import com.duljah.app.content.ayahMarker
import com.duljah.app.content.drawn
import java.text.NumberFormat
import java.util.Locale

/** The hand of the printed Madinah Mushaf, from DigitalKhatt Old Madina (SIL OFL 1.1), for all Quranic Arabic text. */
val QuranFont = FontFamily(Font(R.font.quran_madina))

/** Ayahs in one flowing text, each with its marker in the colour of the signs. */
@Composable
internal fun quranText(ayahs: List<Pair<String, Int>>): AnnotatedString {
    val ink = MaterialTheme.colorScheme.primary
    return remember(ayahs, ink) {
        buildAnnotatedString {
            ayahs.forEachIndexed { i, (text, aya) ->
                if (i > 0) append(' ')
                append(drawn(text))
                // The marker never starts a line of its own.
                append('\u00A0')
                withStyle(SpanStyle(color = ink)) { append(ayahMarker(aya)) }
            }
        }
    }
}

/** True when the app UI is in Arabic: show Arabic sura names instead of transliterations. */
@Composable
fun isArabicUi(): Boolean = LocalConfiguration.current.locales[0].language == "ar"

/** What stands between two parts of a line. Arabic has a comma of its own. */
@Composable
internal fun comma(): String = commaIn(LocalConfiguration.current.locales[0])

internal fun commaIn(locale: Locale): String = if (locale.language == "ar") "، " else ", "

/** Numbers in the UI language's own digits (e.g. Bengali ১২৩). */
@Composable
fun localNumber(n: Int): String = numberIn(LocalConfiguration.current.locales[0], n)

fun numberIn(locale: Locale, n: Int): String = NumberFormat.getIntegerInstance(locale).apply { isGroupingUsed = false }.format(n)

sealed interface LoadState {
    data object Loading : LoadState
    data class Ready(val data: QuranData) : LoadState
    data object Failed : LoadState
}

@Composable
fun rememberQuran(repo: QuranRepository): LoadState {
    val state by produceState<LoadState>(LoadState.Loading, repo) {
        value = try { LoadState.Ready(repo.load()) } catch (_: Exception) { LoadState.Failed }
    }
    return state
}

/** Shows loading / integrity-error states, or the content once the Quran is ready. */
@Composable
fun WithQuran(state: LoadState, content: @Composable (QuranData) -> Unit) {
    when (state) {
        is LoadState.Ready -> content(state.data)
        LoadState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
            Text(stringResource(R.string.quran_loading), Modifier.padding(top = 72.dp))
        }
        LoadState.Failed -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.quran_error), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
