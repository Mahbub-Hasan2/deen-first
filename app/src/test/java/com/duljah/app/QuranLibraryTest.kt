// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.content.ContentChecksums
import com.duljah.app.content.MushafLines
import com.duljah.app.content.QuranData
import com.duljah.app.content.QuranIndex
import com.duljah.app.content.QuranSearch
import com.duljah.app.content.SearchIn
import com.duljah.app.content.SearchScope
import com.duljah.app.content.TanzilParsers
import com.duljah.app.content.Translation
import com.duljah.app.data.Shelf
import com.duljah.app.domain.OpenClock
import com.duljah.app.domain.OpenHistory
import com.duljah.app.domain.Opened
import com.duljah.app.domain.Passage
import com.duljah.app.domain.SuraList
import com.duljah.app.domain.Visit
import com.duljah.app.domain.moved
import com.duljah.app.domain.often
import com.duljah.app.domain.recent
import com.duljah.app.ui.quran.ayahAt
import com.duljah.app.ui.quran.copyText
import com.duljah.app.ui.quran.favoritePassages
import com.duljah.app.ui.quran.rangeOf
import com.duljah.app.ui.quran.recentVisits
import com.duljah.app.ui.quran.suggestedPassages
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rules of the personal shelf, against the bundled Quran itself. */
class QuranLibraryTest {
    private companion object {
        fun lines(asset: String) = File("../content/assets/$asset").readLines().asSequence()
        val data: QuranData by lazy {
            fun ayahs(a: String) = TanzilParsers.parseAyahLines(lines(a)).map { it.text }.toTypedArray()
            QuranData(
                QuranIndex(TanzilParsers.parseMetadata(File("../content/assets/${ContentChecksums.METADATA}").readText())),
                ayahs(ContentChecksums.QURAN_TEXT), Translation.entries.associateWith { ayahs(it.asset) }, MushafLines.parse(lines(MushafLines.ASSET)),
            )
        }
        val search by lazy { QuranSearch(data) }
    }

    private val index get() = data.index
    private fun at(sura: Int, aya: Int) = index.globalIndex(sura, aya)
    private fun suras(q: String) = search.find(q).suras.map { it.index }
    private fun places(q: String) = search.find(q).ayahs.map { index.suraOf(it.index).index to index.ayaOf(it.index) }

    /** The finder in the search: a chosen sura and a number lead to that ayah, and to nothing when the sura has no such ayah. */
    @Test fun aSuraAndANumberLeadToTheAyah() {
        fun at(sura: Int, typed: String) = index.suras[sura - 1].ayahAt(typed)
        assertEquals(at(2, 255), at(2, "255"))
        index.suras.forEach { s ->
            assertEquals(s.start, s.ayahAt("1"))
            assertEquals(at(s.index, s.ayas), s.ayahAt(s.ayas.toString()))
            listOf("", "0", "000", (s.ayas + 1).toString(), "999").forEach { assertNull("${s.index}:$it", s.ayahAt(it)) }
        }
        assertEquals("a zero in front does not matter", at(18, 10), at(18, "010"))
    }

    @Test fun suggestionsAreTheSurasAndAyahsTheyClaimToBe() {
        assertEquals(
            listOf("Al-Faatiha", "Al-Ikhlaas", "Al-Falaq", "An-Naas", "Al-Kahf", "Al-Mulk", "Ar-Rahmaan", "Yaseen"),
            SuraList.SUGGESTED.map { index.suras[it - 1].transliteratedName },
        )
        assertEquals(
            listOf("2:255-255", "2:285-286", "59:22-24"),
            suggestedPassages(index).map { "${index.suraOf(it.first).index}:${index.ayaOf(it.first)}-${index.ayaOf(it.last)}" },
        )
        assertTrue(data.translations.getValue(Translation.EN_SAHIH)[suggestedPassages(index)[0].first].contains("Kursi"))
    }

    @Test fun neighbouringAyahsAreOnePassageButNeverAcrossSuras() {
        val marks = setOf(at(2, 286), at(2, 285), at(3, 1), at(2, 255))
        assertEquals(listOf(Passage(at(2, 255), at(2, 255)), Passage(at(2, 285), at(2, 286)), Passage(at(3, 1), at(3, 1))), favoritePassages(index, marks))
    }

    @Test fun savedListsSurviveAndDamagedPartsAreSkipped() {
        val list = listOf(Passage(0, 6), Passage(261, 261))
        assertEquals(list, Passage.decode(Passage.encode(list)))
        assertEquals(list, Passage.decode("0-6,x,9-3,6235-6236,-1-2,261-261,0-6,"))
        assertEquals(emptyList<Passage>(), Passage.decode(""))
        assertEquals(listOf(36, 1), SuraList.decode("36,0,115,1,36,a"))
    }

    @Test fun itemsMoveWithinTheList() {
        assertEquals(listOf(2, 1, 3), listOf(1, 2, 3).moved(0, 1))
        assertEquals(listOf(1, 2, 3), listOf(1, 2, 3).moved(0, -1))
        assertEquals(listOf(1, 3, 2), listOf(1, 2, 3).moved(2, -1))
    }

    @Test fun aRangeMustLieInItsSura() {
        val mulk = index.suras[66]
        assertEquals(Passage(at(67, 1), at(67, 30)), rangeOf(mulk, "1", "30"))
        assertEquals(1, rangeOf(mulk, "5", "5")!!.size)
        listOf("0" to "3", "4" to "3", "1" to "31", "" to "3").forEach { (a, b) -> assertNull(rangeOf(mulk, a, b)) }
    }

    @Test fun aSuraCountsAsOpenedOnceAndOnlyAfterAWhile() {
        val clock = OpenClock()
        assertFalse((1 until OpenHistory.SECONDS).any { clock.second(36) })
        assertFalse("another sura has its own time", clock.second(37))
        assertTrue(clock.second(36))
        assertFalse((1..100).any { clock.second(36) })
    }

    @Test fun oftenAndRecentAreDifferentQuestions() {
        val all = listOf(Opened(10, 18), Opened(20, 18), Opened(30, 67), Opened(40, 2, 261), Opened(50, 36), Opened(60, 36), Opened(70, 36))
        val suras = OpenHistory.suras(all)
        assertEquals(listOf(36, 67, 18), suras.recent.map { it.first })
        assertEquals("once is not often", listOf(36 to 3, 18 to 2), suras.often)
        assertEquals(listOf(261 to 40L), OpenHistory.ayahs(all).recent)
    }

    @Test fun theHistoryIsOneListOfPlaces() {
        val hour = 2 * OpenHistory.SAME_VISIT_MILLIS
        val all = listOf(Opened(hour, 18), Opened(2 * hour, 2, 261), Opened(2 * hour + 5, 2), Opened(3 * hour, 36), Opened(9 * hour, 36), Opened(9 * hour, 18))
        val left = mapOf(18 to index.globalIndex(18, 60))
        val recent = OpenHistory.recent(all) { left[it] }
        assertEquals("the sura of an ayah that was asked for is the same visit", listOf(36, 18, 2), recent.map { it.first.sura }.sortedByDescending { s -> listOf(2, 18, 36).indexOf(s) })
        assertEquals(Visit(2, 261, asked = true), recent.first { it.first.sura == 2 }.first)
        assertEquals("where it was left", Visit(18, left.getValue(18)), recent.first { it.first.sura == 18 }.first)
        assertEquals(Visit(36, null), recent.first { it.first.sura == 36 }.first)
        assertEquals(recent.map { it.second }.sortedDescending(), recent.map { it.second })
        assertEquals(setOf(Visit(36, null) to 2, Visit(18, null) to 2), OpenHistory.often(all).toSet())
        assertTrue(OpenHistory.recent(emptyList()) { null }.isEmpty())
    }

    @Test fun theShelfShowsThreePlacesAtMost() {
        val all = listOf(Opened(10, 18), Opened(20, 67), Opened(30, 36), Opened(40, 55))
        val shelf = Shelf(sidePlace = index.globalIndex(4, 5))
        assertEquals(listOf(4, 55, 36), recentVisits(index, shelf, all).map { it.sura })
        assertEquals("the same place is there once", listOf(55, 36, 67), recentVisits(index, Shelf(sidePlace = index.globalIndex(55, 1)), all).map { it.sura })
        assertEquals("without a history only the place itself", listOf(4), recentVisits(index, shelf.copy(keepHistory = false), all).map { it.sura })
    }

    @Test fun aSuraIsOnTheShelfOnlyOnce() {
        val early = index.globalIndex(18, 10)
        val late = index.globalIndex(18, 98)
        val all = listOf(Opened(10, 18, early), Opened(20, 36), Opened(30, 18, late), Opened(40, 67), Opened(50, 36))
        val shown = recentVisits(index, Shelf(), all)
        assertEquals("each sura only once, the latest first", listOf(36, 67, 18), shown.map { it.sura })
        assertEquals("with its latest place", late, shown.last().ayah)
        assertEquals("the place of this shelf is the latest", listOf(Visit(18, early), Visit(36, null), Visit(67, null)), recentVisits(index, Shelf(sidePlace = early), all))
        assertTrue("the history itself keeps every place", OpenHistory.recent(all) { null }.map { it.first.ayah }.containsAll(listOf(early, late)))
    }

    @Test fun aPlaceIsToldFromWordsThatWereFound() {
        listOf("2:255", "১৮:১০", "kahf 10").forEach { assertTrue(it, search.find(it).run { place && ayahs.isNotEmpty() }) }
        listOf("mercy", "ইয়াসিন", "36", "115").forEach { assertFalse(it, search.find(it).place) }
    }

    @Test fun searchFindsSurasByEveryNameAndNumber() {
        listOf("yasin", "Ya-Sin", "Yaseen", "ya sin", "يس", "36", "৩৬", "٣٦").forEach { assertTrue(it, 36 in suras(it)) }
        assertTrue(67 in suras("mulk") && 18 in suras("The Cave") && 55 in suras("rahman") && 112 in suras("ikhlas") && 1 in suras("fatihah"))
        assertTrue(1 in suras("الفاتحة"))
        assertEquals(listOf(36), search.suras("36").map { it.index })
    }

    @Test fun searchOpensPlacesInAnyDigits() {
        listOf("2:255", "২:২৫৫", "٢:٢٥٥", "2 255").forEach { assertEquals(it, listOf(2 to 255), places(it)) }
        listOf("2:287", "115", "0", "1:0", "99999999999", "2:255:1").forEach { assertTrue(it, search.find(it).run { suras.isEmpty() && ayahs.isEmpty() }) }
    }

    @Test fun searchFindsArabicWithoutVowelSignsAndInTodaysSpelling() {
        assertTrue(2 to 255 in places("الحي القيوم"))
        assertTrue(1 to 2 in places("الحمد لله رب العالمين"))
        assertTrue(2 to 43 in places("الصلاة"))
        assertTrue(1 to 1 in places("بسم الله الرحمن الرحيم"))
    }

    @Test fun searchFindsWordsOfTheTranslations() {
        assertTrue(2 to 255 in places("neither drowsiness"))
        val word = data.translations.getValue(Translation.BN_BENGALI)[at(112, 1)].split(' ').take(3).joinToString(" ")
        assertTrue(112 to 1 in places(word))
        listOf("", " ", "a", "zzzzqq", "ا", "ءء").forEach { assertTrue(it, places(it).isEmpty()) }
    }

    /** What is copied is the bundled text, letter for letter, with its source. */
    @Test fun copyingNeverChangesTheText() {
        val p = Passage(at(2, 285), at(2, 286))
        val text = copyText(data, p, listOf(Translation.EN_SAHIH), "SOURCE", "BY")
        assertTrue(text.startsWith(data.arabic[p.first] + "\n" + data.arabic[p.last]))
        assertTrue(data.translations.getValue(Translation.EN_SAHIH)[p.last] in text)
        assertTrue(text.endsWith("SOURCE\nBY"))
    }

    @Test fun aNameWithANumberIsAPlace() {
        listOf("Al-Kahf 10", "surah kahf 10", "الكهف ١٠", "سورة الكهف ١٠").forEach { assertEquals(it, listOf(18 to 10), places(it)) }
        assertTrue(suras("surah kahf").contains(18))
        assertTrue(suras("سورة الكهف").contains(18))
        // No such ayah: then it is not a place, and nothing is made up.
        assertEquals(emptyList<Pair<Int, Int>>(), places("Al-Kahf 111"))
    }

    @Test fun bengaliLettersAreFoundHoweverTheKeyboardWritesThem() {
        val one = "আয়াত"
        val two = "আয়াত"
        val found = places(one)
        assertTrue(found.size > 100)
        assertEquals(found, places(two))
        val text = data.translations.getValue(Translation.BN_BENGALI)[search.find(two).ayahs.first().index]
        QuranSearch.marks(text, two).let { m -> assertTrue(m.isNotEmpty()); m.forEach { r -> assertTrue(QuranSearch.plain(one) in QuranSearch.plain(text.substring(r))) } }
    }

    @Test fun wordsAreFoundInAnyOrderAfterThePhrase() {
        val phrase = places("seek help through patience")
        assertTrue(phrase.first() in listOf(2 to 45, 2 to 153))
        assertTrue((2 to 153) in places("patience help seek"))
        val both = search.find("patience prayer").ayahs.map { data.translations.getValue(it.translation!!)[it.index].lowercase() }
        assertTrue(both.isNotEmpty() && both.all { "patience" in it && "prayer" in it })
        assertTrue((2 to 153) in places("الصلاة الصبر") || (2 to 153) in places("الصبر الصلوة"))
    }

    @Test fun aLimitedSearchStaysWithinItsLimits() {
        fun ayahs(q: String, scope: SearchScope) = search.find(q, scope).ayahs
        assertTrue(ayahs("patience", SearchScope(SearchIn.SURAS)).isEmpty())
        assertTrue(ayahs("patience", SearchScope(SearchIn.BENGALI)).isEmpty())
        assertTrue(ayahs("patience", SearchScope(SearchIn.ENGLISH)).all { it.translation == Translation.EN_SAHIH })
        assertTrue(ayahs("الله", SearchScope(SearchIn.ENGLISH)).isEmpty())
        val inBaqara = ayahs("patience", SearchScope(sura = 2))
        assertTrue(inBaqara.isNotEmpty() && inBaqara.all { index.suraOf(it.index).index == 2 })
        assertEquals(listOf(at(2, 255)), ayahs("255", SearchScope(sura = 2)).map { it.index })
        assertTrue(ayahs("287", SearchScope(sura = 2)).isEmpty())
        assertTrue(search.find("kahf", SearchScope(SearchIn.SURAS)).suras.isNotEmpty())
        assertTrue(search.find("kahf", SearchScope(SearchIn.ARABIC)).suras.isEmpty())
    }

    @Test fun marksStandOnTheWordsAndNowhereElse() {
        assertEquals(listOf(0..4, 10..14), QuranSearch.marks("Mercy and mercy", "mercy"))
        assertEquals(listOf(0..1, 4..5), QuranSearch.marks("ab, cd", "cd ab"))
        assertEquals(emptyList<IntRange>(), QuranSearch.marks("a (b)", "("))
        assertEquals(listOf(2..4), QuranSearch.marks("a (b)", "(b)"))
        // A whole word, so that joined letters stay joined.
        assertEquals(listOf(0..7), QuranSearch.marks("ধৈর্য্যর সাথে", "ধৈর্য"))
        assertEquals(listOf(4..11), QuranSearch.marks("the merciful", "merc"))
    }
}
