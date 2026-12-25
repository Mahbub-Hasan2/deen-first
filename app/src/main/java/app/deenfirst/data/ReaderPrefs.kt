// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Colours of the reader only. [APP] is warm paper by day and the app's dark green by night. */
enum class ReaderTheme { APP, SEPIA, NIGHT }

/** Room between the lines of the Arabic text, as a part of the letter size. */
enum class LineSpacing(val factor: Float) { CLOSE(1.95f), NORMAL(2.2f), WIDE(2.6f) }

/** How one page gives way to the next. [SCROLL] has no pages to turn: they stand below each other. */
enum class PageTurn { SLIDE, FOLD, FADE, SCROLL }

data class ReaderSettings(
    /** Global ayah index (0..6235) where the reader was last; -1 = never opened. */
    val lastIndex: Int = -1,
    val bookmarks: Set<Int> = emptySet(),
    val arabicSizeSp: Float = DEFAULT_ARABIC_SP,
    val showEnglish: Boolean = false,
    val showBengali: Boolean = true,
    /** Only the Quran, one Mushaf page at a time, instead of ayah by ayah with translations. */
    val pageView: Boolean = false,
    /** In the page view: letters of the chosen size instead of the printed lines fitted to the screen. */
    val largePage: Boolean = false,
    val theme: ReaderTheme = ReaderTheme.APP,
    val lineSpacing: LineSpacing = LineSpacing.NORMAL,
    val translationSizeSp: Float = DEFAULT_TRANSLATION_SP,
    val pageTurn: PageTurn = PageTurn.SLIDE,
) {
    companion object {
        const val DEFAULT_ARABIC_SP = 26f
        const val MIN_ARABIC_SP = 18f
        const val MAX_ARABIC_SP = 44f
        const val DEFAULT_TRANSLATION_SP = 17f
        const val MIN_TRANSLATION_SP = 14f
        const val MAX_TRANSLATION_SP = 26f
    }
}

internal val Context.readerStore: DataStore<Preferences> by preferencesDataStore(name = "reader")

/** Reading position, bookmarks and reader display options. Stored only on the device. */
class ReaderPrefs(private val context: Context) {
    private val lastKey = intPreferencesKey("last_index")
    private val bookmarksKey = stringSetPreferencesKey("bookmarks")
    private val sizeKey = floatPreferencesKey("arabic_size_sp")
    private val enKey = booleanPreferencesKey("show_en")
    private val bnKey = booleanPreferencesKey("show_bn")
    private val pageKey = booleanPreferencesKey("page_view")
    private val largeKey = booleanPreferencesKey("page_large")
    private val themeKey = stringPreferencesKey("reader_theme")
    private val spacingKey = stringPreferencesKey("line_spacing")
    private val translationKey = floatPreferencesKey("translation_size_sp")
    private val turnKey = stringPreferencesKey("page_turn")

    val settings: Flow<ReaderSettings> = context.readerStore.data.map { p ->
        ReaderSettings(
            lastIndex = p[lastKey] ?: -1,
            bookmarks = p[bookmarksKey].orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
            arabicSizeSp = p[sizeKey] ?: ReaderSettings.DEFAULT_ARABIC_SP,
            showEnglish = p[enKey] ?: false,
            showBengali = p[bnKey] ?: true,
            pageView = p[pageKey] ?: false,
            largePage = p[largeKey] ?: false,
            theme = p[themeKey]?.let { n -> ReaderTheme.entries.find { it.name == n } } ?: ReaderTheme.APP,
            lineSpacing = p[spacingKey]?.let { n -> LineSpacing.entries.find { it.name == n } } ?: LineSpacing.NORMAL,
            translationSizeSp = p[translationKey] ?: ReaderSettings.DEFAULT_TRANSLATION_SP,
            pageTurn = p[turnKey]?.let { n -> PageTurn.entries.find { it.name == n } } ?: PageTurn.SLIDE,
        )
    }

    suspend fun setLastIndex(index: Int) = context.readerStore.edit { it[lastKey] = index }

    suspend fun toggleBookmark(index: Int) = context.readerStore.edit { p ->
        val cur = p[bookmarksKey].orEmpty()
        p[bookmarksKey] = if (index.toString() in cur) cur - index.toString() else cur + index.toString()
    }

    suspend fun setArabicSize(sp: Float) = context.readerStore.edit {
        it[sizeKey] = sp.coerceIn(ReaderSettings.MIN_ARABIC_SP, ReaderSettings.MAX_ARABIC_SP)
    }

    suspend fun setShowEnglish(v: Boolean) = context.readerStore.edit { it[enKey] = v }
    suspend fun setShowBengali(v: Boolean) = context.readerStore.edit { it[bnKey] = v }
    suspend fun setPageView(v: Boolean) = context.readerStore.edit { it[pageKey] = v }
    suspend fun setLargePage(v: Boolean) = context.readerStore.edit { it[largeKey] = v }
    suspend fun setTheme(t: ReaderTheme) = context.readerStore.edit { it[themeKey] = t.name }
    suspend fun setLineSpacing(v: LineSpacing) = context.readerStore.edit { it[spacingKey] = v.name }
    suspend fun setTranslationSize(sp: Float) = context.readerStore.edit {
        it[translationKey] = sp.coerceIn(ReaderSettings.MIN_TRANSLATION_SP, ReaderSettings.MAX_TRANSLATION_SP)
    }
    suspend fun setPageTurn(v: PageTurn) = context.readerStore.edit { it[turnKey] = v.name }
}
