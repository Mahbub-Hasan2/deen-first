// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.content.Translation
import app.deenfirst.data.LineSpacing
import app.deenfirst.data.PageTurn
import app.deenfirst.data.ReaderPrefs
import app.deenfirst.data.ReaderSettings
import app.deenfirst.data.ReaderTheme
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.Tabs
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.readerColors
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Over the lower part of the page: what is changed here shows at once in the text above. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsSheet(settings: ReaderSettings, prefs: ReaderPrefs, scope: CoroutineScope, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, scrimColor = Color.Black.copy(alpha = 0.12f),
        dragHandle = { Box(Modifier.padding(top = 12.dp, bottom = 16.dp).size(36.dp, 4.dp).background(MaterialTheme.colorScheme.outline, CircleShape)) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) { ReaderSettingsPanel(settings, prefs, scope) }
    }
}

/** Only what has an effect in the view that is open. */
@Composable
internal fun ReaderSettingsPanel(settings: ReaderSettings, prefs: ReaderPrefs, scope: CoroutineScope) {
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        SheetTitle(stringResource(R.string.reader_settings))
        if (settings.pageView) ViewSwitch(true) { scope.launch { prefs.setPageView(it) } }
        if (!settings.pageView || settings.largePage) SizeRow(R.string.reader_arabic_size, settings.arabicSizeSp, ReaderSettings.MIN_ARABIC_SP..ReaderSettings.MAX_ARABIC_SP) { scope.launch { prefs.setArabicSize(it) } }
        if (!settings.pageView && (settings.showBengali || settings.showEnglish)) {
            SizeRow(R.string.reader_translation_size, settings.translationSizeSp, ReaderSettings.MIN_TRANSLATION_SP..ReaderSettings.MAX_TRANSLATION_SP) { scope.launch { prefs.setTranslationSize(it) } }
        }
        if (!settings.pageView || settings.largePage) {
            Heading(R.string.reader_line_spacing)
            Tabs(listOf(R.string.reader_spacing_close, R.string.reader_spacing_normal, R.string.reader_spacing_wide), settings.lineSpacing.ordinal, ground = MaterialTheme.colorScheme.secondaryContainer) {
                scope.launch { prefs.setLineSpacing(LineSpacing.entries[it]) }
            }
        }
        Heading(R.string.reader_theme)
        Themes(settings.theme) { scope.launch { prefs.setTheme(it) } }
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
            Note(stringResource(R.string.reader_page_note))
        } else {
            Spacer(Modifier.height(8.dp))
            SwitchRow(stringResource(R.string.library_in_bengali), settings.showBengali, translatorName(Translation.BN_BENGALI)) { scope.launch { prefs.setShowBengali(it) } }
            RowLine()
            SwitchRow(stringResource(R.string.library_in_english), settings.showEnglish, translatorName(Translation.EN_SAHIH)) { scope.launch { prefs.setShowEnglish(it) } }
        }
    }
}

/** Each choice in its own paper and ink. The one after the app is dark while the app is. */
@Composable
private fun Themes(chosen: ReaderTheme, onSelect: (ReaderTheme) -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(Modifier.padding(horizontal = Space.inside).selectableGroup().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
        listOf(ReaderTheme.APP to R.string.reader_theme_app, ReaderTheme.SEPIA to R.string.reader_theme_sepia, ReaderTheme.NIGHT to R.string.reader_theme_night).forEach { (theme, name) ->
            val on = theme == chosen
            val look = readerColors(theme)
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 72.dp).clip(shape).background(look.background).border(if (on) 2.dp else 1.dp, if (on) c.primary else c.outline, shape)
                    .selectable(on, role = Role.RadioButton) { onSelect(theme) }.padding(8.dp),
                Alignment.Center,
            ) { Text(stringResource(name), style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, color = look.onBackground, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun Heading(name: Int) = SectionTitle(stringResource(name), modifier = Modifier.padding(top = 4.dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SizeRow(name: Int, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val label = stringResource(name)
    val shown = localNumber(value.roundToInt())
    val c = MaterialTheme.colorScheme
    val state = remember(range) { SliderState(value, 0, range) }
    Column(Modifier.padding(horizontal = Space.inside).padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.rowName.snug())
            Text(shown, style = MaterialTheme.typography.rowName.snug(), color = c.primary)
        }
        // The line reaches as far as the words; the slider itself keeps room for its round end.
        // Whole sizes only: every step can be told apart, and none is written in between.
        Slider(
            state, { state.value = it; if (it.roundToInt() != value.roundToInt()) onChange(it.roundToInt().toFloat()) }, Modifier.outset(12.dp).semantics { contentDescription = label; stateDescription = shown },
            thumb = { Box(Modifier.size(24.dp).background(c.primary, CircleShape)) },
            track = { SliderDefaults.Track(it, Modifier.height(6.dp), colors = SliderDefaults.colors(inactiveTrackColor = c.surfaceContainerHighest), drawStopIndicator = null, thumbTrackGapSize = 0.dp, trackInsideCornerSize = 0.dp) },
        )
    }
}
