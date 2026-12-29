// SPDX-License-Identifier: GPL-3.0-or-later
// All settings on one screen: a line for each, with what it is set to at its end (design/settings-v3/SPEC.md).
package com.duljah.app.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.SettingsRepository
import com.duljah.app.data.ThemeMode
import com.duljah.app.data.UpdateState
import com.duljah.app.domain.GoalUnit
import com.duljah.app.domain.LockCard
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.line
import com.duljah.app.i18n.SupportedLanguages
import com.duljah.app.lock.LockAccess
import com.duljah.app.lock.LockController
import com.duljah.app.ui.adhan.AdhanMissing
import com.duljah.app.ui.adhan.AdhanSheet
import com.duljah.app.ui.adhan.rememberAdhanSwitch
import com.duljah.app.ui.components.ChoiceSheet
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.SheetTitle
import com.duljah.app.ui.components.archPath
import com.duljah.app.ui.components.path
import com.duljah.app.ui.hijriDay
import com.duljah.app.ui.localDate
import com.duljah.app.ui.progress.amount
import com.duljah.app.ui.quran.ReaderSettingsPanel
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.quran.placeName
import com.duljah.app.ui.rememberOnResume
import com.duljah.app.ui.share.ShareField
import com.duljah.app.ui.share.ShareSheet
import com.duljah.app.ui.theme.LockGreen
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.pageTones
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.QuranGoalEditor
import com.duljah.app.ui.today.rememberToday
import com.duljah.app.ui.today.unitText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Inside = Modifier.padding(start = 16.dp, end = 14.dp)

@Composable
fun SettingsScreen(
    app: DuljahApp,
    settings: SettingsRepository,
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onLock: () -> Unit,
    onReminders: () -> Unit,
    onPrayer: () -> Unit,
    onBackup: () -> Unit,
    onCalendar: () -> Unit,
    onAdhan: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(null)
    val lock by app.lockPrefs.settings.collectAsStateWithLifecycle(null)
    val access = rememberOnResume { LockController.access(context) }
    val reminders by app.reminderPrefs.settings.collectAsStateWithLifecycle(null)
    val prayer by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val vibrate by settings.countVibrate.collectAsStateWithLifecycle(true)
    val hijri by settings.hijri.collectAsStateWithLifecycle(null)
    val updates by app.updates.state.collectAsStateWithLifecycle(UpdateState())
    val today = LocalDate.parse(rememberToday())
    val currentLang = SupportedLanguages.current()
    val languages = languageChoices()
    var editGoal by rememberSaveable { mutableStateOf(false) }
    var editReading by rememberSaveable { mutableStateOf(false) }
    var editLanguage by rememberSaveable { mutableStateOf(false) }
    var news by rememberSaveable { mutableStateOf(false) }
    var sharing by rememberSaveable { mutableStateOf(false) }
    var adhanOn by rememberSaveable { mutableStateOf(false) }
    val adhan = rememberAdhanSwitch(app) { adhanOn = true }

    CardScreen(stringResource(R.string.settings), onBack, between = 9.dp) {
        LockPanel(lock, access, onLock)
        Card {
            SettingRow(
                R.drawable.ic_prayer, stringResource(R.string.prayer_title), first = true, onClick = onPrayer,
                value = prayer?.let { it.placeName ?: if (it.latitude == null) stringResource(R.string.prayer_set_place) else null },
            )
            SettingRow(
                R.drawable.ic_line_bell, stringResource(R.string.reminders_title), onClick = onReminders,
                value = reminders?.let { if (it.countOn == 0) stringResource(R.string.state_off) else stringResource(R.string.settings_reminders_on, localNumber(it.countOn)) },
            )
            SettingRow(
                R.drawable.ic_quran, stringResource(R.string.settings_quran_goal), onClick = { editGoal = true },
                value = goal?.let { stringResource(R.string.settings_goal_value, localNumber(it.amount), if (it.unit == GoalUnit.JUZ) stringResource(R.string.quran_tab_juz) else unitText(it.unit)) },
            )
            SwitchRow(R.drawable.ic_line_speaker, stringResource(R.string.adhan_title), adhan.on, onOpen = onAdhan, onChange = adhan.change)
            AdhanMissing(adhan, Modifier.padding(start = 54.dp, end = 14.dp))
        }
        Card {
            Themes(themeMode) { scope.launch { settings.setThemeMode(it) } }
            SettingRow(R.drawable.ic_line_language, stringResource(R.string.settings_language), languages.first { it.first == currentLang }.second, first = true) { editLanguage = true }
            SettingRow(R.drawable.ic_line_letters, stringResource(R.string.settings_text)) { editReading = true }
        }
        Card {
            SwitchRow(R.drawable.ic_line_vibration, stringResource(R.string.settings_vibrate), vibrate, first = true) { scope.launch { settings.setCountVibrate(it) } }
            SettingRow(R.drawable.ic_calendar, stringResource(R.string.settings_hijri_date), hijri?.of(today)?.let { hijriDay(it) }, onClick = onCalendar)
            SwitchRow(R.drawable.ic_line_updates, stringResource(R.string.settings_news), updates.on, onOpen = { news = true }) { on ->
                app.scope.launch { app.updates.setOn(on); if (on) app.refreshUpdates() }
            }
        }
        Ends(onShare = { sharing = true }, onBackup, onWebsite = { context.openSite() }, onAbout)

        if (editLanguage) ChoiceSheet(stringResource(R.string.settings_language), languages, currentLang, { editLanguage = false }) { SupportedLanguages.apply(it) }
        if (editGoal) QuranGoalEditor(app) { editGoal = false }
        if (editReading) {
            val reader by app.readerPrefs.settings.collectAsStateWithLifecycle(null)
            reader?.let { DetailSheet({ editReading = false }) { Column(Modifier.verticalScroll(rememberScrollState())) { ReaderSettingsPanel(it, app.readerPrefs, scope) } } }
        }
        if (adhanOn) AdhanSheet(app, onMore = { adhanOn = false; onAdhan() }) { adhanOn = false }
        if (sharing) ShareSheet { sharing = false }
        if (news) NewsSheet(app, updates) { news = false }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(pageTones().card), content = content)

/** What is true about the lock now, and the way to its page. It is changed only there, with its rules. */
@Composable
internal fun LockPanel(lock: LockSettings?, access: LockAccess, onClick: () -> Unit) {
    val state = lock?.let { LockCard.of(it, access.works) }
    val large = LocalDensity.current.fontScale > 1.3f
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val waits = state == LockCard.NO_APPS || state == LockCard.NO_ACCESS
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).drawWithCache {
            // 125 degrees, as drawn; in Arabic from the other side, so that the arches always stand on the light end.
            val w = size.width
            val h = size.height
            val reach = (w * .819f + h * .574f) / 2
            val dx = reach * .819f * if (rtl) -1 else 1
            val ground = Brush.linearGradient(0f to LockGreen.GROUND[0], .58f to LockGreen.GROUND[1], 1f to LockGreen.GROUND[2], start = Offset(w / 2 - dx, h / 2 - reach * .574f), end = Offset(w / 2 + dx, h / 2 + reach * .574f))
            val unit = 1.dp.toPx()
            val middle = if (rtl) 66 * unit else w - 66 * unit
            val feet = if (large) 104 * unit else h + 4 * unit
            val arches = LOCK_ARCHES.map { (half, point, light) -> archPath(middle, half * unit, point * unit, feet) to light * if (state == LockCard.ON) 1f else .5f }
            val line = Stroke(1.3f * unit)
            onDrawBehind {
                drawRect(ground)
                arches.forEach { (path, light) -> drawPath(path, LockGreen.GOLD, light, line) }
            }
        }.clickable(role = Role.Button, onClick = onClick).heightIn(min = 106.dp),
    ) {
        Icon(
            painterResource(if (state == LockCard.ON) R.drawable.ic_lock else R.drawable.ic_line_lock_open), null,
            Modifier.align(Alignment.TopEnd).padding(end = 54.dp, top = 64.dp).size(24.dp), tint = LockGreen.GOLD,
        )
        // With large letters the words stand below the arches.
        Column(Modifier.padding(start = 18.dp, end = if (large) 18.dp else 132.dp, top = if (large) 112.dp else 16.dp, bottom = 14.dp)) {
            val title = when (state) {
                null -> R.string.lock_title
                LockCard.ON -> R.string.settings_lock_is_on
                LockCard.OFF -> R.string.settings_lock_is_off
                else -> R.string.settings_lock_waits
            }
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold).snug(), color = LockGreen.TITLE)
            val text = when (state) {
                null -> null
                LockCard.ON -> stringResource(R.string.settings_lock_apps, localNumber(lock.packages.size))
                LockCard.OFF -> stringResource(R.string.settings_lock_open_apps)
                LockCard.NO_APPS -> stringResource(R.string.focus_no_apps)
                LockCard.NO_ACCESS -> stringResource(if (access.usage || access.overlay) R.string.focus_no_access else R.string.focus_no_access_two)
            }
            if (text != null) Text(text, Modifier.padding(top = 1.dp), style = MaterialTheme.typography.bodyMedium.snug(21.sp), color = LockGreen.TEXT)
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(if (waits) R.string.settings_lock_fix else R.string.settings_lock_open), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = FontWeight.SemiBold, color = LockGreen.GOLD)
                Icon(painterResource(R.drawable.ic_line_chevron), null, Modifier.size(17.dp), tint = LockGreen.GOLD)
            }
        }
    }
}

/** Half its width, its point, and how light it is. */
private val LOCK_ARCHES = listOf(Triple(56f, 8f, .28f), Triple(40f, 26f, .5f), Triple(25f, 45f, .95f))

/** One line: its icon, its name, and what follows. The line above it begins after the icon. */
@Composable
private fun Line(@DrawableRes icon: Int, first: Boolean, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val line = pageTones().line
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).then(Inside), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.padding(end = 14.dp).width(24.dp).height(23.dp), tint = MaterialTheme.colorScheme.primary)
        Row(
            Modifier.weight(1f).fillMaxHeight().heightIn(min = 51.dp).drawBehind { if (!first) drawRect(line, size = Size(size.width, 1.dp.toPx())) },
            verticalAlignment = Alignment.CenterVertically, content = content,
        )
    }
}

@Composable
private fun name() = MaterialTheme.typography.rowName.snug().copy(fontWeight = FontWeight.Medium)

@Composable
private fun SettingRow(@DrawableRes icon: Int, name: String, value: String? = null, first: Boolean = false, onClick: () -> Unit) =
    Line(icon, first, Modifier.clickable(role = Role.Button, onClick = onClick)) {
        NameAndValue(name, value, Modifier.weight(1f).padding(vertical = 8.dp))
        Icon(painterResource(R.drawable.ic_line_chevron), null, Modifier.padding(start = 3.dp).size(18.dp), tint = pageTones().arrow)
    }

/** The value at the end of the line, or below the name when it needs more than half of it or the letters are large. */
@Composable
private fun NameAndValue(name: String, value: String?, modifier: Modifier) {
    val large = LocalDensity.current.fontScale > 1.3f
    Layout({
        Text(name, style = name())
        if (value != null) Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp).snug(), color = pageTones().value)
    }, modifier) { parts, room ->
        val wide = room.maxWidth
        val between = 10.dp.roundToPx()
        val free = room.copy(minWidth = 0, minHeight = 0)
        val beside = parts.size < 2 || !large && parts[1].maxIntrinsicWidth(Constraints.Infinity).let { it <= wide / 2 && it + between + parts[0].maxIntrinsicWidth(Constraints.Infinity) <= wide }
        val placed = parts.map { it.measure(free) }
        val high = if (beside) placed.maxOf { it.height } else placed.sumOf { it.height }
        layout(wide, maxOf(high, room.minHeight)) {
            placed[0].placeRelative(0, if (beside) (high - placed[0].height) / 2 else 0)
            placed.getOrNull(1)?.let { if (beside) it.placeRelative(wide - it.width, (high - it.height) / 2) else it.placeRelative(0, placed[0].height) }
        }
    }
}

/** A line with a switch. A touch anywhere changes it, unless the words have more to say: then [onOpen] is theirs. */
@Composable
private fun SwitchRow(@DrawableRes icon: Int, name: String, on: Boolean, first: Boolean = false, onOpen: (() -> Unit)? = null, onChange: (Boolean) -> Unit) {
    if (onOpen == null) return Line(icon, first, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) {
        Text(name, Modifier.weight(1f).padding(vertical = 8.dp), style = name())
        SmallSwitch(on)
    }
    Box {
        Line(icon, first, Modifier.clickable(role = Role.Button, onClick = onOpen)) { Text(name, Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp, end = 60.dp), style = name()) }
        Box(
            Modifier.matchParentSize().wrapContentWidth(Alignment.End).width(74.dp).toggleable(on, role = Role.Switch, onValueChange = onChange).semantics { contentDescription = name }.padding(end = 14.dp),
            Alignment.CenterEnd,
        ) { SmallSwitch(on) }
    }
}

/** The switch as drawn, 46 x 28 dp. The line around it is what is touched and read aloud. */
@Composable
internal fun SmallSwitch(on: Boolean) {
    val c = MaterialTheme.colorScheme
    val way by animateFloatAsState(if (on) 1f else 0f, label = "switch")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.padding(start = 12.dp).size(46.dp, 28.dp)) {
        val round = CornerRadius(size.height / 2)
        val at = 14.dp.toPx() + 18.dp.toPx() * way
        if (on) drawRoundRect(c.primary, cornerRadius = round)
        else drawRoundRect(c.outline, Offset(1.dp.toPx(), 1.dp.toPx()), Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()), round, Stroke(2.dp.toPx()))
        drawCircle(if (on) c.onPrimary else c.outline, (8 + 3 * way).dp.toPx(), Offset(if (rtl) size.width - at else at, center.y))
    }
}

/** The three themes beside each other, or below each other where a word would not fit. One touch changes it. */
@Composable
private fun Themes(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val heading = stringResource(R.string.settings_theme)
    val fields = listOf(
        Triple(ThemeMode.LIGHT, R.drawable.ic_line_sun, R.string.theme_light), Triple(ThemeMode.DARK, R.drawable.ic_moon, R.string.theme_dark),
        Triple(ThemeMode.SYSTEM, R.drawable.ic_line_phone, R.string.theme_system),
    )
    val c = MaterialTheme.colorScheme
    val tones = pageTones()
    Layout(
        {
            fields.forEach { (mode, icon, word) ->
                val on = mode == selected
                val ink = if (on) c.onPrimary else tones.value
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) c.primary else Color.Transparent).selectable(on, role = Role.RadioButton) { onSelect(mode) }.padding(horizontal = 4.dp),
                    Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
                ) {
                    Icon(painterResource(icon), null, Modifier.size(18.dp), tint = ink)
                    Text(stringResource(word), style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = ink)
                }
            }
        },
        Modifier.padding(horizontal = 10.dp).padding(top = 8.dp).fillMaxWidth().background(tones.field, RoundedCornerShape(23.dp)).selectableGroup().semantics { contentDescription = heading }.padding(3.dp),
    ) { parts, room ->
        val shares = listOf(1f, 1f, 1.35f)
        val wide = shares.map { (room.maxWidth * it / shares.sum()).toInt() }
        val beside = parts.withIndex().all { (i, m) -> m.maxIntrinsicWidth(Constraints.Infinity) <= wide[i] }
        val least = (if (beside) 40.dp else 48.dp).roundToPx()
        val high = maxOf(least, parts.maxOf { it.maxIntrinsicHeight(if (beside) wide[2] else room.maxWidth) })
        val placed = parts.mapIndexed { i, m -> m.measure(Constraints.fixed(if (beside) wide[i] else room.maxWidth, high)) }
        layout(room.maxWidth, if (beside) high else high * 3) {
            var at = 0
            placed.forEach { if (beside) { it.placeRelative(at, 0); at += it.width } else { it.placeRelative(0, at); at += high } }
        }
    }
}

/** Telling friends, the pages at the end and the website: fields, or lines of a card when the letters are large. */
@Composable
private fun Ends(onShare: () -> Unit, onBackup: () -> Unit, onWebsite: () -> Unit, onAbout: () -> Unit) {
    val fields = listOf(
        Triple(R.drawable.ic_line_backup, R.string.settings_backup, onBackup), Triple(R.drawable.ic_line_browser, R.string.settings_website, onWebsite),
        Triple(R.drawable.ic_line_info, R.string.settings_app, onAbout),
    )
    if (LocalDensity.current.fontScale > 1.3f) return Card {
        SettingRow(R.drawable.ic_line_share, stringResource(R.string.share_friends), first = true, onClick = onShare)
        fields.forEach { (icon, name, open) -> SettingRow(icon, stringResource(name), onClick = open) }
    }
    ShareField(onShare)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(9.dp)) { fields.forEach { (icon, name, open) -> End(icon, stringResource(name), Modifier.weight(1f), open) } }
}

@Composable
private fun End(@DrawableRes icon: Int, name: String, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(pageTones().card).clickable(role = Role.Button, onClick = onClick).heightIn(min = 78.dp).padding(horizontal = 4.dp, vertical = 8.dp),
    Arrangement.spacedBy(5.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
) {
    Icon(painterResource(icon), null, Modifier.size(23.dp), tint = MaterialTheme.colorScheme.primary)
    Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium).snug(), textAlign = TextAlign.Center)
}

/** What is read from the internet, who sees what, when it was read last, and a way to read it now. */
@Composable
private fun NewsSheet(app: DuljahApp, updates: UpdateState, onDismiss: () -> Unit) = DetailSheet(onDismiss) {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    val last = updates.checkedAt?.let { stringResource(R.string.updates_last, localDate(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate())) } ?: stringResource(R.string.updates_never)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        SheetTitle(stringResource(R.string.updates_on), stringResource(R.string.updates_text))
        Text(
            if (checking) stringResource(R.string.updates_checking) else if (updates.failed) stringResource(R.string.updates_failed) + " " + last else last,
            Modifier.padding(horizontal = Space.inside).padding(top = 8.dp, bottom = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium.snug(),
        )
        MainButton(
            stringResource(R.string.updates_now), { checking = true; scope.launch { try { app.refreshUpdates(true) } finally { checking = false } } },
            Modifier.padding(horizontal = Space.inside).fillMaxWidth(), enabled = !checking,
        )
    }
}
