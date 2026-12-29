// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.quran

import android.graphics.Canvas
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.duljah.app.R
import com.duljah.app.content.AYAH_END
import com.duljah.app.content.MushafLine
import com.duljah.app.content.QuranData
import com.duljah.app.content.drawn

private const val REFERENCE = 100f
/** Where the letters stand in the height of a line: the marks above them need more room than those below. */
internal const val BASELINE = 0.62f
/** Smallest space between words, and room for one line, as parts of the letter size. */
private const val MIN_SPACE = 0.14f
private const val CENTRED_SPACE = 0.24f
private const val LINE_ROOM = 2f
private const val MAX_LINE_ROOM = 3f
/** Room for a line where the page may be as high as it likes. */
private const val FREE_LINE_ROOM = 2.35f
private val MAX_SIZE = 40.dp
internal const val LINES = 15
private const val SHORT_ROWS = 10
private const val MIN_FIT = 0.8f

/**
 * A page with exactly the words of each printed line. The letters are as large as the widest line allows.
 * With a [height] the 15 lines share it; without one they stand at an even distance.
 */
@Composable
internal fun MushafPage(data: QuranData, page: Int, width: Dp, height: Dp?) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lines = remember(data, page) { data.mushaf.page(data.index, data.arabic, page) }
    val typeface = remember { ResourcesCompat.getFont(context, R.font.quran_madina) }
    val widthPx = with(density) { width.toPx() }
    // The first two pages have eight lines, in larger letters and in the middle of the page.
    val short = lines.size < LINES
    val rows = if (short) SHORT_ROWS else LINES
    val fit = height?.let { with(density) { it.toPx() } / rows / LINE_ROOM }
    val size = remember(lines, widthPx, fit) {
        val full = letterSize(lines, typeface, widthPx, with(density) { MAX_SIZE.toPx() })
        // A little smaller, if the whole page can then be seen at once.
        if (fit != null && fit < full && fit >= full * MIN_FIT) fit else full
    }
    val room = with(density) { (height?.let { (it / rows).toPx().coerceIn(size * LINE_ROOM, size * MAX_LINE_ROOM) } ?: (size * FREE_LINE_ROOM)).toDp() }
    val ink = MaterialTheme.colorScheme.onSurface
    val markInk = MaterialTheme.colorScheme.primary
    val pen = remember(size) { TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textSize = size } }
    Column(if (short && height != null) Modifier.fillMaxWidth().heightIn(min = height) else Modifier.fillMaxWidth(), Arrangement.Center) {
        lines.forEach { line ->
            when (line) {
                is MushafLine.SuraName -> SuraNameLine(data.index.suras[line.sura - 1].name, room, pen)
                is MushafLine.Words -> WordsLine(line, Modifier.height(room), pen, ink, markInk)
            }
        }
    }
}

@Composable
private fun SuraNameLine(name: String, room: Dp, pen: TextPaint) {
    val color = MaterialTheme.colorScheme.primary
    WordsLine(remember(name) { MushafLine.Words(suraTitle(name).split(' '), centred = true) }, Modifier.height(room).padding(vertical = 2.dp).suraFrame(color), pen, color, color)
}

/** The name as it stands over a sura in print. */
internal fun suraTitle(name: String) = "سورة $name"

/** The heading of a sura in a printed Mushaf: a long panel with pointed ends in a thin double line. */
@Composable
internal fun Modifier.suraFrame(color: Color): Modifier = drawWithCache {
    val line = 1.dp.toPx()
    fun panel(gap: Float) = Path().apply {
        val h = size.height - 2 * gap
        val point = h * 0.42f
        val left = gap
        val right = size.width - gap
        val top = gap
        val middle = size.height / 2
        moveTo(left + point, top)
        lineTo(right - point, top)
        quadraticTo(right - point * 0.75f, top + h * 0.32f, right, middle)
        quadraticTo(right - point * 0.75f, top + h * 0.68f, right - point, top + h)
        lineTo(left + point, top + h)
        quadraticTo(left + point * 0.75f, top + h * 0.68f, left, middle)
        quadraticTo(left + point * 0.75f, top + h * 0.32f, left + point, top)
        close()
    }
    val outer = panel(line)
    val inner = panel(line + 3.dp.toPx())
    onDrawBehind {
        drawPath(outer, color.copy(alpha = 0.07f))
        drawPath(outer, color, style = Stroke(line))
        drawPath(inner, color.copy(alpha = 0.45f), style = Stroke(line * 0.7f))
    }
}

/** The largest letters, up to [most], with which the widest of [lines] still fits into [width]. */
internal fun letterSize(lines: List<MushafLine>, typeface: Typeface?, width: Float, most: Float): Float {
    val paint = TextPaint().apply { this.typeface = typeface; textSize = REFERENCE }
    val widest = lines.filterIsInstance<MushafLine.Words>().maxOf { l ->
        l.parts.sumOf { paint.advance(drawn(it)).toDouble() }.toFloat() + (l.parts.size - 1) * (if (l.centred) CENTRED_SPACE else MIN_SPACE) * REFERENCE
    }
    return (width / widest * REFERENCE).coerceAtMost(most)
}

/** All parts of a printed line, each with its place in [width]: from the right to the left, with even spaces. */
internal class SetLine(private val line: MushafLine.Words, private val paint: TextPaint, width: Float) {
    private val glyphs = line.parts.map(::drawn)
    private val advances = glyphs.map(paint::advance)

    /** The left edge of every part. */
    val starts: List<Float>

    init {
        val words = advances.sum()
        val gaps = line.parts.size - 1
        val space = if (line.centred) paint.textSize * CENTRED_SPACE else (width - words) / gaps.coerceAtLeast(1)
        var x = if (line.centred) (width + words + space * gaps) / 2 else width
        starts = advances.map { a -> x -= a; x.also { x -= space } }
    }

    fun draw(canvas: Canvas, left: Float, baseline: Float, ink: Int, markInk: Int) = glyphs.forEachIndexed { i, part ->
        paint.color = if (part.startsWith(AYAH_END)) markInk else ink
        canvas.drawTextRun(part, 0, part.length, 0, part.length, left + starts[i], baseline, true, paint)
    }
}

@Composable
private fun WordsLine(line: MushafLine.Words, modifier: Modifier, paint: TextPaint, ink: Color, markInk: Color) {
    Spacer(
        Modifier.fillMaxWidth().then(modifier).semantics { contentDescription = line.parts.joinToString(" ") }.drawWithCache {
            val set = SetLine(line, paint, size.width)
            onDrawBehind { drawIntoCanvas { set.draw(it.nativeCanvas, 0f, size.height * BASELINE, ink.toArgb(), markInk.toArgb()) } }
        },
    )
}

internal fun TextPaint.advance(s: String): Float = getRunAdvance(s, 0, s.length, 0, s.length, true, s.length)
