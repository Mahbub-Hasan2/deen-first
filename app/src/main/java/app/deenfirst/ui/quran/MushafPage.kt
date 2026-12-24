// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import android.text.TextPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import app.deenfirst.R
import app.deenfirst.content.MushafLine
import app.deenfirst.content.QuranData

private const val REFERENCE = 100f
/** Smallest space between words, and room for one line, as parts of the letter size. */
private const val MIN_SPACE = 0.16f
private const val CENTRED_SPACE = 0.26f
private const val LINE_ROOM = 2.2f
private const val MAX_LINE_ROOM = 3.4f
private val MAX_SIZE = 40.dp
private const val LINES = 15

/** A page with exactly the words of each printed line. The letters are as large as the widest line allows. */
@Composable
internal fun MushafPage(data: QuranData, page: Int, width: Dp, height: Dp) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lines = remember(data, page) { data.mushaf.page(data.index, data.arabic, page) }
    val typeface = remember { ResourcesCompat.getFont(context, R.font.amiri_quran) }
    val widthPx = with(density) { width.toPx() }
    val size = remember(lines, widthPx) {
        val paint = TextPaint().apply { this.typeface = typeface; textSize = REFERENCE }
        val widest = lines.filterIsInstance<MushafLine.Words>().maxOf { l ->
            l.parts.sumOf { paint.advance(it).toDouble() }.toFloat() + (l.parts.size - 1) * (if (l.centred) CENTRED_SPACE else MIN_SPACE) * REFERENCE
        }
        (widthPx / widest * REFERENCE).coerceAtMost(with(density) { MAX_SIZE.toPx() })
    }
    val room = with(density) { (height / LINES).toPx().coerceIn(size * LINE_ROOM, size * MAX_LINE_ROOM).toDp() }
    val ink = MaterialTheme.colorScheme.onSurface
    val markInk = MaterialTheme.colorScheme.primary
    val pen = remember(size) { TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textSize = size } }
    Column(Modifier.fillMaxWidth()) {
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
    val frame = Modifier.height(room).padding(vertical = 3.dp).border(1.dp, color, RoundedCornerShape(8.dp))
    WordsLine(remember(name) { MushafLine.Words(listOf(name), centred = true) }, frame, pen, color, color)
}

@Composable
private fun WordsLine(line: MushafLine.Words, modifier: Modifier, paint: TextPaint, ink: Color, markInk: Color) {
    // A right-to-left run would set the digits of an ayah number from right to left as well.
    val glyphs = remember(line) { line.parts.map { if (it.startsWith('﴿')) "﴿" + it.substring(1, it.length - 1).reversed() + "﴾" else it } }
    val advances = remember(glyphs, paint) { glyphs.map(paint::advance) }
    Canvas(Modifier.fillMaxWidth().then(modifier).semantics { contentDescription = line.parts.joinToString(" ") }) {
        val words = advances.sum()
        val gaps = (line.parts.size - 1).coerceAtLeast(1)
        val space = if (line.centred) paint.textSize * CENTRED_SPACE else (size.width - words) / gaps
        // The marks above the letters need more room than those below.
        val baseline = size.height * 0.64f
        var x = if (line.centred) (size.width + words + space * (line.parts.size - 1)) / 2 else size.width
        drawIntoCanvas { canvas ->
            glyphs.forEachIndexed { i, part ->
                x -= advances[i]
                paint.color = (if (part.startsWith('﴿')) markInk else ink).toArgb()
                canvas.nativeCanvas.drawTextRun(part, 0, part.length, 0, part.length, x, baseline, true, paint)
                x -= space
            }
        }
    }
}

private fun TextPaint.advance(s: String): Float = getRunAdvance(s, 0, s.length, 0, s.length, true, s.length)
