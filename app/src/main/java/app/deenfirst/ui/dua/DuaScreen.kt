// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.dua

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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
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
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug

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
                if (shown.any { it.status != Verification.SCHOLAR_VERIFIED }) Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_info), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(stringResource(R.string.dua_pending_title), style = MaterialTheme.typography.labelLarge.snug())
                        Text(stringResource(R.string.dua_pending_text), style = MaterialTheme.typography.bodyMedium.snug(21.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                DuaSection.entries.forEach { section ->
                    val list = shown.filter { it.section == section }
                    if (list.isNotEmpty()) Group(stringResource(name(section))) {
                        list.forEachIndexed { i, d ->
                            if (i > 0 && d.id != open && list[i - 1].id != open) RowLine()
                            DuaRow(d, data, settings, d.id == open, { open = if (open == d.id) null else d.id }, onOpen)
                        }
                    }
                }
                Text(stringResource(R.string.dua_more), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val sura = data.index.suraOf(p.first)
    val whole = if (d.first == 1 && d.last == sura.ayas) stringResource(R.string.library_whole, localNumber(sura.ayas)) + ", " else ""
    // The arrow is mirrored in Arabic, so it has to turn the other way there.
    val up = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 90f else -90f
    if (!open) {
        val name = @Composable { Text(arabicName(sura), fontFamily = QuranFont, fontSize = 23.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1) }
        val large = veryLarge()
        LineItem(
            title, Modifier.semantics { stateDescription = state }, text = whole + ayahPlace(data.index, p), onClick = onToggle,
            leading = { StarNumber(localNumber(sura.index), Modifier.padding(end = 14.dp)) },
            trailing = { if (!large) Box(Modifier.padding(start = 12.dp)) { name() } },
            under = if (large) name else null,
        )
        return
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 18.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).semantics { stateDescription = state }.heightIn(min = 48.dp).padding(top = 14.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug())
                Text(whole + ayahPlace(data.index, p), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(22.dp).rotate(up), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
        QuietButton(stringResource(R.string.dua_in_quran), { onOpen(Opening(p.first, side = true, ayah = true)) }, Modifier.outset(12.dp).padding(bottom = 6.dp))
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
