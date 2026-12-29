// SPDX-License-Identifier: GPL-3.0-or-later
// The top of the Quran tab: the open book at the reader's place, and how far today and the Khatm are.
package com.duljah.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.R
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranIndex
import com.duljah.app.data.GoalRepository
import com.duljah.app.domain.DailyGoalMath
import com.duljah.app.domain.GoalProgress
import com.duljah.app.domain.QuranGoal
import com.duljah.app.ui.components.LitArch
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.components.sheetPath
import com.duljah.app.ui.progress.khatmPercent
import com.duljah.app.ui.quran.place
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.cardTones
import com.duljah.app.ui.today.rememberToday
import com.duljah.app.ui.today.unitText
import kotlinx.coroutines.flow.combine

/** Today's reading goal and how much of it is done; null until both are known. */
@Composable
internal fun rememberReading(goals: GoalRepository, index: QuranIndex): Pair<QuranGoal, GoalProgress>? {
    val day = rememberToday()
    val reading by remember(goals, index, day) {
        combine(goals.quranGoal, goals.ayahsReadOn(day), goals.secondsOn(day)) { goal, ayahs, seconds -> goal to DailyGoalMath.progress(goal, index, ayahs, seconds) }
    }.collectAsStateWithLifecycle(null)
    return reading
}

// Places of design/quran-v3/01-my.html, in dp. All of them are counted from the tabs, which stand lower with large letters.
private const val ARCH_BELOW_TABS = 14f
private const val WORDS_BELOW_TABS = 32f
private const val BOOK_BELOW_TABS = 130f
private const val BOOK_BELOW_WORDS = 6f
private const val BUTTON_BELOW_BOOK = 7f
private const val SHEET_BELOW_BUTTON = 11f
/** The open book at .95 of the size it was drawn in. */
private const val BOOK = 294.5f

/** Where the arch and the book stand, in dp. */
private data class HeroPlan(val point: Float, val book: Float)

/**
 * The reader's place in an arch of light, and below it the Mushaf open at [last], or at its first page for someone who has not
 * read here yet. The sheet of the page lies over its end. It is as high as its words need, so nothing overlaps with large letters.
 * While the text is still being loaded there is only the arch, at its usual height.
 */
@Composable
internal fun BookHero(data: QuranData?, last: Int, top: GreenTop, onRead: () -> Unit) {
    val plan = remember { mutableStateOf<HeroPlan?>(null) }
    Layout(
        contents = listOf(
            { HeroGround(plan) },
            { if (data != null) PlaceWords(data.index, last.coerceAtLeast(0)) },
            {
                if (data != null) {
                    val right = rightPage(if (last < 0) 1 else data.index.pageOf(last))
                    OpenBook(
                        data, last.takeIf { it >= 0 },
                        if (last < 0) stringResource(R.string.quran_book_start, localNumber(right), localNumber(right + 1))
                        else stringResource(R.string.quran_book, localNumber(right), localNumber(right + 1), localNumber(data.index.ayaOf(last))),
                        onClick = onRead,
                    )
                }
            },
            {
                if (data != null) Button(
                    onRead, Modifier.heightIn(min = 50.dp), colors = ButtonDefaults.buttonColors(Color.White, Palette.Emerald), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                ) {
                    Text(
                        stringResource(if (last < 0) R.string.quran_start else R.string.quran_read_here),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug(), textAlign = TextAlign.Center,
                    )
                }
            },
        ),
        Modifier.fillMaxWidth(),
    ) { (ground, words, book, button), c ->
        val wide = c.maxWidth
        val width = minOf(wide - 32.dp.roundToPx(), BOOK.dp.roundToPx())
        fun below(px: Int, dp: Float) = px + dp.dp.roundToPx()
        val w = words.firstOrNull()?.measure(Constraints(maxWidth = width))
        val b = book.firstOrNull()?.measure(Constraints.fixedWidth(width))
        val n = button.firstOrNull()?.measure(Constraints.fixedWidth(width))
        val wordsAt = below(top.end, WORDS_BELOW_TABS)
        val bookAt = maxOf(below(top.end, BOOK_BELOW_TABS), below(wordsAt + (w?.height ?: 0), BOOK_BELOW_WORDS))
        val buttonAt = below(bookAt + (b?.height ?: 244.dp.roundToPx()), BUTTON_BELOW_BOOK)
        val sheet = below(buttonAt + (n?.height ?: 50.dp.roundToPx()), SHEET_BELOW_BUTTON)
        val new = HeroPlan(top.end.toDp().value + ARCH_BELOW_TABS, bookAt.toDp().value)
        if (plan.value != new) plan.value = new
        val g = ground.first().measure(Constraints.fixed(wide, below(sheet, SHEET_CORNER)))
        layout(wide, below(sheet, 16f)) {
            g.place(0, 0)
            w?.let { it.place((wide - it.width) / 2, wordsAt) }
            b?.place((wide - b.width) / 2, bookAt)
            n?.place((wide - n.width) / 2, buttonAt)
        }
    }
}

/** The drawing, in a layer of its own: scrolling never draws it again. */
@Composable
private fun HeroGround(plan: State<HeroPlan?>) {
    val page = MaterialTheme.colorScheme.background
    Spacer(
        Modifier.graphicsLayer().drawWithCache {
            val art = plan.value?.let { GreenArt(size, density, it.point, it.book, page) }
            onDrawBehind { art?.draw(this) }
        },
    )
}

/** The green with the arch and the golden light behind the book, which begins at [book]; everything in dp. */
internal class GreenArt(size: Size, private val unit: Float, point: Float, private val book: Float, private val page: Color) {
    private val wide = size.width / unit
    private val high = size.height / unit
    private val ground = Brush.verticalGradient(0f to Green.TOP, Green.MIDDLE_AT to Green.MIDDLE, 1f to Green.FOOT, endY = high)
    private val inside = Brush.verticalGradient(listOf(Green.ARCH_TOP, Green.ARCH_FOOT), point - 8, point + 312)
    private val arch = LitArch(wide / 2, 138f, point, high, inside, LitArch.edge(point - 8, point + 312, .08f), .06f to .1f)
    private val lamp = Offset(wide / 2, book + 104).let { Brush.radialGradient(listOf(Green.LAMP, Green.LAMP.copy(alpha = 0f)), it, 190f) }
    private val sheet = sheetPath(Size(wide, high), SHEET_CORNER)

    fun draw(scope: DrawScope) = with(scope) {
        scale(unit, unit, Offset.Zero) {
            drawRect(ground, size = Size(wide, high))
            arch.draw(this)
            drawRect(lamp, Offset(0f, book - 94), Size(wide, high - book + 94))
            drawPath(sheet, page)
        }
    }
}

/** Lines as high as in the drawing; the Arabic letters of the app need a little more. */
@Composable
@ReadOnlyComposable
private fun TextStyle.tight(height: TextUnit) = if (LocalConfiguration.current.locales[0].language == "ar") copy(lineHeight = height * 1.1f) else snug(height)

/** The Arabic letters come from a font that keeps more room above and below them than the drawing has. Only that empty room is taken away. */
@Composable
private fun Modifier.closer(by: TextUnit): Modifier = if (!isArabicUi()) this else layout { m, c ->
    val p = m.measure(c)
    val less = by.roundToPx().coerceAtMost(p.height / 3)
    layout(p.width, p.height - less) { p.place(0, -less / 2) }
}

/** The name in the hand of the Mushaf, and the place in the reader's own words. In Arabic one name is enough. */
@Composable
private fun PlaceWords(index: QuranIndex, at: Int) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    val sura = index.suraOf(at)
    val type = MaterialTheme.typography
    val ayah = stringResource(R.string.quran_ayah_n, localNumber(index.ayaOf(at)))
    // The arch is narrow where the name begins: a longer one is written a little smaller, so that it never touches the line.
    ArabicName(sura.name, 38.sp, Modifier.widthIn(max = 84.dp), Palette.Glow)
    Text(
        if (isArabicUi()) ayah else stringResource(R.string.today_sura_ayah, suraName(sura), localNumber(index.ayaOf(at))), Modifier.closer(3.sp).semantics { heading() },
        style = type.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold).tight(24.7.sp), color = Color.White, textAlign = TextAlign.Center,
    )
    Text(
        stringResource(R.string.quran_page_n, localNumber(index.pageOf(at))) + comma() + stringResource(R.string.quran_juz_n, localNumber(index.juzOf(at))), Modifier.closer(9.sp),
        style = type.bodyMedium.copy(fontSize = 14.sp).tight(18.2.sp), color = Palette.OnDeep, textAlign = TextAlign.Center,
    )
}

/** The first card of the sheet: today's amount, and the Khatm with one bar for each of the 30 parts. */
@Composable
internal fun Amounts(reading: Pair<QuranGoal, GoalProgress>?, read: Int, juz: List<GoalProgress>, onClick: () -> Unit) {
    val tones = cardTones()
    val c = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val today: @Composable () -> Unit = {
        Row(Modifier.heightIn(min = 46.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            RoundShare(reading?.second?.fraction ?: 0f, 46.dp, 3.5.dp) { Icon(painterResource(R.drawable.ic_quran), null, Modifier.size(21.dp), tint = c.primary) }
            if (reading != null) Column {
                val (goal, p) = reading
                Text(localNumber(p.done.coerceAtMost(p.target)) + "/" + localNumber(p.target), Modifier.closer(3.sp), style = type.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).tight(20.4.sp))
                Text(stringResource(R.string.quran_amount_today, unitText(goal.unit, p.target)), Modifier.closer(9.sp), style = type.bodySmall.copy(fontSize = 14.sp).tight(18.2.sp), color = c.onSurfaceVariant)
            }
        }
    }
    val khatm: @Composable () -> Unit = {
        Column {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Text(stringResource(R.string.khatm_title), Modifier.weight(1f), style = type.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).tight(19.5.sp))
                Text(stringResource(R.string.khatm_percent, khatmPercent(read)), style = type.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).tight(19.5.sp), color = c.primary)
            }
            JuzBars(juz)
        }
    }
    val card = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(tones.card).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp)
    // With large letters the two stand below each other.
    if (LocalDensity.current.fontScale > 1.3f) Column(card, Arrangement.spacedBy(14.dp)) {
        today()
        HorizontalDivider(color = tones.track)
        khatm()
    } else Row(card.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Box(Modifier.widthIn(min = 125.dp)) { today() }
        VerticalDivider(color = tones.track)
        Box(Modifier.weight(1f)) { khatm() }
    }
}

/** The thirty juz as bars beside each other, each filled from below as far as it is read. [grown] is how much of that is shown. */
@Composable
internal fun JuzBars(juz: List<GoalProgress>, modifier: Modifier = Modifier, between: Dp = 2.dp, corner: Dp = 2.dp, track: Color = cardTones().track, grown: () -> Float = { 1f }) {
    val c = MaterialTheme.colorScheme
    Spacer(
        modifier.fillMaxWidth().height(22.dp).drawBehind {
            val gap = between.toPx()
            val wide = (size.width - gap * (JUZ - 1)) / JUZ
            val round = CornerRadius(corner.toPx().coerceAtMost(wide / 2))
            for (i in 0 until JUZ) {
                val x = (wide + gap) * if (layoutDirection == LayoutDirection.Rtl) JUZ - 1 - i else i
                drawRoundRect(track, Offset(x, 0f), Size(wide, size.height), round)
                val part = juz.getOrNull(i) ?: continue
                // The first ayahs show too.
                if (part.done > 0) (size.height * part.fraction).coerceAtLeast(2.dp.toPx()).let { it * grown() }.let { drawRoundRect(c.primary, Offset(x, size.height - it), Size(wide, it), round) }
            }
        },
    )
}

private const val JUZ = 30

/** A ring that is filled as far as [share], with something small in its middle. The words beside it say the same. */
@Composable
internal fun RoundShare(share: Float, size: Dp, line: Dp, content: @Composable () -> Unit) {
    val track = cardTones().track
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).drawBehind {
            val width = line.toPx()
            val area = Size(this.size.width - width, this.size.height - width)
            val from = Offset(width / 2, width / 2)
            drawArc(track, 0f, 360f, false, from, area, style = Stroke(width))
            if (share > 0f) drawArc(c.primary, -90f, 360f * share.coerceAtMost(1f), false, from, area, style = Stroke(width, cap = StrokeCap.Round))
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}
