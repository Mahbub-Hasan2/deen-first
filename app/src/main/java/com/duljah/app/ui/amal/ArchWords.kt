// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.amal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duljah.app.R
import com.duljah.app.ui.quran.localNumber
import com.duljah.app.ui.theme.Green
import com.duljah.app.ui.theme.Palette
import com.duljah.app.ui.theme.snug

/** What stands in the arch when nothing is counted there. [counters]: whether there is a counter that could be counted further. */
@Composable
internal fun ArchWords(what: InArch, counters: Boolean) {
    val (title, text) = when (what) {
        InArch.AllDone -> stringResource(R.string.amal_all_done) to if (counters) stringResource(R.string.amal_all_done_text) else null
        is InArch.Left -> stringResource(R.string.amal_left, localNumber(what.open)) to stringResource(R.string.amal_left_text)
        InArch.Resting -> stringResource(R.string.amal_all_paused) to null
        InArch.None -> stringResource(R.string.amal_first) to stringResource(R.string.amal_first_text)
        is InArch.Counter -> return
    }
    Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        when (what) {
            InArch.AllDone -> Done()
            is InArch.Left -> Mark(R.drawable.ic_amal)
            InArch.Resting -> Mark(R.drawable.ic_pause)
            else -> Mark(R.drawable.ic_beads)
        }
        Text(title, Modifier.padding(top = 14.dp), Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold).snug())
        if (text != null) Text(text, Modifier.padding(top = 2.dp, start = 10.dp, end = 10.dp), Green.ON_TABS, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp).snug(20.25.sp))
    }
}

@Composable
private fun Mark(icon: Int) = Icon(painterResource(icon), null, Modifier.padding(top = 14.dp).size(52.dp), tint = Palette.Glow)

@Composable
private fun Done() = Canvas(Modifier.padding(top = 6.dp).size(80.dp)) {
    val ring = 2.dp.toPx()
    drawCircle(Palette.Glow, size.width / 2 - ring / 2, style = Stroke(ring))
    val u = 42.dp.toPx() / 24
    val tick = Path().apply { moveTo(5.5f, 12.5f); lineTo(9.8f, 16.8f); lineTo(18.8f, 7.5f) }
    translate(center.x - 12 * u, center.y - 12 * u) { scale(u, u, Offset.Zero) { drawPath(tick, Palette.Glow, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
}
