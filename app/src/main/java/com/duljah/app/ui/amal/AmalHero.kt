// SPDX-License-Identifier: GPL-3.0-or-later
// The green top of the tab Amal: its head, and what stands in the arch of beads.
package com.duljah.app.ui.amal

import androidx.annotation.StringRes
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
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.R
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalLogEntity
import com.duljah.app.domain.AmalParts
import com.duljah.app.domain.PartTimes
import com.duljah.app.domain.Prayer
import com.duljah.app.ui.components.NamedAction
import com.duljah.app.ui.quran.GreenHead
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.rememberCountHaptics
import com.duljah.app.ui.today.rememberLessHaptics
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What decides how an Amal is counted on a day: when its parts begin, null without a place, and whether the lock is on. */
internal data class DayRules(val times: PartTimes?, val lockOn: Boolean)

/** Null until it is known. */
@Composable
internal fun rememberDayRules(app: DuljahApp, day: String): State<DayRules?> = remember(day) {
    combine(app.lockStatus.partTimes(day), app.lockPrefs.settings.map { it.isOn }.distinctUntilChanged(), ::DayRules)
}.collectAsStateWithLifecycle(null)

/** How many parts have begun, also when the next one begins while it is looked at. */
@Composable
internal fun rememberBegun(times: PartTimes?): IntState {
    val begun = remember(times) { mutableIntStateOf(times?.begun(Instant.now()) ?: 0) }
    LaunchedEffect(times) {
        while (times != null) {
            val now = Instant.now()
            begun.intValue = times.begun(now)
            delay(times.begins.filter { it > now }.minOfOrNull { Duration.between(now, it).toMillis() + 1 }?.coerceAtMost(20_000) ?: 20_000)
        }
    }
    return begun
}

/** The count of [a] on [day], beginning at [start]; it writes in the background, also after the page is left. */
@Composable
internal fun rememberCounted(app: DuljahApp, a: AmalEntity, day: String, rules: DayRules, start: () -> AmalLogEntity?): Counted {
    val times = rules.times?.takeIf { a.inParts }
    val forLock = rules.lockOn && a.lockTarget
    val tally = remember(a.id, a.dailyTarget, day) {
        fun of(log: AmalLogEntity?) = Stored(log?.count ?: 0, log?.aside ?: 0)
        Tally(a.dailyTarget, of(Snapshot.withoutReadObservation(start)), Int.MAX_VALUE, app.counting, { of(app.goals.amalDay(day).first()[a.id]) }) { app.goals.addToAmal(a, it, day) }
            .also { it.forLock = forLock; it.inParts = times != null }
    }
    SideEffect { tally.forLock = forLock; tally.inParts = times != null }
    LaunchedEffect(tally) { tally.follow(app.goals.amalDay(day)) }
    val begun = rememberBegun(times)
    val feel = rememberCountHaptics(app, a.dailyTarget)
    val less = rememberLessHaptics(app)
    return remember(tally, a.name, feel, begun, less) { Counted(a.name, tally, feel, begun, less) }
}

@StringRes
internal fun partName(part: Int): Int = when (AmalParts.PRAYERS[part]) {
    Prayer.DHUHR -> R.string.part_dhuhr
    Prayer.ASR -> R.string.part_asr
    Prayer.MAGHRIB -> R.string.part_maghrib
    Prayer.ISHA -> R.string.part_isha
    else -> R.string.part_fajr
}

/** What is counted, with the name of its part. */
@Composable
internal fun nameNow(counted: Counted): String {
    val part by remember(counted) { derivedStateOf { counted.tally.portion.part } }
    return part?.let { counted.name + comma() + stringResource(partName(it)) } ?: counted.name
}

/** The name of the page, which is [gone] when the head of the large counter stands there, or, while the white button is out of sight, what is counted and a small button to go on. */
@Composable
internal fun AmalHead(counted: Counted?, away: () -> Boolean, onSettings: () -> Unit, onHand: (() -> Unit)?, onFull: (() -> Unit)?, gone: () -> Float = { 0f }) = Box(Modifier.fillMaxWidth(), Alignment.Center) {
    val small = counted != null && away()
    // It stays in its place, so that the page below never moves.
    Layout({ GreenHead(R.string.tab_amal, null, onSettings) {
        if (onHand != null) NamedAction(R.drawable.ic_beads, stringResource(R.string.hand_read), onHand, size = 26.dp)
        if (onFull != null) NamedAction(R.drawable.ic_full_screen, stringResource(R.string.amal_enlarge), onFull)
    } }) { m, c ->
        val head = m.first().measure(c)
        layout(head.width, head.height) { if (!small && gone() < 1f) head.placeWithLayer(0, 0) { alpha = 1 - gone() } }
    }
    if (small && counted != null) {
        val d = LocalDensity.current
        // The head keeps its height; a long name ends with dots here, and stands whole in the arch and in the list.
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.3f))) {
            Row(Modifier.matchParentSize().padding(start = Space.edge, end = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                val type = MaterialTheme.typography
                Row(Modifier.weight(1f).clearAndSetSemantics {}, Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                    Text(nameNow(counted), Modifier.weight(1f, fill = false), Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = type.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold).snug())
                    Text(localNumber(counted.tally.here) + "/" + localNumber(counted.tally.portion.size), color = Green.ON_TABS, maxLines = 1, softWrap = false, style = type.bodyLarge.copy(fontSize = 16.sp).snug())
                }
                SmallCount(counted)
            }
        }
    }
}

@Composable
private fun SmallCount(counted: Counted) {
    val said = saidOf(counted)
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
        }.countKeys { act.one() }.focusable(interactionSource = source).countTouches(counted.tally, scrolls = { true }, { true }, {}) { counted.one() }.heightIn(min = 48.dp),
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
