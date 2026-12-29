// SPDX-License-Identifier: GPL-3.0-or-later
// What the pages of Deen Focus share: apps with their own icons, the first goals and where they are done, steps, and the picture.
package com.duljah.app.ui.lock

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duljah.app.DuljahApp
import com.duljah.app.MainActivity
import com.duljah.app.R
import com.duljah.app.data.db.AmalEntity
import com.duljah.app.data.db.AmalKind
import com.duljah.app.data.db.MakeUpEntity
import com.duljah.app.domain.LockGoal
import com.duljah.app.domain.LockItem
import com.duljah.app.domain.LockStatus
import com.duljah.app.domain.PlanUnit
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.QuranGoal
import com.duljah.app.domain.SharedAmal
import com.duljah.app.lock.SafeApps
import com.duljah.app.ui.amal.partName
import com.duljah.app.ui.components.BackButton
import com.duljah.app.ui.components.CardPage
import com.duljah.app.ui.components.DeepPanel
import com.duljah.app.ui.components.FocusDoor
import com.duljah.app.ui.components.MainButton
import com.duljah.app.ui.components.starPattern
import com.duljah.app.ui.lock.Way
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.comma
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.shortTime
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.snug
import com.duljah.app.ui.today.nameOf
import com.duljah.app.ui.today.rememberToday
import com.duljah.app.ui.today.unitText
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An app the user may choose, with the icon and the name it has on this phone. */
internal class AppRow(val packageName: String, val label: String, val icon: ImageBitmap, val messaging: Boolean)

/** Null while Android is asked for the apps of the phone. */
@Composable
internal fun rememberApps(): List<AppRow>? {
    val context = LocalContext.current
    val apps by produceState<List<AppRow>?>(null) {
        value = withContext(Dispatchers.IO) {
            SafeApps.choosable(context).map { AppRow(it.packageName, it.label, it.icon.toBitmap(144, 144).asImageBitmap(), it.messaging) }
        }
    }
    return apps
}

/** Names one after the other, the last one joined as in a sentence. */
@Composable
internal fun joined(names: List<String>): String =
    if (names.size < 2) names.firstOrNull().orEmpty() else stringResource(R.string.list_and, names.dropLast(1).joinToString(), names.last())

/** The names that fit in a row, and how many more there are. */
@Composable
internal fun few(names: List<String>): String =
    if (names.size <= 3) names.joinToString() else stringResource(R.string.list_more, names.take(2).joinToString(), localNumber(names.size - 2))

internal enum class PlaceKind { READ, COUNT, TODAY }

/** Where a goal is done. [route] is the page of its counter. */
internal data class GoalPlace(val kind: PlaceKind, val route: String? = null)

/** An Amal or a commitment that is counted has a page of its own; what is only ticked is ticked on Today. */
internal fun placeOf(item: LockItem, amal: List<AmalEntity>, logs: Map<Long, Int>, makeUps: List<MakeUpEntity>): GoalPlace = when (item.goal) {
    LockGoal.QURAN, LockGoal.KHATM -> GoalPlace(PlaceKind.READ)
    LockGoal.AMAL -> amal.filter { it.lockTarget && it.name == item.name && it.dailyTarget == (item.shared?.target ?: item.progress.target) }
        // Two may have the same name and target; the count tells them apart. Of a shared one the page is known without it.
        .let { same -> same.firstOrNull { (logs[it.id] ?: 0) == (item.shared?.done ?: item.progress.done) } ?: same.firstOrNull { item.shared != null } }
        ?.takeIf { it.kind == AmalKind.COUNTER }?.let { GoalPlace(PlaceKind.COUNT, MainActivity.counterOf(it.id)) }
    LockGoal.MAKE_UP -> makeUps.firstOrNull { it.name == item.name && it.target == item.progress.target && it.done == item.progress.done }
        ?.takeIf { it.kind == AmalKind.COUNTER }?.let { GoalPlace(PlaceKind.COUNT, MainActivity.makeUpOf(it.id)) }
} ?: GoalPlace(PlaceKind.TODAY)

/** A goal that comes first today, in the user's words. [left] is what is still open of it. */
internal class FirstGoal(val item: LockItem, val name: String, @param:DrawableRes val icon: Int, val left: String, val place: GoalPlace) {
    val done: Boolean get() = item.progress.complete
}

/** With which prayer the next part of a shared Amal begins, in words. */
internal class NextPart(val prayer: String, val time: String)

/** When a goal comes first again after all that is due now is done; null when nothing more comes today. */
@Composable
internal fun nextPart(app: DuljahApp, status: LockStatus?): NextPart? =
    // A part that begins changes the status, and with it this.
    nextPart(app, remember(status) { status?.next(Instant.now()) })

@Composable
internal fun nextPart(app: DuljahApp, next: Pair<Prayer, Instant>?): NextPart? {
    val place by app.prayerPrefs.choices.collectAsStateWithLifecycle(null)
    val zone = place?.zone ?: return null
    return next?.let { (prayer, at) -> NextPart(stringResource(nameOf(prayer)), shortTime(at.atZone(zone).toLocalTime())) }
}

/** What is due of a shared Amal: the part by its name, or how many there are. Null when nothing is due. */
@Composable
internal fun partsDue(shared: SharedAmal, now: Instant): String? = when (val open = shared.open(now)) {
    0 -> null
    1 -> stringResource(partName(shared.part!!))
    else -> stringResource(R.string.part_together, localNumber(open))
}

/** Null while today's goals are not known. */
@Composable
internal fun rememberFirstGoals(app: DuljahApp, status: LockStatus?): List<FirstGoal>? {
    val day = rememberToday()
    val goal by app.goals.quranGoal.collectAsStateWithLifecycle(QuranGoal.DEFAULT)
    val plan by app.goals.khatmPlan.collectAsStateWithLifecycle(null)
    val amal by app.goals.activeAmal.collectAsStateWithLifecycle(emptyList())
    val logs by remember(day) { app.goals.amalForLock(day) }.collectAsStateWithLifecycle(emptyMap())
    val makeUps by remember(day) { app.lockLog.makeUps(day) }.collectAsStateWithLifecycle(emptyList())
    return status?.items?.map { firstGoal(it, goal, plan?.unit, placeOf(it, amal, logs, makeUps)) }
}

@Composable
private fun firstGoal(item: LockItem, goal: QuranGoal, planUnit: PlanUnit?, place: GoalPlace): FirstGoal {
    val left = localNumber((item.progress.target - item.progress.done).coerceAtLeast(0))
    return FirstGoal(
        item, nameOf(item),
        when (item.goal) {
            LockGoal.QURAN -> R.drawable.ic_quran
            LockGoal.KHATM -> R.drawable.ic_flag
            else -> if (place.kind == PlaceKind.COUNT) R.drawable.ic_beads else R.drawable.ic_amal
        },
        when {
            item.goal == LockGoal.QURAN -> stringResource(R.string.gate_left, left, unitText(goal.unit))
            item.goal == LockGoal.KHATM -> stringResource(R.string.gate_left, left, stringResource(if (planUnit == PlanUnit.AYAHS) R.string.unit_ayahs else R.string.unit_pages))
            item.shared != null -> listOfNotNull(partsDue(item.shared, remember(item) { Instant.now() }), stringResource(R.string.hand_left, left)).joinToString(comma())
            place.kind == PlaceKind.COUNT -> stringResource(R.string.gate_left_times, left)
            else -> stringResource(R.string.today_adhkar_open)
        },
        place,
    )
}

/** The icon of an app as it is on this phone; null stands for any app. [held]: a small lock on it says that it waits. */
@Composable
internal fun AppIcon(icon: ImageBitmap?, size: Dp, modifier: Modifier = Modifier, ground: Color = Color.Transparent, held: Boolean = false) = Box(modifier) {
    val shape = RoundedCornerShape(size * 0.27f)
    if (icon != null) Image(icon, null, Modifier.size(size).background(ground, shape))
    else Box(Modifier.size(size).background(Palette.Mint, shape), Alignment.Center) { Icon(painterResource(R.drawable.ic_play), null, Modifier.size(size * 0.6f), tint = Palette.OnMint) }
    val badge = size * 0.42f
    if (held) Box(Modifier.align(Alignment.BottomEnd).offset(5.dp, 5.dp).size(badge + 4.dp).background(ground, CircleShape), Alignment.Center) {
        Box(Modifier.size(badge).background(Color.White, CircleShape), Alignment.Center) { Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(badge * 0.62f), tint = Palette.Emerald) }
    }
}

/** A few apps, one over the edge of the other; [held] puts the lock on the last. */
@Composable
internal fun AppStack(apps: List<AppRow>, size: Dp, ground: Color, modifier: Modifier = Modifier, held: Boolean = false, most: Int = 2) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(-size * 0.2f)) {
        val shown = apps.take(most)
        shown.forEachIndexed { i, a ->
            Box(Modifier.background(ground, RoundedCornerShape(size * 0.3f)).padding(vertical = 2.dp).padding(start = if (i > 0) 2.dp else 0.dp)) { AppIcon(a.icon, size, ground = ground, held = held && i == shown.lastIndex) }
        }
    }

/** The way from one thing on a line to the next: a line of light once it is open, dots until then. */
@Composable
internal fun RowScope.Way(open: Boolean) {
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.weight(1f).widthIn(min = 8.dp).height(3.dp)) {
        val y = size.height / 2
        val from = if (mirrored) size.width else 0f
        if (open) drawLine(Palette.Glow, Offset(0f, y), Offset(size.width, y), size.height)
        else {
            val step = size.height * 2
            var x = size.height / 2
            while (x < size.width) { drawCircle(Palette.Way, size.height / 2, Offset(if (mirrored) from - x else x, y)); x += step }
        }
    }
}

/** How it works, in one picture: the app is touched, the goal comes first, the app opens. */
@Composable
internal fun FocusPicture(modifier: Modifier = Modifier) = DeepPanel(modifier) {
    Column(Modifier.starPattern(Palette.Mint.copy(alpha = 0.22f)).padding(start = 14.dp, end = 14.dp, top = 24.dp, bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp).clearAndSetSemantics { }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            AppIcon(null, 62.dp, ground = Palette.Deep, held = true)
            Way(false)
            FocusDoor(0.5f, Modifier.size(112.dp, 150.dp), line = 4.dp) { Icon(painterResource(R.drawable.ic_quran), null, Modifier.padding(top = 48.dp).size(34.dp), tint = Palette.Deep) }
            Way(true)
            AppIcon(null, 62.dp)
        }
        val steps = listOf(R.string.focus_picture_1, R.string.focus_picture_2, R.string.focus_picture_3)
        // Three columns are too narrow for the words when the letters are large.
        if (LocalDensity.current.fontScale > 1.3f) steps.forEachIndexed { i, text ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
                Text(localNumber(i + 1), style = MaterialTheme.typography.bodyMedium.snug(20.sp), fontWeight = FontWeight.SemiBold, color = Palette.Glow)
                Text(stringResource(text), style = MaterialTheme.typography.bodyMedium.snug(20.sp), color = Color.White)
            }
        } else Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(6.dp)) {
            steps.forEachIndexed { i, text ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(localNumber(i + 1), style = MaterialTheme.typography.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = Palette.Glow)
                    Text(stringResource(text), style = MaterialTheme.typography.bodyMedium.snug(20.sp), textAlign = TextAlign.Center, color = Color.White)
                }
            }
        }
    }
}

/** A page with something fixed at its foot. [step] is one of three, or null for a page that only changes something. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FootPage(title: String?, step: Int?, onBack: (() -> Unit)?, foot: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) = CardPage { Scaffold(
    topBar = {
        if (step != null) Row(
            Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets).fillMaxWidth().height(64.dp).padding(start = 4.dp, end = 20.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            if (onBack != null) BackButton(onBack)
            val said = stringResource(R.string.focus_step_of, localNumber(step), localNumber(3))
            Row(Modifier.weight(1f).semantics { contentDescription = said }, Arrangement.spacedBy(6.dp)) {
                for (i in 1..3) Box(Modifier.weight(1f).height(5.dp).background(MaterialTheme.colorScheme.let { if (i <= step) it.primary else it.surfaceContainerHighest }, CircleShape))
            }
            Text(localNumber(step) + "/" + localNumber(3), Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (title != null) TopAppBar(title = { Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }, navigationIcon = { if (onBack != null) BackButton(onBack) })
    },
    bottomBar = {
        // With very large letters the foot would hide the page, so that it stands at the end of it instead.
        if (LocalDensity.current.fontScale <= FOOT_FITS) Foot(foot)
    },
) { padding ->
    Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth().padding(horizontal = Space.edge).padding(bottom = 16.dp), content = content)
        if (LocalDensity.current.fontScale > FOOT_FITS) Foot(foot)
    }
} }

private const val FOOT_FITS = 1.3f

@Composable
private fun Foot(content: @Composable ColumnScope.() -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).drawBehind { drawLine(line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .windowInsetsPadding(NavigationBarDefaults.windowInsets).padding(horizontal = Space.edge).padding(top = 14.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { Column(Modifier.widthIn(max = Space.maxWidth).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, content = content) }
}

/** The question of a page and the quieter line under it. */
@Composable
internal fun Asked(title: String, text: String?, modifier: Modifier = Modifier, large: Boolean = false, middle: Boolean = false) = Column(
    modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), if (middle) Alignment.CenterHorizontally else Alignment.Start,
) {
    val align = if (middle) TextAlign.Center else null
    // In the middle no single word is left over on the last line.
    val lines = if (middle) LineBreak.Heading else LineBreak.Unspecified
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.let { if (large) it.headlineLarge else it.headlineMedium }.snug(), textAlign = align)
    if (text != null) Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineBreak = lines).snug(21.6.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align)
}

/** Phone, SMS and emergency calls are never held back; said wherever apps are. */
@Composable
internal fun PhoneNote(@StringRes text: Int, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
    Icon(painterResource(R.drawable.ic_phone), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    Text(stringResource(text), Modifier.padding(start = 8.dp).weight(1f, fill = false), style = MaterialTheme.typography.bodySmall.snug(), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun WideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) = MainButton(text, onClick, modifier.fillMaxWidth(), enabled)

@Composable
internal fun PlainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) =
    TextButton(onClick, modifier.heightIn(min = 48.dp)) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.padding(end = 6.dp).size(20.dp))
        Text(text, textAlign = TextAlign.Center)
    }

/** The one button of a deep panel or of the lock screen. */
@Composable
internal fun MintButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, high: Dp = 52.dp) = Button(
    onClick, modifier.fillMaxWidth().heightIn(min = high), colors = ButtonDefaults.buttonColors(Palette.Mint, Palette.OnMint), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
) { Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = if (high > 52.dp) 18.sp else 16.sp), textAlign = TextAlign.Center) }

/** The round mark of the one answer that is chosen. */
@Composable
internal fun RoundMark(chosen: Boolean) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.size(24.dp).border(2.dp, if (chosen) c.primary else c.outline, CircleShape), Alignment.Center) {
        if (chosen) Box(Modifier.size(12.dp).background(c.primary, CircleShape))
    }
}

/** A framed answer that can be chosen: tonal with a strong frame when it is. */
@Composable
internal fun Modifier.framed(chosen: Boolean, corner: Dp = 22.dp): Modifier = MaterialTheme.colorScheme.let { c ->
    val shape = RoundedCornerShape(corner)
    clip(shape).background(if (chosen) c.surfaceContainerLow else Color.Transparent).border(2.dp, if (chosen) c.primary else c.surfaceContainerHighest, shape)
}

/** A goal or an app of a list, with a square mark. */
@Composable
internal fun PickRow(name: String, text: String, @DrawableRes icon: Int, chosen: Boolean, onChange: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().framed(chosen).toggleable(chosen, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).background(if (chosen) c.primary else c.surfaceContainerLow, CircleShape), Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(23.dp), tint = if (chosen) c.onPrimary else c.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium.snug(), fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodySmall.snug(), color = c.onSurfaceVariant)
        }
        val mark = RoundedCornerShape(7.dp)
        Box(Modifier.size(24.dp).then(if (chosen) Modifier.background(c.primary, mark) else Modifier.border(2.dp, c.outline, mark)), Alignment.Center) {
            if (chosen) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(20.dp), tint = c.onPrimary)
        }
    }
}

/** A step that is done. */
@Composable
internal fun DoneMark(size: Dp = 32.dp) = Box(Modifier.size(size).background(MaterialTheme.colorScheme.primary, CircleShape), Alignment.Center) {
    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.onPrimary)
}
