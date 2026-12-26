// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.SettingsRepository
import app.deenfirst.data.ThemeMode
import app.deenfirst.data.UpdateState
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.HijriCalendar
import app.deenfirst.i18n.SupportedLanguages
import app.deenfirst.ui.components.BackButton
import app.deenfirst.ui.components.ChoiceSheet
import app.deenfirst.ui.components.Group
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.OnOff
import app.deenfirst.ui.components.Pills
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.localDate
import app.deenfirst.ui.quran.ReaderSettingsPanel
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.today.QuranGoalEditor
import app.deenfirst.ui.today.unitText
import java.time.Instant
import java.time.ZoneId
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
fun SubScreen(title: String, onBack: () -> Unit, scroll: ScrollState = rememberScrollState(), actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }, navigationIcon = { BackButton(onBack) }, actions = actions) },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxWidth().verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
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

@OptIn(ExperimentalMaterial3Api::class)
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
    onPrivacy: () -> Unit,
    onCalendar: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentLang = SupportedLanguages.current()
    var editGoal by remember { mutableStateOf(false) }
    var editReading by remember { mutableStateOf(false) }
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(null)
    val lock by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val reminders by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    var editLanguage by remember { mutableStateOf(false) }
    val languages = languageChoices()
    val themes = listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark)
        .map { (mode, name) -> mode to stringResource(name) }
    SubScreen(stringResource(R.string.settings), onBack) {
        // Every row says what it is set to now, so that nobody has to open it to find out.
        Group(stringResource(R.string.settings_daily)) {
            LineItem(
                stringResource(R.string.settings_quran_goal), icon = R.drawable.ic_quran_fill, onClick = { editGoal = true },
                text = goal?.let {
                    val juz = it.unit == GoalUnit.JUZ
                    stringResource(R.string.settings_goal_value, localNumber(it.amount), if (juz) stringResource(R.string.quran_tab_juz) else unitText(it.unit))
                }.orEmpty(),
            )
            RowLine()
            LineItem(
                stringResource(R.string.lock_title), icon = R.drawable.ic_lock, onClick = onLock,
                text = lock?.let { if (it.enabled) stringResource(R.string.settings_lock_on, localNumber(it.packages.size)) else stringResource(R.string.state_off) }.orEmpty(),
            )
            RowLine()
            LineItem(
                stringResource(R.string.reminders_title), icon = R.drawable.ic_bell, onClick = onReminders,
                text = reminders?.let { r ->
                    listOfNotNull(
                        if (r.prayersOn) stringResource(R.string.prayer_title) else null,
                        if (r.quranOn) stringResource(R.string.tab_quran) else null,
                        if (r.amalOn) stringResource(R.string.tab_amal) else null,
                        if (r.khatmOn) stringResource(R.string.khatm_title) else null,
                    ).joinToString(", ").ifEmpty { stringResource(R.string.state_off) }
                }.orEmpty(),
            )
            RowLine()
            LineItem(
                stringResource(R.string.prayer_title), icon = R.drawable.ic_clock, onClick = onPrayer,
                text = prayer?.let { it.placeName ?: if (it.latitude == null) stringResource(R.string.prayer_set_place) else null }.orEmpty(),
            )
        }

        Group(stringResource(R.string.settings_look)) {
            LineItem(
                stringResource(R.string.settings_reading), text = stringResource(R.string.settings_reading_text),
                icon = R.drawable.ic_text_size, onClick = { editReading = true },
            )
            RowLine()
            LineItem(
                stringResource(R.string.settings_language), text = languages.first { it.first == currentLang }.second,
                icon = R.drawable.ic_web, onClick = { editLanguage = true },
            )
            RowLine()
            Text(stringResource(R.string.settings_theme), Modifier.padding(horizontal = Space.inside).padding(top = 8.dp, bottom = 8.dp), style = MaterialTheme.typography.rowName)
            Pills(themes, themeMode) { scope.launch { settings.setThemeMode(it) } }
        }

        Group(stringResource(R.string.settings_counter)) {
            val vibrate by settings.countVibrate.collectAsStateWithLifecycle(true)
            LineItem(
                stringResource(R.string.settings_vibrate), Modifier.toggleable(vibrate, role = Role.Switch) { scope.launch { settings.setCountVibrate(it) } },
                text = stringResource(R.string.settings_vibrate_text), icon = R.drawable.ic_vibrate,
            ) { OnOff(vibrate, null, Modifier.padding(start = 12.dp)) }
            RowLine()
            val hijri by settings.hijri.collectAsStateWithLifecycle(HijriCalendar())
            LineItem(
                stringResource(R.string.calendar_title), text = stringResource(if (hijri.offsetDays != 0) R.string.settings_hijri_moved else R.string.calendar_not_shifted),
                icon = R.drawable.ic_calendar, onClick = onCalendar,
            )
            RowLine()
            val updates by app.updates.state.collectAsStateWithLifecycle(UpdateState())
            var checking by remember { mutableStateOf(false) }
            LineItem(
                stringResource(R.string.updates_on), Modifier.toggleable(updates.on, role = Role.Switch) { on -> app.scope.launch { app.updates.setOn(on); if (on) app.refreshUpdates() } },
                text = stringResource(R.string.updates_daily), icon = R.drawable.ic_web,
            ) { OnOff(updates.on, null, Modifier.padding(start = 12.dp)) }
            // What is read, who sees what, and when it was read last.
            Text(stringResource(R.string.updates_text), Modifier.padding(horizontal = Space.inside), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val last = updates.checkedAt?.let { stringResource(R.string.updates_last, localDate(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate())) }
                ?: stringResource(R.string.updates_never)
            LineItem(
                stringResource(R.string.updates_now), icon = R.drawable.ic_restore,
                text = if (checking) stringResource(R.string.updates_checking) else if (updates.failed) stringResource(R.string.updates_failed) + " " + last else last,
                onClick = { if (!checking) { checking = true; scope.launch { try { app.refreshUpdates(true) } finally { checking = false } } } },
            )
        }

        DataSection(app, onPrivacy, onAbout)
    }
    if (editLanguage) {
        ChoiceSheet(stringResource(R.string.settings_language), languages, currentLang, { editLanguage = false }) { SupportedLanguages.apply(it) }
    }
    if (editGoal) QuranGoalEditor(app) { editGoal = false }
    if (editReading) {
        val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(null)
        reader?.let {
            ModalBottomSheet({ editReading = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.verticalScroll(rememberScrollState())) { ReaderSettingsPanel(it, app.readerPrefs, scope) }
            }
        }
    }
}

/** Every language under its own name, after the phone's language. */
@Composable
fun languageChoices(): List<Pair<String?, String>> =
    listOf<Pair<String?, String>>(null to stringResource(R.string.settings_language_system)) + SupportedLanguages.all.map { it.tag to it.nativeName }
