// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.data.LineSpacing
import app.deenfirst.data.PageTurn
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.ReaderTheme
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.theme.Space
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Over the lower part of the page: what is changed here shows at once in the text above. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsSheet(settings: ReaderSettings, prefs: ReaderPrefs, scope: CoroutineScope, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, scrimColor = Color.Black.copy(alpha = 0.12f)) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) { ReaderSettingsPanel(settings, prefs, scope) }
    }
}

/** Only what has an effect in the view that is open. */
@Composable
internal fun ReaderSettingsPanel(settings: ReaderSettings, prefs: ReaderPrefs, scope: CoroutineScope) {
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        if (settings.pageView) {
            Heading(R.string.reader_turn)
            Chips(
                listOf(
                    PageTurn.SLIDE to stringResource(R.string.reader_turn_slide), PageTurn.FOLD to stringResource(R.string.reader_turn_fold),
                    PageTurn.FADE to stringResource(R.string.reader_turn_fade), PageTurn.SCROLL to stringResource(R.string.reader_turn_scroll),
                ),
                settings.pageTurn,
            ) { scope.launch { prefs.setPageTurn(it) } }
            SwitchRow(stringResource(R.string.reader_large_page), settings.largePage) { scope.launch { prefs.setLargePage(it) } }
        }
        if (!settings.pageView || settings.largePage) {
            SizeRow(R.string.reader_arabic_size, settings.arabicSizeSp, ReaderSettings.MIN_ARABIC_SP..ReaderSettings.MAX_ARABIC_SP) { scope.launch { prefs.setArabicSize(it) } }
            Heading(R.string.reader_line_spacing)
            Chips(
                listOf(
                    LineSpacing.CLOSE to stringResource(R.string.reader_spacing_close), LineSpacing.NORMAL to stringResource(R.string.reader_spacing_normal),
                    LineSpacing.WIDE to stringResource(R.string.reader_spacing_wide),
                ),
                settings.lineSpacing,
            ) { scope.launch { prefs.setLineSpacing(it) } }
        }
        if (!settings.pageView) {
            SwitchRow(stringResource(R.string.reader_show_bn), settings.showBengali) { scope.launch { prefs.setShowBengali(it) } }
            SwitchRow(stringResource(R.string.reader_show_en), settings.showEnglish) { scope.launch { prefs.setShowEnglish(it) } }
            if (settings.showBengali || settings.showEnglish) {
                SizeRow(R.string.reader_translation_size, settings.translationSizeSp, ReaderSettings.MIN_TRANSLATION_SP..ReaderSettings.MAX_TRANSLATION_SP) { scope.launch { prefs.setTranslationSize(it) } }
            }
        }
        Heading(R.string.reader_theme)
        Chips(
            listOf(
                ReaderTheme.APP to stringResource(R.string.reader_theme_app), ReaderTheme.SEPIA to stringResource(R.string.reader_theme_sepia),
                ReaderTheme.NIGHT to stringResource(R.string.reader_theme_night),
            ),
            settings.theme,
        ) { scope.launch { prefs.setTheme(it) } }
        if (settings.pageView) Note(stringResource(R.string.reader_page_note), Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Heading(name: Int) =
    Text(stringResource(name), Modifier.padding(horizontal = Space.inside).padding(top = 12.dp, bottom = 2.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun SizeRow(name: Int, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val label = stringResource(name)
    val shown = localNumber(value.roundToInt())
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Heading(name) }
        Text(shown, Modifier.padding(horizontal = Space.inside).padding(top = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    // Whole sizes only: every step can be told apart, and none is written in between.
    Slider(
        value, { if (it.roundToInt() != value.roundToInt()) onChange(it.roundToInt().toFloat()) },
        Modifier.padding(horizontal = Space.inside).semantics { contentDescription = label; stateDescription = shown },
        valueRange = range,
    )
}
