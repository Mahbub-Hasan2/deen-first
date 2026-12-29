// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.res.ResourcesCompat
import com.duljah.app.content.ContentChecksums
import com.duljah.app.content.MushafLine
import com.duljah.app.content.MushafLines
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.TanzilParsers
import com.duljah.app.content.Translation
import com.duljah.app.content.linesOfAyah
import com.duljah.app.ui.quran.MushafSheet
import com.duljah.app.ui.quran.SET_WIDTH
import com.duljah.app.ui.quran.SHEET_HEIGHT
import com.duljah.app.ui.quran.SHEET_WIDTH
import com.duljah.app.ui.quran.rightPage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The two pages in the Quran tab, drawn with the real font: nothing of a page may be missing or cut off. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class)
class OpenBookTest {
    private companion object {
        /** Al-Fatiha and the page beside it, pages with crowded lines, two suras' ends, and the last page. */
        val PAGES = listOf(1, 2, 50, 94, 187, 604)

        fun lines(asset: String) = File("../content/assets/$asset").readLines().asSequence()
        val data: QuranData by lazy {
            fun ayahs(a: String) = TanzilParsers.parseAyahLines(lines(a)).map { it.text }.toTypedArray()
            QuranData(
                QuranIndex(TanzilParsers.parseMetadata(File("../content/assets/${ContentChecksums.METADATA}").readText())),
                ayahs(ContentChecksums.QURAN_TEXT), Translation.entries.associateWith { ayahs(it.asset) }, MushafLines.parse(lines(MushafLines.ASSET)),
            )
        }
    }

    private class Run(val text: String, val left: Float, val right: Float, val baseline: Float)

    /** Keeps what was written, and where. */
    private class Recorder(picture: Bitmap) : Canvas(picture) {
        val runs = ArrayList<Run>()
        override fun drawTextRun(text: CharSequence, start: Int, end: Int, contextStart: Int, contextEnd: Int, x: Float, y: Float, isRtl: Boolean, paint: Paint) {
            runs += Run(text.substring(start, end), x, x + paint.getRunAdvance(text, start, end, contextStart, contextEnd, isRtl, end), y)
            super.drawTextRun(text, start, end, contextStart, contextEnd, x, y, isRtl, paint)
        }
    }

    private val font = ResourcesCompat.getFont(RuntimeEnvironment.getApplication(), R.font.quran_madina)
    private val margin = (SHEET_WIDTH - SET_WIDTH) / 2

    private fun draw(page: Int, around: Int = 0, ayah: Int? = null): Pair<Recorder, Bitmap> {
        val picture = Bitmap.createBitmap(SHEET_WIDTH.toInt() + 2 * around, SHEET_HEIGHT.toInt() + 2 * around, Bitmap.Config.ARGB_8888)
        val canvas = Recorder(picture)
        canvas.translate(around.toFloat(), around.toFloat())
        MushafSheet(data, page, font).draw(canvas, ayah)
        return canvas to picture
    }

    /** Only the letters and signs of the Mushaf, without the spaces between them. */
    private fun bare(s: String) = s.filterNot(Char::isWhitespace)

    @Test fun everyWordOfThePageIsDrawnInItsOrder() {
        assertNotNull(font)
        for (page in PAGES) {
            val written = bare(draw(page).first.runs.joinToString("") { it.text })
            // The text itself, and not the lines the page was made from.
            var from = 0
            for (i in data.index.pageRange(page)) for (word in data.arabic[i].split(' ')) {
                val at = written.indexOf(bare(word), from)
                assertTrue("page $page, ayah $i: $word", at >= 0)
                from = at + bare(word).length
            }
            val ayahs = data.index.pageRange(page)
            assertEquals("page $page: one mark for each ayah", ayahs.count(), written.count { it == '\u06DD' })
            val names = data.index.suras.filter { it.start in ayahs }.sumOf { bare(it.name).length }
            val marks = ayahs.sumOf { 1 + data.index.ayaOf(it).toString().length }
            val foot = MushafSheet(data, page, font).lines.last().let { if (it is MushafLine.SuraName) bare(data.index.suras[it.sura - 1].name).length else 0 }
            assertEquals("page $page: nothing twice", ayahs.sumOf { bare(data.arabic[it]).length } + names + marks + foot, written.length)
        }
    }

    @Test fun noLineIsWiderThanItsPage() {
        for (page in PAGES) {
            val rows = draw(page).first.runs.groupBy { it.baseline }.values
            assertEquals("page $page", MushafSheet(data, page, font).lines.size, rows.size)
            for (row in rows) {
                assertTrue("page $page: ${row.first().text}", row.minOf { it.left } >= margin - .5f && row.maxOf { it.right } <= SHEET_WIDTH - margin + .5f)
                // From right to left, and no word upon another.
                for ((a, b) in row.zipWithNext()) assertTrue("page $page: ${a.text} ${b.text}", b.right <= a.left + .5f)
            }
            assertTrue("page $page", rows.all { it.first().baseline in margin..SHEET_HEIGHT - margin })
        }
    }

    @Test fun nothingIsDrawnOutsideThePage() {
        val around = 40
        for (page in PAGES) {
            val picture = draw(page, around).second
            for (y in 0 until picture.height) for (x in 0 until picture.width) {
                val inside = x in around until picture.width - around && y in around until picture.height - around
                if (!inside) assertEquals("page $page at $x, $y", Color.TRANSPARENT, picture.getPixel(x, y))
            }
        }
    }

    @Test fun theLinesOfAnAyahAreFound() {
        for (page in 1..604) {
            val lines = data.mushaf.page(data.index, data.arabic, page)
            val found = data.index.pageRange(page).map { lines.linesOfAyah(it - data.index.pageStart(page)) }
            assertTrue("page $page", found.all { it.isNotEmpty() && it.last() - it.first() >= it.size - 1 })
            assertTrue("page $page", found.zipWithNext().all { (a, b) -> a.last() <= b.first() })
            // Together they are all lines with words of ayahs.
            assertEquals("page $page", lines.indices.filter { i -> lines[i].let { it is MushafLine.Words && !it.basmala } }, found.flatten().distinct())
        }
        // An-Nisa 100 stands on three lines of page 94, as in print.
        assertEquals(setOf(10, 11, 12), data.mushaf.page(data.index, data.arabic, 94).linesOfAyah(data.index.globalIndex(4, 100) - data.index.pageStart(94)))
    }

    @Test fun onlyTheAyahOfTheReaderHasALightGround() {
        val light = 0xFFFFE9B8.toInt()
        fun grounds(ayah: Int?) = draw(94, ayah = ayah).second.let { p -> (0 until p.height).filter { y -> (0 until p.width).count { p.getPixel(it, y) == light } > 50 } }
        assertEquals(emptyList<Int>(), grounds(null))
        assertEquals("an ayah of another page", emptyList<Int>(), grounds(0))
        assertEquals("three lines of 30, and nothing beside them", (320 until 410).toList(), grounds(data.index.globalIndex(4, 100)))
    }

    @Test fun theOddPageIsOnTheRight() {
        assertEquals(listOf(1, 1, 93, 93, 603, 603), listOf(1, 2, 93, 94, 603, 604).map(::rightPage))
    }
}
