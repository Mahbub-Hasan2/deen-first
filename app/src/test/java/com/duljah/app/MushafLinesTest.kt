// SPDX-License-Identifier: GPL-3.0-or-later
// The page view must show every word of the Quran, unchanged, on its printed page and line.
package com.duljah.app

import com.duljah.app.content.AYAH_END
import com.duljah.app.content.MushafLine
import com.duljah.app.content.MushafLines
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.TanzilParsers
import com.duljah.app.content.ayahMarker
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MushafLinesTest {
    private fun file(path: String) = File("../content/assets/$path")
    private val index = QuranIndex(TanzilParsers.parseMetadata(file("tanzil/quran-data.xml").readText()))
    private val arabic = TanzilParsers.parseAyahLines(file("tanzil/quran-uthmani.txt").readLines().asSequence()).map { it.text }.toTypedArray()
    private val mushaf = MushafLines.parse(file(MushafLines.ASSET).readLines().asSequence())
    private val pages = (1..604).map { mushaf.page(index, arabic, it) }

    @Test fun everyWordIsShownOnceAndUnchanged() {
        val shown = pages.flatten().filterIsInstance<MushafLine.Words>().joinToString(" ") { it.parts.joinToString(" ") }
        assertEquals(arabic.withIndex().joinToString(" ") { (i, t) -> t + " " + ayahMarker(index.ayaOf(i)) }, shown)
    }

    /** Pages hold whole ayahs: the lines end exactly where the Tanzil page table ends the page. */
    @Test fun eachPageHoldsItsOwnAyahs() {
        pages.forEachIndexed { p, lines ->
            val markers = lines.filterIsInstance<MushafLine.Words>().flatMap { it.parts }.filter { it.startsWith(AYAH_END) }
            assertEquals("page ${p + 1}", index.pageRange(p + 1).map { ayahMarker(index.ayaOf(it)) }, markers)
            assertTrue("page ${p + 1}", (lines.last() as? MushafLine.Words)?.parts?.last()?.startsWith(AYAH_END) ?: true)
        }
    }

    @Test fun printedShape() {
        assertEquals(604, mushaf.pageCount)
        pages.forEachIndexed { p, lines -> assertEquals("page ${p + 1}", if (p < 2) 8 else 15, lines.size) }
        val names = pages.flatten().filterIsInstance<MushafLine.SuraName>().map { it.sura }
        assertEquals((1..114).toList(), names)
    }

    @Test fun knownPages() {
        fun ayahs(page: Int) = index.pageRange(page).count()
        assertEquals(listOf(7, 5, 11, 8), (1..4).map(::ayahs))
        assertEquals(15, ayahs(604))
        // Page 42: Ayat al-Kursi ends within it, and the page ends with 2:256.
        assertEquals(index.globalIndex(2, 253)..index.globalIndex(2, 256), index.pageRange(42))
        assertTrue(arabic[index.globalIndex(2, 6)].startsWith((pages[2].first() as MushafLine.Words).parts.first()))
    }
}
