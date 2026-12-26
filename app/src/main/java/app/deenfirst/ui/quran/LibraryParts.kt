// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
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
import app.deenfirst.ui.components.DetailSheet
import app.deenfirst.ui.components.FormField
import app.deenfirst.ui.components.FormSheet
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.StarNumber
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.digits
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.cardTones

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

/** "2:285–286", kept in one piece in right-to-left text. */
@Composable
internal fun passageRef(index: QuranIndex, p: Passage): String {
    val from = localNumber(index.ayaOf(p.first))
    val to = if (p.size > 1) "–" + localNumber(index.ayaOf(p.last)) else ""
    return "\u2068${localNumber(index.suraOf(p.first).index)}:$from$to\u2069"
}

/** "Al-Baqara, ayah 285 to 286": a place in words. */
@Composable
internal fun placeName(index: QuranIndex, p: Passage): String {
    val s = index.suraOf(p.first)
    return if (p == s.passage()) suraName(s) else suraName(s) + comma() + ayahsOf(index, p)
}

/** "Ayah 255" or "Ayah 285 to 286". */
@Composable
internal fun ayahsOf(index: QuranIndex, p: Passage): String {
    val from = localNumber(index.ayaOf(p.first))
    return if (p.size == 1) stringResource(R.string.quran_ayah_n, from) else stringResource(R.string.library_range, from, localNumber(index.ayaOf(p.last)))
}

/** The heading of a part of the page, with at most one word to touch. */
@Composable
internal fun SectionTitle(text: String, action: String? = null, modifier: Modifier = Modifier, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = Space.edge).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.section.snug())
        if (action != null) Text(
            action, Modifier.padding(start = 12.dp).outset(10.dp).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onAction).heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 10.dp),
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Gives way a little under the finger. */
@Composable
internal fun Modifier.pressed(source: MutableInteractionSource): Modifier {
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) 0.97f else 1f, tween(120), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Suras as tiles of one size, three beside each other on a phone; fewer when the letters are large. A place left in the last line leads to [onAdd]. */
@Composable
internal fun SuraTiles(suras: List<SuraInfo>, onOpen: (SuraInfo) -> Unit, onAdd: () -> Unit) = BoxWithConstraints(Modifier.padding(horizontal = 16.dp)) {
    val room = (maxWidth / (100.dp * (1 + (LocalDensity.current.fontScale - 1).coerceAtLeast(0f) / 2))).toInt()
    val columns = room.coerceIn(1, if (maxWidth >= 560.dp) 6 else 3)
    val places: List<SuraInfo?> = if (suras.isNotEmpty() && suras.size % columns == 0) suras else suras + null
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        places.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                row.forEach { s ->
                    val place = Modifier.weight(1f).fillMaxHeight()
                    if (s != null) SuraTile(s, place) { onOpen(s) } else AddTile(place, onAdd)
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private val TileShape = RoundedCornerShape(20.dp)

/** The name as the Mushaf writes it, and below it the name in the reader's language. In Arabic one name is enough. */
@Composable
private fun SuraTile(s: SuraInfo, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    Surface(onClick, modifier.pressed(source), shape = TileShape, color = cardTones().card, interactionSource = source) {
        Column(Modifier.heightIn(min = 84.dp).padding(horizontal = 6.dp, vertical = 10.dp), Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            ArabicName(s.name, 27.sp)
            if (!isArabicUi()) Text(suraName(s), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp).snug(), color = c.onSurface, textAlign = TextAlign.Center)
        }
    }
}

/** An empty place among the tiles. */
@Composable
private fun AddTile(modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val edge = cardTones().empty
    val label = stringResource(R.string.library_add) + comma() + stringResource(R.string.library_shortcuts)
    Column(
        modifier.clip(TileShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }.drawBehind {
            val line = 1.5.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.5.dp.toPx(), 4.dp.toPx()))
            drawRoundRect(edge, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), CornerRadius(20.dp.toPx() - line / 2), Stroke(line, pathEffect = dash))
        }.heightIn(min = 84.dp).padding(horizontal = 6.dp, vertical = 10.dp),
        Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(24.dp), tint = c.primary)
        Text(stringResource(R.string.today_add), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold).snug(), color = c.primary, textAlign = TextAlign.Center)
    }
}

/** The name of a sura in the hand of the Mushaf, whole and on one line: a long one is written a little smaller. */
@Composable
internal fun ArabicName(name: String, size: TextUnit, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) = BasicText(
    // The font keeps room for signs that no name has. The name stands in the middle of its own height.
    name, modifier.height(with(LocalDensity.current) { (size * 1.3f).toDp() }).wrapContentHeight(unbounded = true), softWrap = false, maxLines = 1, autoSize = TextAutoSize.StepBased(minOf(14f, size.value).sp, size, 1.sp),
    style = TextStyle(color = color, fontFamily = QuranFont, fontSize = size, lineHeight = 1.45.em, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
)

/** A long sura that was left in the middle: from the beginning, or on from there. */
@Composable
internal fun WhereSheet(index: QuranIndex, sura: SuraInfo, place: Int, onDismiss: () -> Unit, onOpen: (Int) -> Unit) {
    DetailSheet(onDismiss) {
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

/** Beside the size of the reader, the text in a sheet is a little smaller. */
private const val SHEET = 25f / 26f

/** What can be done with one ayah or a few that belong together, and below it the text as it is, with its translation. */
@Composable
internal fun AyahSheet(
    data: QuranData, settings: ReaderSettings, passage: Passage, daily: List<Passage>,
    onDismiss: () -> Unit, onFavorite: (Boolean) -> Unit, onDaily: () -> Unit, onOpen: (() -> Unit)?,
) {
    DetailSheet(onDismiss) {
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
    val inDaily = passage in daily
    val shown = shownTranslations(settings)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.inside).padding(bottom = 24.dp)) {
        val named = passage.size == 1 && passage.first == index.globalIndex(2, 255)
        val page = stringResource(R.string.quran_page_n, localNumber(index.pageOf(passage.first)))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            StarNumber(localNumber(sura.index), size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(if (named) stringResource(R.string.library_kursi) else suraName(sura), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp).snug())
                Text((if (named) placeName(index, passage) else ayahsOf(index, passage)) + comma() + page, style = MaterialTheme.typography.bodyMedium.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!isArabicUi()) ArabicName(sura.name, 30.sp, Modifier.widthIn(max = 130.dp))
        }
        Column(Modifier.padding(top = 12.dp, bottom = 16.dp)) {
            QuranLines(remember(passage) { (passage.first..passage.last).map { splitBasmala(sura.index, index.ayaOf(it), data.arabic[it]).second to index.ayaOf(it) } }, settings, scale = SHEET)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                shown.forEach { t ->
                    Text((passage.first..passage.last).joinToString("\n") { data.translations.getValue(t)[it] }, Modifier.fillMaxWidth().padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    Text(translatorName(t), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val source = stringResource(R.string.library_source, passageRef(index, passage).trim('\u2068', '\u2069'))
        val by = stringResource(R.string.library_translation_by, shown.joinToString(", ") { it.translator })
        val copied = stringResource(R.string.library_copied)
        Row(Modifier.fillMaxWidth()) {
            RoundAction(
                if (favorite) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border, stringResource(if (favorite) R.string.library_favorite_in else R.string.library_favorite_add),
                Modifier.weight(1f).toggleable(favorite, role = Role.Checkbox) { onFavorite(it) },
            )
            RoundAction(
                if (inDaily) R.drawable.ic_check else R.drawable.ic_add, stringResource(if (inDaily) R.string.library_daily_in else R.string.library_daily_add),
                Modifier.weight(1f).clickable(!inDaily, role = Role.Button, onClick = onDaily),
            )
            RoundAction(R.drawable.ic_copy, stringResource(R.string.library_copy), Modifier.weight(1f).clickable(role = Role.Button) {
                copy(context, copyText(data, passage, shown, source, by))
                // From Android 13 the system says so itself.
                if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
            })
        }
        if (onOpen != null) MainButton(stringResource(R.string.library_open), { onDismiss(); onOpen() }, Modifier.fillMaxWidth().padding(top = 18.dp))
    }
}

/** An icon on a round ground with its words below. */
@Composable
private fun RoundAction(icon: Int, name: String, modifier: Modifier) = Column(modifier.padding(horizontal = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.size(52.dp).background(cardTones().card, CircleShape), Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(24.dp), tint = c.primary) }
    Text(name, style = MaterialTheme.typography.bodySmall.snug(), textAlign = TextAlign.Center)
}

/** The translator in the reader's own letters. */
@Composable
internal fun translatorName(t: Translation): String = if (t == Translation.BN_BENGALI) stringResource(R.string.translator_bn) else t.translator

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
@Composable
internal fun ArrangeSheet(title: String, items: List<String>, onDismiss: () -> Unit, onMove: (Int, Int) -> Unit, onRemove: (Int) -> Unit, onAdd: () -> Unit) {
    DetailSheet(onDismiss) {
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
                IconAction(R.drawable.ic_up, stringResource(R.string.library_move_up) + comma() + name, { onMove(i, -1) }, enabled = i > 0)
                IconAction(R.drawable.ic_up, stringResource(R.string.library_move_down) + comma() + name, { onMove(i, 1) }, Modifier.rotate(180f), enabled = i < items.lastIndex)
                IconAction(R.drawable.ic_delete, stringResource(R.string.library_remove) + comma() + name, { onRemove(i) })
            }
        }
        item { MainButton(stringResource(R.string.library_add), onAdd, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 12.dp)) }
    }
}

/** One of the 114 suras, found by name or number. */
@Composable
internal fun SuraPicker(data: QuranData, without: List<Int>, onDismiss: () -> Unit, onPick: (SuraInfo) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val search = remember(data) { QuranSearch(data) }
    val suras = remember(text, without) { (if (text.isBlank()) data.index.suras else search.suras(text)).filter { it.index !in without } }
    DetailSheet(onDismiss) {
        Column(Modifier.fillMaxHeight(0.85f)) {
            SheetTitle(stringResource(R.string.library_choose_sura))
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 4.dp), singleLine = true,
                shape = CircleShape, label = { Text(stringResource(R.string.library_choose_sura)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
            )
            LazyColumn {
                items(suras, key = { it.index }) { s -> ListRow(localNumber(s.index), suraName(s), suraDetails(s), arabicName(s)) { onPick(s) } }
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
                FormField(value, { set(digits(it).take(3)) }, stringResource(name), Modifier.weight(1f), number = true)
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
    (suraMeaning(s)?.let { "$it, " } ?: "") + stringResource(if (s.type == "Meccan") R.string.quran_meccan else R.string.quran_medinan) +
        comma() + stringResource(R.string.quran_sura_ayahs, localNumber(s.ayas))
