// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.dua

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.DuaPassage
import app.deenfirst.content.DuaSection
import app.deenfirst.content.HadithDua
import app.deenfirst.content.HadithRef
import app.deenfirst.content.QuranData
import app.deenfirst.content.ScholarReview
import app.deenfirst.content.Translation
import app.deenfirst.content.Trio
import app.deenfirst.content.Verification
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.ReaderSettings
import app.deenfirst.domain.Passage
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.QuietButton
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.StarNumber
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.components.veryLarge
import app.deenfirst.ui.quran.Opening
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.QuranLines
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.arabicName
import app.deenfirst.ui.quran.ayahName
import app.deenfirst.ui.quran.ayahPlace
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.screens.open
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug

/** Duas and adhkar from the bundled Quran and from HadeethEnc.com, each with its source and what is known about its checking. */
@Composable
fun DuaScreen(app: DeenFirstApp, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val quran = rememberQuran(app.quran)
    val settings by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var section by rememberSaveable { mutableStateOf(DuaSection.MORNING_EVENING) }
    SubScreen(stringResource(R.string.dua_title), onBack) {
        WithQuran(quran) { data ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.between)) {
                val passages = data.duas.filter { it.mayBeShown }
                val hadiths = data.hadiths?.all.orEmpty()
                if (passages.any { it.review == null } || hadiths.any { it.review == null }) Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_info), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(stringResource(R.string.dua_pending_title), style = MaterialTheme.typography.labelLarge.snug())
                        Text(stringResource(R.string.dua_pending_text), style = MaterialTheme.typography.bodyMedium.snug(21.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Chips(DuaSection.entries.map { it to stringResource(name(it)) }, section, Modifier.outset(Space.inside)) { section = it; open = null }
                fun toggle(id: String) { open = if (open == id) null else id }
                val told = hadiths.filter { it.section == section }
                if (told.isNotEmpty()) Group(stringResource(R.string.dua_from_hadith)) {
                    told.forEachIndexed { i, d ->
                        if (i > 0 && d.id != open && told[i - 1].id != open) RowLine()
                        HadithRow(d, data.hadiths!!.version, settings, d.id == open) { toggle(d.id) }
                    }
                }
                val list = passages.filter { it.section == section }
                if (list.isNotEmpty()) Group(stringResource(R.string.dua_from_quran)) {
                    list.forEachIndexed { i, d ->
                        if (i > 0 && d.id != open && list[i - 1].id != open) RowLine()
                        DuaRow(d, data, settings, d.id == open, { toggle(d.id) }, onOpen)
                    }
                }
                Text(stringResource(R.string.dua_more), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** What a touch on a row unfolds: its head, which folds it again, and the whole text under it. */
@Composable
private fun Unfolded(title: String, text: String, onToggle: () -> Unit, content: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 18.dp),
    Arrangement.spacedBy(10.dp),
) {
    val state = stringResource(R.string.dua_open)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).semantics { stateDescription = state }.heightIn(min = 48.dp).padding(top = 14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug())
            Text(text, style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // The arrow is mirrored in Arabic, so it has to turn the other way there.
        val up = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 90f else -90f
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(22.dp).rotate(up), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    content()
}

/** The chosen translations. Bengali and English are left-to-right even when the app itself is in Arabic. */
@Composable
private fun Translations(settings: ReaderSettings, text: (Translation) -> String) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = settings.translationSizeSp.sp, lineHeight = (settings.translationSizeSp * 1.6f).sp)
    Translation.entries.filter { if (it == Translation.BN_BENGALI) settings.showBengali else settings.showEnglish }.forEach { t ->
        Text(text(t), Modifier.fillMaxWidth(), style = style)
    }
}

@Composable
private fun Small(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** A whole hadith, unchanged. The words to recite stand out by colour only, so that nothing is cut out of it. */
@Composable
private fun HadithRow(d: HadithDua, version: Trio, settings: ReaderSettings, open: Boolean, onToggle: () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language.let { if (it == "bn" || it == "ar") it else "en" }
    val closed = stringResource(R.string.dua_closed)
    if (!open) {
        LineItem(d.label.of(language), Modifier.semantics { stateDescription = closed }, text = d.collected.of(language), onClick = onToggle)
        return
    }
    Unfolded(d.label.of(language), d.collected.of(language), onToggle) {
        val c = MaterialTheme.colorScheme
        val arabic = buildAnnotatedString {
            append(d.text.ar)
            d.recite.forEach { addStyle(SpanStyle(color = c.primary), it.first, it.last + 1) }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                arabic, Modifier.fillMaxWidth(), color = if (d.recite.isEmpty()) c.onSurface else c.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 22.sp, lineHeight = 42.sp, localeList = LocaleList("ar"), textDirection = TextDirection.Rtl),
            )
        }
        if (d.recite.isNotEmpty()) Small(stringResource(R.string.dua_recite))
        Translations(settings) { t -> if (t == Translation.BN_BENGALI) d.text.bn else d.text.en }
        d.note?.let { Small(it.of(language)) }
        Small(stringResource(R.string.dua_grade, d.grade.of(language)))
        Small(stringResource(R.string.dua_hadith_source, localNumber(d.id.toInt()), version.of(language)))
        Reviewed(if (d.review == null) Verification.PENDING_SCHOLAR else Verification.SCHOLAR_VERIFIED, d.review)
        val context = LocalContext.current
        QuietButton(
            stringResource(R.string.dua_at_source),
            { context.open(Intent(Intent.ACTION_VIEW, Uri.parse(d.link(language))), R.string.about_no_browser) }, Modifier.outset(12.dp).padding(bottom = 6.dp),
        )
    }
}

@Composable
private fun Reviewed(status: Verification, review: ScholarReview?) =
    Small(stringResource(name(status)) + if (review == null) "" else ": " + review.name + ", " + review.date)

@Composable
private fun DuaRow(d: DuaPassage, data: QuranData, settings: ReaderSettings, open: Boolean, onToggle: () -> Unit, onOpen: (Opening) -> Unit) {
    val p = Passage(data.index.globalIndex(d.sura, d.first), data.index.globalIndex(d.sura, d.last))
    // By name and place. A part of the text would say something else than the whole; one touch shows all of it.
    val title = ayahName(data.index, p)
    val sura = data.index.suraOf(p.first)
    val place = (if (d.first == 1 && d.last == sura.ayas) stringResource(R.string.library_whole, localNumber(sura.ayas)) + ", " else "") + ayahPlace(data.index, p)
    if (!open) {
        val name = @Composable { Text(arabicName(sura), fontFamily = QuranFont, fontSize = 23.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1) }
        val large = veryLarge()
        val closed = stringResource(R.string.dua_closed)
        LineItem(
            title, Modifier.semantics { stateDescription = closed }, text = place, onClick = onToggle,
            leading = { StarNumber(localNumber(sura.index), Modifier.padding(end = 14.dp)) },
            trailing = { if (!large) Box(Modifier.padding(start = 12.dp)) { name() } },
            under = if (large) name else null,
        )
        return
    }
    Unfolded(title, place, onToggle) {
        val ayahs = p.first..p.last
        QuranLines(ayahs.map { i -> data.index.ayaOf(i).let { a -> splitBasmala(d.sura, a, data.arabic[i]).second to a } }, settings)
        Translations(settings) { t -> ayahs.joinToString(" ") { data.translations.getValue(t)[it] } }
        if (d.refs.isNotEmpty()) Small(stringResource(R.string.dua_time_from, d.refs.map { stringResource(name(it.collection)) + " " + localNumber(it.number) }.joinToString("; ")))
        Reviewed(d.status, d.review)
        QuietButton(stringResource(R.string.dua_in_quran), { onOpen(Opening(p.first, side = true, ayah = true)) }, Modifier.outset(12.dp).padding(bottom = 6.dp))
    }
}

private fun name(s: DuaSection) = when (s) {
    DuaSection.MORNING_EVENING -> R.string.dua_morning_evening
    DuaSection.NIGHT -> R.string.dua_night
    DuaSection.PRAYER -> R.string.dua_prayer
    DuaSection.DAILY -> R.string.dua_daily
    DuaSection.NEED -> R.string.dua_need
    DuaSection.ALWAYS -> R.string.dua_always
    DuaSection.QURAN -> R.string.dua_supplications
}

private fun name(c: HadithRef.Collection) = when (c) {
    HadithRef.Collection.BUKHARI -> R.string.hadith_bukhari
    HadithRef.Collection.MUSLIM -> R.string.hadith_muslim
    HadithRef.Collection.ABU_DAWUD -> R.string.hadith_abu_dawud
    HadithRef.Collection.TIRMIDHI -> R.string.hadith_tirmidhi
}

private fun name(v: Verification) = when (v) {
    Verification.PENDING_SOURCE -> R.string.verify_pending_source
    Verification.SOURCE_VERIFIED -> R.string.verify_source
    Verification.LICENSE_VERIFIED -> R.string.verify_licence
    Verification.PENDING_SCHOLAR -> R.string.verify_pending_scholar
    Verification.SCHOLAR_VERIFIED -> R.string.verify_scholar
}
