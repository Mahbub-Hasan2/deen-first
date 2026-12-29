// SPDX-License-Identifier: GPL-3.0-or-later
// Deen Focus once it is set up: what is true now, the rules in the user's words, and how strict they are (design/SPEC.md, section 7).
package com.duljah.app.ui.lock

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.Change
import com.duljah.app.data.LockPrefs
import com.duljah.app.domain.FocusState
import com.duljah.app.domain.LineStop
import com.duljah.app.domain.LockMode
import com.duljah.app.domain.LockRules
import com.duljah.app.domain.LockSettings
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.LoosenDelay
import com.duljah.app.domain.line
import com.duljah.app.domain.mayHoldLater
import com.duljah.app.domain.share
import com.duljah.app.ui.ChoiceRow
import com.duljah.app.ui.NumberDialog
import com.duljah.app.ui.ValueRow
import com.duljah.app.ui.components.Chevron
import com.duljah.app.ui.components.DeepPanel
import com.duljah.app.ui.components.DetailSheet
import com.duljah.app.ui.components.FocusDoor
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.LineItem
import com.duljah.app.ui.components.Note
import com.duljah.app.ui.components.OnOff
import com.duljah.app.ui.components.PageCard
import com.duljah.app.ui.components.RowLine
import com.duljah.app.ui.components.outset
import com.duljah.app.ui.components.starPattern
import com.duljah.app.ui.lock.Way
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.screens.CardScreen
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import kotlinx.coroutines.delay

/** Where the rows of the page lead. */
internal class HomeLinks(
    val goals: () -> Unit, val apps: () -> Unit, val rules: () -> Unit, val access: () -> Unit, val place: (GoalPlace) -> Unit, val preview: () -> Unit,
)

@Composable
internal fun HomePage(
    s: LockSettings, state: FocusState?, status: LockStatus?, first: List<FirstGoal>, part: NextPart?, names: List<String>, chosen: List<AppRow>,
    change: (Change) -> Unit, onBack: () -> Unit, links: HomeLinks, pending: @Composable () -> Unit,
) {
    var how by rememberSaveable { mutableStateOf(false) }
    var strict by rememberSaveable { mutableStateOf(false) }
    CardScreen(stringResource(R.string.focus_name), onBack, actions = { IconAction(R.drawable.ic_info, stringResource(R.string.focus_how), { how = true }) }) {
        Column {
            PageCard(Modifier.padding(bottom = 10.dp)) { Box(Modifier.padding(horizontal = Space.inside)) { MainSwitch(s.enabled) { change(Change.lock(it)) } } }
            if (state != null) FocusHero(s, state, status, first, part, chosen, links)
            Box(Modifier.padding(top = 12.dp)) { pending() }
            Heading(R.string.focus_rules, 8.dp)
            PageCard {
                LineItem(stringResource(R.string.focus_first), text = names.takeIf { it.isNotEmpty() }?.let { few(it) } ?: stringResource(R.string.focus_choose_goal), icon = R.drawable.ic_amal, onClick = links.goals) { Onward() }
                RowLine()
                LineItem(stringResource(R.string.focus_waits), text = few(chosen.map { it.label }), icon = R.drawable.ic_lock, onClick = links.apps) {
                    AppStack(chosen, 32.dp, Color.Transparent, Modifier.padding(end = 12.dp))
                    Onward()
                }
                RowLine()
                LineItem(stringResource(R.string.focus_strict), text = modeLine(s.mode), icon = R.drawable.ic_shield, onClick = { strict = true }) { Onward() }
            }
            Heading(R.string.focus_more, 18.dp)
            Tiles(s, links.rules)
            PlainButton(stringResource(R.string.focus_preview), links.preview, Modifier.padding(top = 14.dp).fillMaxWidth())
            PhoneNote(R.string.focus_phone_open, Modifier.padding(top = 4.dp).padding(horizontal = 16.dp))
            PageCard(Modifier.padding(top = 16.dp)) {
                LineItem(stringResource(R.string.focus_allow), text = stringResource(R.string.focus_allow_more), icon = R.drawable.ic_settings, onClick = links.access) { Onward() }
            }
        }
    }
    if (how) HowSheet { how = false }
    if (strict) ModeSheet(s, change) { strict = false }
}

@Composable
internal fun MainSwitch(on: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(stringResource(if (on) R.string.focus_is_on else R.string.focus_is_off), Modifier.weight(1f), style = MaterialTheme.typography.section)
    OnOff(on, null)
}

@Composable
private fun Onward() = Chevron()

@Composable
private fun Heading(@StringRes text: Int, above: Dp) =
    Text(stringResource(text), Modifier.padding(start = 16.dp, end = 16.dp, top = above).heightIn(min = 40.dp).wrapContentHeight().semantics { heading() }, style = MaterialTheme.typography.section)

/** What is true at this moment, the goals on one line up to the door, and the next step. */
@Composable
private fun FocusHero(s: LockSettings, state: FocusState, status: LockStatus?, first: List<FirstGoal>, part: NextPart?, chosen: List<AppRow>, links: HomeLinks) = DeepPanel {
    val open = first.filter { !it.done }
    val next = open.firstOrNull()
    Column(Modifier.starPattern(Palette.Mint.copy(alpha = 0.22f)).padding(20.dp)) {
        Text(focusHeadline(state, s, open, part != null), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.snug(), color = Color.White)
        focusLines(state, s, first, part).forEach { Text(it, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium.snug(20.25.sp), color = Palette.OnDeep) }
        if (status != null && status.items.isNotEmpty() && (state == FocusState.OPEN || state == FocusState.DONE)) {
            GoalWay(status, first, state == FocusState.DONE, s.mayHoldLater, chosen, Modifier.padding(top = 22.dp))
        }
        when {
            state == FocusState.NO_GOALS -> MintButton(stringResource(R.string.focus_choose_goal), links.goals, Modifier.padding(top = 20.dp))
            state == FocusState.OPEN && next != null -> MintButton(
                when (next.place.kind) {
                    PlaceKind.READ -> stringResource(R.string.focus_go_read, next.name, next.left)
                    PlaceKind.COUNT -> stringResource(R.string.focus_go_count, next.name, next.left)
                    PlaceKind.TODAY -> stringResource(R.string.gate_open_amal)
                },
                { links.place(next.place) }, Modifier.padding(top = 20.dp),
            )
        }
    }
}

/** The headline, which never says more than is so. */
@Composable
internal fun focusHeadline(state: FocusState, s: LockSettings, open: List<FirstGoal>, more: Boolean = false): String = when (state) {
    FocusState.OFF -> stringResource(R.string.focus_off_state)
    FocusState.NO_APPS, FocusState.NO_ACCESS -> stringResource(R.string.focus_no_access_title)
    FocusState.NO_GOALS -> stringResource(R.string.focus_on)
    FocusState.DONE -> stringResource(if (s.mayHoldLater) { if (more) R.string.gate_done_part else R.string.focus_done } else R.string.focus_apps_open)
    FocusState.OPEN -> if (open.size == 1) stringResource(R.string.focus_then_open, open.first().name) else stringResource(R.string.focus_more_goals, localNumber(open.size))
}

@Composable
private fun focusLines(state: FocusState, s: LockSettings, first: List<FirstGoal>, part: NextPart?): List<String> = when (state) {
    FocusState.OFF -> listOf(stringResource(R.string.focus_off_state_text))
    FocusState.NO_APPS -> listOf(stringResource(R.string.focus_no_apps))
    FocusState.NO_ACCESS -> listOf(stringResource(R.string.focus_no_access))
    FocusState.NO_GOALS -> listOfNotNull(stringResource(R.string.focus_no_goals), stringResource(R.string.focus_open_rules).takeIf { s.mayHoldLater })
    FocusState.DONE -> listOfNotNull(if (part != null) stringResource(if (s.mayHoldLater) R.string.part_next else R.string.focus_open_part, part.prayer, part.time) else stringResource(R.string.focus_open), stringResource(R.string.focus_open_rules).takeIf { s.mayHoldLater })
    FocusState.OPEN -> listOfNotNull(
        stringResource(R.string.focus_count, localNumber(first.count { it.done }), localNumber(first.size)), stringResource(R.string.focus_open_rules).takeIf { s.mayHoldLater },
    )
}

/** The goals on a line, then the door, then the apps behind it. The words around it say the same, so that it is not read aloud. */
@Composable
private fun GoalWay(status: LockStatus, first: List<FirstGoal>, done: Boolean, later: Boolean, chosen: List<AppRow>, modifier: Modifier) {
    val stops = status.line()
    // Three goals are drawn a little smaller, so that the way between them stays visible on a narrow phone.
    val size = if (stops.size > 2) 44.dp else 54.dp
    Row(modifier.fillMaxWidth().clearAndSetSemantics { }, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
        stops.forEach { stop ->
            val ready = when (stop) {
                is LineStop.One -> stop.item.progress.complete
                is LineStop.Done -> true
                is LineStop.More -> false
            }
            Disc(ready, (stop as? LineStop.One)?.item?.progress?.fraction ?: 0f, size) {
                when (stop) {
                    is LineStop.One -> Icon(painterResource(if (ready) R.drawable.ic_check else first.firstOrNull { it.item == stop.item }?.icon ?: R.drawable.ic_amal), null, Modifier.size(if (ready) 28.dp else 23.dp), tint = if (ready) Palette.OnMint else Color.White)
                    is LineStop.Done -> Count(localNumber(stop.count), Palette.OnMint)
                    is LineStop.More -> Count("+" + localNumber(stop.count), Color.White)
                }
            }
            Way(ready)
        }
        FocusDoor(status.share, Modifier.size(60.dp, 80.dp), line = 3.dp)
        // While a time or a limit may hold them, the picture says neither "open" nor "locked".
        Way(done && !later)
        AppStack(chosen, 41.dp, Palette.Emerald, held = !done, most = if (stops.size > 2) 1 else 2)
    }
}

@Composable
private fun Count(text: String, color: Color) = Text(text, style = MaterialTheme.typography.section.snug(), color = color, maxLines = 1)

@Composable
private fun Disc(done: Boolean, share: Float, size: Dp, content: @Composable () -> Unit) = Box(
    Modifier.size(size).drawBehind {
        if (done) return@drawBehind drawCircle(Palette.Mint)
        val line = 4.dp.toPx()
        val at = Offset(line / 2, line / 2)
        val room = Size(this.size.width - line, this.size.height - line)
        drawArc(Palette.Track, 0f, 360f, false, at, room, style = Stroke(line))
        if (share > 0f) drawArc(Palette.Mint, -90f, 360f * share.coerceAtMost(1f), false, at, room, style = Stroke(line, cap = StrokeCap.Round))
    },
    Alignment.Center,
) { content() }

/** The rules beside the goals, each with what it is set to. */
@Composable
private fun Tiles(s: LockSettings, onOpen: () -> Unit) {
    val off = stringResource(R.string.state_off)
    val limits = s.limits.count { it.key in s.packages }
    val all = listOf(
        Triple(R.drawable.ic_salah, R.string.prayer_focus, if (s.prayerFocus > 0) stringResource(R.string.minutes_value, localNumber(s.prayerFocus)) else off),
        Triple(R.drawable.ic_clock, R.string.focus_title, if (s.focus.isEmpty()) off else s.focus.singleOrNull()?.let { focusTimes(it) } ?: stringResource(R.string.focus_times_count, localNumber(s.focus.size))),
        Triple(R.drawable.ic_pause, R.string.pause_first, if (s.pauseFirst) stringResource(R.string.state_on) else off),
        Triple(R.drawable.ic_progress_fill, R.string.limit_title, if (limits > 0) stringResource(R.string.focus_apps_count, localNumber(limits)) else off),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        all.chunked(if (LocalDensity.current.fontScale > 1.5f) 1 else 2).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                row.forEach { (icon, name, value) ->
                    val c = MaterialTheme.colorScheme
                    Column(
                        Modifier.weight(1f).fillMaxHeight().heightIn(min = 92.dp).background(c.surfaceContainerLow, MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button, onClick = onOpen).padding(14.dp),
                        Arrangement.SpaceBetween,
                    ) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Icon(painterResource(icon), null, Modifier.size(25.dp), tint = c.primary)
                            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = c.primary, textAlign = TextAlign.End)
                        }
                        Text(stringResource(name), style = MaterialTheme.typography.rowName.snug())
                    }
                }
            }
        }
    }
}

@Composable
internal fun HowSheet(onDismiss: () -> Unit) = DetailSheet(onDismiss) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.edge).padding(bottom = 24.dp), Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.focus_how), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.snug())
        FocusPicture()
        listOf(R.string.focus_how_1, R.string.focus_how_2, R.string.focus_how_3, R.string.focus_how_4).forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun modeLine(mode: LockMode): String = when (mode) {
    LockMode.GENTLE -> stringResource(R.string.mode_gentle_line)
    LockMode.BALANCED -> stringResource(R.string.mode_balanced_line, localNumber(LockRules.BALANCED_OPENS))
    LockMode.STRICT -> stringResource(R.string.mode_strict_line)
}

/** How strict the lock is, in words. A softer answer may wait; the page behind shows what waits. */
@Composable
internal fun ModeSheet(s: LockSettings, change: (Change) -> Unit, onDismiss: () -> Unit) {
    var counting by remember { mutableStateOf<Boolean?>(null) } // true: how often, false: how long
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val delays = listOf(
        LoosenDelay.TEN_MINUTES to R.string.delay_ten_minutes, LoosenDelay.ONE_HOUR to R.string.delay_one_hour,
        LoosenDelay.SIX_HOURS to R.string.delay_six_hours, LoosenDelay.MIDNIGHT to R.string.delay_midnight,
    )
    DetailSheet(onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.edge).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.lock_mode), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp).snug())
            Text(stringResource(R.string.lock_mode_text), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(21.6.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.selectableGroup()) {
                ModeRow(1, R.string.mode_gentle, stringResource(R.string.mode_gentle_text), s.mode == LockMode.GENTLE) { change(Change.mode(LockMode.GENTLE)) }
                ModeRow(2, R.string.mode_balanced, stringResource(R.string.mode_balanced_text, localNumber(LockRules.BALANCED_OPENS)), s.mode == LockMode.BALANCED) { change(Change.mode(LockMode.BALANCED)) }
                ModeRow(3, R.string.mode_strict, stringResource(R.string.mode_strict_text), s.mode == LockMode.STRICT) { change(Change.mode(LockMode.STRICT)) }
            }
            // The gentle mode has neither: there an app can always be opened, and a softer rule applies at once.
            if (s.mode != LockMode.GENTLE) Column(Modifier.padding(top = 14.dp).outset(Space.inside)) {
                FoldRow(R.string.gate_emergency, R.string.emergency_text, stringResource(R.string.emergency_value, localNumber(s.emergencyCount), localNumber(s.emergencyMinutes)), open == 0) { open = if (open == 0) null else 0 }
                if (open == 0) {
                    ValueRow(stringResource(R.string.emergency_count), localNumber(s.emergencyCount)) { counting = true }
                    ValueRow(stringResource(R.string.emergency_minutes), localNumber(s.emergencyMinutes)) { counting = false }
                }
                RowLine()
                val delay = stringResource(delays.first { it.first == s.delay }.second)
                FoldRow(R.string.delay_title, R.string.delay_short, if (s.delay == LoosenDelay.MIDNIGHT) delay else stringResource(R.string.delay_after, delay), open == 1) { open = if (open == 1) null else 1 }
                if (open == 1) {
                    Note(stringResource(R.string.delay_text))
                    Column(Modifier.selectableGroup()) { delays.forEach { (d, name) -> ChoiceRow(stringResource(name), s.delay == d) { change(Change.delay(d)) } } }
                }
            }
            WideButton(stringResource(R.string.focus_ok), onDismiss, Modifier.padding(top = 14.dp))
        }
    }
    when (counting) {
        true -> NumberDialog(stringResource(R.string.emergency_count), null, s.emergencyCount, LockPrefs.EMERGENCY_COUNTS, onDismiss = { counting = null }) { change(Change.emergencyCount(it!!)); counting = null }
        false -> NumberDialog(stringResource(R.string.emergency_minutes), null, s.emergencyMinutes, LockPrefs.EMERGENCY_MINUTES, onDismiss = { counting = null }) { change(Change.emergencyMinutes(it!!)); counting = null }
        null -> Unit
    }
}

@Composable
private fun ModeRow(strength: Int, @StringRes name: Int, text: String, chosen: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().framed(chosen).selectable(chosen, role = Role.RadioButton, onClick = onClick).heightIn(min = 78.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..3) Box(Modifier.size(9.dp, 26.dp).background(if (i <= strength) c.primary else c.surfaceContainerHighest, CircleShape))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(name), style = MaterialTheme.typography.titleMedium.snug(), fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodyMedium.snug(20.25.sp), color = c.onSurfaceVariant)
        }
        RoundMark(chosen)
    }
}

/** A row that opens its answers below itself. */
@Composable
private fun FoldRow(@StringRes title: Int, @StringRes text: Int, value: String, open: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(if (open) R.string.more_less else R.string.focus_how_show), onClick = onClick)
            .heightIn(min = 64.dp).padding(horizontal = Space.inside, vertical = 10.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.rowName.snug())
            Text(stringResource(text), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
        }
        Text(value, Modifier.widthIn(max = 160.dp), style = MaterialTheme.typography.bodyMedium.snug(), fontWeight = FontWeight.SemiBold, color = c.primary, textAlign = TextAlign.End)
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(20.dp).rotate(if (!open) 0f else if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f), tint = c.onSurfaceVariant)
    }
}
