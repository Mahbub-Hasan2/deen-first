// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.amal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.domain.AmalParts
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.numberIn
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug

private enum class PartMark { DONE, HERE, OPEN }

/**
 * The five parts of a shared Amal, named after the prayers. They say how far this Amal is, not which prayer was prayed,
 * and nothing happens when they are touched. Where five do not fit beside each other they go on in the next line.
 */
@Composable
internal fun PartsRow(counted: Counted) = BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
    val style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(16.8.sp)
    val names = AmalParts.PRAYERS.map { stringResource(nameOf(it)) }
    val measurer = rememberTextMeasurer()
    val widest = remember(names, style) { names.maxOf { measurer.measure(it, style.copy(fontWeight = FontWeight.Bold), softWrap = false, maxLines = 1).size.width } }
    if (widest <= constraints.maxWidth / AmalParts.COUNT - 4) Row(Modifier.fillMaxWidth()) {
        names.forEachIndexed { i, n -> Column(Modifier.weight(1f).says(counted, i), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) { Part(counted.tally, i, n) } }
    } else FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, n -> Row(Modifier.says(counted, i), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Part(counted.tally, i, n) } }
    }
}

/** The count is read only when it is said, so that a touch builds nothing of this again. */
@Composable
private fun Modifier.says(counted: Counted, part: Int): Modifier {
    val name = stringResource(partName(part)) + comma()
    val texts = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    val tally = counted.tally
    val from = AmalParts.end(tally.target, part)
    val size = AmalParts.end(tally.target, part + 1) - from
    return clearAndSetSemantics { contentDescription = name + texts.getString(R.string.counter_of, numberIn(locale, (tally.shown - from).coerceIn(0, size)), numberIn(locale, size)) }
}

@Composable
private fun Part(tally: Tally, part: Int, name: String) {
    val mark by remember(tally) {
        derivedStateOf {
            val now = tally.portion.part
            if (now == null || part < now) PartMark.DONE else if (part == now) PartMark.HERE else PartMark.OPEN
        }
    }
    val here = mark == PartMark.HERE
    val tick = remember { Path().apply { moveTo(7.5f, 12.3f); lineTo(10.5f, 15.3f); lineTo(16.5f, 8.7f) } }
    Canvas(Modifier.size(24.dp)) { scale(density, density, Offset.Zero) { draw(mark, tick) } }
    Text(
        name, color = if (here) Palette.Glow else Color.White, maxLines = 1, softWrap = false,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, fontWeight = if (here) FontWeight.Bold else FontWeight.Normal).snug(16.8.sp),
    )
}

private val MIDDLE = Offset(12f, 12f)
private val TICK = Color(0xFF083228)

private fun DrawScope.draw(mark: PartMark, tick: Path) = when (mark) {
    PartMark.DONE -> {
        drawCircle(Palette.Glow, 11f, MIDDLE)
        drawPath(tick, TICK, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    PartMark.HERE -> {
        drawCircle(Palette.Glow, 9.8f, MIDDLE, style = Stroke(2.2f))
        drawCircle(Palette.Glow, 3.2f, MIDDLE)
    }
    PartMark.OPEN -> drawCircle(Color.White, 10.4f, MIDDLE, .5f, Stroke(1.4f))
}
