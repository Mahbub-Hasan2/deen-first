// SPDX-License-Identifier: GPL-3.0-or-later
// Guardrail tests: they protect the project's promises (privacy, languages) from accidental breakage.
package app.deenfirst

import app.deenfirst.i18n.SupportedLanguages
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val res = File("src/main/res")

private fun stringKeys(file: File): Set<String> =
    Regex("""<string\s+name="([^"]+)"(?![^>]*translatable="false")""")
        .findAll(file.readText()).map { it.groupValues[1] }.toSet()

class ManifestPrivacyTest {
    @Test
    fun manifestNeverRequestsInternet() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "") // ignore comments
        assertFalse(
            "PRD P-1: Deen First must never declare the INTERNET permission",
            Regex("""<uses-permission[^>]*android\.permission\.INTERNET""").containsMatchIn(manifest),
        )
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
