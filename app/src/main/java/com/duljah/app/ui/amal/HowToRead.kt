// SPDX-License-Identifier: GPL-3.0-or-later
// The choice in the form of an Amal: at any time, or shared out over the five prayers. A personal plan of the user.
package com.duljah.app.ui.amal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.domain.AmalParts
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Space
import com.duljah.app.ui.theme.rowName
import com.duljah.app.ui.theme.snug

/** [target] is null while no usable number is typed. Without a [place] the shared choice leads to the settings of the place. */
@Composable
internal fun HowToRead(shared: Boolean, target: Int?, place: Boolean, onPlace: () -> Unit, onShared: (Boolean) -> Unit) = Column(Modifier.padding(horizontal = Space.inside)) {
    val enough = target == null || target >= AmalParts.LEAST
    val chosen = shared && enough
    Text(
        stringResource(R.string.amal_how), Modifier.padding(top = 10.dp, bottom = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.rowName.copy(fontWeight = FontWeight.SemiBold).snug(),
    )
    val both = @Composable { card: Modifier ->
        Choice(R.string.amal_any_time, stringResource(R.string.amal_any_time_text), !chosen, 0f, card.selectable(!chosen, role = Role.RadioButton) { onShared(false) })
        val text = stringResource(if (!place) R.string.amal_shared_place else if (!enough) R.string.amal_shared_least else R.string.amal_shared_text)
        Choice(
            R.string.amal_shared, text, chosen, GAP,
            if (place) card.selectable(chosen, enabled = enough, role = Role.RadioButton) { onShared(true) } else card.clickable(role = Role.Button, onClick = onPlace),
        )
    }
    val large = LocalDensity.current.fontScale > 1.3f
    if (large) Column(Modifier.selectableGroup(), Arrangement.spacedBy(10.dp)) { both(Modifier.fillMaxWidth()) }
    else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), Arrangement.spacedBy(10.dp)) { both(Modifier.weight(1f).fillMaxHeight()) }
    if (chosen) {
        Parts(target, large)
        Text(stringResource(R.string.amal_shared_early), Modifier.padding(top = 8.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(19.sp))
    }
}

/** The spaces in the ring of the shared choice, in degrees. */
private const val GAP = 26f

@Composable
private fun Choice(name: Int, text: String, chosen: Boolean, gap: Float, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    // The touch comes last, inside the shape.
    Column(
        Modifier.clip(shape).then(modifier).background(if (chosen) c.primary.copy(alpha = .11f) else calm())
            .then(if (chosen) Modifier.border(2.dp, c.primary, shape) else Modifier).heightIn(min = 64.dp).padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Canvas(Modifier.size(26.dp)) { ring(c.primary, gap) }
            Canvas(Modifier.size(22.dp)) { mark(chosen, if (chosen) c.primary else c.outline, c.onPrimary) }
        }
        Text(stringResource(name), Modifier.padding(top = 6.dp), color = c.onSurface, style = MaterialTheme.typography.rowName.copy(fontWeight = FontWeight.SemiBold).snug())
        Text(text, color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(18.sp))
    }
}

/** A quiet field on a sheet; in the dark the usual one could not be told from the sheet. */
@Composable
internal fun calm(): Color = MaterialTheme.colorScheme.run { if (surfaceContainerHigh.luminance() > .5f) surfaceContainerLow else onSurface.copy(alpha = .07f) }

/** A whole ring, or five pieces of one. */
private fun DrawScope.ring(color: Color, gap: Float) {
    val u = size.width / 24
    val at = Offset(3.5f * u, 3.5f * u)
    val whole = Size(17 * u, 17 * u)
    if (gap == 0f) drawArc(color, 0f, 360f, false, at, whole, style = Stroke(1.7f * u))
    else repeat(AmalParts.COUNT) { drawArc(color, -90 + gap / 2 + it * 72, 72 - gap, false, at, whole, style = Stroke(2.2f * u, cap = StrokeCap.Round)) }
}

private fun DrawScope.mark(chosen: Boolean, color: Color, tick: Color) {
    val u = size.width / 22
    if (!chosen) return drawCircle(color, 9.25f * u, style = Stroke(1.5f * u))
    drawCircle(color, 11 * u)
    drawPath(Path().apply { moveTo(6.5f * u, 11.3f * u); lineTo(9.5f * u, 14.3f * u); lineTo(15.5f * u, 7.8f * u) }, tick, style = Stroke(2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The five parts with their real numbers; they follow the target while it is typed. */
@Composable
private fun Parts(target: Int?, large: Boolean) {
    val c = MaterialTheme.colorScheme
    val sizes = target?.let(AmalParts::sizes)
    val quiet = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp).snug(17.5.sp)
    val strong = MaterialTheme.typography.rowName.copy(fontWeight = FontWeight.SemiBold).snug(20.sp)
    val ground = Modifier.padding(top = 10.dp).fillMaxWidth().background(calm(), MaterialTheme.shapes.medium)
    val number = @Composable { i: Int, m: Modifier -> Text(sizes?.let { localNumber(it[i]) } ?: "–", m, c.primary, maxLines = 1, softWrap = false, textAlign = TextAlign.Center, style = strong) }
    if (large) Column(ground.padding(16.dp, 12.dp), Arrangement.spacedBy(4.dp)) {
        AmalParts.PRAYERS.forEachIndexed { i, p ->
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.SpaceBetween, Alignment.CenterVertically) { Text(stringResource(nameOf(p)), color = c.onSurfaceVariant, style = quiet); number(i, Modifier) }
        }
    } else Row(ground.padding(8.dp, 12.dp)) {
        AmalParts.PRAYERS.forEachIndexed { i, p ->
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(nameOf(p)), color = c.onSurfaceVariant, maxLines = 1, softWrap = false, textAlign = TextAlign.Center, style = quiet)
                number(i, Modifier)
            }
        }
    }
}
