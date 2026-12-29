// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.dua

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.content.DuaMoment
import com.duljah.app.content.DuaPart
import com.duljah.app.content.DuaPassage
import com.duljah.app.content.DuaSection
import com.duljah.app.content.HadithDua
import com.duljah.app.content.HadithRef
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranPlace
import com.duljah.app.content.ScholarReview
import com.duljah.app.content.Translation
import com.duljah.app.content.Trio
import com.duljah.app.content.Verification
import com.duljah.app.content.splitBasmala
import com.duljah.app.data.ReaderSettings
import com.duljah.app.domain.Passage
import com.duljah.app.ui.components.BackButton
import com.duljah.app.ui.components.DeepPanel
import com.duljah.app.ui.components.Group
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.IconMark
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.QuietButton
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.StarNumber
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.components.starPattern
import com.duljah.app.ui.quran.LoadState
import com.duljah.app.ui.quran.Opening
import com.duljah.app.ui.quran.QuranFont
import com.duljah.app.ui.quran.QuranLines
import com.duljah.app.ui.quran.WithQuran
import com.duljah.app.ui.quran.ayahName
import com.duljah.app.ui.quran.ayahPlace
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.quran.rememberQuran
import com.duljah.app.ui.screens.SubScreen
import com.duljah.app.ui.screens.open
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.launch

/** One dua as it is read: a hadith, with the passages of the Quran it names, or a passage of its own. */
private class Entry(val hadith: HadithDua?, val passages: List<DuaPassage>)

/** The duas of a section. A passage that a hadith of the section already names is read there and not listed again. */
private fun entries(data: QuranData, section: DuaSection): List<Entry> {
    val passages = data.duas.filter { it.mayBeShown && it.section == section }
    val told = data.hadiths?.all.orEmpty().filter { it.section == section }.map { h ->
        val named = h.parts.mapNotNull { it.quran }
        Entry(h, passages.filter { QuranPlace(it.sura, it.first, it.last) in named })
    }
    return told + passages.filter { p -> told.none { p in it.passages } }.map { Entry(null, listOf(it)) }
}

/**
 * Duas and adhkar in three steps: the occasions, the duas of one, and the dua itself, ready to be read.
 * Everything about a dua (the whole hadith, its grade, source and review) is there on request.
 */
@Composable
fun DuaScreen(app: DuljahApp, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val quran = rememberQuran(app.quran)
    val settings by app.readerPrefs.settings.collectAsStateWithLifecycle(ReaderSettings())
    var section by rememberSaveable { mutableStateOf<DuaSection?>(null) }
    var at by rememberSaveable { mutableStateOf<Int?>(null) }
    val s = section
    val i = at
    BackHandler(s != null) { if (i != null) at = null else section = null }
    val data = (quran as? LoadState.Ready)?.data
    when {
        s == null || data == null -> SubScreen(stringResource(R.string.dua_title), onBack) { WithQuran(quran) { Occasions(it) { o -> section = o } } }
        i == null -> SubScreen(stringResource(name(s)), { section = null }) {
            Group { entries(data, s).forEachIndexed { n, e -> if (n > 0) RowLine(); EntryRow(n, e, data) { at = n } } }
        }
        else -> Reading(stringResource(name(s)), entries(data, s), i, data, settings, { at = null }, onOpen)
    }
}

/** The occasions: the adhkar of morning and evening first, the others beside each other. */
@Composable
private fun Occasions(data: QuranData, onChoose: (DuaSection) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val first = DuaSection.MORNING_EVENING
    DeepPanel {
        Row(
            Modifier.clickable(role = Role.Button) { onChoose(first) }.starPattern(Palette.Mint.copy(alpha = 0.22f)).padding(horizontal = 22.dp, vertical = 26.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(name(first)), style = MaterialTheme.typography.headlineMedium.snug())
                Text(stringResource(R.string.dua_count, localNumber(entries(data, first).size)), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium.snug())
            }
            Icon(painterResource(icon(first)), null, Modifier.size(36.dp), tint = Palette.Glow)
        }
    }
    val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
    DuaSection.entries.filter { it != first }.chunked(columns).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            row.forEach { s -> Occasion(s, entries(data, s).size, Modifier.weight(1f).fillMaxHeight()) { onChoose(s) } }
        }
    }
    Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
        if (data.duas.any { it.mayBeShown && it.review == null } || data.hadiths?.all.orEmpty().any { it.review == null })
            Small(stringResource(R.string.dua_pending_title) + ": " + stringResource(R.string.dua_pending_text))
        Small(stringResource(R.string.dua_more))
    }
}

@Composable
private fun Occasion(s: DuaSection, count: Int, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(role = Role.Button, onClick = onClick).padding(18.dp),
    Arrangement.SpaceBetween,
) {
    val c = MaterialTheme.colorScheme
    Icon(painterResource(icon(s)), null, Modifier.size(28.dp), tint = c.primary)
    Column(Modifier.padding(top = 18.dp)) {
        Text(stringResource(name(s)), style = MaterialTheme.typography.section.snug())
        Text(stringResource(R.string.dua_count_short, localNumber(count)), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
    }
}

/** What a dua is called, and for a passage of the Quran where it stands. */
@Composable
private fun titleOf(e: Entry, data: QuranData): String = e.hadith?.label?.of(language()) ?: ayahName(data.index, range(data, e.passages.first().place()))

private fun DuaPassage.place() = QuranPlace(sura, first, last)
private fun range(data: QuranData, p: QuranPlace) = Passage(data.index.globalIndex(p.sura, p.first), data.index.globalIndex(p.sura, p.last))

@Composable
private fun language() = LocalConfiguration.current.locales[0].language.let { if (it == "bn" || it == "ar") it else "en" }

@Composable
private fun EntryRow(n: Int, e: Entry, data: QuranData, onClick: () -> Unit) = LineItem(
    titleOf(e, data), onClick = onClick,
    // The names of some already say how often.
    text = if (e.hadith == null) ayahPlace(data.index, range(data, e.passages.first().place())) else null,
    leading = { StarNumber(localNumber(n + 1), Modifier.padding(end = 14.dp)) },
)

/** The duas of a section one after the other: a swipe or a button at the foot leads to the next. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Reading(section: String, all: List<Entry>, start: Int, data: QuranData, settings: ReaderSettings, onBack: () -> Unit, onOpen: (Opening) -> Unit) {
    val pager = rememberPagerState(start) { all.size }
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    fun go(by: Int) { scope.launch { pager.animateScrollToPage((pager.currentPage + by).coerceIn(all.indices)) } }
    Scaffold(
        topBar = { TopAppBar(title = { Text(section, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }, navigationIcon = { BackButton(onBack) }) },
        bottomBar = {
            Row(Modifier.fillMaxWidth().background(c.background).navigationBarsPadding().padding(horizontal = Space.edge, vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IconAction(R.drawable.ic_backward, stringResource(R.string.previous), { go(-1) }, enabled = pager.currentPage > 0, tint = c.primary)
                Text(
                    localNumber(pager.currentPage + 1) + " / " + localNumber(all.size), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelLarge, color = c.onSurfaceVariant,
                )
                IconAction(R.drawable.ic_forward, stringResource(R.string.next), { go(1) }, enabled = pager.currentPage < all.lastIndex, tint = c.primary)
            }
        },
    ) { padding ->
        HorizontalPager(pager, Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) { page ->
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Alignment.TopCenter) {
                Column(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.edge).padding(top = 4.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
                    One(all[page], data, settings, onOpen)
                }
            }
        }
    }
}

/** One dua: its name, the words with their meaning, and everything else on request. */
@Composable
private fun One(e: Entry, data: QuranData, settings: ReaderSettings, onOpen: (Opening) -> Unit) {
    val c = MaterialTheme.colorScheme
    Text(titleOf(e, data), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.snug())
    val parts = e.hadith?.parts ?: e.passages.map { DuaPart(0, null, null, null, null, it.place()) }
    parts.forEachIndexed { i, p ->
        val moment = p.moment
        if (moment != null && moment != parts.getOrNull(i - 1)?.moment) Text(stringResource(name(moment)), Modifier.padding(top = if (i > 0) 8.dp else 0.dp), style = MaterialTheme.typography.section.snug(), color = c.primary)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(c.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 22.dp), Arrangement.spacedBy(16.dp)) {
            if (p.quran != null) {
                val range = range(data, p.quran).let { it.first..it.last }
                val texts = range.map { splitBasmala(p.quran.sura, data.index.ayaOf(it), data.arabic[it]) to data.index.ayaOf(it) }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    texts.first().first.first?.let { Text(it, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontFamily = QuranFont, fontSize = settings.arabicSizeSp.sp, lineHeight = (settings.arabicSizeSp * 1.8f).sp, color = c.primary) }
                }
                QuranLines(texts.map { (t, a) -> t.second to a }, settings, TextAlign.Center)
                Translations(settings) { t -> range.joinToString(" ") { data.translations.getValue(t)[it] } }
            } else if (p.arabic != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        p.arabic.text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = settings.arabicSizeSp.sp, lineHeight = (settings.arabicSizeSp * 1.9f).sp, localeList = LocaleList("ar"), textDirection = TextDirection.Rtl),
                    )
                }
                Translations(settings) { t -> (if (t == Translation.BN_BENGALI) p.bn else p.en)?.text }
            }
            if (p.times > 1) Text(
                stringResource(R.string.dua_times, localNumber(p.times)),
                Modifier.align(Alignment.CenterHorizontally).background(c.primary, CircleShape).padding(horizontal = 16.dp, vertical = 5.dp), style = MaterialTheme.typography.labelLarge, color = c.onPrimary,
            )
        }
    }
    Details(e, data, settings, onOpen)
}

/** Closed at first: whoever only wants to read the dua is not held up by it. */
@Composable
private fun Details(e: Entry, data: QuranData, settings: ReaderSettings, onOpen: (Opening) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (open) R.string.dua_open else R.string.dua_closed)
    Row(
        Modifier.fillMaxWidth().outset(10.dp).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button) { open = !open }.semantics { stateDescription = state }.heightIn(min = 64.dp).padding(horizontal = 10.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        IconMark(R.drawable.ic_info)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.dua_details), style = MaterialTheme.typography.rowName.snug())
            Text(stringResource(if (e.hadith != null) R.string.dua_details_hint else R.string.dua_details_quran), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // The arrow is mirrored in Arabic, so it has to turn the other way there.
        val down = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(22.dp).rotate(if (open) -down else down), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (!open) return
    if (e.hadith != null) WholeHadith(e.hadith, data.hadiths!!.version, settings)
    e.passages.forEach { d ->
        val p = range(data, d.place())
        val sura = data.index.suraOf(p.first)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val whole = if (d.first == 1 && d.last == sura.ayas) stringResource(R.string.library_whole, localNumber(sura.ayas)) + ", " else ""
            Text(ayahName(data.index, p), style = MaterialTheme.typography.rowName.snug())
            Small(whole + ayahPlace(data.index, p))
            if (d.refs.isNotEmpty()) Small(stringResource(R.string.dua_time_from, d.refs.map { stringResource(name(it.collection)) + " " + localNumber(it.number) }.joinToString("; ")))
            Reviewed(d.status, d.review)
            QuietButton(stringResource(R.string.dua_in_quran), { onOpen(Opening(p.first, side = true, ayah = true)) }, Modifier.outset(12.dp))
        }
    }
}

/** The chosen translations. Bengali and English are left-to-right even when the app itself is in Arabic. */
@Composable
private fun Translations(settings: ReaderSettings, scale: Float = 1f, text: (Translation) -> String?) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = (settings.translationSizeSp * scale).sp, lineHeight = (settings.translationSizeSp * scale * 1.55f).sp)
    Translation.entries.filter { if (it == Translation.BN_BENGALI) settings.showBengali else settings.showEnglish }.forEach { t ->
        val said = text(t)
        if (said != null) Text(said, Modifier.fillMaxWidth(), style = style)
    }
}

@Composable
private fun Small(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** A whole hadith, unchanged. The words to recite stand out by colour only, so that nothing is cut out of it. */
@Composable
private fun WholeHadith(d: HadithDua, version: Trio, settings: ReaderSettings) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val language = language()
    val c = MaterialTheme.colorScheme
    Text(stringResource(R.string.dua_whole), Modifier.semantics { heading() }, style = MaterialTheme.typography.section.snug())
    val arabic = buildAnnotatedString {
        append(d.text.ar)
        d.recite.forEach { addStyle(SpanStyle(color = c.primary), it.first, it.last + 1) }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            arabic, Modifier.fillMaxWidth(), color = if (d.recite.isEmpty()) c.onSurface else c.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 38.sp, localeList = LocaleList("ar"), textDirection = TextDirection.Rtl),
        )
    }
    if (d.recite.isNotEmpty()) Small(stringResource(R.string.dua_recite))
    Translations(settings, 0.92f) { t -> if (t == Translation.BN_BENGALI) d.text.bn else d.text.en }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        d.note?.let { Small(it.of(language)) }
        Small(stringResource(R.string.dua_grade, d.grade.of(language)))
        Small(d.collected.of(language))
        val others = d.parts.flatMap { listOf(it.arabic, it.bn, it.en) }.mapNotNull { it?.from }.distinct()
        if (others.isNotEmpty()) Small(stringResource(R.string.dua_words_from, others.map { localNumber(it.toInt()) }.joinToString(", ")))
        Small(stringResource(R.string.dua_hadith_source, localNumber(d.id.toInt()), version.of(language)))
        Reviewed(if (d.review == null) Verification.PENDING_SCHOLAR else Verification.SCHOLAR_VERIFIED, d.review)
    }
    val context = LocalContext.current
    QuietButton(stringResource(R.string.dua_at_source), { context.open(Intent(Intent.ACTION_VIEW, Uri.parse(d.link(language))), R.string.about_no_browser) }, Modifier.outset(12.dp))
}

@Composable
private fun Reviewed(status: Verification, review: ScholarReview?) =
    Small(stringResource(name(status)) + if (review == null) "" else ": " + review.name + ", " + review.date)

private fun icon(s: DuaSection) = when (s) {
    DuaSection.MORNING_EVENING -> R.drawable.ic_adhkar
    DuaSection.NIGHT -> R.drawable.ic_moon
    DuaSection.PRAYER -> R.drawable.ic_salah
    DuaSection.DAILY -> R.drawable.ic_home
    DuaSection.NEED -> R.drawable.ic_shield
    DuaSection.ALWAYS -> R.drawable.ic_beads
    DuaSection.QURAN -> R.drawable.ic_quran
}

private fun name(m: DuaMoment) = when (m) {
    DuaMoment.MORNING -> R.string.dua_morning
    DuaMoment.EVENING -> R.string.dua_evening
    DuaMoment.MORNING_BEGINS -> R.string.dua_morning_begins
    DuaMoment.ENTER -> R.string.dua_enter
    DuaMoment.LEAVE -> R.string.dua_leave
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
