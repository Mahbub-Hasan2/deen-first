// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.ui.quran.numberIn
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.deepGround
import com.duljah.app.ui.theme.pageTones
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug

/**
 * Things that belong together: their name, and below it rows on the page itself. There is no surface around them.
 * Rows bring their own padding of [Space.inside]. The group gives them that much more room on both sides,
 * so that their words begin exactly below the heading while a touch lights up the whole row.
 */
@Composable
fun Group(title: String? = null, modifier: Modifier = Modifier, action: Pair<String, () -> Unit>? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (LocalCards.current != null) {
            if (title != null) Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)) { GroupTitle(title, action) }
            PageCard(content = content)
        } else {
            if (title != null) GroupTitle(title, action)
            Column(Modifier.outset(Space.inside).fillMaxWidth(), content = content)
        }
    }
}

/** The name of a part of a page, and beside it the one word that changes or opens all of it. With large letters the word stands below. */
@Composable
internal fun GroupTitle(title: String, action: Pair<String, () -> Unit>? = null) {
    val heading = @Composable { modifier: Modifier ->
        Text(title, modifier.heightIn(min = 40.dp).wrapContentHeight().semantics { heading() }, style = MaterialTheme.typography.section, color = MaterialTheme.colorScheme.onSurface)
    }
    if (action == null) heading(Modifier)
    else FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        heading(Modifier)
        TextButton(action.second, Modifier.outset(4.dp).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 4.dp)) { Text(action.first, style = MaterialTheme.typography.titleSmall) }
    }
}

/** Shows what is typed in the digits of the language. */
@Composable
internal fun localDigits(): VisualTransformation {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { VisualTransformation { t -> TransformedText(AnnotatedString(t.text.map { if (it in '0'..'9') numberIn(locale, it - '0') else it.toString() }.joinToString("")), OffsetMapping.Identity) } }
}

/** A field to write in, its name above the text. With [number], digits are shown as the language writes them. [onGo] is the key at the end of the keyboard. */
@Composable
fun FormField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, number: Boolean = false, onGo: (() -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shown = if (number) localDigits() else VisualTransformation.None
    TextField(
        value, onChange, modifier.fillMaxWidth().border(if (focused) 2.dp else 1.dp, if (focused) c.primary else c.outline, MaterialTheme.shapes.extraSmall),
        // As high as drawn, 60 dp; with large letters it grows.
        textStyle = LocalTextStyle.current.snug(26.sp), label = { Text(label, style = LocalTextStyle.current.snug()) }, singleLine = true, interactionSource = interaction, shape = MaterialTheme.shapes.extraSmall, visualTransformation = shown,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Unspecified, imeAction = if (onGo != null) ImeAction.Go else ImeAction.Unspecified),
        keyboardActions = KeyboardActions(onGo = { onGo?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
    )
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
fun RowLine() = HorizontalDivider(Modifier.padding(horizontal = Space.inside), color = if (LocalCards.current != null) pageTones().line else MaterialTheme.colorScheme.outlineVariant)

/** Explaining text inside a group or a sheet. */
@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Text(text, modifier.padding(horizontal = Space.inside, vertical = 6.dp), style = MaterialTheme.typography.bodySmall.snug(20.sp), color = color)

/** The one way an icon stands before a name: same size, same shape, same tonal ground, on every screen. */
@Composable
fun IconMark(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    // On the cards of the settings an icon is a line of its own, without a field around it.
    if (LocalCards.current != null) return Icon(painterResource(icon), null, modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
    Box(modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

/** One of several answers, chosen from a sheet within reach of the thumb: a touch chooses and closes. */
@Composable
fun <T> ChoiceSheet(title: String, choices: List<Pair<T, String>>, selected: T, onDismiss: () -> Unit, onSelect: (T) -> Unit) = DetailSheet(onDismiss) {
    Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup().padding(horizontal = 14.dp).padding(bottom = 18.dp)) {
        Text(title, Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp).snug())
        choices.forEach { (value, name) -> SheetChoice(name, value == selected) { onDismiss(); onSelect(value) } }
    }
}

@Composable
private fun SheetChoice(name: String, chosen: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.padding(top = 4.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (chosen) c.primary.copy(alpha = .09f) else Color.Transparent)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.rowName.copy(fontSize = 17.sp, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium).snug())
        Box(Modifier.padding(start = 12.dp).size(24.dp).then(if (chosen) Modifier.background(c.primary, CircleShape) else Modifier.border(2.dp, c.outline, CircleShape)), Alignment.Center) {
            if (chosen) Icon(painterResource(R.drawable.ic_line_tick), null, Modifier.size(17.dp), tint = c.onPrimary)
        }
    }
}

/** Letters so large that a row has no room for two texts beside each other. */
@Composable
internal fun veryLarge() = LocalDensity.current.fontScale > 1.5f

/** Says that a touch leads to another page. */
@Composable
internal fun Chevron(modifier: Modifier = Modifier) =
    if (LocalCards.current != null) Icon(painterResource(R.drawable.ic_line_chevron), null, modifier.size(18.dp), tint = pageTones().arrow)
    else Icon(painterResource(R.drawable.ic_forward), null, modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)

/** One row: what it is, what it is set to, and where it leads. With [strong], the smaller line says what to do next. */
@Composable
fun LineItem(
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    @DrawableRes icon: Int? = null,
    value: String? = null,
    strong: Boolean = false,
    color: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    under: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    // Beside each other two texts would break each other's words when the letters are very large.
    val below = value != null && veryLarge() && (text != null || value.length > 8)
    val said: @Composable (Modifier) -> Unit = {
        Text(value.orEmpty(), it, textAlign = if (below) TextAlign.Start else TextAlign.End, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Row(
        (if (onClick != null) modifier.clickable(role = Role.Button, onClick = onClick) else modifier)
            .fillMaxWidth().heightIn(min = if (LocalCards.current != null) 56.dp else 64.dp).padding(horizontal = Space.inside, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading()
        if (icon != null) IconMark(icon, Modifier.padding(end = 14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.rowName.snug(), color = color)
            if (text != null) Text(
                text, style = MaterialTheme.typography.bodySmall.snug(), fontWeight = if (strong) FontWeight.SemiBold else null,
                color = if (strong) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (below) said(Modifier)
            under?.invoke()
        }
        if (value != null && !below) said(Modifier.padding(start = 12.dp).widthIn(max = 190.dp))
        if (trailing != null) trailing()
        else if (onClick != null) Chevron(Modifier.padding(start = 8.dp))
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

/** The switch of every row. What is off is only an outline, so that what is on can be found at a glance. */
@Composable
fun OnOff(on: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) = Switch(
    on, onChange, modifier, colors = SwitchDefaults.colors(uncheckedTrackColor = Color.Transparent, uncheckedBorderColor = MaterialTheme.colorScheme.outline, uncheckedThumbColor = MaterialTheme.colorScheme.outline),
)

/** Something that holds, after a tick. */
@Composable
fun TickLine(text: String) = Row(Modifier.padding(vertical = 7.dp), Arrangement.spacedBy(12.dp)) {
    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
    Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp).snug(22.sp))
}

/** An action in words alone. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    TextButton(onClick, modifier.heightIn(min = 52.dp)) { Text(text, textAlign = TextAlign.Center) }

/** An action beside or instead of the main one. */
@Composable
fun SideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icon: Int? = null, ground: Color = MaterialTheme.colorScheme.surfaceContainerLow, padding: PaddingValues = ButtonPadding) = FilledTonalButton(
    onClick, modifier.heightIn(min = 52.dp), enabled, contentPadding = padding,
    colors = MaterialTheme.colorScheme.let { ButtonDefaults.filledTonalButtonColors(ground, it.primary) },
) {
    if (icon != null) Icon(painterResource(icon), null, Modifier.padding(end = 8.dp).size(22.dp))
    Text(text, textAlign = TextAlign.Center)
}

/** Two buttons of the same width beside each other; with large letters below each other. */
@Composable
internal fun ButtonPair(modifier: Modifier = Modifier, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) =
    if (LocalDensity.current.fontScale > 1.3f) Column(modifier, Arrangement.spacedBy(9.dp)) { first(Modifier.fillMaxWidth()); second(Modifier.fillMaxWidth()) }
    else Row(modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(9.dp)) { first(Modifier.weight(1f).fillMaxHeight()); second(Modifier.weight(1f).fillMaxHeight()) }

@Composable
fun IconAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, tint: Color = LocalContentColor.current, size: Dp = 24.dp) =
    IconButton(onClick, modifier.size(48.dp), enabled) { Icon(painterResource(icon), label, Modifier.size(size), tint = if (enabled) tint else tint.copy(alpha = 0.38f)) }

/** A white icon on the green. A long touch shows its [label]; a screen reader reads [said]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NamedAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit, said: String = label, enabled: Boolean = true, size: Dp = 24.dp) =
    TooltipBox(TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below), { PlainTooltip { Text(label) } }, rememberTooltipState()) {
        IconAction(icon, said, onClick, enabled = enabled, tint = Color.White, size = size)
    }

@Composable
fun BackButton(onBack: () -> Unit) = IconAction(if (LocalCards.current != null) R.drawable.ic_line_back else R.drawable.ic_back, stringResource(R.string.back), onBack)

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

/** The short grip of a sheet. A touch on it closes the sheet, and a screen reader says so. */
@Composable
internal fun Grip() {
    val close = stringResource(R.string.close)
    Box(Modifier.padding(top = 12.dp, bottom = 16.dp).size(36.dp, 4.dp).background(MaterialTheme.colorScheme.outline, CircleShape).semantics { contentDescription = close })
}

/** A page of choices about one thing, from below: a short grip, the name of the thing and a quieter line under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) = ModalBottomSheet(
    onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    dragHandle = { Grip() },
) { OffCards(content) }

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
        OffCards { Column {
            Text(title, Modifier.padding(horizontal = Space.inside).padding(bottom = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 20.dp, bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) QuietButton(stringResource(R.string.delete), onDelete) else QuietButton(stringResource(R.string.cancel), onDismiss)
                MainButton(stringResource(R.string.save), onSave, Modifier.weight(1f).padding(start = 8.dp), enabled = canSave)
            }
        } }
    }
}

/** A small lock beside a name says that this goal opens the chosen apps. */
@Composable
fun NameWithLock(name: String, lock: Boolean, style: TextStyle = MaterialTheme.typography.rowName.snug(), color: Color = Color.Unspecified) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(name, Modifier.weight(1f, fill = false), color, style = style)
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
fun Tabs(names: List<Int>, selected: Int, modifier: Modifier = Modifier, ground: Color = MaterialTheme.colorScheme.surfaceContainerLow, onSelect: (Int) -> Unit) =
    Box(modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = 4.dp), contentAlignment = Alignment.Center) {
        Pill(names.map { stringResource(it) }, selected, Role.Tab, TabInks(ground), onSelect)
    }

/** The same on the green top of the Quran tab. */
@Composable
internal fun GreenTabs(names: List<Int>, selected: Int, onSelect: (Int) -> Unit) = Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
    Pill(names.map { stringResource(it) }, selected, Role.Tab, TabInks(Green.TABS, Color.White, Green.ON_CHOSEN, Green.ON_TABS, 48.dp), onSelect)
}

/** The ground of a row of tabs, the field and the word of the open one, and the other words. */
private class TabInks(val ground: Color, val chosen: Color, val onChosen: Color, val others: Color, val high: Dp = 52.dp)

@Composable
private fun TabInks(ground: Color) = MaterialTheme.colorScheme.let { TabInks(ground, it.primary, it.onPrimary, it.onSurfaceVariant) }

/** Two to four answers of which one holds, on the ground of the tabs, inside a group. */
@Composable
fun <T> Pills(choices: List<Pair<T, String>>, selected: T?, modifier: Modifier = Modifier, onSelect: (T) -> Unit) = Box(modifier.fillMaxWidth().padding(horizontal = Space.inside)) {
    Pill(choices.map { it.second }, choices.indexOfFirst { it.first == selected }, Role.RadioButton, TabInks(MaterialTheme.colorScheme.surfaceContainerLow)) { onSelect(choices[it].first) }
}

@Composable
private fun Pill(names: List<String>, selected: Int, kind: Role, inks: TabInks, onSelect: (Int) -> Unit) {
    val large = LocalDensity.current.fontScale > (if (names.size > 3) 1.15f else if (names.size > 2 || kind == Role.RadioButton) 1.3f else 1.5f)
    Row(
        Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().clip(CircleShape).background(inks.ground).selectableGroup()
            .then(if (large) Modifier.horizontalScroll(rememberScrollState()) else Modifier).padding(horizontal = 4.dp).heightIn(min = inks.high).height(IntrinsicSize.Min),
    ) {
        names.forEachIndexed { i, name ->
            val open = selected == i
            val view = remember { BringIntoViewRequester() }
            if (large) LaunchedEffect(open) { if (open) view.bringIntoView() }
            Box(
                (if (large) Modifier else Modifier.weight(1f)).bringIntoViewRequester(view).fillMaxHeight().clip(CircleShape).selectable(open, role = kind, onClick = { onSelect(i) })
                    // The field is a little smaller than what can be touched.
                    .padding(vertical = 4.dp).background(if (open) inks.chosen else Color.Transparent, CircleShape).padding(horizontal = if (large) 18.dp else 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name, style = MaterialTheme.typography.bodyMedium, fontWeight = if (open) FontWeight.Bold else FontWeight.Medium,
                    color = if (open) inks.onChosen else inks.others, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

/** A few short choices beside each other. */
@Composable
fun <T> Chips(choices: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    FlowRow(modifier.selectableGroup().padding(horizontal = Space.inside), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
        choices.forEach { (value, name) -> Choice(selected == value, name) { onSelect(value) } }
    }
}

/** One short choice: an outline, filled when it is chosen. */
@Composable
fun Choice(selected: Boolean, name: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    FilterChip(
        selected, onClick, { Text(name, Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.bodyMedium) },
        shape = CircleShape, colors = FilterChipDefaults.filterChipColors(labelColor = c.onSurface, selectedContainerColor = c.primary, selectedLabelColor = c.onPrimary),
        border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = c.outline),
    )
}

/** A line to pull along: how far is told by its light, the round knob is what the finger holds. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LightSlider(state: SliderState, onChange: (Float) -> Unit, modifier: Modifier = Modifier, onDone: () -> Unit = {}) {
    val touch = remember { MutableInteractionSource() }
    Slider(
        // The line itself reaches from edge to edge; the slider would keep room for half the knob.
        state, onChange, modifier.outset(12.dp), onValueChangeFinished = onDone, interactionSource = touch,
        thumb = { Box(Modifier.size(24.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) },
        // Without the bar's own movement, which would come after the finger.
        track = { s ->
            Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((s.value - s.trackRange.start) / (s.trackRange.endInclusive - s.trackRange.start)).background(MaterialTheme.colorScheme.primary, CircleShape))
            }
        },
    )
}
