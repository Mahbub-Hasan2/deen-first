// SPDX-License-Identifier: GPL-3.0-or-later
// The tab "Khatm", design/progress-v3/05 to 07: thirty beads around how far it is, the plan, and the thirty juz.
package com.duljah.app.ui.progress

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.ActivePlan
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.KhatmMath
import com.duljah.app.domain.PlanUnit
import com.duljah.app.ui.amal.beadLight
import com.duljah.app.ui.amal.beadsOn
import com.duljah.app.ui.components.Bar
import com.duljah.app.ui.components.Chevron
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.components.archPath
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.components.sheetPath
import com.duljah.app.ui.localDate
import com.duljah.app.ui.quran.GreenPage
import com.duljah.app.ui.quran.GreenTop
import com.duljah.app.ui.quran.OnSheet
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.progressTones
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.PlanNotes
import com.duljah.app.ui.today.cardTones
import java.text.NumberFormat
import java.time.LocalDate

// Places of the drawing, in dp below the tabs; the arches as half their width, their point and their feet.
private val FAR = 159f to 6f
private val ROOM = 115f to 36f
private const val ROOM_FEET = 236f
private val THREAD = 132f to 16f
private const val THREAD_FEET = 228f
private const val WORDS = 74f
private const val WORDS_WIDE = 214f
private const val BUTTON = 248f
private const val BUTTON_HIGH = 54f
private const val SHEET = 316f
/** The room between the words and the button. */
private const val ABOVE_BUTTON = 14f
private const val BEAD = 6f

private val Edge = OnSheet.padding(horizontal = 16.dp)

/** [last] is where the reader stands; null until it is known. */
@Composable
internal fun KhatmTab(f: ProgressFacts?, last: Int?, top: GreenTop, list: LazyListState, moved: () -> Float, links: ProgressLinks, onStart: () -> Unit) {
    var how by rememberSaveable { mutableStateOf(false) }
    var again by rememberSaveable { mutableStateOf(false) }
    GreenPage(top, list, moved, { KhatmHero(f, top) { if (f != null && last != null) if (f.khatm?.completedDay != null) onStart() else links.read(KhatmMath.nextUnread(f.read, from = last) ?: 0) } }) {
        if (f == null) return@GreenPage
        val done = f.khatm?.completedDay != null
        item(key = "plan") { if (f.plan != null && !done) PlanCard(f.plan, f.today, links.plan) else WhenCard(links.plan) }
        item(key = "juz") {
            JuzFields(f.juz) { n -> links.read(KhatmMath.nextUnread(f.read, from = 0, within = f.index.juzRange(n)) ?: f.index.juzStart(n)) }
        }
        item(key = "more") {
            Column(Edge.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 4.dp).padding(top = 10.dp), Arrangement.spacedBy(2.dp)) {
                    Quiet(stringResource(R.string.khatm_touch_juz))
                    if (f.completed > 0) Quiet(stringResource(R.string.khatm_completed_count, localNumber(f.completed)))
                }
                val restart = !done && f.read.isNotEmpty()
                val how1 = @Composable { m: Modifier -> PaleButton(R.string.khatm_how, m) { how = true } }
                val again1 = @Composable { m: Modifier -> PaleButton(R.string.khatm_restart, m) { again = true } }
                val m = Modifier.padding(top = 14.dp).fillMaxWidth()
                if (LocalDensity.current.fontScale > 1.3f) Column(m, Arrangement.spacedBy(10.dp)) { how1(Modifier.fillMaxWidth()); if (restart) again1(Modifier.fillMaxWidth()) }
                else Row(m.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) { how1(Modifier.weight(1f).fillMaxHeight()); if (restart) again1(Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
    if (how && f != null) DetailSheet({ how = false }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.inside).padding(bottom = 24.dp), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.khatm_how), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp).snug())
            Text(stringResource(R.string.khatm_touch), style = MaterialTheme.typography.bodyLarge)
            val k = f.khatm
            if (k?.completedDay == null) Text(
                if (k == null) stringResource(R.string.khatm_not_started) else stringResource(R.string.khatm_started, localDate(LocalDate.parse(k.startedDay))),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (again) AlertDialog(
        onDismissRequest = { again = false },
        title = { Text(stringResource(R.string.khatm_restart_title)) },
        text = { Text(stringResource(R.string.khatm_restart_text)) },
        confirmButton = { TextButton(onClick = { onStart(); again = false }) { Text(stringResource(R.string.khatm_restart)) } },
        dismissButton = { TextButton(onClick = { again = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Where the arch of the Khatm stands, in dp. */
private data class KhatmPlace(val middle: Float, val tabs: Float, val lower: Float)

@Composable
private fun KhatmHero(f: ProgressFacts?, top: GreenTop, onGo: () -> Unit) {
    val place = remember { mutableStateOf<KhatmPlace?>(null) }
    val juz = f?.juz.orEmpty()
    Layout(
        contents = listOf({ KhatmGround(place) }, { KhatmBeads(place, juz) }, { if (f != null) KhatmWords(f, juz.count { it.complete }) }, { if (f != null) GoButton(f, onGo) }),
        Modifier.fillMaxWidth(),
    ) { (ground, beads, words, button), c ->
        fun px(dp: Float) = dp.dp.roundToPx()
        val wide = c.maxWidth
        val w = words.firstOrNull()?.measure(Constraints(maxWidth = px(WORDS_WIDE)))
        val b = button.firstOrNull()?.measure(Constraints(minWidth = px(240f), maxWidth = wide - px(48f)))
        // Large letters make the arch higher.
        val more = (top.end + px(WORDS) + (w?.height ?: 0) + px(ABOVE_BUTTON) - (top.end + px(BUTTON))).coerceAtLeast(0)
        val buttonAt = top.end + px(BUTTON) + more
        val sheet = top.end + px(SHEET) + more + ((b?.height ?: 0) - px(BUTTON_HIGH)).coerceAtLeast(0)
        val new = KhatmPlace(wide.toDp().value / 2, top.end.toDp().value, more.toDp().value)
        if (place.value != new) place.value = new
        val all = Constraints.fixed(wide, sheet + px(SHEET_CORNER))
        val g = ground.first().measure(all)
        val l = beads.first().measure(all)
        layout(wide, sheet + px(16f)) {
            g.place(0, 0)
            l.place(0, 0)
            w?.place((wide - w.width) / 2, top.end + px(WORDS))
            b?.place((wide - b.width) / 2, buttonAt)
        }
    }
}

internal fun greenLight(high: Float) = Brush.verticalGradient(0f to Green.TOP, Green.MIDDLE_AT to Green.MIDDLE, 1f to Green.FOOT, endY = high)

/** All of the green that never changes. */
@Composable
private fun KhatmGround(place: State<KhatmPlace?>) {
    val page = MaterialTheme.colorScheme.background
    Spacer(
        Modifier.graphicsLayer().drawWithCache {
            val p = place.value
            val high = size.height / density
            val wide = size.width / density
            val ground = greenLight(high)
            val sheet = sheetPath(Size(wide, high), SHEET_CORNER)
            if (p == null) return@drawWithCache onDrawBehind { scale(density, density, Offset.Zero) { drawRect(ground, size = Size(wide, high)); drawPath(sheet, page) } }
            fun arch(a: Pair<Float, Float>, feet: Float) = archPath(p.middle, a.first, p.tabs + a.second, feet)
            val far = arch(FAR, high)
            val room = arch(ROOM, p.tabs + ROOM_FEET + p.lower).apply { close() }
            val thread = arch(THREAD, p.tabs + THREAD_FEET + p.lower)
            val lamp = Brush.radialGradient(listOf(Green.KHATM_LAMP, Green.KHATM_LAMP.copy(alpha = 0f)), Offset(p.middle, p.tabs + 276 + p.lower), 160f)
            val inside = Brush.verticalGradient(listOf(Green.BEADS_TOP, Green.BEADS_FOOT), p.tabs + 16, p.tabs + 246 + p.lower)
            onDrawBehind {
                scale(density, density, Offset.Zero) {
                    drawRect(ground, size = Size(wide, high))
                    drawRect(lamp, size = Size(wide, high))
                    drawPath(far, Color.White, .055f, Stroke(1f))
                    drawPath(room, inside)
                    drawPath(thread, Color.White, .16f, Stroke(1f))
                    drawPath(sheet, page)
                }
            }
        },
    )
}

/** One bead for each juz: golden when it is done; a golden core that grows, with a ring, when it is begun. */
@Composable
private fun KhatmBeads(place: State<KhatmPlace?>, juz: List<GoalProgress>) = Spacer(
    Modifier.graphicsLayer().drawWithCache {
        val p = place.value ?: return@drawWithCache onDrawBehind {}
        val beads = beadsOn(archPath(p.middle, THREAD.first, p.tabs + THREAD.second, p.tabs + THREAD_FEET + p.lower), JUZ).let { if (layoutDirection == LayoutDirection.Rtl) it.reversed() else it }
        val lights = beads.map { beadLight(it, BEAD) }
        onDrawBehind {
            scale(density, density, Offset.Zero) {
                beads.forEachIndexed { i, at ->
                    val part = juz.getOrNull(i)
                    if (part?.complete == true) {
                        drawCircle(Green.LIT_AROUND, 9.5f, at)
                        drawCircle(lights[i], BEAD, at)
                    } else {
                        drawCircle(Green.BEAD, BEAD, at)
                        if (part != null && part.done > 0) {
                            drawCircle(Palette.Glow, 1.6f + (BEAD - 1.6f) * part.fraction, at)
                            drawCircle(Palette.Glow, 7.8f, at, style = Stroke(1.5f))
                        }
                    }
                }
            }
        }
    },
)

private const val JUZ = 30

@Composable
private fun KhatmWords(f: ProgressFacts, done: Int) {
    val type = MaterialTheme.typography
    val percent = khatmPercent(f.read.size)
    val said = stringResource(R.string.khatm_said, percent, localNumber(done))
    val ended = f.khatm?.completedDay
    // The number is large enough as it is, so it grows less than the other words.
    val big = with(LocalDensity.current) { (70 * fontScale.coerceAtMost(1.3f) / fontScale).sp }
    Column(Modifier.clearAndSetSemantics { contentDescription = said; progressBarRangeInfo = ProgressBarRangeInfo(f.read.size.toFloat() / KhatmMath.TOTAL_AYAHS, 0f..1f) }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(if (ended != null) R.string.khatm_finished else R.string.khatm_this), textAlign = TextAlign.Center, style = type.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold).snug(24.sp), color = Color.White)
        val all = stringResource(R.string.khatm_percent, percent)
        Text(
            // The sign is smaller than the number, wherever the language puts it.
            buildAnnotatedString { append(all); all.forEachIndexed { i, ch -> if (ch == '%' || ch == '٪') addStyle(SpanStyle(fontSize = big * .54f), i, i + 1) } },
            softWrap = false, overflow = TextOverflow.Visible, style = type.displayLarge.copy(fontSize = big).snug(big * (80f / 70)), color = Color.White,
        )
        Text(
            if (ended != null) stringResource(R.string.khatm_finished_on, nearDate(LocalDate.parse(ended), f.today))
            else stringResource(R.string.khatm_ayahs, localNumber(f.read.size), localNumber(KhatmMath.TOTAL_AYAHS)),
            textAlign = TextAlign.Center, style = type.bodyMedium.copy(fontSize = 15.sp).snug(22.sp), color = Green.ON_TABS,
        )
    }
}

@Composable
private fun GoButton(f: ProgressFacts, onGo: () -> Unit) = Box(
    Modifier.heightIn(min = BUTTON_HIGH.dp).clip(CircleShape).background(Color.White).clickable(role = Role.Button, onClick = onGo).padding(horizontal = 20.dp, vertical = 6.dp), Alignment.Center,
) {
    Text(
        stringResource(if (f.khatm?.completedDay != null) R.string.khatm_new else if (f.read.isEmpty()) R.string.quran_start else R.string.go_on),
        textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp).snug(), color = Green.ON_CHOSEN,
    )
}

/** How the plan stands today, and when it ends. */
@Composable
private fun PlanCard(plan: ActivePlan, today: LocalDate, onEdit: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val t = plan.today
    Column(Edge.fillMaxWidth().glanceCard(cardTones().card).padding(start = 18.dp, end = 18.dp, top = 16.dp)) {
        if (t.restDay) Text(stringResource(R.string.plan_rest_today), style = type.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug())
        else {
            FlowRow(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.khatm_share_today), Modifier.padding(end = 12.dp), style = type.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug())
                Text(
                    stringResource(if (plan.plan.unit == PlanUnit.AYAHS) R.string.glance_of_ayahs else R.string.glance_of_pages, localNumber(t.done.coerceAtMost(t.target)), localNumber(t.target)),
                    style = type.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug(), color = c.primary,
                )
            }
            Bar(t.progress.fraction, Modifier.padding(top = 10.dp), track = cardTones().track)
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp)) {
            Until(R.string.plan_date, plan.plan.deadline, today, Alignment.Start, Modifier.padding(end = 20.dp))
            // With large letters it stands below the other date, and begins where that begins.
            t.forecast?.let { Until(R.string.khatm_pace, it, today, if (LocalDensity.current.fontScale > 1.3f) Alignment.Start else Alignment.End) }
        }
        Column(Modifier.padding(top = if (t.behind > 0 || t.suggested != null) 10.dp else 0.dp), Arrangement.spacedBy(6.dp)) { PlanNotes(plan) }
        TextButton(onEdit, Modifier.outset(12.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.edit), style = type.titleSmall) }
    }
}

@Composable
private fun Until(name: Int, date: LocalDate, today: LocalDate, side: Alignment.Horizontal, modifier: Modifier = Modifier) = Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = side) {
    Quiet(stringResource(name))
    Text(nearDate(date, today), style = MaterialTheme.typography.labelLarge.snug(21.sp))
}

@Composable
private fun WhenCard(onPlan: () -> Unit) = Row(
    Edge.fillMaxWidth().glanceCard(cardTones().card).clickable(role = Role.Button, onClick = onPlan).padding(horizontal = 18.dp, vertical = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_flag), null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.khatm_when), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).snug())
        Quiet(stringResource(R.string.khatm_when_text))
    }
    Chevron()
}

/** The heading of a part, and quieter beside it what belongs to it. */
@Composable
internal fun PartTitle(title: String, text: String? = null, above: Dp = 24.dp) = FlowRow(OnSheet.fillMaxWidth().padding(horizontal = 20.dp).padding(top = above), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
    Text(title, Modifier.semantics { heading() }.padding(end = 12.dp), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold).snug())
    if (text != null) Quiet(text)
}

/** The 30 parts. A touch opens the first ayah of a part that is not read yet. */
@Composable
private fun JuzFields(juz: List<GoalProgress>, onOpen: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    val tones = progressTones()
    val card = cardTones().card
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PartTitle(stringResource(R.string.khatm_30), stringResource(R.string.khatm_done_n, localNumber(juz.count { it.complete })))
        // What is touched reaches half of the room between two fields, so that it is 48 and more high.
        Column(OnSheet.padding(horizontal = 12.dp).padding(top = 8.dp)) {
            juz.withIndex().chunked(6).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min)) {
                    row.forEach { (i, p) ->
                        val label = stringResource(R.string.khatm_juz_progress, localNumber(i + 1), localNumber(p.done), localNumber(p.target))
                        val begun = p.done > 0 && !p.complete
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clickable { onOpen(i + 1) }.clearAndSetSemantics { contentDescription = label; role = Role.Button; onClick { onOpen(i + 1); true } }
                                .padding(4.dp).clip(RoundedCornerShape(15.dp)).background(if (p.complete) c.primary else card)
                                .drawBehind { if (begun) (size.height * p.fraction).let { drawRect(tones.begun, Offset(0f, size.height - it), Size(size.width, it)) } }
                                .then(if (begun) Modifier.border(2.dp, c.primary, RoundedCornerShape(15.dp)) else Modifier).heightIn(min = 46.dp),
                            Alignment.Center,
                        ) {
                            Text(
                                localNumber(i + 1), color = if (p.complete) c.onPrimary else c.onSurface, softWrap = false,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = if (p.complete) FontWeight.SemiBold else if (begun) FontWeight.Bold else FontWeight.Normal).snug(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaleButton(name: Int, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(cardTones().card).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp), Alignment.Center,
) { Text(stringResource(name), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall.snug(), color = MaterialTheme.colorScheme.primary) }

/** The first pages count too: below ten percent it is said to a tenth, so that nobody who has begun sees a zero. */
@Composable
internal fun khatmPercent(read: Int): String {
    val percent = KhatmMath.percent(read)
    if (read == 0 || percent >= 10) return localNumber(percent)
    val tenths = (read * 1_000 / KhatmMath.TOTAL_AYAHS).coerceAtLeast(1)
    return NumberFormat.getInstance(LocalConfiguration.current.locales[0]).apply { maximumFractionDigits = 1 }.format(tenths / 10.0)
}

