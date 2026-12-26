// SPDX-License-Identifier: GPL-3.0-or-later
// Deen Focus for the first time (design/SPEC.md, section 7): what it is, three steps, and that it is ready. The steps also change what was chosen.
package app.deenfirst.ui.lock

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.ActivePlan
import app.deenfirst.data.Change
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.data.db.AmalKind
import app.deenfirst.domain.FocusStep
import app.deenfirst.domain.FocusSteps
import app.deenfirst.domain.GoalUnit
import app.deenfirst.domain.LockGoal
import app.deenfirst.domain.LockSettings
import app.deenfirst.domain.LockStatus
import app.deenfirst.domain.QuranGoal
import app.deenfirst.domain.mayHoldLater
import app.deenfirst.lock.LockAccess
import app.deenfirst.lock.LockController
import app.deenfirst.ui.components.FocusDoor
import app.deenfirst.ui.components.IconAction
import app.deenfirst.ui.components.IconMark
import app.deenfirst.ui.components.LineItem
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.RowLine
import app.deenfirst.ui.components.SideButton
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.rememberOnResume
import app.deenfirst.ui.screens.openSettings
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.deepGround
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.rememberToday
import app.deenfirst.ui.today.unitText

@Composable
internal fun IntroPage(onBack: () -> Unit, onStart: () -> Unit, onPreview: () -> Unit, pending: @Composable () -> Unit) = FootPage(
    stringResource(R.string.focus_name), null, onBack,
    foot = {
        WideButton(stringResource(R.string.focus_begin, localNumber(3)), onStart)
        PlainButton(stringResource(R.string.focus_preview_first), onPreview, Modifier.fillMaxWidth())
    },
) {
    Asked(stringResource(R.string.focus_intro_title), stringResource(R.string.focus_intro_text), Modifier.padding(top = 4.dp, bottom = 16.dp), large = true)
    FocusPicture()
    pending()
    Spacer(Modifier.height(10.dp))
    listOf(
        Triple(R.drawable.ic_check, R.string.focus_yours, R.string.focus_yours_text),
        Triple(R.drawable.ic_phone, R.string.focus_urgent, R.string.focus_urgent_text),
        Triple(R.drawable.ic_shield, R.string.focus_private, R.string.focus_private_text),
    ).forEach { (icon, title, text) ->
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            IconMark(icon)
            Column {
                Text(stringResource(title), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.SemiBold)
                Text(stringResource(text), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The goals the user has put before the apps, as they are set and not only as they stand today. */
internal class GoalChoices(val goal: QuranGoal, val quranFirst: Boolean, val plan: ActivePlan?, val amal: List<AmalEntity>) {
    val any: Boolean get() = quranFirst || plan?.plan?.serious == true || amal.any { it.lockTarget }
}

/** Null while they are being read. */
@Composable
internal fun rememberGoalChoices(app: DeenFirstApp): GoalChoices? {
    val day = rememberToday()
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(null)
    val first by app.goals.quranGoalIsLockTarget.collectAsStateWithLifecycle(null)
    val plan by remember(day) { app.lockStatus.activePlan(day) }.collectAsStateWithLifecycle(null)
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(null)
    return goal?.let { g -> first?.let { f -> amal?.let { GoalChoices(g, f, plan, it) } } }
}

@Composable
internal fun namesOf(c: GoalChoices): List<String> = listOfNotNull(
    if (c.quranFirst) stringResource(R.string.today_quran_title) else null, if (c.plan?.plan?.serious == true) stringResource(R.string.khatm_title) else null,
) + c.amal.filter { it.lockTarget }.map { it.name }

/** The goals that come before the apps. Each is the same setting as in its own form. */
@Composable
internal fun GoalsPage(c: GoalChoices, status: LockStatus?, step: Int?, change: (Change) -> Unit, onBack: () -> Unit, onAmal: () -> Unit, onNext: () -> Unit) {
    val names = namesOf(c)
    FootPage(
        stringResource(R.string.focus_first), step, onBack,
        foot = {
            Text(
                if (names.isEmpty()) AnnotatedString(stringResource(R.string.focus_choose_goal)) else strong(stringResource(R.string.focus_goals_then, joined(names)), names),
                Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
            WideButton(stringResource(if (step == null) R.string.focus_ok else R.string.focus_next_step), onNext, enabled = step == null || names.isNotEmpty())
        },
    ) {
        Asked(stringResource(R.string.focus_goals_ask), stringResource(R.string.focus_goals_ask_text), Modifier.padding(top = 10.dp, bottom = 8.dp))
        // Of this goal and a serious plan in the same unit the lock asks only for the larger one.
        val covered = c.quranFirst && c.plan?.plan?.serious == true && status?.items?.count { it.goal == LockGoal.QURAN || it.goal == LockGoal.KHATM } == 1
        val amount = if (c.goal.unit == GoalUnit.JUZ) stringResource(R.string.quran_tab_juz) else unitText(c.goal.unit)
        PickRow(
            stringResource(R.string.today_quran_title),
            stringResource(R.string.settings_goal_value, localNumber(c.goal.amount), amount) + if (covered) "\n" + stringResource(R.string.focus_goals_covered) else "",
            R.drawable.ic_quran, c.quranFirst,
        ) { change(Change.quranGoal(c.goal, it)) }
        c.amal.forEach { a ->
            val counted = a.kind == AmalKind.COUNTER
            PickRow(
                a.name, if (counted) stringResource(R.string.amal_per_day, localNumber(a.dailyTarget)) else stringResource(R.string.amal_once),
                if (counted) R.drawable.ic_beads else R.drawable.ic_amal, a.lockTarget,
            ) { change(Change.amal(a.copy(lockTarget = it))) }
        }
        c.plan?.let {
            LineItem(
                stringResource(R.string.khatm_title), Modifier.padding(top = 10.dp).outset(Space.inside), text = stringResource(R.string.focus_goals_plan),
                value = stringResource(if (it.plan.serious) R.string.plan_serious else R.string.plan_normal),
            )
        }
        PlainButton(stringResource(R.string.focus_goals_amal), onAmal, Modifier.padding(top = 8.dp).fillMaxWidth(), R.drawable.ic_add)
        Row(Modifier.padding(top = 8.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.focus_goals_tip), style = MaterialTheme.typography.bodyMedium.snug(20.25.sp))
        }
    }
}

/** [names] stand out in the sentence they are part of. */
private fun strong(text: String, names: List<String>): AnnotatedString = buildAnnotatedString {
    append(text)
    var from = 0
    names.forEach { name ->
        val at = text.indexOf(name, from)
        if (at >= 0) { addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), at, at + name.length); from = at + name.length }
    }
}

@Composable
internal fun AppsPage(apps: List<AppRow>?, s: LockSettings, step: Int?, change: (Change) -> Unit, onBack: () -> Unit, onNext: () -> Unit) {
    var asking by remember { mutableStateOf<AppRow?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    fun toggle(a: AppRow, on: Boolean) { if (on && a.messaging) asking = a else change(Change.app(a.packageName, on)) }
    val chosen = apps.orEmpty().filter { it.packageName in s.packages }
    val background = MaterialTheme.colorScheme.background
    FootPage(
        stringResource(R.string.focus_waits), step, onBack,
        foot = {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                if (chosen.isNotEmpty()) AppStack(chosen, 38.dp, background)
                Text(
                    if (s.packages.isEmpty()) stringResource(R.string.focus_choose_app) else stringResource(R.string.focus_chosen, localNumber(s.packages.size)),
                    Modifier.weight(1f), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.SemiBold,
                )
                MainButton(stringResource(if (step == null) R.string.focus_ok else R.string.focus_next_step), onNext, enabled = step == null || s.packages.isNotEmpty())
            }
            PhoneNote(R.string.focus_phone_open, Modifier.padding(top = 12.dp))
        },
    ) {
        Asked(stringResource(R.string.focus_apps_ask), stringResource(R.string.focus_apps_ask_text), Modifier.padding(top = 10.dp))
        SearchBox(query, { query = it }, Modifier.padding(top = 14.dp, bottom = 12.dp))
        if (apps == null) { CircularProgressIndicator(Modifier.padding(Space.inside).align(Alignment.CenterHorizontally)); return@FootPage }
        val found = apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
        AppTiles(found.filter { !it.messaging }, s, ::toggle)
        val messaging = found.filter { it.messaging }
        if (messaging.isNotEmpty()) {
            var open by rememberSaveable { mutableStateOf(messaging.any { it.packageName in s.packages }) }
            val shown = open || query.isNotBlank()
            Row(
                Modifier.padding(top = 10.dp).fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(if (shown) R.string.more_less else R.string.focus_how_show)) { open = !open }.heightIn(min = 64.dp).padding(vertical = 10.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
            ) {
                AppIcon(messaging.first().icon, 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.lock_messaging), style = MaterialTheme.typography.rowName.snug())
                    Text(stringResource(R.string.lock_messaging_text), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp).rotate(if (!shown) 0f else if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (shown) AppTiles(messaging, s, ::toggle)
        }
        if (found.isEmpty()) Text(stringResource(R.string.focus_apps_none), Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    asking?.let { a ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(a.label) },
            text = { Text(stringResource(R.string.lock_messaging_warning)) },
            confirmButton = { TextButton(onClick = { change(Change.app(a.packageName, true)); asking = null }) { Text(stringResource(R.string.lock_messaging_choose)) } },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SearchBox(query: String, onChange: (String) -> Unit, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val hint = stringResource(R.string.focus_apps_search)
    BasicTextField(
        query, onChange, modifier.fillMaxWidth().semantics { contentDescription = hint }, singleLine = true,
        textStyle = MaterialTheme.typography.rowName.copy(color = c.onSurface), cursorBrush = SolidColor(c.primary),
    ) { field ->
        Row(Modifier.heightIn(min = 50.dp).background(c.surfaceContainerLow, CircleShape).padding(start = 18.dp, end = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(22.dp), tint = c.primary)
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(hint, Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.rowName, fontWeight = FontWeight.Normal, color = c.onSurfaceVariant)
                field()
            }
            if (query.isNotEmpty()) IconAction(R.drawable.ic_close, stringResource(R.string.close), { onChange("") }, tint = c.onSurfaceVariant)
        }
    }
}

@Composable
private fun AppTiles(apps: List<AppRow>, s: LockSettings, onToggle: (AppRow, Boolean) -> Unit) {
    val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        apps.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                row.forEach { a ->
                    val chosen = a.packageName in s.packages
                    Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 118.dp).framed(chosen).toggleable(chosen, role = Role.Checkbox) { onToggle(a, it) }) {
                        Column(Modifier.align(Alignment.Center).padding(horizontal = 8.dp, vertical = 12.dp), Arrangement.spacedBy(9.dp), Alignment.CenterHorizontally) {
                            Image(a.icon, null, Modifier.size(54.dp))
                            Text(a.label, style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center)
                        }
                        if (chosen) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp).background(c.primary, CircleShape), Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = c.onPrimary)
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Android's permissions, one after the other. The next one is asked for only when the one before is given. */
@Composable
internal fun AllowPage(access: LockAccess, step: Int?, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    var explaining by remember { mutableStateOf(false) }
    val hasReliable = remember { LockController.reliableModeExists(context) }
    FootPage(
        stringResource(R.string.focus_allow), step, onBack,
        foot = {
            if (access.works) WideButton(stringResource(if (step == null) R.string.focus_ok else R.string.focus_switch_on), onDone, Modifier.padding(bottom = 12.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.focus_allow_private), style = MaterialTheme.typography.bodySmall.snug(19.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    ) {
        val left = if (access.works) 0 else listOf(access.usage, access.overlay).count { !it }
        Asked(
            stringResource(if (left == 0) R.string.focus_allow_done else if (left == 1) R.string.focus_allow_one else R.string.focus_allow_two),
            stringResource(if (left == 0) R.string.lock_ready else R.string.focus_allow_text), Modifier.padding(top = 10.dp, bottom = 4.dp),
        )
        if (access.usage) Given(R.string.lock_usage)
        else if (!access.reliable) Ask(1, R.string.lock_usage, R.string.lock_usage_text) { context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        if (access.overlay) Given(R.string.lock_overlay)
        else if (!access.reliable) {
            if (access.usage) Ask(2, R.string.lock_overlay, R.string.lock_overlay_text) { context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) }
            else Later(2, R.string.lock_overlay)
        }
        Column(Modifier.padding(top = 16.dp).outset(Space.inside)) {
            if (hasReliable) {
                RowLine()
                AccessPart(stringResource(R.string.lock_reliable), stringResource(R.string.lock_reliable_text), access.reliable) { explaining = true }
            }
            RowLine()
            BatteryPart()
        }
    }
    if (explaining) ReliableExplanation({ explaining = false }) {
        explaining = false
        context.openSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }
}

@Composable
private fun Given(@StringRes title: Int) = Row(
    Modifier.padding(top = 12.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    DoneMark()
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.lock_allowed), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The number of a step, filled while it is the one to do. */
@Composable
private fun Number(n: Int, now: Boolean) = MaterialTheme.colorScheme.let { c ->
    Box(Modifier.size(32.dp).background(if (now) c.primary else c.surfaceContainerHighest, CircleShape), Alignment.Center) {
        Text(localNumber(n), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.Bold, color = if (now) c.onPrimary else c.onSurfaceVariant)
    }
}

@Composable
private fun Later(n: Int, @StringRes title: Int) = Row(Modifier.padding(top = 12.dp).fillMaxWidth().framed(false).padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Number(n, now = false)
    Text(stringResource(title), style = MaterialTheme.typography.rowName.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Ask(n: Int, @StringRes title: Int, @StringRes text: Int, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 12.dp).fillMaxWidth().border(2.dp, c.primary, RoundedCornerShape(24.dp)).padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Number(n, now = true)
            Text(stringResource(title), style = MaterialTheme.typography.section.snug())
        }
        Text(stringResource(text), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium.snug(20.25.sp))
        // A picture of what to look for, not a switch.
        Column(Modifier.padding(vertical = 14.dp).fillMaxWidth().background(c.background, RoundedCornerShape(18.dp)).border(1.dp, c.surfaceContainerHighest, RoundedCornerShape(18.dp))) {
            Text(stringResource(R.string.focus_allow_look), Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
            HorizontalDivider(color = c.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).clearAndSetSemantics { }, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(deepGround(), MaterialTheme.shapes.small), Alignment.Center) { FocusDoor(0.5f, Modifier.size(22.dp, 28.dp), line = 1.5.dp) }
                Text(stringResource(R.string.app_name), Modifier.weight(1f), style = MaterialTheme.typography.rowName.snug(), fontWeight = FontWeight.SemiBold)
                Box(Modifier.border(3.dp, Palette.Gold, CircleShape).padding(8.dp)) {
                    Box(Modifier.size(52.dp, 32.dp).background(c.primary, CircleShape).padding(5.dp), Alignment.CenterEnd) { Box(Modifier.size(22.dp).background(c.onPrimary, CircleShape)) }
                }
            }
        }
        WideButton(stringResource(R.string.open_settings), onOpen)
    }
}

/** What the user has set up, and nothing that is not so. */
@Composable
internal fun ReadyPage(s: LockSettings, c: GoalChoices, chosen: List<AppRow>, onTry: (AppRow) -> Unit, onClose: () -> Unit) = FootPage(
    null, null, null,
    foot = {
        chosen.firstOrNull()?.let { a -> WideButton(stringResource(R.string.focus_try, a.label), { onTry(a) }) }
        PlainButton(stringResource(R.string.focus_finished), onClose, Modifier.fillMaxWidth())
    },
) {
    FocusDoor(1f, Modifier.padding(top = 28.dp).size(164.dp, 212.dp).align(Alignment.CenterHorizontally), line = 4.5.dp, onDeep = false) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.padding(top = 10.dp).size(60.dp), tint = Palette.Emerald)
    }
    Asked(stringResource(R.string.focus_ready), stringResource(R.string.focus_ready_text), Modifier.padding(top = 24.dp, bottom = 18.dp), large = true, middle = true)
    val names = namesOf(c)
    if (names.isNotEmpty()) ReadyLine(R.string.focus_ready_first, joined(names)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val icons = listOfNotNull(R.drawable.ic_quran.takeIf { c.quranFirst }, R.drawable.ic_flag.takeIf { c.plan?.plan?.serious == true }) +
                c.amal.filter { it.lockTarget }.map { if (it.kind == AmalKind.COUNTER) R.drawable.ic_beads else R.drawable.ic_amal }
            icons.distinct().take(2).forEach { Icon(painterResource(it), null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary) }
        }
    }
    if (chosen.isNotEmpty()) ReadyLine(R.string.focus_ready_then, chosen.map { it.label }.let { if (it.size == 2) joined(it) else few(it) }) { AppStack(chosen, 34.dp, Color.Transparent) }
    if (names.isNotEmpty()) ReadyLine(R.string.focus_ready_done, stringResource(R.string.focus_ready_open)) { Icon(painterResource(R.drawable.ic_clock), null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary) }
    if (s.mayHoldLater) Text(stringResource(R.string.focus_open_rules), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ReadyLine(@StringRes title: Int, text: String, icon: @Composable () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Box(Modifier.width(76.dp), Alignment.Center) { icon() }
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.titleMedium.snug(), fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Switched on, but nothing can be held back yet: what is there and what is missing. */
@Composable
internal fun FixPage(
    s: LockSettings, c: GoalChoices, access: LockAccess, chosen: List<AppRow>, onBack: () -> Unit, onNext: (FocusStep) -> Unit, more: @Composable ColumnScope.() -> Unit,
) {
    val missing = FocusSteps.missing(c.any, s, access.works)
    val permissions = if (access.works) emptyList() else listOfNotNull(R.string.lock_usage.takeIf { !access.usage }, R.string.lock_overlay.takeIf { !access.overlay })
    FootPage(
        stringResource(R.string.focus_name), null, onBack,
        foot = {
            WideButton(stringResource(if (missing.size == 1) R.string.focus_last_step else R.string.focus_finish), { missing.firstOrNull()?.let(onNext) })
            PlainButton(stringResource(R.string.focus_later), onBack, Modifier.fillMaxWidth())
        },
    ) {
        FocusDoor(1f - missing.size / 3f, Modifier.padding(top = 20.dp).size(150.dp, 196.dp).align(Alignment.CenterHorizontally), line = 4.dp, onDeep = false) {
            Icon(painterResource(R.drawable.ic_lock), null, Modifier.padding(top = 24.dp).size(34.dp), tint = if (missing.size < 3) Palette.Emerald else MaterialTheme.colorScheme.primary)
        }
        Asked(
            stringResource(R.string.focus_not_yet),
            stringResource(if (s.packages.isEmpty()) R.string.focus_no_apps else if (permissions.size == 2) R.string.focus_no_access_two else R.string.focus_no_access),
            Modifier.padding(top = 24.dp, bottom = 22.dp), middle = true,
        )
        StepLine(stringResource(R.string.focus_step_goals), if (c.any) few(namesOf(c)) else stringResource(R.string.focus_choose_goal), FocusStep.GOALS !in missing)
        StepLine(stringResource(R.string.focus_step_apps), if (s.packages.isEmpty()) stringResource(R.string.focus_choose_app) else few(chosen.map { it.label }.ifEmpty { s.packages.toList() }), FocusStep.APPS !in missing)
        if (access.works) StepLine(stringResource(R.string.focus_allow), stringResource(R.string.lock_allowed), true)
        permissions.forEach { StepLine(stringResource(it), stringResource(if (missing.size == 1 && permissions.size == 1) R.string.focus_only_this else R.string.focus_still_missing), false) }
        more()
    }
}

@Composable
private fun StepLine(name: String, text: String, done: Boolean) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (done) DoneMark() else Box(Modifier.size(32.dp).border(3.dp, Palette.Missing, CircleShape))
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium.snug(), fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Shown in full before Android's accessibility settings, so that nobody turns it on without knowing what it does (PRD 4.8). */
@Composable
private fun ReliableExplanation(onDismiss: () -> Unit, onContinue: () -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.lock_reliable), style = MaterialTheme.typography.headlineMedium)
                listOf(R.string.reliable_what, R.string.reliable_sees, R.string.reliable_never_reads, R.string.reliable_never_sends, R.string.reliable_off)
                    .forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
                MainButton(stringResource(R.string.reliable_agree), onContinue, Modifier.fillMaxWidth())
                SideButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Some phones stop background work to save battery; the steps differ by maker. */
@Composable
private fun BatteryPart() {
    val context = LocalContext.current
    val unrestricted = rememberOnResume { context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName) }
    val guide = remember { batteryGuide(Build.MANUFACTURER) }
    AccessPart(stringResource(R.string.battery_title), stringResource(R.string.battery_text) + "\n" + stringResource(guide), unrestricted) {
        context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

@StringRes
internal fun batteryGuide(maker: String): Int = when (maker.lowercase(java.util.Locale.ROOT)) {
    "xiaomi", "redmi", "poco" -> R.string.battery_xiaomi
    "samsung" -> R.string.battery_samsung
    "oppo", "realme", "oneplus" -> R.string.battery_oppo
    "vivo", "iqoo" -> R.string.battery_vivo
    "huawei", "honor" -> R.string.battery_huawei
    else -> R.string.battery_other
}

/** A permission: what it is for, and whether it is given. */
@Composable
internal fun AccessPart(title: String, text: String, granted: Boolean, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.inside, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.rowName.snug())
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (granted) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.lock_allowed), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        } else SideButton(stringResource(R.string.open_settings), onOpen, Modifier.padding(top = 6.dp))
    }
}
