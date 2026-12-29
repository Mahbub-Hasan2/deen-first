// SPDX-License-Identifier: GPL-3.0-or-later
// The printed Mushaf, open at the reader's place: two whole pages with exactly the words and lines of the reader's own page view.
package com.duljah.app.ui.quran

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.content.res.ResourcesCompat
import com.duljah.app.R
import com.duljah.app.content.MushafLine
import com.duljah.app.content.QuranData
import com.duljah.app.content.linesOfAyah
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The drawing of design/reference/13-Quran.html. One page is set at 340 by 508 and shown at 155 by 232.
internal const val SHEET_WIDTH = 340f
internal const val SHEET_HEIGHT = 508f
private const val MARGIN = 20f
internal const val SET_WIDTH = SHEET_WIDTH - 2 * MARGIN
private const val LINE = 30f
private const val LETTERS = 16.2f
/** The first two pages have eight lines, in larger letters and in the middle of the page. */
private const val SHORT_LINE = 38f
private const val SHORT_LETTERS = 17.5f
private const val SHORT_NAME = 52f
private const val BOOK_WIDTH = 310f
private const val PAGE_WIDTH = BOOK_WIDTH / 2
private const val PAGE_HEIGHT = 232f
/** The pages, and below them the ribbon. */
private const val BOOK_HEIGHT = PAGE_HEIGHT + 25f

private val Paper = Color(0xFFFCF7EA)
private val Edge = Color(0xFFE9DFC4)
private val Ink = Color(0xFF1F1D18)
private val Sign = Color(0xFF12664A)
private val Frame = Color(0xFFC9AE72)
private val NameFrame = Color(0xFFB08A3E)
private val NameGround = Color(0xFFEDF1E2)
private val Here = Color(0xFFFFE9B8)
private val Ribbon = Color(0xFFE0A63A)
private val Shade = Color(0xFF03201A)
private val Spine = Color(0xFF46320A)

/** One whole page of the Mushaf, set at [SHEET_WIDTH] by [SHEET_HEIGHT]. Every line keeps its printed words and fits between the margins. */
internal class MushafSheet(private val data: QuranData, private val page: Int, private val typeface: Typeface?) {
    val lines: List<MushafLine> = data.mushaf.page(data.index, data.arabic, page)
    private val short = lines.size < LINES
    private val lineHeight = if (short) SHORT_LINE else LINE
    private val letters = letterSize(lines, typeface, SET_WIDTH, if (short) SHORT_LETTERS else LETTERS)

    private fun pen(size: Float) = TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG or TextPaint.LINEAR_TEXT_FLAG).also { it.typeface = typeface; it.textSize = size }

    private fun height(line: MushafLine) = if (short && line is MushafLine.SuraName) SHORT_NAME else lineHeight

    /** The lines with [ayah] have a light ground. */
    fun draw(canvas: Canvas, ayah: Int?) {
        val plain = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = Frame.toArgb() }
        canvas.drawRoundRect(9.75f, 9.75f, SHEET_WIDTH - 9.75f, SHEET_HEIGHT - 9.75f, 12f, 12f, plain)
        val here = ayah?.takeIf { it in data.index.pageRange(page) }?.let { lines.linesOfAyah(it - data.index.pageStart(page)) }.orEmpty()
        val pen = pen(letters)
        var top = if (short) (SHEET_HEIGHT - lines.sumOf { height(it).toDouble() }.toFloat()) / 2 else MARGIN
        lines.forEachIndexed { i, line ->
            when (line) {
                is MushafLine.SuraName -> drawName(canvas, data.index.suras[line.sura - 1].name, top)
                is MushafLine.Words -> {
                    if (i in here) canvas.drawRect(MARGIN, top, SHEET_WIDTH - MARGIN, top + lineHeight, Paint().apply { color = Here.toArgb() })
                    SetLine(line, pen, SET_WIDTH).draw(canvas, MARGIN, top + lineHeight * BASELINE, Ink.toArgb(), Ink.toArgb())
                }
            }
            top += height(line)
        }
    }

    private fun drawName(canvas: Canvas, name: String, top: Float) {
        val box = if (short) 44f else LINE - 4f
        val from = if (short) top else top + 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NameGround.toArgb() }
        canvas.drawRoundRect(MARGIN, from, SHEET_WIDTH - MARGIN, from + box, box / 2, box / 2, paint)
        paint.apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = NameFrame.toArgb() }
        canvas.drawRoundRect(MARGIN + .75f, from + .75f, SHEET_WIDTH - MARGIN - .75f, from + box - .75f, box / 2, box / 2, paint)
        val pen = pen(if (short) 24f else 16f)
        SetLine(MushafLine.Words(name.split(' '), centred = true), pen, SET_WIDTH).draw(canvas, MARGIN, from + box * 0.65f, Sign.toArgb(), Sign.toArgb())
    }
}

/** The page on the right: the odd one, in every language. */
internal fun rightPage(page: Int) = if (page % 2 == 1) page else page - 1

private data class BookKey(val right: Int, val ayah: Int?, val width: Int)

/** The last picture that was drawn. Coming back to the page shows it at once. */
@Volatile private var kept: Pair<BookKey, ImageBitmap>? = null

private fun bookPicture(data: QuranData, key: BookKey, typeface: Typeface?): ImageBitmap {
    val unit = key.width / BOOK_WIDTH
    val picture = Bitmap.createBitmap(key.width, (PAGE_HEIGHT * unit).roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(picture)
    listOf(key.right + 1 to 0f, key.right to PAGE_WIDTH).forEach { (page, left) ->
        canvas.save()
        canvas.translate(left * unit, 0f)
        canvas.scale(PAGE_WIDTH / SHEET_WIDTH * unit, PAGE_WIDTH / SHEET_WIDTH * unit)
        MushafSheet(data, page, typeface).draw(canvas, key.ayah)
        canvas.restore()
    }
    return picture.asImageBitmap()
}

/**
 * The open book at [ayah], or at its beginning. It is a picture and no text to read from: the whole of it is one thing with one [label],
 * and a touch opens the reader. The paper is there at once; the letters are drawn beside the main thread.
 */
@Composable
internal fun OpenBook(data: QuranData, ayah: Int?, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    BoxWithConstraints(modifier.fillMaxWidth(), Alignment.Center) {
        val width = min(maxWidth, BOOK_WIDTH.dp)
        val key = BookKey(rightPage(ayah?.let(data.index::pageOf) ?: 1), ayah, with(LocalDensity.current) { width.roundToPx() })
        val picture by produceState(kept?.takeIf { it.first == key }?.second, data, key) {
            if (kept?.first != key) {
                val font = ResourcesCompat.getFont(context, R.font.quran_madina)
                kept = key to withContext(Dispatchers.Default) { bookPicture(data, key, font) }
            }
            value = kept?.second
        }
        val shapes = remember { listOf(pageShape(0f, 14f, 4f), pageShape(PAGE_WIDTH, 4f, 14f)) }
        Spacer(
            Modifier.size(width, width * (BOOK_HEIGHT / BOOK_WIDTH)).clickable(null, null, onClick = onClick).semantics { contentDescription = label }.drawBehind {
                val unit = size.width / BOOK_WIDTH
                scale(unit, unit, Offset.Zero) { drawBinding(); shapes.forEach { drawPath(it, Paper) } }
                picture?.let(::drawImage)
                scale(unit, unit, Offset.Zero) {
                    drawPath(shapes[0], spineShade(PAGE_WIDTH, 0f))
                    drawPath(shapes[1], spineShade(PAGE_WIDTH, BOOK_WIDTH))
                }
            },
        )
    }
}

private fun pageShape(left: Float, outer: Float, inner: Float) = Path().apply {
    val l = CornerRadius(outer)
    val r = CornerRadius(inner)
    addRoundRect(RoundRect(Rect(Offset(left, 0f), Size(PAGE_WIDTH, PAGE_HEIGHT)), topLeft = l, topRight = r, bottomRight = r, bottomLeft = l))
}

/** The page bends into the middle of the book. */
private fun spineShade(from: Float, to: Float) =
    Brush.horizontalGradient(0f to Spine.copy(alpha = .30f), .09f to Spine.copy(alpha = .06f), .24f to Spine.copy(alpha = 0f), startX = from, endX = to)

/** What lies under the two pages: the shadow, the ribbon and the edges of the other pages. */
private fun DrawScope.drawBinding() {
    drawOval(Shade, Offset(14f, PAGE_HEIGHT - 6), Size(BOOK_WIDTH - 28, 26f), alpha = .55f)
    drawPath(
        Path().apply { moveTo(150f, PAGE_HEIGHT - 9); lineTo(160f, PAGE_HEIGHT - 9); lineTo(160f, BOOK_HEIGHT); lineTo(155f, BOOK_HEIGHT - 7.5f); lineTo(150f, BOOK_HEIGHT); close() },
        Ribbon,
    )
    fun edge(side: Float, below: Float, alpha: Float) = drawRoundRect(Edge, Offset(side, PAGE_HEIGHT + below - 40), Size(BOOK_WIDTH - 2 * side, 40f), CornerRadius(14f), alpha = alpha)
    edge(3f, 7f, .55f)
    edge(1f, 4f, 1f)
}
