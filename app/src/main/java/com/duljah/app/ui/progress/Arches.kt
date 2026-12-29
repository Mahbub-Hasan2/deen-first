// SPDX-License-Identifier: GPL-3.0-or-later
// The three arches of design/progress-v3/01-overview.html: how far prayer, Quran and Amal are today.
package com.duljah.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.domain.GlancePart
import com.duljah.app.domain.GlanceShare
import com.duljah.app.domain.GoalUnit
import com.duljah.app.ui.components.SHEET_CORNER
import com.duljah.app.ui.components.archPath
import com.duljah.app.ui.components.sheetPath
import com.duljah.app.ui.quran.GreenTop
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug


/** Half the width of each arch, and its point below the tabs, in dp; the outer one first. */
private val ARCHES = listOf(84f to 20f, 62f to 47f, 40f to 74f)
private const val FEET = 178f
private const val LINE = 15f
/** The arches stand at this place of a drawing 360 wide; their lines begin at the other. */
private const val MIDDLE = 107f
private const val WORDS = 214f
private const val WIDE = 360f
private const val WORDS_BELOW_TABS = 18f
private const val WORDS_END = 170f
private const val SHEET = 202f

/** Where the arches stand, in dp. */
private data class ArchesPlan(val middle: Float, val tabs: Float)

/** [lit] is how much of their light is there. With large letters, or words that are too long, the lines stand below the arches. */
@Composable
internal fun ArchesHero(shares: List<GlanceShare>, top: GreenTop, lit: () -> Float) {
    val plan = remember { mutableStateOf<ArchesPlan?>(null) }
    val large = LocalDensity.current.fontScale > 1.3f
    Layout(
        contents = listOf({ ArchesGround(plan) }, { LitArches(plan, shares, lit) }, { shares.forEach { ShareLine(it) } }),
        Modifier.fillMaxWidth(),
    ) { (ground, light, lines), c ->
        val wide = c.maxWidth
        fun px(dp: Float) = dp.dp.roundToPx()
        // On a wider screen the whole drawing stands in the middle.
        val start = ((wide - px(WIDE)) / 2).coerceAtLeast(0)
        val room = wide - start - px(WORDS) - px(8f)
        val beside = !large && lines.all { it.minIntrinsicWidth(Constraints.Infinity) <= room }
        val placed = lines.map { it.measure(Constraints(maxWidth = if (beside) room else wide - px(40f))) }
        val gap = px(10f)
        val high = placed.sumOf { it.height } + gap * (placed.size - 1).coerceAtLeast(0)
        val wordsAt = top.end + if (beside) px(WORDS_BELOW_TABS) + ((px(WORDS_END - WORDS_BELOW_TABS) - high) / 2).coerceAtLeast(0) else px(FEET + 26f)
        val sheet = if (beside) maxOf(top.end + px(SHEET), wordsAt + high + px(10f)) else wordsAt + high + px(18f)
        val new = ArchesPlan(if (beside) start.toDp().value + MIDDLE else wide.toDp().value / 2, top.end.toDp().value)
        if (plan.value != new) plan.value = new
        val all = Constraints.fixed(wide, sheet + px(SHEET_CORNER))
        val g = ground.first().measure(all)
        val l = light.first().measure(all)
        layout(wide, sheet + px(16f)) {
            g.place(0, 0)
            l.place(0, 0)
            var y = wordsAt
            val x = if (beside) start + px(WORDS) else (wide - (placed.maxOfOrNull { it.width } ?: 0)) / 2
            placed.forEach { it.placeRelative(x, y); y += it.height + gap }
        }
    }
}

/** The green, its light and the sheet: drawn once. */
@Composable
private fun ArchesGround(plan: State<ArchesPlan?>) {
    val page = MaterialTheme.colorScheme.background
    Spacer(
        Modifier.graphicsLayer().drawWithCache {
            val at = plan.value
            val ground = Brush.verticalGradient(0f to Green.TOP, Green.MIDDLE_AT to Green.MIDDLE, 1f to Green.FOOT)
            val lamp = at?.let { p -> Offset(p.middle(this).dp.toPx(), (p.tabs + FEET + 4).dp.toPx()).let { Brush.radialGradient(listOf(Green.ARCHES_LAMP, Green.ARCHES_LAMP.copy(alpha = 0f)), it, 190.dp.toPx()) } }
            val sheet = sheetPath(size, SHEET_CORNER.dp.toPx())
            onDrawBehind {
                drawRect(ground)
                if (lamp != null) drawRect(lamp)
                drawPath(sheet, page)
            }
        },
    )
}

/** In Arabic all of it begins on the right. */
private fun ArchesPlan.middle(s: CacheDrawScope): Float = if (s.layoutDirection == LayoutDirection.Rtl) s.size.width / s.density - middle else middle

@Composable
private fun LitArches(plan: State<ArchesPlan?>, shares: List<GlanceShare>, lit: () -> Float) = Spacer(
    Modifier.graphicsLayer().drawWithCache {
        val at = plan.value
        val middle = at?.middle(this) ?: 0f
        val arches = if (at == null) emptyList() else shares.zip(ARCHES) { s, (half, point) -> ShareArch(s, archPath(middle, half, at.tabs + point, at.tabs + FEET)) }
        val turned = layoutDirection == LayoutDirection.Rtl
        onDrawBehind {
            val share = lit()
            scale(density, density, Offset.Zero) { scale(if (turned) -1f else 1f, 1f, Offset(middle, 0f)) { arches.forEach { it.draw(this, share) } } }
        }
    },
)

private class ShareArch(share: GlanceShare, private val line: Path) {
    private val ink = archInk(share.part)
    private val far = share.progress.fraction
    private val way = PathMeasure().apply { setPath(line, false) }
    private val drawn = Path()

    fun draw(scope: DrawScope, lit: Float) = with(scope) {
        drawPath(line, ink, .15f, Stroke(LINE, cap = StrokeCap.Round))
        if (far * lit <= 0f) return@with
        drawn.reset()
        way.getSegment(0f, way.length * far * lit, drawn, true)
        drawPath(drawn, ink, .22f, Stroke(LINE + 8, cap = StrokeCap.Round))
        drawPath(drawn, ink, style = Stroke(LINE, cap = StrokeCap.Round))
    }
}

private fun archInk(part: GlancePart) = when (part) {
    GlancePart.PRAYER -> Green.PRAYER
    GlancePart.QURAN -> Green.QURAN
    GlancePart.AMAL -> Green.AMAL
}

@Composable
private fun ShareLine(share: GlanceShare) {
    val type = MaterialTheme.typography
    val (icon, name) = when (share.part) {
        GlancePart.PRAYER -> R.drawable.ic_prayer to R.string.progress_prayer
        GlancePart.QURAN -> R.drawable.ic_quran to R.string.tab_quran
        GlancePart.AMAL -> R.drawable.ic_beads to R.string.tab_amal
    }
    Row(Modifier.heightIn(min = 44.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        val ink = archInk(share.part)
        Box(Modifier.size(36.dp).background(ink.copy(alpha = .15f), RoundedCornerShape(12.dp)), Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(21.dp), tint = ink) }
        Column {
            Text(stringResource(name), style = type.bodySmall.copy(fontSize = 14.sp).snug(16.1.sp), color = Palette.OnDeep)
            Text(shareText(share), style = type.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold).snug(22.5.sp), color = Color.White)
        }
    }
}

@Composable
private fun shareText(share: GlanceShare): String {
    val text = when (share.part) {
        GlancePart.PRAYER -> R.string.glance_of
        GlancePart.AMAL -> R.string.glance_of_amal
        GlancePart.QURAN -> when (share.unit) {
            GoalUnit.AYAHS -> R.string.glance_of_ayahs
            GoalUnit.MINUTES -> R.string.glance_of_minutes
            else -> R.string.glance_of_pages
        }
    }
    return stringResource(text, localNumber(share.progress.done.coerceAtMost(share.progress.target)), localNumber(share.progress.target))
}
