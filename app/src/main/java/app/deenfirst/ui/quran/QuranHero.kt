// SPDX-License-Identifier: GPL-3.0-or-later
// The top of the Quran tab: the open book at the reader's place, and how far today and the Khatm are.
package app.deenfirst.ui.quran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.data.GoalRepository
import app.deenfirst.domain.DailyGoalMath
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.QuranGoal
import app.deenfirst.ui.components.DeepPanel
import app.deenfirst.ui.components.outset
import app.deenfirst.ui.components.starPattern
import app.deenfirst.ui.progress.khatmPercent
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.rowName
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.rememberToday
import app.deenfirst.ui.today.unitText
import kotlinx.coroutines.flow.combine

/** Today's reading goal and how much of it is done; null until both are known. */
@Composable
internal fun rememberReading(goals: GoalRepository, index: QuranIndex): Pair<QuranGoal, GoalProgress>? {
    val day = rememberToday()
    val reading by remember(goals, index, day) {
        combine(goals.quranGoal, goals.ayahsReadOn(day), goals.secondsOn(day)) { goal, ayahs, seconds -> goal to DailyGoalMath.progress(goal, index, ayahs, seconds) }
    }.collectAsStateWithLifecycle(null)
    return reading
}

/** The Mushaf open at [last], or at its first page for someone who has not read here yet. */
@Composable
internal fun BookPanel(data: QuranData, last: Int, onRead: () -> Unit, onSuras: () -> Unit) {
    val index = data.index
    val type = MaterialTheme.typography
    DeepPanel(Modifier.padding(horizontal = Space.edge)) {
        Column(
            Modifier.starPattern(Palette.Mint.copy(alpha = 0.22f)).lamp().padding(horizontal = Space.inside).padding(top = if (last < 0) 22.dp else 18.dp, bottom = if (last < 0) 10.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (last >= 0) {
                val sura = index.suraOf(last)
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(suraName(sura), Modifier.semantics { heading() }, style = type.headlineLarge.snug())
                        Text(
                            stringResource(R.string.quran_ayah_n, localNumber(index.ayaOf(last))) + ", " + stringResource(R.string.quran_page_n, localNumber(index.pageOf(last))) +
                                ", " + stringResource(R.string.quran_juz_n, localNumber(index.juzOf(last))),
                            style = type.bodyMedium.snug(), color = Palette.OnDeep,
                        )
                    }
                    if (!isArabicUi()) ArabicName(sura.name, 44.sp, Modifier.padding(start = 12.dp).widthIn(max = 150.dp), Palette.Glow)
                }
            }
            val right = rightPage(if (last < 0) 1 else index.pageOf(last))
            OpenBook(
                data, last.takeIf { it >= 0 },
                if (last < 0) stringResource(R.string.quran_book_start, localNumber(right), localNumber(right + 1))
                else stringResource(R.string.quran_book, localNumber(right), localNumber(right + 1), localNumber(index.ayaOf(last))),
                onClick = onRead,
            )
            if (last < 0) {
                Text(stringResource(R.string.quran_start), Modifier.padding(top = 12.dp).semantics { heading() }, style = type.headlineLarge.copy(fontSize = 27.sp).snug(), textAlign = TextAlign.Center)
                Text(stringResource(R.string.quran_start_text), Modifier.padding(top = 4.dp, bottom = 16.dp), style = type.bodyMedium, color = Palette.OnDeep, textAlign = TextAlign.Center)
            } else Spacer(Modifier.height(13.dp))
            Button(
                onRead, Modifier.fillMaxWidth().heightIn(min = 52.dp), colors = ButtonDefaults.buttonColors(Color.White, Palette.Emerald), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
            ) { Text(stringResource(if (last < 0) R.string.quran_start_fatiha else R.string.quran_read_here), textAlign = TextAlign.Center) }
            if (last < 0) TextButton(onSuras, Modifier.fillMaxWidth().heightIn(min = 52.dp), colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                Text(stringResource(R.string.quran_other_sura), textAlign = TextAlign.Center)
            }
        }
    }
}

/** A warm light behind the upper half of the book. */
private fun Modifier.lamp() = drawBehind {
    val middle = Offset(size.width / 2, 190.dp.toPx())
    val high = 150.dp.toPx()
    scale(4f / 3f, 1f, middle) { drawCircle(Brush.radialGradient(listOf(Lamp.copy(alpha = 0.55f), Lamp.copy(alpha = 0f)), middle, high), high, middle) }
}

private val Lamp = Color(0xFFFFD98A)

/** Today's amount, and the Khatm with one bar for each of the 30 parts. [juz] is empty while the Khatm has not begun. */
@Composable
internal fun Amounts(reading: Pair<QuranGoal, GoalProgress>?, read: Int, juz: List<GoalProgress>, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    // With large letters the two stand below each other.
    val below = LocalDensity.current.fontScale > 1.3f
    val today: @Composable (Modifier) -> Unit = { modifier ->
        Row(modifier.heightIn(min = 74.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            RoundShare(reading?.second?.fraction ?: 0f, 50.dp, 5.dp) { Icon(painterResource(R.drawable.ic_quran), null, Modifier.size(22.dp), tint = c.primary) }
            if (reading != null) Column {
                val (goal, p) = reading
                Text(localNumber(p.done.coerceAtMost(p.target)) + "/" + localNumber(p.target), style = type.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold).snug())
                Text(stringResource(R.string.quran_amount_today, unitText(goal.unit)), style = type.bodySmall.snug(), color = c.onSurfaceVariant)
            }
        }
    }
    val khatm: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, Arrangement.Center) {
            Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.khatm_title), Modifier.weight(1f), style = type.rowName.snug(), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.khatm_percent, khatmPercent(read)), style = type.bodyMedium.snug(), fontWeight = FontWeight.SemiBold, color = c.primary)
            }
            JuzBars(juz)
        }
    }
    val line = c.outlineVariant
    val row = Modifier.padding(horizontal = Space.edge).padding(top = 12.dp).fillMaxWidth().outset(10.dp).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp)
    if (below) Column(row.padding(bottom = 8.dp)) { today(Modifier); khatm(Modifier) }
    else Row(row.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        today(Modifier.widthIn(min = 132.dp))
        khatm(
            Modifier.weight(1f).fillMaxHeight().drawBehind {
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width else 0f
                drawLine(line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            }.padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun JuzBars(juz: List<GoalProgress>) {
    val c = MaterialTheme.colorScheme
    Spacer(
        Modifier.fillMaxWidth().height(26.dp).drawBehind {
            val gap = 2.dp.toPx()
            val wide = (size.width - gap * (JUZ - 1)) / JUZ
            val round = CornerRadius(3.dp.toPx().coerceAtMost(wide / 2))
            for (i in 0 until JUZ) {
                val x = (wide + gap) * if (layoutDirection == LayoutDirection.Rtl) JUZ - 1 - i else i
                drawRoundRect(c.surfaceContainerHighest, Offset(x, 0f), Size(wide, size.height), round)
                val part = juz.getOrNull(i) ?: continue
                // The first ayahs show too.
                if (part.done > 0) (size.height * part.fraction).coerceAtLeast(2.dp.toPx()).let { drawRoundRect(c.primary, Offset(x, size.height - it), Size(wide, it), round) }
            }
        },
    )
}

private const val JUZ = 30

/** A ring that is filled as far as [share], with something small in its middle. The words beside it say the same. */
@Composable
internal fun RoundShare(share: Float, size: Dp, line: Dp, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).drawBehind {
            val width = line.toPx()
            val area = Size(this.size.width - width, this.size.height - width)
            val from = Offset(width / 2, width / 2)
            drawArc(c.surfaceContainerHighest, 0f, 360f, false, from, area, style = Stroke(width))
            if (share > 0f) drawArc(c.primary, -90f, 360f * share.coerceAtMost(1f), false, from, area, style = Stroke(width, cap = StrokeCap.Round))
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}
