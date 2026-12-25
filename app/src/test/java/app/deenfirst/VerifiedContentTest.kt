// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst

import app.deenfirst.content.ContentChecksums
import app.deenfirst.content.DuaPassage
import app.deenfirst.content.DuaSection
import app.deenfirst.content.QuranIndex
import app.deenfirst.content.QuranSearch
import app.deenfirst.content.SuraNames
import app.deenfirst.content.TanzilParsers
import app.deenfirst.content.Verification
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private val assets = File("../content/assets")
private val meta = TanzilParsers.parseMetadata(File(assets, ContentChecksums.METADATA).readText())

class DuaPassagesTest {
    private val index = QuranIndex(meta)
    private val arabic = TanzilParsers.parseAyahLines(File(assets, ContentChecksums.QURAN_TEXT).readLines().asSequence())
    private val duas = DuaPassage.parse(File(assets, DuaPassage.ASSET).readLines().asSequence())

    @Test fun everyPassageIsAPlaceInTheQuran() {
        assertEquals(duas.size, duas.map { it.id }.toSet().size)
        duas.forEach { d ->
            assertTrue(d.id, d.first <= d.last)
            assertEquals(d.id, d.last - d.first, index.globalIndex(d.sura, d.last) - index.globalIndex(d.sura, d.first))
        }
    }

    @Test fun nothingWithoutSourceAndLicenceIsShown() {
        fun one(source: String, licence: String, scholar: String = "-") = DuaPassage.parse(sequenceOf("x|quran|1|1|7||$source|$licence|$scholar")).single()
        assertEquals(Verification.PENDING_SOURCE, one("no", "yes").status)
        assertEquals(Verification.SOURCE_VERIFIED, one("yes", "no").status)
        assertEquals(Verification.PENDING_SCHOLAR, one("yes", "yes").status)
        assertEquals(Verification.SCHOLAR_VERIFIED, one("yes", "yes", "A; 2027-01-31").status)
        assertEquals("a review cannot replace the source", Verification.PENDING_SOURCE, one("no", "yes", "A; 2027-01-31").status)
        assertFalse(one("no", "yes", "A; 2027-01-31").mayBeShown)
        assertFalse(one("yes", "no").mayBeShown)
        listOf("yes", "A", "A; soon", "; 2027-01-31").forEach { s -> try { one("yes", "yes", s); fail(s) } catch (_: IllegalArgumentException) {} }
    }

    /** Whoever fills in a review has to lay its written record beside it. */
    @Test fun noReviewIsClaimedWithoutARecord() = duas.filter { it.review != null }.forEach { d ->
        assertTrue("${d.id} has no record", File("../content/review/records").listFiles().orEmpty().any { d.id in it.readText() })
    }

    @Test fun timesHaveAHadithAndSupplicationsCallUponAllah() = duas.forEach { d ->
        if (d.section != DuaSection.QURAN) assertTrue(d.id, d.refs.isNotEmpty())
        else {
            val text = (d.first..d.last).joinToString(" ") { QuranSearch.plainArabic(arabic[index.globalIndex(d.sura, it)].text) }
            assertTrue("${d.id}: $text", Regex("(^| )و?(رب|ربنا|لا اله الا انت)( |$)").containsMatchIn(text))
        }
    }

    /** Known damage in the bundled Bengali file ("?2470;" for a letter). It is not ours to repair, so such ayahs are not chosen here. */
    @Test fun noPassageHasDamagedTranslation() {
        val bn = TanzilParsers.parseAyahLines(File(assets, ContentChecksums.TRANSLATION_BN_BENGALI).readLines().asSequence())
        assertEquals("the list in docs/ISLAMIC_CONTENT_VERIFICATION.md", 17, bn.count { Regex("""\?\d+;""") in it.text })
        duas.forEach { d -> (d.first..d.last).forEach { assertFalse(d.id, Regex("""\?\d+;""") in bn[index.globalIndex(d.sura, it)].text) } }
    }
}

class SuraNamesTest {
    private val template = File("../content/names/suras.bn.template.tsv").readLines()
    private fun filled(names: (Int) -> String) = template.map { l ->
        when {
            l.startsWith("# source:") -> "# source: test"
            l.startsWith("# licence:") -> "# licence: test"
            l.startsWith("# checked by:") -> "# checked by: test"
            l.startsWith("#") -> l
            else -> l + names(l.substringBefore('|').toInt())
        }
    }
    private fun refused(why: String, lines: List<String>) = try { SuraNames.parse(lines.asSequence(), meta.suras); fail(why) } catch (_: IllegalArgumentException) {}

    @Test fun theTemplateFitsTheMetadataAndAFullListIsAccepted() {
        assertEquals("n114", SuraNames.parse(filled { "n$it" }.asSequence(), meta.suras).names[113])
    }

    @Test fun anIncompleteOrUnknownListIsRefused() {
        refused("empty template", template)
        refused("a name missing", filled { if (it == 50) "" else "n$it" })
        refused("two the same", filled { if (it == 50) "n49" else "n$it" })
        refused("a row missing", filled { "n$it" }.dropLast(1))
        refused("two rows swapped", filled { "n$it" }.toMutableList().apply { add(removeAt(size - 2)) })
        refused("no source", filled { "n$it" }.map { if (it.startsWith("# source:")) "# source:" else it })
    }

    /** Either there is no list and the app says the transliteration, or it is there, checksummed and complete. */
    @Test fun aBundledListIsComplete() {
        val file = File(assets, SuraNames.BENGALI)
        if (!file.exists()) assertNull(ContentChecksums.expected[SuraNames.BENGALI])
        else {
            assertNotNull(ContentChecksums.expected[SuraNames.BENGALI])
            assertEquals(114, SuraNames.parse(file.readLines().asSequence(), meta.suras).names.size)
        }
    }

    @Test fun allSurasHaveNumberArabicNameAndTransliteration() {
        assertEquals((1..114).toList(), meta.suras.map { it.index })
        assertEquals(114, meta.suras.map { it.name }.toSet().size)
        assertEquals(114, meta.suras.map { it.transliteratedName }.toSet().size)
    }
}
