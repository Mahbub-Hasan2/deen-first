// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.dua

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.content.DuaPassage
import app.deenfirst.content.DuaSection
import app.deenfirst.content.HadithRef
import app.deenfirst.content.QuranData
import app.deenfirst.content.Translation
import app.deenfirst.content.Verification
import app.deenfirst.content.splitBasmala
import app.deenfirst.data.ReaderSettings
import app.deenfirst.domain.Passage
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.Notice
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.quran.Opening
import app.deenfirst.ui.quran.QuranFont
import app.deenfirst.ui.quran.QuranLines
import app.deenfirst.ui.quran.WithQuran
import app.deenfirst.ui.quran.arabicName
import app.deenfirst.ui.quran.ayahName
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.quran.passageRef
import app.deenfirst.ui.quran.rememberQuran
import app.deenfirst.ui.screens.SubScreen
import app.deenfirst.ui.theme.Space

/** Supplications that stand in the Quran, from the bundled text, each with what is known about its checking. */
@Composable
fun DuaScreen(app: DeenFirstApp, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val quran = rememberQuran(app.quran)
    val settings by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    SubScreen(stringResource(R.string.dua_title), onBack) {
        WithQuran(quran) { data ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.between)) {
                val shown = data.duas.filter { it.mayBeShown }
                if (shown.any { it.status != Verification.SCHOLAR_VERIFIED }) Notice(stringResource(R.string.dua_pending_title), stringResource(R.string.dua_pending_text), icon = R.drawable.ic_info)
                DuaSection.entries.forEach { section ->
                    val list = shown.filter { it.section == section }
                    if (list.isNotEmpty()) Group(stringResource(name(section))) {
                        list.forEachIndexed { i, d ->
                            if (i > 0) RowLine()
                            DuaRow(d, data, settings, d.id == open, { open = if (open == d.id) null else d.id }, onOpen)
                        }
                    }
                }
                Group { Note(stringResource(R.string.dua_more)) }
            }
        }
    }
}

@Composable
private fun DuaRow(d: DuaPassage, data: QuranData, settings: ReaderSettings, open: Boolean, onToggle: () -> Unit, onOpen: (Opening) -> Unit) {
    val p = Passage(data.index.globalIndex(d.sura, d.first), data.index.globalIndex(d.sura, d.last))
    val state = stringResource(if (open) R.string.dua_open else R.string.dua_closed)
    // By name and place. A part of the text would say something else than the whole; one touch shows all of it.
    val title = ayahName(data.index, p)
    val place = listOfNotNull(passageRef(data.index, p).takeIf { it !in title }, stringResource(R.string.quran_page_n, localNumber(data.index.pageOf(p.first))))
    // The arrow is mirrored in Arabic, so it has to turn the other way there.
    val down = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f
    LineItem(
        title, Modifier.semantics { stateDescription = state }, text = place.joinToString(", "), onClick = onToggle,
        trailing = {
            if (!open) Text(arabicName(data.index.suraOf(p.first)), Modifier.padding(start = 12.dp), fontFamily = QuranFont, fontSize = 20.sp, maxLines = 1)
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 8.dp).rotate(if (open) -down else down), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        },
    )
    if (!open) return
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.inside).padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
        val ayahs = p.first..p.last
        QuranLines(ayahs.map { i -> data.index.ayaOf(i).let { a -> splitBasmala(d.sura, a, data.arabic[i]).second to a } }, settings)
        // Bengali and English are left-to-right even when the app itself is in Arabic.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val style = MaterialTheme.typography.bodyLarge.copy(fontSize = settings.translationSizeSp.sp, lineHeight = (settings.translationSizeSp * 1.6f).sp)
            Translation.entries.filter { if (it == Translation.BN_BENGALI) settings.showBengali else settings.showEnglish }.forEach { t ->
                Text(ayahs.joinToString(" ") { data.translations.getValue(t)[it] }, Modifier.fillMaxWidth(), style = style)
            }
        }
        val small = MaterialTheme.typography.bodySmall
        val soft = MaterialTheme.colorScheme.onSurfaceVariant
        if (d.refs.isNotEmpty()) {
            val refs = d.refs.map { stringResource(name(it.collection)) + " " + localNumber(it.number) }.joinToString("; ")
            Text(stringResource(R.string.dua_time_from, refs), style = small, color = soft)
        }
        val review = d.review
        Text(if (review == null) stringResource(name(d.status)) else stringResource(name(d.status)) + ": " + review.name + ", " + review.date, style = small, color = soft)
        SideButton(stringResource(R.string.dua_in_quran), { onOpen(Opening(p.first, side = true, ayah = true)) })
    }
}

private fun name(s: DuaSection) = when (s) {
    DuaSection.MORNING_EVENING -> R.string.dua_morning_evening
    DuaSection.NIGHT -> R.string.dua_night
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
