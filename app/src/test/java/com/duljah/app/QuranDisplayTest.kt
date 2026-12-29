// SPDX-License-Identifier: GPL-3.0-or-later
// What the reader hands to the font must be the verbatim text, and the font must know every sign of it.
package com.duljah.app

import android.graphics.Paint
import android.graphics.Typeface
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.TanzilParsers
import com.duljah.app.content.ayahMarker
import com.duljah.app.content.drawn
import com.duljah.app.content.splitBasmala
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class QuranDisplayTest {
    private fun file(path: String) = File("../content/assets/$path")
    private val index = QuranIndex(TanzilParsers.parseMetadata(file("tanzil/quran-data.xml").readText()))
    private val arabic = TanzilParsers.parseAyahLines(file("tanzil/quran-uthmani.txt").readLines().asSequence()).map { it.text }

    @Test fun onlySpacesBeforePauseSignsAreNotDrawn() {
        arabic.forEachIndexed { i, text ->
            assertEquals("ayah $i", text.replace(Regex(" (?=[\u06D6-\u06DC])"), ""), drawn(text))
            assertEquals("ayah $i", text.replace(" ", ""), drawn(text).replace(" ", ""))
        }
        assertEquals("رَّبِّهِمْۖ وَأُو۟لَـٰٓئِكَ", drawn("رَّبِّهِمْ ۖ وَأُو۟لَـٰٓئِكَ"))
    }

    @Test fun basmalaAndAyahTogetherAreTheWholeText() {
        val opening = arabic[0]
        var found = 0
        arabic.forEachIndexed { i, text ->
            val sura = index.suraOf(i).index
            val (basmala, ayah) = splitBasmala(sura, index.ayaOf(i), text)
            assertEquals(text, listOfNotNull(basmala, ayah).joinToString(" "))
            if (basmala != null) {
                found++
                // Suras 95 and 97 write its first letter with a shaddah in this text.
                assertEquals("sura $sura", opening, basmala.replace("\u0628\u0651", "\u0628"))
            }
        }
        assertEquals(112, found)
        assertNull(splitBasmala(1, 1, arabic[0]).first)
        assertNull(splitBasmala(9, 1, arabic[index.globalIndex(9, 1)]).first)
    }

    /** A sign that the font lacks would come from another font, or as an empty box. */
    @Test fun theFontHasEverySign() {
        val paint = Paint().apply { typeface = Typeface.createFromFile(File("src/main/res/font/quran_madina.ttf")) }
        val signs = (arabic + index.suras.map { it.name } + (1..286).map(::ayahMarker) + "\u00A0سورة").flatMap { it.toList() }.toSet()
        val known = cmap(File("src/main/res/font/quran_madina.ttf").readBytes())
        assertEquals(emptyList<String>(), signs.filter { it.code !in known }.map { "U+%04X".format(it.code) })
        assertTrue(paint.measureText(drawn(arabic[index.globalIndex(12, 11)])) > 0)
    }

    /** The characters of a TrueType font, from its format 4 table. */
    private fun cmap(font: ByteArray): Set<Int> {
        val b = java.nio.ByteBuffer.wrap(font)
        fun u16(at: Int) = b.getShort(at).toInt() and 0xFFFF
        val table = (0 until u16(4)).map { 12 + it * 16 }.first { String(font, it, 4, Charsets.US_ASCII) == "cmap" }.let { b.getInt(it + 8) }
        val sub = (0 until u16(table + 2)).map { table + b.getInt(table + 4 + it * 8 + 4) }.first { u16(it) == 4 }
        val twice = u16(sub + 6)
        val out = HashSet<Int>()
        for (k in 0 until twice step 2) {
            val end = u16(sub + 14 + k)
            val start = u16(sub + 16 + twice + k)
            val delta = u16(sub + 16 + 2 * twice + k)
            val at = sub + 16 + 3 * twice + k
            for (c in start..end) {
                if (c == 0xFFFF) continue
                val glyph = if (u16(at) == 0) (c + delta) and 0xFFFF else u16(at + u16(at) + (c - start) * 2).let { if (it == 0) 0 else (it + delta) and 0xFFFF }
                if (glyph != 0) out += c
            }
        }
        return out
    }
}
