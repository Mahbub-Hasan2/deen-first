// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.content.QuranSearch
import app.deenfirst.content.SuraInfo
import app.deenfirst.content.Translation
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.ReaderSettings
import app.deenfirst.domain.Passage
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.digits
import app.deenfirst.ui.theme.Space

/** Where the reader opens. [side]: a visit from the shelf, which leaves the main reading place alone. [ayah]: this very ayah was asked for. */
data class Opening(val index: Int, val side: Boolean = false, val ayah: Boolean = false)

internal fun SuraInfo.passage() = Passage(start, start + ayas - 1)

@Composable
internal fun suraName(s: SuraInfo): String = when (LocalConfiguration.current.locales[0].language) {
    "ar" -> s.name
    "bn" -> s.bengaliName ?: s.transliteratedName
    else -> s.transliteratedName
}

/** The whole Arabic name for the end of a row. In Arabic the row already begins with it. */
@Composable
internal fun arabicName(s: SuraInfo): String = if (isArabicUi()) "" else s.name

/** What the name means, for readers of English only: beside a name in another script the English words would be a third language. */
@Composable
internal fun suraMeaning(s: SuraInfo): String? = when (LocalConfiguration.current.locales[0].language) {
    "ar" -> null
    "bn" -> if (s.bengaliName == null) s.englishName else null
    else -> s.englishName
}

/** "Al-Baqara 2:285–286", or only the name for a whole sura. */
@Composable
internal fun passageTitle(index: QuranIndex, p: Passage): String {
    val s = index.suraOf(p.first)
    return if (p == s.passage()) suraName(s) else suraName(s) + " " + passageRef(index, p)
}

/** "2:285–286", kept in one piece in right-to-left text. */
@Composable
internal fun passageRef(index: QuranIndex, p: Passage): String {
    val from = localNumber(index.ayaOf(p.first))
    val to = if (p.size > 1) "–" + localNumber(index.ayaOf(p.last)) else ""
    return "\u2068${localNumber(index.suraOf(p.first).index)}:$from$to\u2069"
}

/** The name of a part of the page, with at most one word to touch and one small sign for changing it. */
@Composable
internal fun SectionTitle(text: String, action: String? = null, onEdit: (() -> Unit)? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = Space.edge, end = Space.edge - 12.dp).padding(top = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (onEdit != null) IconAction(R.drawable.ic_edit, stringResource(R.string.library_edit) + ", " + text, onEdit, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onAction) { Text(action) }
    }
}

/** Gives way a little under the finger. */
@Composable
internal fun Modifier.pressed(source: MutableInteractionSource): Modifier {
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) 0.97f else 1f, tween(120), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Suras by name only, all cards of one size: as many beside each other as the names have room for. */
@Composable
internal fun SuraCards(suras: List<SuraInfo>, onOpen: (SuraInfo) -> Unit) = BoxWithConstraints(Modifier.padding(horizontal = Space.edge)) {
    val columns = (maxWidth / (136.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))).toInt().coerceIn(1, 4)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        suras.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
                row.forEach { s -> SuraCard(s, Modifier.weight(1f).fillMaxHeight()) { onOpen(s) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SuraCard(s: SuraInfo, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    Surface(onClick, modifier.pressed(source), shape = MaterialTheme.shapes.medium, color = c.surfaceContainerLow, interactionSource = source) {
        Box(Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
            if (isArabicUi()) Text(s.name, fontFamily = QuranFont, fontSize = 23.sp, color = c.onSurface)
            else Text(suraName(s), style = MaterialTheme.typography.titleMedium, color = c.onSurface)
        }
    }
}

/** A long sura that was left in the middle: from the beginning, or on from there. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WhereSheet(index: QuranIndex, sura: SuraInfo, place: Int, onDismiss: () -> Unit, onOpen: (Int) -> Unit) {
    ModalBottomSheet(onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(bottom = 20.dp)) {
            SheetTitle(suraName(sura))
            LineItem(stringResource(R.string.library_go_on, localNumber(index.ayaOf(place))), text = stringResource(R.string.quran_page_n, localNumber(index.pageOf(place))), icon = R.drawable.ic_quran, onClick = { onDismiss(); onOpen(place) })
            LineItem(stringResource(R.string.library_from_start), icon = R.drawable.ic_restore, onClick = { onDismiss(); onOpen(sura.start) })
        }
    }
}

@Composable
internal fun SheetTitle(text: String) =
    Text(text, Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

/** What can be done with one ayah or a few that belong together, and below it the text as it is, with its translation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AyahSheet(
    data: QuranData, settings: ReaderSettings, passage: Passage, daily: List<Passage>,
    onDismiss: () -> Unit, onFavorite: (Boolean) -> Unit, onDaily: () -> Unit, onOpen: (() -> Unit)?,
) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        AyahActions(data, settings, passage, daily, onDismiss, onFavorite, onDaily, onOpen)
    }
}

@Composable
internal fun AyahActions(
    data: QuranData, settings: ReaderSettings, passage: Passage, daily: List<Passage>,
    onDismiss: () -> Unit, onFavorite: (Boolean) -> Unit, onDaily: () -> Unit, onOpen: (() -> Unit)?,
) {
    val context = LocalContext.current
    val index = data.index
    val sura = index.suraOf(passage.first)
    val favorite = (passage.first..passage.last).all { it in settings.bookmarks }
    val shown = shownTranslations(settings)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        SheetTitle(suraName(sura) + " " + passageRef(index, passage))
        LineItem(
            stringResource(if (favorite) R.string.library_favorite_remove else R.string.library_favorite_add),
            icon = if (favorite) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border, trailing = {}, onClick = { onFavorite(!favorite) },
        )
        if (onOpen != null) LineItem(stringResource(R.string.library_open), icon = R.drawable.ic_quran, trailing = {}, onClick = { onDismiss(); onOpen() })
        val inDaily = passage in daily
        LineItem(
            stringResource(if (inDaily) R.string.library_daily_in else R.string.library_daily_add), icon = if (inDaily) R.drawable.ic_check else R.drawable.ic_add,
            trailing = {}, onClick = if (inDaily) null else onDaily,
        )
        val source = stringResource(R.string.library_source, passageRef(index, passage).trim('\u2068', '\u2069'))
        val by = stringResource(R.string.library_translation_by, shown.joinToString(", ") { it.translator })
        val copied = stringResource(R.string.library_copied)
        LineItem(stringResource(R.string.library_copy), icon = R.drawable.ic_copy, trailing = {}, onClick = {
            copy(context, copyText(data, passage, shown, source, by))
            // From Android 13 the system says so itself.
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
        })
        RowLine()
        Column(Modifier.padding(horizontal = Space.inside).padding(top = 12.dp)) {
            QuranLines(remember(passage) { (passage.first..passage.last).map { splitBasmala(sura.index, index.ayaOf(it), data.arabic[it]).second to index.ayaOf(it) } }, settings)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                shown.forEach { t ->
                    Text((passage.first..passage.last).joinToString("\n") { data.translations.getValue(t)[it] }, Modifier.fillMaxWidth().padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    Text(t.translator, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Those the user reads with; when reading without any, both can still be seen here. */
internal fun shownTranslations(s: ReaderSettings): List<Translation> =
    listOfNotNull(Translation.BN_BENGALI.takeIf { s.showBengali }, Translation.EN_SAHIH.takeIf { s.showEnglish }).ifEmpty { listOf(Translation.BN_BENGALI, Translation.EN_SAHIH) }

/** The verbatim text, letter for letter as in the bundled file, and where it comes from. */
internal fun copyText(data: QuranData, p: Passage, translations: List<Translation>, source: String, translatedBy: String): String {
    val sura = data.index.suraOf(p.first).index
    val arabic = (p.first..p.last).joinToString("\n") { splitBasmala(sura, data.index.ayaOf(it), data.arabic[it]).second }
    val other = translations.map { t -> (p.first..p.last).joinToString("\n") { data.translations.getValue(t)[it] } }
    return (listOf(arabic) + other + "$source\n$translatedBy").joinToString("\n\n")
}

private fun copy(context: Context, text: String) =
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Quran", text))

/** Puts a list in order and takes things out. Arrows instead of dragging, so that it works for everyone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArrangeSheet(title: String, items: List<String>, onDismiss: () -> Unit, onMove: (Int, Int) -> Unit, onRemove: (Int) -> Unit, onAdd: () -> Unit) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        ArrangeList(title, items, onMove, onRemove, onAdd)
    }
}

@Composable
internal fun ArrangeList(title: String, items: List<String>, onMove: (Int, Int) -> Unit, onRemove: (Int) -> Unit, onAdd: () -> Unit) {
    SheetTitle(title)
    LazyColumn(Modifier.padding(bottom = 16.dp)) {
        itemsIndexed(items) { i, name ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = Space.inside, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                IconAction(R.drawable.ic_up, stringResource(R.string.library_move_up) + ", " + name, { onMove(i, -1) }, enabled = i > 0)
                IconAction(R.drawable.ic_up, stringResource(R.string.library_move_down) + ", " + name, { onMove(i, 1) }, Modifier.rotate(180f), enabled = i < items.lastIndex)
                IconAction(R.drawable.ic_delete, stringResource(R.string.library_remove) + ", " + name, { onRemove(i) })
            }
        }
        item { MainButton(stringResource(R.string.library_add), onAdd, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 12.dp)) }
    }
}

/** One of the 114 suras, found by name or number. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SuraPicker(data: QuranData, without: List<Int>, onDismiss: () -> Unit, onPick: (SuraInfo) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val search = remember(data) { QuranSearch(data) }
    val suras = remember(text, without) { (if (text.isBlank()) data.index.suras else search.suras(text)).filter { it.index !in without } }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxHeight(0.85f)) {
            SheetTitle(stringResource(R.string.library_choose_sura))
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 4.dp), singleLine = true,
                label = { Text(stringResource(R.string.library_choose_sura)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
            )
            LazyColumn {
                items(suras, key = { it.index }) { s -> LineItem("${localNumber(s.index)}. ${suraName(s)}", text = suraDetails(s), trailing = {}, onClick = { onPick(s) }) }
            }
        }
    }
}

/** A whole sura or a part of it for the daily recitation. */
@Composable
internal fun RangeSheet(sura: SuraInfo, onDismiss: () -> Unit, onSave: (Passage) -> Unit) {
    var from by rememberSaveable { mutableStateOf("1") }
    var to by rememberSaveable { mutableStateOf(sura.ayas.toString()) }
    val passage = rangeOf(sura, from, to)
    FormSheet(suraName(sura), onDismiss, canSave = passage != null, onSave = { passage?.let(onSave) }) {
        Row(Modifier.padding(horizontal = Space.inside), Arrangement.spacedBy(12.dp)) {
            listOf(Triple(R.string.library_from, from) { t: String -> from = t }, Triple(R.string.library_to, to) { t: String -> to = t }).forEach { (name, value, set) ->
                OutlinedTextField(
                    value, { set(digits(it).take(3)) }, Modifier.weight(1f), singleLine = true, label = { Text(stringResource(name)) }, isError = passage == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        }
        Note(
            if (passage == null || passage == sura.passage()) stringResource(R.string.library_whole, localNumber(sura.ayas))
            else stringResource(R.string.quran_sura_ayahs, localNumber(passage.size)),
        )
    }
}

/** Null when the numbers are not ayahs of this sura in the right order. */
internal fun rangeOf(sura: SuraInfo, from: String, to: String): Passage? {
    val a = from.toIntOrNull() ?: return null
    val b = to.toIntOrNull() ?: return null
    return if (a in 1..sura.ayas && b in a..sura.ayas) Passage(sura.start + a - 1, sura.start + b - 1) else null
}

@Composable
internal fun suraDetails(s: SuraInfo): String =
    (suraMeaning(s)?.let { "$it, " } ?: "") + stringResource(R.string.quran_sura_ayahs, localNumber(s.ayas)) +
        ", " + stringResource(if (s.type == "Meccan") R.string.quran_meccan else R.string.quran_medinan)
