// SPDX-License-Identifier: GPL-3.0-or-later
// Content integrity: the bundled Quran text and translations must be exactly as published by Tanzil.
package com.duljah.app

import com.duljah.app.content.ContentChecksums
import com.duljah.app.content.TanzilParsers
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val assets = File("../content/assets")
private fun read(path: String) = File(assets, path)

class ContentIntegrityTest {
    @Test
    fun everyFileMatchesItsPublishedChecksum() {
        ContentChecksums.expected.forEach { (path, sha) ->
            val f = read(path)
            assertTrue("missing $path", f.exists())
            assertEquals("$path was changed! Content must stay verbatim.", sha, TanzilParsers.sha256Hex(f.readBytes()))
        }
    }

    @Test
    fun checksumsFileAgreesWithCode() {
        val listed = File("../content/SHA256SUMS").readLines().filter { it.isNotBlank() }
            .associate { line -> line.substringAfter("  ").trim() to line.substringBefore("  ").trim() }
        assertEquals(ContentChecksums.expected, listed)
    }

    @Test
    fun tanzilCopyrightNoticeIsKept() {
        val text = read(ContentChecksums.QURAN_TEXT).readText()
        assertTrue(text.contains("Tanzil Quran Text"))
        assertTrue(text.contains("CHANGING IT IS NOT ALLOWED"))
    }
}

class ContentStructureTest {
    private val quran = TanzilParsers.parseAyahLines(read(ContentChecksums.QURAN_TEXT).readLines().asSequence())
    private val en = TanzilParsers.parseAyahLines(read(ContentChecksums.TRANSLATION_EN_SAHIH).readLines().asSequence())
    private val bn = TanzilParsers.parseAyahLines(read(ContentChecksums.TRANSLATION_BN_BENGALI).readLines().asSequence())
    private val meta = TanzilParsers.parseMetadata(read(ContentChecksums.METADATA).readText())

    @Test
    fun everyTextHasAll6236Ayahs() {
        assertEquals(6236, quran.size)
        assertEquals(6236, en.size)
        assertEquals(6236, bn.size)
    }

    @Test
    fun translationsLineUpWithTheArabicText() {
        val keys = quran.map { it.sura to it.aya }
        assertEquals(keys, en.map { it.sura to it.aya })
        assertEquals(keys, bn.map { it.sura to it.aya })
    }

    @Test
    fun metadataShape() {
        assertEquals(114, meta.suras.size)
        assertEquals(30, meta.juz.size)
        assertEquals(240, meta.hizbQuarters.size)
        assertEquals(7, meta.manzils.size)
        assertEquals(604, meta.pages.size)
        assertEquals(15, meta.sajdas.size)
        assertEquals(6236, meta.suras.sumOf { it.ayas })
    }

    @Test
    fun suraAyahCountsMatchTheText() {
        val counts = quran.groupingBy { it.sura }.eachCount()
        meta.suras.forEach { assertEquals("sura ${it.index}", it.ayas, counts[it.index]) }
        var start = 0
        meta.suras.forEach { assertEquals("start of sura ${it.index}", start, it.start); start += it.ayas }
    }

    @Test
    fun pagesAreOrderedAndPointToRealAyahs() {
        val exists = quran.map { it.sura to it.aya }.toSet()
        meta.pages.zipWithNext().forEach { (a, b) ->
            assertTrue("page order ${a.index}", (b.sura to b.aya).let { it.first > a.sura || (it.first == a.sura && it.second > a.aya) })
        }
        meta.pages.forEach { assertTrue("page ${it.index}", (it.sura to it.aya) in exists) }
        assertEquals(1 to 1, meta.pages.first().let { it.sura to it.aya })
        assertEquals(2 to 1, meta.pages[1].let { it.sura to it.aya })
    }

    @Test
    fun knownAyahs() {
        assertEquals(7, quran.count { it.sura == 1 })
        assertEquals(286, quran.count { it.sura == 2 })
        assertEquals(6, quran.count { it.sura == 114 })
        assertTrue(quran.first().text.startsWith("بِسْمِ"))
    }
}
