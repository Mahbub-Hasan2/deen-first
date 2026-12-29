// SPDX-License-Identifier: GPL-3.0-or-later
// The tab "At a glance", design/progress-v3/01 to 04: one card for each part of the record.
package com.duljah.app.ui.progress

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.domain.DayFacts
import com.duljah.app.domain.DayState
import com.duljah.app.domain.Glance
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.PlanUnit
import com.duljah.app.domain.Salah
import com.duljah.app.domain.WeekSentence
import com.duljah.app.ui.hijriMonthName
import com.duljah.app.ui.localDate
import com.duljah.app.ui.localDayOfMonth
import com.duljah.app.ui.quran.GreenPage
import com.duljah.app.ui.quran.GreenTop
import com.duljah.app.ui.quran.JuzBars
import com.duljah.app.ui.quran.OnSheet
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.isArabicUi
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.ProgressInk
import com.duljah.app.ui.theme.ProgressTones
import com.duljah.app.ui.theme.progressTones
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import kotlin.math.abs


/** Where the cards lead. */
internal class GlanceLinks(val khatm: () -> Unit, val daily: () -> Unit, val amal: () -> Unit, val month: () -> Unit, val plan: () -> Unit, val salah: () -> Unit, val fasting: () -> Unit, val calendar: () -> Unit, val lock: () -> Unit)

private val Edge = OnSheet.padding(horizontal = 16.dp)
private const val AMAL_SHOWN = 4

@Composable
internal fun GlanceTab(f: ProgressFacts?, top: GreenTop, list: LazyListState, moved: () -> Float, links: GlanceLinks, arches: () -> Float, bars: () -> Float) =
    GreenPage(top, list, moved, { ArchesHero(f?.shares.orEmpty(), top, arches) }) {
        if (f == null) return@GreenPage
        item(key = "sentence") { Sentence(f.sentence) }
        item(key = "khatm") { KhatmGlance(f, bars, links) }
        item(key = "week") {
            val reading = @Composable { m: Modifier -> ReadingGlance(f.week, bars, links.daily, m) }
            val prayer = @Composable { m: Modifier -> PrayerGlance(f.week, bars, links.salah, m) }
            val m = Edge.padding(top = 10.dp)
            if (!f.prayerMarks) reading(m)
            else if (LocalDensity.current.fontScale > 1.3f) Column(m, Arrangement.spacedBy(10.dp)) { reading(Modifier); prayer(Modifier) }
            else Row(m.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) { reading(Modifier.weight(1f).fillMaxHeight()); prayer(Modifier.weight(1f).fillMaxHeight()) }
        }
        if (f.amal.isNotEmpty()) item(key = "amal") { AmalGlance(f, bars, links.amal) }
        item(key = "month") { MonthGlance(f, links.month) }
        item(key = "small") { SmallTiles(f, links) }
    }

@Composable
private fun Sentence(s: WeekSentence) {
    val (text, part) = when (s) {
        is WeekSentence.QuranDays -> R.string.glance_week to amount(s.days, R.string.unit_day, R.string.unit_days)
        is WeekSentence.AyahsToday -> R.string.glance_ayahs_today to amount(s.ayahs, R.string.unit_ayah, R.string.unit_ayahs)
        is WeekSentence.AmalToday -> R.string.glance_amal_today to stringResource(R.string.glance_amal_count, localNumber(s.done))
        is WeekSentence.PrayersToday -> R.string.glance_prayers_today to amount(s.marked, R.string.unit_prayer, R.string.unit_prayers)
        WeekSentence.Begins -> R.string.glance_begins to ""
    }
    Text(
        marked(stringResource(text, part), part, SpanStyle(MaterialTheme.colorScheme.primary)), OnSheet.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp).semantics { heading() },
        style = MaterialTheme.typography.section.copy(fontSize = 18.sp).snug(24.3.sp),
    )
}

/** "4 days". Arabic changes the word with the number, so there the words around it name the thing and only the number stands here. */
@Composable
internal fun amount(n: Int, one: Int, many: Int): String = localNumber(n) + if (isArabicUi()) "" else "\u00A0" + stringResource(if (n == 1) one else many)

/** The word for [n] things. In Arabic the plural stands only after 3 to 10; the other numbers take the singular. */
@Composable
internal fun wordFor(n: Int, one: Int, many: Int): Int = if (if (isArabicUi()) n % 100 !in 3..10 else n == 1) one else many

/** [all] with the first [part] of it in [style]. */
internal fun marked(all: String, part: String, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    append(all)
    val from = if (part.isEmpty()) -1 else all.indexOf(part)
    if (from >= 0) addStyle(style, from, from + part.length)
}

/** A date without its year, unless it is so far away that it could be taken for another one. */
@Composable
internal fun nearDate(date: LocalDate, today: LocalDate): String = if (abs(date.toEpochDay() - today.toEpochDay()) < 300) localDayOfMonth(date) else localDate(date)

/** The ground of a card. */
internal fun Modifier.glanceCard(ground: Color, corner: Dp = 24.dp) = clip(RoundedCornerShape(corner)).background(ground)

/** The head of a card: a touch opens what it is about. */
@Composable
private fun CardHead(@DrawableRes icon: Int, ink: Color, title: String, onOpen: () -> Unit, text: String? = null, start: Dp = 14.dp, below: (@Composable () -> Unit)? = null, end: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).semantics(mergeDescendants = true) {}.heightIn(min = 48.dp).padding(start = start, end = start, top = 13.dp),
) {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)), Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(20.dp), tint = ink) }
        FlowRow(Modifier.weight(1f), Arrangement.spacedBy(5.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug())
            if (text != null) Quiet(text)
        }
        end()
    }
    below?.invoke()
}

/** The smaller words of the cards, 14 sp. */
@Composable
internal fun Quiet(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant, align: TextAlign? = null) =
    Text(text, modifier, color, textAlign = align, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp))

@Composable
private fun KhatmGlance(f: ProgressFacts, bars: () -> Float, links: GlanceLinks) {
    val tones = progressTones()
    val c = MaterialTheme.colorScheme
    val done = f.juz.count { it.complete }
    val text = when {
        f.khatm?.completedDay != null -> stringResource(R.string.khatm_finished)
        done > 0 -> stringResource(R.string.glance_juz_done, localNumber(done))
        else -> Glance.juzNow(f.juz)?.let { stringResource(R.string.glance_juz_now, localNumber(it)) }
    }
    Column(Edge.fillMaxWidth().glanceCard(tones.quran.ground).padding(bottom = 14.dp)) {
        CardHead(R.drawable.ic_flag, c.primary, stringResource(R.string.khatm_title), links.khatm, text, below = {
            JuzBars(f.juz, Modifier.padding(top = 11.dp), 3.dp, 3.dp, tones.quran.empty, bars)
        }) { Text(stringResource(R.string.khatm_percent, khatmPercent(f.read.size)), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold).snug(26.sp)) }
        val plan = f.plan
        FlowRow(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp), Arrangement.SpaceBetween) {
            if (plan != null) {
                val t = plan.today
                val left = (t.target - t.done).coerceAtLeast(0)
                Quiet(
                    when {
                        t.restDay -> stringResource(R.string.glance_rest)
                        left == 0 -> stringResource(R.string.glance_share_done)
                        else -> stringResource(R.string.glance_left_today, localNumber(left), if (plan.plan.unit == PlanUnit.AYAHS) stringResource(wordFor(left, R.string.unit_ayah, R.string.unit_ayahs)) else stringResource(wordFor(left, R.string.unit_page, R.string.unit_pages)))
                    },
                    Modifier.padding(end = 12.dp),
                )
                Quiet(stringResource(R.string.glance_until, nearDate(plan.plan.deadline, f.today)))
            } else {
                Quiet(stringResource(R.string.glance_of_ayahs, localNumber(f.read.size), localNumber(KhatmMath.TOTAL_AYAHS)), Modifier.padding(end = 12.dp))
                // What can be touched reaches further than the words, without moving the card.
                if (f.khatm?.completedDay == null) Text(
                    stringResource(R.string.glance_set_date), Modifier.reach(48.dp).clickable(role = Role.Button, onClick = links.plan).wrapContentHeight(),
                    c.primary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold).snug(18.2.sp),
                )
            }
        }
    }
}

/** At least [least] high for the finger, but it takes no more room than its words. */
private fun Modifier.reach(least: Dp) = layout { m, c ->
    val own = m.minIntrinsicHeight(c.maxWidth)
    val p = m.measure(c.copy(minHeight = maxOf(own, least.roundToPx()), maxHeight = Constraints.Infinity))
    layout(p.width, own) { p.place(0, (own - p.height) / 2) }
}

@Composable
internal fun shortDay(date: LocalDate): String = date.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, LocalConfiguration.current.locales[0])

@Composable
private fun ReadingGlance(week: List<DayFacts>, bars: () -> Float, onOpen: () -> Unit, modifier: Modifier) {
    val tones = progressTones()
    var chosen by rememberSaveable(week.last().date) { mutableIntStateOf(-1) }
    val day = week.getOrNull(chosen)
    val n = day?.ayahs ?: week.sumOf { it.ayahs }
    val most = week.maxOf { it.ayahs }.coerceAtLeast(1)
    val strong = tones.quran.strong
    WeekTile(R.drawable.ic_quran, tones.quran, R.string.glance_reading, day, n, R.string.unit_ayah, R.string.unit_ayahs, onOpen, modifier) {
        WeekFields(week, chosen, { chosen = it }, tones.quran.word, { d -> readingText(d.ayahs, d.pages, d.minutes) }) { i ->
            val grow = bars()
            val v = week[i].ayahs
            if (v == 0) drawRoundRect(tones.quran.empty, Offset(0f, size.height - 4.dp.toPx()), Size(size.width, 4.dp.toPx()), CornerRadius(2.dp.toPx()))
            else {
                val high = (size.height * v / most).coerceAtLeast(6.dp.toPx()) * grow
                val round = CornerRadius(7.dp.toPx().coerceAtMost(high / 2))
                val foot = CornerRadius(3.dp.toPx().coerceAtMost(high / 2))
                val shape = Path().apply { addRoundRect(RoundRect(0f, size.height - high, size.width, size.height, round, round, foot, foot)) }
                drawPath(shape, if (if (chosen >= 0) i == chosen else i == week.lastIndex) strong else tones.bars)
            }
        }
    }
}

@Composable
private fun PrayerGlance(week: List<DayFacts>, bars: () -> Float, onOpen: () -> Unit, modifier: Modifier) {
    val ink = progressTones().prayer
    var chosen by rememberSaveable(week.last().date) { mutableIntStateOf(-1) }
    val day = week.getOrNull(chosen)
    val one = R.string.unit_prayer
    val many = R.string.unit_prayers
    WeekTile(R.drawable.ic_prayer, ink, R.string.progress_prayer, day, day?.prayers?.size ?: week.sumOf { it.prayers.size }, one, many, onOpen, modifier) {
        WeekFields(week, chosen, { chosen = it }, ink.word, { d -> localNumber(d.prayers.size) + " " + stringResource(wordFor(d.prayers.size, one, many)) }) { i ->
            val grow = bars()
            val row = size.height / Salah.PRAYERS.size
            Salah.PRAYERS.forEachIndexed { n, p ->
                val at = Offset(size.width / 2, row * (n + .5f))
                drawCircle(ink.empty, 4.5.dp.toPx(), at)
                if (p in week[i].prayers) drawCircle(ink.strong, 4.5.dp.toPx() * grow, at, if (chosen < 0 || chosen == i) 1f else .55f)
            }
        }
    }
}

/** Half a row: a number of the last seven days, or of the day that is chosen, and a small chart. */
@Composable
private fun WeekTile(@DrawableRes icon: Int, ink: ProgressInk, name: Int, day: DayFacts?, n: Int, one: Int, many: Int, onOpen: () -> Unit, modifier: Modifier, chart: @Composable () -> Unit) = Column(
    modifier.glanceCard(ink.ground).heightIn(min = 172.dp).padding(bottom = 13.dp), Arrangement.SpaceBetween,
) {
    CardHead(icon, ink.strong, stringResource(name), onOpen, start = 13.dp, below = {
        val said = localNumber(n)
        val c = MaterialTheme.colorScheme
        Text(
            buildAnnotatedString {
                append(said)
                withStyle(SpanStyle(c.onSurfaceVariant, 14.sp, FontWeight.Normal)) { append(" " + stringResource(wordFor(n, one, many))) }
            },
            Modifier.padding(top = 8.dp, bottom = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold).snug(28.8.sp),
        )
    }) { Quiet(if (day == null) stringResource(R.string.glance_7_days) else shortDay(day.date)) }
    chart()
}

/** Seven days beside each other over their letters, today last. A touch chooses one, a second touch lets it go. [draw] draws one of them. */
@Composable
private fun WeekFields(week: List<DayFacts>, chosen: Int, onChoose: (Int) -> Unit, word: Color, said: @Composable (DayFacts) -> String, high: Dp = 56.dp, draw: DrawScope.(Int) -> Unit) =
    Row(Modifier.padding(horizontal = 10.5.dp).selectableGroup()) {
        week.forEachIndexed { i, d ->
            Column(Modifier.weight(1f).dayField(localDate(d.date) + ": " + said(d), i == chosen) { onChoose(if (i == chosen) -1 else i) }) {
                Spacer(Modifier.padding(horizontal = 2.5.dp).fillMaxWidth().height(high).drawBehind { draw(i) })
                DayLetter(d.date, i == week.lastIndex, i == chosen, word, Modifier.fillMaxWidth().padding(top = 5.dp))
            }
        }
    }

/** One day of a chart, as TalkBack finds it. */
internal fun Modifier.dayField(label: String, chosen: Boolean, onChoose: () -> Unit) = clip(RoundedCornerShape(8.dp)).selectable(chosen, role = Role.Button, onClick = onChoose)
    .clearAndSetSemantics { contentDescription = label; selected = chosen; role = Role.Button; onClick { onChoose(); true } }

/** The letter of a day; today is bold, a chosen one is underlined. */
@Composable
internal fun DayLetter(date: LocalDate, today: Boolean, chosen: Boolean, word: Color, modifier: Modifier = Modifier, others: Color = MaterialTheme.colorScheme.onSurfaceVariant) = Text(
    date.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, LocalConfiguration.current.locales[0]), modifier, if (today || chosen) word else others, textAlign = TextAlign.Center,
    textDecoration = if (chosen) TextDecoration.Underline else null, softWrap = false, overflow = TextOverflow.Visible,
    style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, fontWeight = if (today) FontWeight.Bold else FontWeight.Normal).snug(16.8.sp),
)

@Composable
private fun AmalGlance(f: ProgressFacts, bars: () -> Float, onOpen: () -> Unit) {
    val ink = progressTones().amal
    val c = MaterialTheme.colorScheme
    val week = f.week
    val shown = f.amal.take(AMAL_SHOWN)
    var chosen by rememberSaveable(f.today) { mutableIntStateOf(-1) }
    val day = week.getOrNull(chosen)
    fun reached(d: DayFacts, a: AmalEntity) = (d.amal[a.id] ?: 0) >= a.dailyTarget
    val n = localNumber((if (day != null) listOf(day) else week).sumOf { d -> f.amal.count { reached(d, it) } })
    val large = LocalDensity.current.fontScale > 1.3f
    val letters = with(LocalDensity.current) { 19.5.sp.toDp() }
    // The names lie over the rows, so that a day can be touched in its whole height.
    val row = if (large) letters + 24.dp else maxOf(letters, 18.dp)
    Column(Edge.padding(top = 10.dp).fillMaxWidth().glanceCard(ink.ground).padding(bottom = 13.dp)) {
        CardHead(R.drawable.ic_beads, ink.strong, stringResource(R.string.tab_amal), onOpen, day?.let { shortDay(it.date) }) {
            Text(
                marked(stringResource(R.string.glance_filled, n), n, SpanStyle(c.onSurface, 20.sp, FontWeight.SemiBold)), color = c.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(26.sp),
            )
        }
        Box(Modifier.padding(horizontal = 14.dp)) {
            Row(Modifier.padding(start = if (large) 0.dp else 87.dp).selectableGroup()) {
                week.forEachIndexed { i, d ->
                    val said = shown.filter { reached(d, it) }.joinToString(comma()) { it.name }.ifEmpty { stringResource(R.string.day_empty) }
                    Column(Modifier.weight(1f).dayField(localDate(d.date) + ": " + said, i == chosen) { chosen = if (chosen == i) -1 else i }) {
                        shown.forEach { a ->
                            val on = reached(d, a)
                            Spacer(
                                Modifier.padding(top = 9.dp).fillMaxWidth().height(row).drawBehind {
                                    val field = Size(size.width - 6.dp.toPx(), 18.dp.toPx())
                                    val at = Offset(3.dp.toPx(), if (large) size.height - field.height else (size.height - field.height) / 2)
                                    drawRoundRect(ink.empty, at, field, CornerRadius(7.dp.toPx()))
                                    if (on) drawRoundRect(ink.strong, at, field, CornerRadius(7.dp.toPx()), alpha = bars() * if (chosen < 0 || chosen == i) 1f else .55f)
                                },
                            )
                        }
                        DayLetter(d.date, i == week.lastIndex, i == chosen, ink.word, Modifier.fillMaxWidth().padding(top = 6.dp))
                    }
                }
            }
            Column(if (large) Modifier.fillMaxWidth() else Modifier.width(82.dp)) {
                shown.forEach { a ->
                    Box(Modifier.padding(top = 9.dp).height(row), if (large) Alignment.TopStart else Alignment.CenterStart) {
                        Text(a.name, Modifier.clearAndSetSemantics {}, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium).snug())
                    }
                }
            }
        }
        if (day != null) Quiet(
            shown.filter { (day.amal[it.id] ?: 0) > 0 }.let { l -> if (l.isEmpty()) stringResource(R.string.day_empty) else l.map { it.name + " " + localNumber(day.amal[it.id] ?: 0) }.joinToString(comma()) },
            Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (f.amal.size > AMAL_SHOWN) TextButton(onOpen, Modifier.padding(start = 2.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.library_see_all), color = ink.word, style = MaterialTheme.typography.titleSmall) }
    }
}

/** The present month, small. The rules are those of the calendar on the tab Daily. */
@Composable
private fun MonthGlance(f: ProgressFacts, onOpen: () -> Unit) {
    val tones = progressTones()
    val c = MaterialTheme.colorScheme
    var chosen by rememberSaveable(f.today) { mutableIntStateOf(-1) }
    val n = localNumber(f.activeInMonth)
    Column(Edge.padding(top = 10.dp).fillMaxWidth().glanceCard(tones.plain).padding(bottom = 14.dp)) {
        CardHead(R.drawable.ic_calendar, c.primary, f.month.month.getDisplayName(TextStyle.FULL_STANDALONE, LocalConfiguration.current.locales[0]), onOpen) {
            Text(
                marked(stringResource(R.string.glance_active, n), n, SpanStyle(c.onSurface, 20.sp, FontWeight.SemiBold)), color = c.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(26.sp),
            )
        }
        Column(Modifier.padding(horizontal = 11.dp).padding(top = 9.dp).selectableGroup()) {
            val blanks = (f.month.atDay(1).dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7
            (List(blanks) { null } + f.monthDays).chunked(7).forEach { row ->
                Row {
                    row.forEach { d ->
                        if (d == null) Spacer(Modifier.weight(1f)) else MonthField(d, f.today, tones, chosen == d.date.dayOfMonth, Modifier.weight(1f)) { chosen = if (chosen == d.date.dayOfMonth) -1 else d.date.dayOfMonth }
                    }
                    repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        val day = f.monthDays.getOrNull(chosen - 1)
        if (day != null) Quiet(localDayOfMonth(day.date) + ": " + daySaid(day), Modifier.padding(start = 14.dp, end = 14.dp, top = 9.dp).semantics { liveRegion = LiveRegionMode.Polite })
        else FlowRow(Modifier.padding(start = 14.dp, end = 14.dp, top = 9.dp), Arrangement.spacedBy(16.dp)) {
            val looks = listOf(tones.quran.strong to DayState.COMPLETE, tones.some to DayState.PARTIAL) + if (f.monthDays.any { it.state == DayState.PAUSED }) listOf(null to DayState.PAUSED) else emptyList()
            looks.forEach { (ink, state) ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).then(if (ink != null) Modifier.background(ink, RoundedCornerShape(4.dp)) else Modifier.border(1.5.dp, c.primary, RoundedCornerShape(4.dp))))
                    Quiet(stringResource(nameOf(state)))
                }
            }
        }
    }
}

/** What a day holds, in words. */
@Composable
internal fun daySaid(d: DayFacts): String = stringResource(nameOf(d.state)) + if (d.ayahs > 0 || d.minutes > 0) comma() + readingText(d.ayahs, d.pages, d.minutes) else ""

@Composable
private fun MonthField(d: DayFacts, today: LocalDate, tones: ProgressTones, chosen: Boolean, modifier: Modifier, onChoose: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val later = d.date > today
    val full = d.state == DayState.COMPLETE && !later
    val ground = when {
        later -> tones.later
        full -> tones.quran.strong
        d.state == DayState.PARTIAL -> tones.some
        else -> tones.none
    }
    val label = listOfNotNull(if (d.date == today) stringResource(R.string.tab_today) else null, localDate(d.date)).joinToString(comma())
    Box(
        modifier.then(if (later) Modifier.clearAndSetSemantics { contentDescription = label } else Modifier.dayField(label + ": " + daySaid(d), chosen, onChoose)).padding(3.dp)
            .heightIn(min = 27.dp).drawBehind {
                fun field(out: Dp, color: Color, style: DrawStyle = Fill) = out.toPx().let { drawRoundRect(color, Offset(-it, -it), Size(size.width + 2 * it, size.height + 2 * it), CornerRadius(9.dp.toPx() + it), style) }
                // It stands 2 around the day, in the room between two of them.
                if (d.date == today || chosen) field(2.5.dp, c.primary, Stroke(if (chosen) 1.dp.toPx() else 1.5.dp.toPx()))
                field(0.dp, ground)
                if (d.state == DayState.PAUSED && !later) field((-1).dp, c.primary, Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))))
            },
        Alignment.Center,
    ) {
        Text(localNumber(d.date.dayOfMonth), Modifier.fillMaxWidth(), if (later) tones.onLater else if (full) c.onPrimary else c.onSurface, textAlign = TextAlign.Center, softWrap = false, overflow = TextOverflow.Visible, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.2.sp))
    }
}

@Composable
private fun SmallTiles(f: ProgressFacts, links: GlanceLinks) {
    val h = f.hijri
    val all = listOfNotNull(
        SmallTile(R.drawable.ic_sunrise, amount(f.fastsInMonth, R.string.unit_day, R.string.unit_days), stringResource(R.string.glance_fasts), links.fasting),
        f.opens?.let { SmallTile(R.drawable.ic_lock, amount(it, R.string.unit_time, R.string.unit_times), stringResource(R.string.glance_opens), links.lock) },
        if (h == null) SmallTile(R.drawable.ic_moon, stringResource(R.string.calendar_title), null, links.calendar) else SmallTile(R.drawable.ic_moon, localNumber(h.day), hijriMonthName(h.month), links.calendar),
    )
    Tiles(all, Edge.padding(top = 10.dp), progressTones().plain, 104.dp)
}

/** A page of its own: its icon above, and below what it holds now. */
internal class SmallTile(@param:DrawableRes val icon: Int, val value: String, val text: String?, val onOpen: () -> Unit)

/** Tiles beside each other; with large letters they stand below each other. */
@Composable
internal fun Tiles(all: List<SmallTile>, modifier: Modifier, ground: Color, high: Dp) {
    val one = @Composable { t: SmallTile, m: Modifier ->
        val words = @Composable {
            Column {
                Text(t.value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug(21.3.sp))
                if (t.text != null) Quiet(t.text)
            }
        }
        val card = m.glanceCard(ground, 22.dp).clickable(role = Role.Button, onClick = t.onOpen)
        val icon = @Composable { Icon(painterResource(t.icon), null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary) }
        if (LocalDensity.current.fontScale > 1.3f) Row(card.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { icon(); words() }
        else Column(card.heightIn(min = high).padding(horizontal = 12.dp, vertical = 13.dp), Arrangement.SpaceBetween) { icon(); Box(Modifier.padding(top = 8.dp)) { words() } }
    }
    if (LocalDensity.current.fontScale > 1.3f) Column(modifier, Arrangement.spacedBy(10.dp)) { all.forEach { one(it, Modifier) } }
    else Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) { all.forEach { one(it, Modifier.weight(1f).fillMaxHeight()) } }
}
