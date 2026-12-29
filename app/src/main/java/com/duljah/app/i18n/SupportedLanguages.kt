// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.i18n

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * The single list of app UI languages.
 *
 * To add a language (see docs/ADDING_A_LANGUAGE.md):
 *  1. add res/values-<tag>/strings.xml with every key from values/strings.xml,
 *  2. add one entry below.
 * StringParityTest and SupportedLanguagesTest check both steps.
 *
 * nativeName is written in the language itself and is never translated.
 */
data class AppLanguage(val tag: String, val nativeName: String, val rtl: Boolean = false)

object SupportedLanguages {
    val all: List<AppLanguage> = listOf(
        AppLanguage("en", "English"),
        AppLanguage("bn", "বাংলা"),
        AppLanguage("ar", "العربية", rtl = true),
    )

    /** Currently chosen app language tag, or null when following the phone's language. */
    fun current(): String? =
        AppCompatDelegate.getApplicationLocales().takeIf { !it.isEmpty }?.get(0)?.language

    /** Apply a language. null = follow the phone. Layout direction (RTL) follows automatically. */
    fun apply(tag: String?) {
        val locales = if (tag == null) LocaleListCompat.getEmptyLocaleList()
        else LocaleListCompat.forLanguageTags(tag)
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
