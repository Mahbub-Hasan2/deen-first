// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import app.deenfirst.R
import app.deenfirst.ui.ChoiceRow
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.deepGround
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.section
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.theme.tight

/**
 * Things that belong together: their name, and below it rows on the page itself. There is no surface around them.
 * Rows bring their own padding of [Space.inside]. The group gives them that much more room on both sides,
 * so that their words begin exactly below the heading while a touch lights up the whole row.
 */
@Composable
fun Group(title: String? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title, Modifier.heightIn(min = 40.dp).wrapContentHeight().semantics { heading() },
                style = MaterialTheme.typography.section, color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(Modifier.outset(Space.inside).fillMaxWidth(), content = content)
    }
}

/** Wider than its place by [by] at the start and at the end. */
internal fun Modifier.outset(by: Dp) = layout { measurable, constraints ->
    val more = by.roundToPx()
    val placed = measurable.measure(constraints.offset(horizontal = 2 * more))
    layout((placed.width - 2 * more).coerceAtLeast(0), placed.height) { placed.place(-more, 0) }
}

/** One of the few deep green panels, for the one thing a page is about. */
@Composable
fun DeepPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(
    modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(deepGround()), propagateMinConstraints = true,
) { CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer, content = content) }

/** A thin line between two rows of a group. */
@Composable
fun RowLine() = HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = MaterialTheme.colorScheme.outlineVariant)

/** Explaining text inside a group or a sheet. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Text(text, modifier.padding(horizontal = Space.inside, vertical = 6.dp), style = MaterialTheme.typography.bodyMedium, color = color)

/** The one way an icon stands before a name: same size, same shape, same tonal ground, on every screen. */
@Composable
fun IconMark(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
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

/** One row: what it is, what it is set to, and where it leads. With [strong], the smaller line says what to do next. */
@Composable
fun LineItem(
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    @DrawableRes icon: Int? = null,
    value: String? = null,
    strong: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        (if (onClick != null) modifier.clickable(role = Role.Button, onClick = onClick) else modifier)
            .fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = Space.inside, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) IconMark(icon, Modifier.padding(end = 14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowName.snug())
            if (text != null) Text(
                text, style = MaterialTheme.typography.bodySmall.snug(), fontWeight = if (strong) FontWeight.SemiBold else null,
                color = if (strong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (value != null) {
            Text(
                value, Modifier.padding(start = 12.dp).widthIn(max = 190.dp), textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            )
        }
        if (trailing != null) trailing()
        else if (onClick != null && value == null) {
            Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 8.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
fun SideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) = FilledTonalButton(
    onClick, modifier.heightIn(min = 52.dp), enabled, contentPadding = ButtonPadding,
    colors = MaterialTheme.colorScheme.let { ButtonDefaults.filledTonalButtonColors(it.surfaceContainerLow, it.primary) },
) { Text(text, textAlign = TextAlign.Center) }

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

/** A page of choices about one thing, from below: a short grip, the name of the thing and a quieter line under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) = ModalBottomSheet(
    onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    dragHandle = { Box(Modifier.padding(top = 12.dp, bottom = 16.dp).size(36.dp, 4.dp).background(MaterialTheme.colorScheme.outline, CircleShape)) },
) { content() }

@Composable
fun SheetTitle(title: String, text: String) = Column(Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.snug())
    Text(text, style = MaterialTheme.typography.bodyMedium.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                drawArc(c.surfaceContainerHighest, 0f, 360f, false, start, area, style = Stroke(line))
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

/**
 * A few pages beside each other, on one round tonal ground; the open one is filled.
 * With large letters, or names too long for the screen, the row can be moved sideways.
 */
@Composable
fun Tabs(names: List<Int>, selected: Int, modifier: Modifier = Modifier, ground: Color = MaterialTheme.colorScheme.surfaceContainerLow, onSelect: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale > (if (names.size > 3) 1.15f else 1.5f)
    val tab: @Composable (Int, Modifier) -> Unit = { i, modifier ->
        val open = selected == i
        val view = remember { BringIntoViewRequester() }
        if (large) LaunchedEffect(open) { if (open) view.bringIntoView() }
        Box(
            modifier.bringIntoViewRequester(view).fillMaxHeight().clip(CircleShape).background(if (open) c.primary else Color.Transparent)
                .selectable(open, role = Role.Tab, onClick = { onSelect(i) }).padding(horizontal = if (large) 18.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(names[i]), style = MaterialTheme.typography.bodyMedium, fontWeight = if (open) FontWeight.Bold else FontWeight.Medium,
                color = if (open) c.onPrimary else c.onSurfaceVariant, maxLines = 1, softWrap = false,
            )
        }
    }
    Box(modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = 4.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().clip(CircleShape).background(ground).selectableGroup()
                .then(if (large) Modifier.horizontalScroll(rememberScrollState()) else Modifier).padding(4.dp).heightIn(min = 44.dp).height(IntrinsicSize.Min),
        ) { names.indices.forEach { tab(it, if (large) Modifier else Modifier.weight(1f)) } }
    }
}

/** A few short choices beside each other. */
@Composable
fun <T> Chips(choices: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    FlowRow(modifier.selectableGroup().padding(horizontal = Space.inside), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { (value, name) -> Choice(selected == value, name) { onSelect(value) } }
    }
}

/** One short choice: an outline, filled when it is chosen. */
@Composable
fun Choice(selected: Boolean, name: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    FilterChip(
        selected, onClick, { Text(name, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium) },
        shape = CircleShape, colors = FilterChipDefaults.filterChipColors(labelColor = c.onSurface, selectedContainerColor = c.primary, selectedLabelColor = c.onPrimary),
        border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = c.outline),
    )
}
