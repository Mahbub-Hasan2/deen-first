// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deenfirst.R
import app.deenfirst.content.QuranData
import app.deenfirst.content.QuranIndex
import app.deenfirst.domain.GoalProgress
import app.deenfirst.domain.KhatmMath
import app.deenfirst.ui.components.DayLight
import app.deenfirst.ui.components.MainButton
import app.deenfirst.ui.components.pageLight
import app.deenfirst.ui.components.path
import app.deenfirst.ui.theme.Space
import app.deenfirst.ui.theme.snug
import app.deenfirst.ui.today.cardTones

// The door of design/reference/16-Juz.html, 56 wide and 70 high: its frame, and the opening the light falls into.
private const val WIDE = 56f
private const val HIGH = 70f
private class JuzShape(frame: String, opening: String, val line: Float, val top: Float, val bottom: Float, val wide: Float = WIDE, val high: Float = HIGH) {
    val frame = path(frame)
    val opening = path(opening)
    /** Where the light begins when [share] of the door is lit. */
    fun light(share: Float) = bottom - share.coerceIn(0f, 1f) * (bottom - top)
}
private val plain by lazy {
    JuzShape(
        "M5.9 69.0Q1.0 69.0 1.0 64.1V28.7C1.0 15.2 12.9 9.9 28.0 1.8C43.1 9.9 55.0 15.2 55.0 28.7V64.1Q55.0 69.0 50.1 69.0Z",
        "M9.0 65.8Q4.8 65.8 4.8 61.6V30.2C4.8 18.3 15.0 13.5 28.0 6.4C41.0 13.5 51.2 18.3 51.2 30.2V61.6Q51.2 65.8 47.0 65.8Z", 2f, 6.4f, 65.8f,
    )
}
private val chosen by lazy {
    JuzShape(
        "M6.5 68.2Q1.8 68.2 1.8 63.5V29.2C1.8 16.2 13.3 11.0 28.0 3.1C42.7 11.0 54.2 16.2 54.2 29.2V63.5Q54.2 68.2 49.5 68.2Z",
        "M11.9 62.7Q8.4 62.7 8.4 59.1V31.8C8.4 21.5 17.0 17.4 28.0 11.2C39.0 17.4 47.6 21.5 47.6 31.8V59.1Q47.6 62.7 44.1 62.7Z", 3.5f, 11.2f, 62.7f,
    )
}
private val small by lazy {
    JuzShape(
        "M5.3 61.0Q1.0 61.0 1.0 56.7V25.5C1.0 13.6 11.6 8.9 25.0 1.8C38.4 8.9 49.0 13.6 49.0 25.5V56.7Q49.0 61.0 44.7 61.0Z",
        "M8.4 57.8Q4.8 57.8 4.8 54.2V27.0C4.8 16.7 13.7 12.6 25.0 6.4C36.3 12.6 45.2 16.7 45.2 27.0V54.2Q45.2 57.8 41.6 57.8Z", 2f, 6.4f, 57.8f, 50f, 62f,
    )
}
private val Strong = Color(0xFFFFC766)

/** The 30 parts as doors. The light in each is the share read in the Khatm; a touch chooses one, and the panel above opens it. */
@Composable
internal fun JuzTab(data: QuranData, read: Set<Int>, start: Int, top: GreenTop, list: LazyListState, moved: () -> Float, onOpen: (Int) -> Unit) =
    GreenPage(top, list, moved) { item(key = "doors") { JuzDoors(data, read, start, onOpen) } }

@Composable
private fun JuzDoors(data: QuranData, read: Set<Int>, start: Int, onOpen: (Int) -> Unit) {
    val index = data.index
    var open by rememberSaveable { mutableIntStateOf(start) }
    val progress = remember(read) { KhatmMath.juzProgress(index, read) }
    Column(OnSheet.padding(horizontal = Space.edge).padding(top = 10.dp)) {
        JuzPanel(index, open, progress[open - 1]) { onOpen(index.juzStart(open)) }
        BoxWithConstraints(Modifier.padding(top = 14.dp)) {
            val columns = if (maxWidth >= 560.dp) 10 else 5
            Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
                progress.withIndex().chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (i, p) -> JuzDoor(i + 1, p, open == i + 1, Modifier.weight(1f)) { open = i + 1 } }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.quran_doors_note), Modifier.fillMaxWidth().padding(top = 12.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun JuzPanel(index: QuranIndex, juz: Int, p: GoalProgress, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val first = index.juzStart(juz)
    FlowRow(
        Modifier.fillMaxWidth().background(cardTones().card, RoundedCornerShape(24.dp)).padding(start = 18.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
        Arrangement.spacedBy(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).widthIn(min = 150.dp)) {
            Text(stringResource(R.string.quran_juz_n, localNumber(juz)), Modifier.semantics { heading() }, style = type.titleLarge.copy(fontSize = 20.sp).snug())
            Text(
                suraName(index.suraOf(first)) + comma() + stringResource(R.string.quran_ayah_from, localNumber(index.ayaOf(first))) + comma() + stringResource(R.string.quran_page_n, localNumber(index.pageOf(first))),
                style = type.bodySmall.snug(), color = c.onSurfaceVariant,
            )
            Text(stringResource(R.string.khatm_ayahs, localNumber(p.done), localNumber(p.target)), style = type.bodySmall.snug(), fontWeight = FontWeight.SemiBold, color = c.primary)
        }
        MainButton(stringResource(R.string.quran_open_juz), onOpen)
    }
}

@Composable
private fun JuzDoor(juz: Int, p: GoalProgress, open: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val door = if (open) chosen else plain
    val label = stringResource(R.string.quran_juz_n, localNumber(juz)) + comma() + stringResource(R.string.khatm_ayahs, localNumber(p.done), localNumber(p.target))
    Box(
        modifier.heightIn(min = 74.dp).background(if (open) cardTones().card else Color.Transparent, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(6.dp))
            .selectable(open, role = Role.RadioButton, onClick = onClick).clearAndSetSemantics { contentDescription = label; selected = open; role = Role.RadioButton; onClick(null) { onClick(); true } }
            .padding(vertical = 2.dp),
        Alignment.Center,
    ) { LitDoor(door, juz, p, open, 17f) }
}

/** The 30 parts on the page of the Khatm. A touch opens the first ayah of a part that is not read yet. */
@Composable
internal fun SmallJuzDoors(progress: List<GoalProgress>, onOpen: (Int) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    progress.withIndex().chunked(6).forEach { row ->
        Row {
            row.forEach { (i, p) ->
                val label = stringResource(R.string.khatm_juz_progress, localNumber(i + 1), localNumber(p.done), localNumber(p.target))
                Box(
                    Modifier.weight(1f).heightIn(min = 66.dp).clip(RoundedCornerShape(6.dp)).clickable { onOpen(i + 1) }
                        .clearAndSetSemantics { contentDescription = label; role = Role.Button; onClick { onOpen(i + 1); true } },
                    Alignment.Center,
                ) { LitDoor(small, i + 1, p, false, 15f) }
            }
        }
    }
}

@Composable
private fun LitDoor(door: JuzShape, juz: Int, p: GoalProgress, strong: Boolean, letters: Float) {
    val c = MaterialTheme.colorScheme
    val light = pageLight()
    val foot = if (strong && light === DayLight) Strong else light.foot
    val lit = if (p.done > 0) door.light(p.fraction) else door.high
    Box(
        Modifier.size(door.wide.dp, door.high.dp).drawBehind {
            scale(density, density, Offset.Zero) {
                drawPath(door.opening, c.primary.copy(alpha = 0.09f))
                if (lit < door.high) clipPath(door.opening) { drawRect(Brush.verticalGradient(listOf(light.top, foot), lit, door.bottom), Offset(0f, lit), Size(door.wide, door.high - lit)) }
                drawPath(door.frame, c.primary, style = Stroke(door.line))
            }
        },
    ) {
        // In the ink of the light on it and in the ink of the page above it, so that the number can be read in both themes.
        Number(localNumber(juz), c.onSurface, 0f, lit, letters)
        Number(localNumber(juz), light.ink, lit, door.high, letters)
    }
}

/** The part of the number that lies between [from] and [to] in the height of the door. */
@Composable
private fun Number(text: String, ink: Color, from: Float, to: Float, letters: Float) = Box(
    Modifier.fillMaxSize().drawWithContent { clipRect(top = from * density, bottom = to * density) { this@drawWithContent.drawContent() } }.padding(top = 12.dp), Alignment.Center,
) { Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = letters.sp, fontWeight = FontWeight.SemiBold).snug(), color = ink, maxLines = 1, softWrap = false) }
