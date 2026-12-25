// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.deenfirst.R
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.tight

/** Things that belong together, on one surface, with their name above it. Rows inside bring their own padding. */
@Composable
fun Group(
    title: String? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title, Modifier.padding(start = 4.dp, bottom = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(shape = MaterialTheme.shapes.large, color = color) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), content = content)
        }
    }
}

/** A thin line between two rows of a group. */
@Composable
fun RowLine() = HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = MaterialTheme.colorScheme.outlineVariant)

/** Explaining text inside a group or a sheet. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Text(text, modifier.padding(horizontal = Space.inside, vertical = 6.dp), style = MaterialTheme.typography.bodyMedium, color = color)

/** The one way an icon stands before a name: same size, same shape, same sage ground, on every screen. */
@Composable
fun IconMark(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

/** One of several answers, chosen from a sheet within reach of the thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceSheet(title: String, choices: List<Pair<T, String>>, selected: T, onDismiss: () -> Unit, onSelect: (T) -> Unit) {
    ModalBottomSheet(onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup().padding(bottom = 16.dp)) {
            Text(title, Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            choices.forEach { (value, name) -> ChoiceRow(name, value == selected) { onDismiss(); onSelect(value) } }
        }
    }
}

/** One row: what it is, what it is set to, and where it leads. */
@Composable
fun LineItem(
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    @DrawableRes icon: Int? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        (if (onClick != null) modifier.clickable(role = Role.Button, onClick = onClick) else modifier)
            .fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Space.inside, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) IconMark(icon, Modifier.padding(end = 16.dp))
        Column(Modifier.weight(1f), tight()) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (text != null) Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (value != null) {
            Text(
                value, Modifier.padding(start = 12.dp).widthIn(max = 190.dp), textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            )
        }
        if (trailing != null) trailing()
        else if (onClick != null && value == null) {
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 8.dp).size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Something worth knowing now, with what can be done about it. */
@Composable
fun Notice(
    title: String?,
    text: String?,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    waiting: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = if (waiting) c.tertiaryContainer else c.secondaryContainer) {
        Row(Modifier.padding(horizontal = Space.inside, vertical = 16.dp)) {
            if (icon != null) Icon(painterResource(icon), null, Modifier.padding(end = 16.dp, top = 1.dp).size(24.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
                if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium)
                content()
            }
        }
    }
}

/** A page without anything yet: what belongs here and how to begin. */
@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int, action: @Composable () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action()
    }
}

private val ButtonPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)

/** The one main action of a screen or group. */
@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    Button(onClick, modifier.heightIn(min = 52.dp), enabled, contentPadding = ButtonPadding) { Text(text, textAlign = TextAlign.Center) }

/** An action beside or instead of the main one. */
@Composable
fun SideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    FilledTonalButton(onClick, modifier.heightIn(min = 52.dp), enabled, contentPadding = ButtonPadding) { Text(text, textAlign = TextAlign.Center) }

@Composable
fun IconAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, tint: Color = LocalContentColor.current) =
    IconButton(onClick, modifier.size(48.dp), enabled) { Icon(painterResource(icon), label, tint = if (enabled) tint else tint.copy(alpha = 0.38f)) }

@Composable
fun BackButton(onBack: () -> Unit) = IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack)

/** How much of something is done. The words beside it always say the same. */
@Composable
fun Bar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 8.dp, track: Color = MaterialTheme.colorScheme.surfaceContainerHighest, color: Color = MaterialTheme.colorScheme.primary) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(350), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f) },
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown).background(color, CircleShape))
    }
}

/** A form that comes up from below, within reach of the thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSheet(
    title: String,
    onDismiss: () -> Unit,
    canSave: Boolean,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = androidx.compose.foundation.shape.CornerSize(0.dp), bottomEnd = androidx.compose.foundation.shape.CornerSize(0.dp)),
    ) {
        Column {
            Text(title, Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) TextButton(onDelete) { Text(stringResource(R.string.delete)) }
                Spacer(Modifier.weight(1f))
                TextButton(onDismiss) { Text(stringResource(R.string.cancel)) }
                Button(onSave, Modifier.padding(start = 8.dp).heightIn(min = 48.dp), enabled = canSave) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

/** How much of a goal is done; a tick when it is. The words beside it always say the same. */
@Composable
fun Ring(fraction: Float, done: Boolean, modifier: Modifier = Modifier) {
    // The round ends of the line would close the ring just before the goal; a small gap says that something is left.
    val shown by animateFloatAsState(if (done) 1f else fraction.coerceIn(0f, 0.95f), tween(350), label = "ring")
    val c = MaterialTheme.colorScheme
    // A small spring at the moment a goal is reached, and only then.
    val full by animateFloatAsState(if (done) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 380f), label = "done")
    Box(
        modifier.size(40.dp).drawBehind {
            val line = 4.dp.toPx()
            if (done) drawCircle(c.primary, size.minDimension / 2 * full.coerceAtLeast(0.4f))
            else {
                val area = Size(size.width - line, size.height - line)
                val start = Offset(line / 2, line / 2)
                drawArc(c.outlineVariant, 0f, 360f, false, start, area, style = Stroke(line))
                if (shown > 0f) drawArc(c.primary, -90f, 360f * shown, false, start, area, style = Stroke(line, cap = StrokeCap.Round))
            }
        },
        contentAlignment = Alignment.Center,
    ) { if (done) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp), tint = c.onPrimary) }
}

/** A goal of today: how far it is, its name, and at most one thing to do. */
@Composable
fun GoalLine(
    title: String, text: String?, fraction: Float, done: Boolean, modifier: Modifier = Modifier,
    note: String? = null, lock: Boolean = false, action: @Composable () -> Unit = {},
) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = Space.inside, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Ring(fraction, done)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp), tight()) {
            NameWithLock(title, lock)
            if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium, color = quiet)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = quiet)
        }
        action()
    }
}

/** A small lock beside a name says that this goal opens the chosen apps. */
@Composable
fun NameWithLock(name: String, lock: Boolean) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium)
    if (lock) {
        Icon(
            painterResource(R.drawable.ic_lock), stringResource(R.string.amal_lock_badge), Modifier.padding(start = 6.dp).size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The quiet tick before something that is done. It takes the width of a [Ring], so that all names stand below each other. */
@Composable
fun TickMark() = Box(Modifier.padding(horizontal = 6.dp).size(28.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
}

/** A goal that is reached: smaller and quieter than what is still open, and it asks for nothing. */
@Composable
fun DoneLine(title: String, text: String?, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    val c = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = Space.inside, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        TickMark()
        Column(Modifier.weight(1f).padding(start = 16.dp, end = 14.dp), tight()) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (text != null) Text(text, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        action()
    }
}

/** A few pages beside each other. The open one differs in colour and in its line. With large letters the row can be moved sideways. */
@Composable
fun Tabs(names: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    val line: @Composable () -> Unit = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
    val tabs: @Composable () -> Unit = {
        names.forEachIndexed { i, name ->
            Tab(selected == i, { onSelect(i) }, Modifier.heightIn(min = 48.dp), unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
                Text(stringResource(name), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
    if (names.size > 3 && LocalDensity.current.fontScale > 1.15f) PrimaryScrollableTabRow(selected, containerColor = Color.Transparent, edgePadding = 8.dp, divider = line, tabs = tabs)
    else PrimaryTabRow(selected, containerColor = Color.Transparent, divider = line, tabs = tabs)
}

/** A few short choices beside each other. */
@Composable
fun <T> Chips(choices: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    FlowRow(modifier.selectableGroup().padding(horizontal = Space.inside), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (value, name) -> FilterChip(selected == value, { onSelect(value) }, { Text(name) }) }
    }
}
