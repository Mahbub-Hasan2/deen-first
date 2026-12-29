// SPDX-License-Identifier: GPL-3.0-or-later
// Guardrail tests: they protect the project's promises (privacy, languages) from accidental breakage.
package com.duljah.app

import com.duljah.app.i18n.SupportedLanguages
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val res = File("src/main/res")

private fun stringKeys(file: File): Set<String> =
    Regex("""<string\s+name="([^"]+)"(?![^>]*translatable="false")""")
        .findAll(file.readText()).map { it.groupValues[1] }.toSet()

/** The founder allowed the internet on 25 December 2026 for one thing: reading the project's own file of corrections. */
class ManifestPrivacyTest {
    private val sources = File("src").walk().filter { it.extension == "kt" && "/test/" !in it.invariantSeparatorsPath }.toList()

    @Test
    fun onlyOneFileConnectsAndOnlyToTwoAddresses() {
        val network = Regex("""java\.net\.(?!URLEncoder|URI\b)|javax\.net|HttpURLConnection|Socket\b|openConnection|WebView|DownloadManager|okhttp|ktor|retrofit""")
        assertEquals(listOf("UpdateSource.kt"), sources.filter { network.containsMatchIn(it.readText()) }.map { it.name })
        val file = sources.first { it.name == "UpdateSource.kt" }.readText()
        assertEquals("one connection", 1, Regex("openConnection").findAll(file).count())
        assertTrue(file.contains("URL(address).openConnection()"))
        assertEquals("what is read", setOf("AppInfo.UPDATES_URL", "AppInfo.HOLIDAYS_URL.replace(\"NAME\", HolidayCalendar.nameFor(it)!!)"), Regex("""[^.\w]read\((AppInfo.*?)\) \{""").findAll(file).map { it.groupValues[1] }.toSet())
        // The request says nothing about the user but the country: one fixed header, no query, nothing written.
        assertEquals(1, Regex("setRequestProperty").findAll(file).count())
        assertFalse(Regex("doOutput|outputStream|requestMethod|prayerPrefs|PrayerChoices|latitude").containsMatchIn(file))
        listOf(AppInfo.UPDATES_URL, AppInfo.HOLIDAYS_URL).forEach { assertTrue(it.startsWith("https://") && '?' !in it) }
    }

    @Test
    fun noNetworkingLibraryIsAdded() {
        val used = (File("../gradle/libs.versions.toml").readLines() + File("build.gradle.kts").readLines()).filterNot { it.trim().startsWith("#") || it.trim().startsWith("//") }.joinToString("\n")
        assertFalse(Regex("okhttp|retrofit|ktor|volley|firebase|play-services|gms|crashlytics|sentry", RegexOption.IGNORE_CASE).containsMatchIn(used))
    }

    /** What the app reads is this very file: every row must be right, not only skipped. */
    @Test
    fun theFileOfUpdatesIsWhole() {
        val text = File("../content/assets/updates/v1.json").readText()
        val dates = Regex(""""checked": "([^"]+)"""").findAll(text).map { it.groupValues[1] }.toList()
        val urls = Regex(""""url": "([^"]+)"""").findAll(text).map { it.groupValues[1] }.toList()
        assertEquals("every row has a date and a link", dates.size, urls.size)
        assertTrue(urls.all { it.startsWith("https://") })
        assertTrue(AppInfo.UPDATES_URL.endsWith("/main/content/assets/updates/v1.json"))
    }
}

/** A part of an ayah can say the opposite of the whole. So an ayah is shown whole, or by its name and number. */
class WholeAyahTest {
    private val sources = File("src/main").walk().filter { it.extension == "kt" }.associate { it.name to it.readText() }
    private val shortens = Regex("""maxLines|TextOverflow|substring|\.take\(|\.takeWhile|\.drop|\.chunked|\.split\(|\.slice|\.truncate|\.removeRange""")

    @Test
    fun noFunctionShortensQuranText() {
        assertEquals("three dots stand for something left out", emptyList<String>(), sources.filter { "…\"" in it.value }.keys.toList())
        // From the place where the text of an ayah or its translation is read, to the end of what is done with it there.
        val reads = Regex("""\.arabic\[|\barabic\[|translations\.getValue|quranText\(|QuranLines\(|QuranText\(""")
        val found = sources.flatMap { (name, text) ->
            val lines = text.lines()
            lines.indices.filter { reads.containsMatchIn(lines[it]) && !lines[it].startsWith("import") }
                .flatMap { at -> (at until minOf(at + 8, lines.size)).takeWhile { n -> n == at || lines[n].isNotBlank() && lines[n] != "}" } }
                .distinct().filter { shortens.containsMatchIn(lines[it]) }.map { "$name:${it + 1} ${lines[it].trim()}" }
        }
        assertEquals(emptyList<String>(), found)
    }

    /** The only function that takes the text of an ayah apart gives back both parts; QuranDisplayTest proves it for every ayah. */
    @Test
    fun onlyTheBasmalaIsSetApart() {
        val cuts = Regex("""\.substring\(""").findAll(sources.getValue("QuranDisplay.kt")).count()
        assertEquals("the two parts of splitBasmala", 2, cuts)
    }
}

class StringParityTest {
    @Test
    fun everyLanguageHasEveryString() {
        val base = stringKeys(File(res, "values/strings.xml"))
        assertTrue("default strings missing", base.isNotEmpty())
        SupportedLanguages.all.filter { it.tag != "en" }.forEach { lang ->
            val file = File(res, "values-${lang.tag}/strings.xml")
            assertTrue("missing ${file.path} for ${lang.nativeName}", file.exists())
            val keys = stringKeys(file)
            assertEquals("${lang.tag}: missing translations", emptySet<String>(), base - keys)
            assertEquals("${lang.tag}: unknown keys", emptySet<String>(), keys - base)
        }
    }
}

class SupportedLanguagesTest {
    @Test
    fun tagsAreUniqueAndEnglishIsDefault() {
        val tags = SupportedLanguages.all.map { it.tag }
        assertEquals(tags.size, tags.toSet().size)
        assertEquals("en", tags.first())
    }

    @Test
    fun everyResourceFolderIsListed() {
        val folders = res.listFiles()!!
            .filter { it.isDirectory && it.name.startsWith("values-") && File(it, "strings.xml").exists() }
            .map { it.name.removePrefix("values-") }.toSet()
        val listed = SupportedLanguages.all.map { it.tag }.toSet() - "en"
        assertEquals("values-xx folders and SupportedLanguages must match", listed, folders)
    }

    @Test
    fun arabicIsRightToLeft() {
        assertTrue(SupportedLanguages.all.first { it.tag == "ar" }.rtl)
    }
}
