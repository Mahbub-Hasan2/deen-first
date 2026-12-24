// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import app.deenfirst.ui.hijriText
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreen(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text(title) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) { content() }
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
        TextButton(onClick = onLock) { Text(stringResource(R.string.lock_title)) }
        TextButton(onClick = onReminders) { Text(stringResource(R.string.reminders_title)) }
        TextButton(onClick = onPrayer) { Text(stringResource(R.string.prayer_title)) }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SectionTitle(stringResource(R.string.settings_language))
        ChoiceRow(stringResource(R.string.settings_language_system), currentLang == null) {
            SupportedLanguages.apply(null)
        }
        SupportedLanguages.all.forEach { lang ->
            ChoiceRow(lang.nativeName, currentLang == lang.tag) { SupportedLanguages.apply(lang.tag) }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SectionTitle(stringResource(R.string.settings_theme))
        listOf(
            ThemeMode.SYSTEM to R.string.theme_system,
            ThemeMode.LIGHT to R.string.theme_light,
            ThemeMode.DARK to R.string.theme_dark,
        ).forEach { (mode, label) ->
            ChoiceRow(stringResource(label), themeMode == mode) { scope.launch { settings.setThemeMode(mode) } }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SectionTitle(stringResource(R.string.settings_counter))
        val vibrate by settings.countVibrate.collectAsStateWithLifecycle(true)
        SwitchRow(stringResource(R.string.settings_vibrate), vibrate) { scope.launch { settings.setCountVibrate(it) } }
        Text(stringResource(R.string.settings_vibrate_text), style = MaterialTheme.typography.bodySmall)
        val offset by settings.hijriOffset.collectAsStateWithLifecycle(0)
        AdjustRow(stringResource(R.string.settings_hijri), offset, SettingsRepository.HIJRI_OFFSETS) { scope.launch { settings.setHijriOffset(it) } }
        Hijri.of(LocalDate.now(), offset)?.let { Text(hijriText(it), style = MaterialTheme.typography.bodyMedium) }
        Text(stringResource(R.string.settings_hijri_text), style = MaterialTheme.typography.bodySmall)
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        DataSection(app)
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        TextButton(onClick = onAbout) { Text(stringResource(R.string.settings_about)) }
    }
}
