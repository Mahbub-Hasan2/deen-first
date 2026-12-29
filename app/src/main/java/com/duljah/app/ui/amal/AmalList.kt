// SPDX-License-Identifier: GPL-3.0-or-later
// The sheet of the tab Amal: the list of today, quick add, and the way to the duas.
package com.duljah.app.ui.amal

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.AmalLabel
import com.duljah.app.ui.components.Chevron
import com.duljah.app.ui.components.IconAction
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.NameWithLock
import com.duljah.app.ui.localTime
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.section
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.EDGE
import com.duljah.app.ui.today.ProgressRing
import com.duljah.app.ui.today.cardTones
import com.duljah.app.ui.today.ringPart
import java.time.LocalTime

/** One group of the sheet, on the ground that the goals on Today have too. */
@Composable
private fun SheetCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cardTones().card).padding(6.dp), content = content)

/** The Amal of today. [count] is read by the row it belongs to, and [inArch] is the one that is counted above. */
@Composable
internal fun TodaysAmal(amal: List<AmalEntity>, paused: Set<Long>, count: (Long) -> Int, inArch: Long?, onTouch: (AmalEntity) -> Unit, onEdit: (AmalEntity) -> Unit) = Column {
    val asked = amal.filter { it.id !in paused }
    val done by remember(asked, count) { derivedStateOf { asked.count { count(it.id) >= it.dailyTarget } } }
    FlowRow(Modifier.padding(horizontal = 4.dp).padding(bottom = 12.dp), Arrangement.spacedBy(9.dp)) {
        Text(stringResource(R.string.amal_yours), Modifier.alignByBaseline().semantics { heading() }, style = MaterialTheme.typography.section.copy(fontSize = 20.sp).snug())
        if (asked.isNotEmpty()) Text(stringResource(R.string.amal_done_of, localNumber(done), localNumber(asked.size)), Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    SheetCard {
        amal.forEach { a -> key(a.id) { AmalRow(a, { count(a.id) }, a.id in paused, a.id == inArch, { onTouch(a) }) { onEdit(a) } } }
    }
}

/** How far it is today, and how it is set. Touching it brings it into the arch or marks it; the pencil opens the form. */
@Composable
private fun AmalRow(a: AmalEntity, current: () -> Int, paused: Boolean, chosen: Boolean, onTouch: () -> Unit, onEdit: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val tones = cardTones()
    // Only the row whose own count has changed is built again, and in a layer of its own only it is drawn again.
    val count by remember(current) { derivedStateOf(current) }
    val counter = a.kind == AmalKind.COUNTER
    val done = count >= a.dailyTarget && !paused
    val act = when {
        !counter -> Modifier.toggleable(done, enabled = !paused, role = Role.Checkbox) { onTouch() }
        paused -> Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.counter_open), onClick = onTouch)
        else -> Modifier.selectable(chosen, role = Role.RadioButton, onClick = onTouch)
    }
    val state = when {
        paused -> stringResource(R.string.paused)
        a.inParts -> stringResource(R.string.amal_in_day, localNumber(count), localNumber(a.dailyTarget))
        counter -> stringResource(R.string.counter_of, localNumber(count), localNumber(a.dailyTarget))
        else -> stringResource(if (done) R.string.amal_done else R.string.amal_not_yet)
    }
    val set = listOfNotNull(state, if (a.label == AmalLabel.PERSONAL) null else labelText(a.label), a.reminderMinute?.let { localTime(LocalTime.ofSecondOfDay(it * 60L)) })
    val shown = animateFloatAsState(ringPart(if (paused) 0f else count.toFloat() / a.dailyTarget), tween(350), label = "ring")
    Row(
        Modifier.graphicsLayer().then(if (chosen) Modifier.drawBehind {
            val corner = CornerRadius(18.dp.toPx())
            drawRoundRect(EDGE, Offset(0f, 1.5.dp.toPx()), cornerRadius = corner)
            drawRoundRect(tones.chosen, cornerRadius = corner)
        } else Modifier).clip(RoundedCornerShape(18.dp)).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(act.weight(1f).heightIn(min = 70.dp).padding(start = 14.dp, top = 10.dp, bottom = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            ProgressRing(if (paused) R.drawable.ic_pause else amalIcon(a.name, a.kind), 46, { shown.value }, done, paused, tones.track)
            Column(Modifier.weight(1f)) {
                NameWithLock(a.name, a.lockTarget, MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium).snug(), if (paused) c.onSurfaceVariant else c.onSurface)
                Text(set.joinToString(comma()), style = MaterialTheme.typography.bodySmall.snug(), color = if (done) c.primary else c.onSurfaceVariant)
            }
        }
        IconAction(R.drawable.ic_edit, stringResource(R.string.amal_edit) + ": " + a.name, onEdit, Modifier.padding(end = 4.dp), tint = c.onSurfaceVariant, size = 22.dp)
    }
}

/** Beads for what is counted; the sun and the moon for the two adhkar of quick add, in whatever language they were added. */
@Composable
@DrawableRes
private fun amalIcon(name: String, kind: AmalKind): Int {
    val context = LocalContext.current
    return remember(name, kind) {
        when {
            kind == AmalKind.COUNTER -> R.drawable.ic_beads
            name in inAllLanguages(context, R.string.sugg_morning) -> R.drawable.ic_sunrise
            name in inAllLanguages(context, R.string.sugg_evening) -> R.drawable.ic_moon
            else -> R.drawable.ic_amal
        }
    }
}

/** One line that is moved sideways; with large letters the names stand below each other. */
@Composable
internal fun QuickAdd(more: List<Suggestion>, names: Map<Int, String>, onOwn: () -> Unit, onAdd: (Suggestion) -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 22.dp)) {
    Text(stringResource(R.string.amal_suggestions), Modifier.padding(horizontal = 20.dp).padding(bottom = 9.dp).semantics { heading() }, style = MaterialTheme.typography.section.snug())
    val chips = @Composable {
        AddChip(stringResource(R.string.amal_own), filled = true, onOwn)
        more.forEach { s -> AddChip(names.getValue(s.name), filled = false) { onAdd(s) } }
    }
    if (LocalDensity.current.fontScale > 1.3f) FlowRow(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) { chips() }
    else Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) { chips() }
}

@Composable
private fun AddChip(name: String, filled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    // The touch reaches one dp beyond what is seen, above and below.
    Box(Modifier.clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(vertical = 1.dp), propagateMinConstraints = true) {
        Row(
            Modifier.background(if (filled) c.primary else cardTones().card, RoundedCornerShape(23.dp)).padding(start = if (filled) 14.dp else 12.dp, end = if (filled) 18.dp else 16.dp, top = 6.dp, bottom = 6.dp),
            Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(20.dp), tint = if (filled) c.onPrimary else c.primary)
            Text(name, color = if (filled) c.onPrimary else c.onSurface, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Medium).snug())
        }
    }
}

/** While there is no Amal, the same suggestions as rows, with what each of them will be. */
@Composable
internal fun FirstAmal(more: List<Suggestion>, names: Map<Int, String>, onOwn: () -> Unit, onAdd: (Suggestion) -> Unit) = Column {
    val c = MaterialTheme.colorScheme
    Text(stringResource(R.string.amal_suggestions), Modifier.padding(horizontal = 4.dp).padding(bottom = 12.dp).semantics { heading() }, style = MaterialTheme.typography.section.copy(fontSize = 20.sp).snug())
    SheetCard {
        more.forEach { s ->
            val name = names.getValue(s.name)
            Row(
                Modifier.clip(RoundedCornerShape(18.dp)).fillMaxWidth().clickable(role = Role.Button) { onAdd(s) }.heightIn(min = 64.dp).padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).background(c.background, CircleShape), Alignment.Center) { Icon(painterResource(amalIcon(name, s.kind)), null, Modifier.size(22.dp), tint = c.primary) }
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium).snug())
                    Text(stringResource(if (s.kind == AmalKind.COUNTER) R.string.amal_choose_number else R.string.amal_tick_after), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
                }
                Box(Modifier.size(48.dp), Alignment.Center) { Icon(painterResource(R.drawable.ic_add), null, Modifier.size(24.dp), tint = c.primary) }
            }
        }
    }
    MainButton(stringResource(R.string.amal_add_own), onOwn, Modifier.fillMaxWidth().padding(top = 14.dp))
}

@Composable
internal fun DuasTile(onClick: () -> Unit) = Row(
    Modifier.padding(horizontal = 16.dp).padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cardTones().card).clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 76.dp).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    val c = MaterialTheme.colorScheme
    Icon(painterResource(R.drawable.ic_duas), null, Modifier.size(28.dp), tint = c.primary)
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.dua_title), style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug())
        Text(stringResource(R.string.dua_entry), style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
    }
    Chevron()
}
