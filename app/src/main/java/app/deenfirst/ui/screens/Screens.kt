// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.SettingsRepository
import app.deenfirst.data.ThemeMode
import app.deenfirst.domain.Hijri
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.AdjustRow
import app.deenfirst.ui.SwitchRow
import app.deenfirst.ui.components.BackButton
import app.deenfirst.ui.components.Chips
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.Note
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.hijriText
import app.deenfirst.ui.theme.Space
import java.time.LocalDate
import kotlinx.coroutines.launch

/** A heading inside a group or a sheet. */
@Composable
fun SectionTitle(text: String) = Text(
    text, Modifier.padding(horizontal = Space.inside).padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** Every page behind the four tabs: a way back, a title, and groups below each other. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(title, style = MaterialTheme.typography.titleLarge) }, navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.edge).padding(top = 4.dp, bottom = Space.between),
                verticalArrangement = Arrangement.spacedBy(Space.between), content = content,
            )
        }
    }
}

/** Opens a page of Android's settings, or the general page where a phone lacks it. */
fun Context.openSettings(intent: Intent) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) {
        runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}

@Composable
fun SettingsScreen(
    app: DeenFirstApp,
    settings: SettingsRepository,
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onLock: () -> Unit,
    onReminders: () -> Unit,
    onPrayer: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentLang = SupportedLanguages.current()
    SubScreen(stringResource(R.string.settings), onBack) {
        Group {
            val lock by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
            val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
            LineItem(
                stringResource(R.string.lock_title), icon = R.drawable.ic_lock, onClick = onLock,
                text = lock?.let { stringResource(if (it.enabled) R.string.state_on else R.string.state_off) },
            )
            RowLine()
            LineItem(stringResource(R.string.reminders_title), icon = R.drawable.ic_bell, onClick = onReminders)
            RowLine()
            LineItem(stringResource(R.string.prayer_title), text = prayer?.placeName, icon = R.drawable.ic_clock, onClick = onPrayer)
        }

        Group(stringResource(R.string.settings_language)) {
            Chips(languageChoices(), currentLang) { SupportedLanguages.apply(it) }
        }

        Group(stringResource(R.string.settings_theme)) {
            Chips(
                listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark)
                    .map { (mode, name) -> mode to stringResource(name) },
                themeMode,
            ) { scope.launch { settings.setThemeMode(it) } }
        }

        Group(stringResource(R.string.settings_counter)) {
            val vibrate by settings.countVibrate.collectAsStateWithLifecycle(true)
            SwitchRow(stringResource(R.string.settings_vibrate), vibrate, stringResource(R.string.settings_vibrate_text)) { scope.launch { settings.setCountVibrate(it) } }
            RowLine()
            val offset by settings.hijriOffset.collectAsStateWithLifecycle(0)
            AdjustRow(stringResource(R.string.settings_hijri), offset, SettingsRepository.HIJRI_OFFSETS) { scope.launch { settings.setHijriOffset(it) } }
            Hijri.of(LocalDate.now(), offset)?.let { Note(hijriText(it), color = MaterialTheme.colorScheme.primary) }
            Note(stringResource(R.string.settings_hijri_text))
        }

        DataSection(app)

        Group { LineItem(stringResource(R.string.settings_about), icon = R.drawable.ic_info, onClick = onAbout) }
    }
}

/** Every language under its own name, after the phone's language. */
@Composable
fun languageChoices(): List<Pair<String?, String>> =
    listOf<Pair<String?, String>>(null to stringResource(R.string.settings_language_system)) + SupportedLanguages.all.map { it.tag to it.nativeName }
