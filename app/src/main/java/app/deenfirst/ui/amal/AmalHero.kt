// SPDX-License-Identifier: GPL-3.0-or-later
// The green top of the tab Amal: its head, and what stands in the arch of beads.
package app.deenfirst.ui.amal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.DeenFirstApp
import app.deenfirst.R
import app.deenfirst.data.db.AmalEntity
import app.deenfirst.ui.quran.GreenHead
import app.deenfirst.ui.quran.comma
import app.deenfirst.ui.quran.localNumber
import app.deenfirst.ui.theme.Green
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.rememberCountHaptics
import kotlinx.coroutines.flow.first

/** The count of [a] on [day], beginning at [start]; it writes in the background, also after the page is left. */
@Composable
internal fun rememberCounted(app: DeenFirstApp, a: AmalEntity, day: String, start: () -> Int): Counted {
    val tally = remember(a.id, a.dailyTarget, day) {
        Tally(a.dailyTarget, Snapshot.withoutReadObservation(start), Int.MAX_VALUE, app.counting, { app.goals.amalLogs(day).first()[a.id] ?: 0 }) { app.goals.addToAmal(a, it, day) }
    }
    LaunchedEffect(tally) { tally.follow(app.goals.amalLogs(day)) }
    val feel = rememberCountHaptics(app, a.dailyTarget)
    return remember(tally, a.name, feel) { Counted(a.name, tally, feel) }
}

/** The name of the page, or, while the white button is out of sight, what is counted and a small button to go on. */
@Composable
internal fun AmalHead(counted: Counted?, away: () -> Boolean, onSettings: () -> Unit) = Box(Modifier.fillMaxWidth(), Alignment.Center) {
    val small = counted != null && away()
    // It stays in its place, so that the page below never moves.
    Layout({ GreenHead(R.string.tab_amal, null, onSettings) }) { m, c ->
        val head = m.first().measure(c)
        layout(head.width, head.height) { if (!small) head.place(0, 0) }
    }
    if (small && counted != null) {
        val d = LocalDensity.current
        // The head keeps its height; a long name ends with dots here, and stands whole in the arch and in the list.
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.3f))) {
            Row(Modifier.matchParentSize().padding(start = Space.edge, end = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                val type = MaterialTheme.typography
                Row(Modifier.weight(1f).clearAndSetSemantics {}, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                    Text(counted.name, Modifier.weight(1f, fill = false), Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = type.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold).snug())
                    Text(localNumber(counted.tally.count) + "/" + localNumber(counted.tally.target), color = Green.ON_TABS, maxLines = 1, softWrap = false, style = type.bodyLarge.copy(fontSize = 16.sp).snug())
                }
                SmallCount(counted)
            }
        }
    }
}

@Composable
private fun SmallCount(counted: Counted) {
    val said = counted.name + comma() + stringResource(R.string.counter_of, localNumber(counted.tally.count), localNumber(counted.tally.target))
    val more = stringResource(R.string.amal_count_more)
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val act by rememberUpdatedState(counted)
    Box(
        Modifier.clearAndSetSemantics {
            contentDescription = said
            role = Role.Button
            liveRegion = LiveRegionMode.Polite
            onClick(more) { act.one(); true }
        }.countKeys { act.one() }.focusable(interactionSource = source).countTouches(counted.tally, scrolls = true, { true }, {}) { counted.one() }.heightIn(min = 48.dp),
        Alignment.Center,
    ) {
        Row(
            Modifier.height(40.dp).background(Color.White, CircleShape).then(if (focused) Modifier.border(3.dp, Palette.Glow, CircleShape) else Modifier).padding(horizontal = 20.dp),
            Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(20.dp), tint = Palette.Emerald)
            Text(stringResource(R.string.amal_count), color = Palette.Emerald, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold).snug())
        }
    }
}
