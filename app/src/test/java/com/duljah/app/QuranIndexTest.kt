// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.QuranIndex
import com.duljah.app.content.TanzilParsers
import com.duljah.app.content.ayahMarker
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranIndexTest {
    private val q = QuranIndex(TanzilParsers.parseMetadata(File("../content/assets/tanzil/quran-data.xml").readText()))

    @Test fun totals() {
        assertEquals(6236, q.total)
        assertEquals(604, q.pageCount)
        assertEquals(30, q.juzCount)
    }

    @Test fun globalIndexRoundTrip() {
        for (i in 0 until q.total) {
            assertEquals(i, q.globalIndex(q.suraOf(i).index, q.ayaOf(i)))
        }
    }

    @Test fun knownPositions() {
        assertEquals(0, q.globalIndex(1, 1))
        assertEquals(7, q.globalIndex(2, 1))
        assertEquals(6235, q.globalIndex(114, 6))
        // Ayat al-Kursi (2:255) is on page 42, juz 3 in the Medina Mushaf.
        val kursi = q.globalIndex(2, 255)
        assertEquals(42, q.pageOf(kursi))
        assertEquals(3, q.juzOf(kursi))
        // Last page and juz.
        assertEquals(604, q.pageOf(6235))
        assertEquals(30, q.juzOf(6235))
        assertEquals(1, q.pageOf(0))
    }

    @Test fun pageRangesCoverEveryAyahExactlyOnce() {
        val all = (1..q.pageCount).flatMap { q.pageRange(it).toList() }
        assertEquals((0 until q.total).toList(), all)
        assertTrue(q.isPageStart(q.pageStart(5)))
        assertFalse(q.isPageStart(1))
    }

    @Test fun ayahMarkerUsesArabicIndicDigits() {
        assertEquals("\u06DD١٢٣", ayahMarker(123))
    }
}
