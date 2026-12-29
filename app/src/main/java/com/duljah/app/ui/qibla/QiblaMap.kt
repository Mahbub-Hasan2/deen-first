// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.duljah.app.content.Land
import com.duljah.app.domain.CentredMap
import com.duljah.app.domain.Qibla
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** From here on the outline of the coasts is fine enough to be recognised. */
internal const val MAP_FROM_KM = 600.0

/** Up to this distance from the middle the map is not torn apart too much. */
private const val WIDEST_KM = 19_000.0

/** The land around the user, as a path in a circle with radius 1. */
internal fun landAround(land: Land, latitude: Double, longitude: Double, radiusKm: Double): Path {
    val map = CentredMap(latitude, longitude)
    // Points beyond the edge go to a circle well outside it, so that only their direction counts.
    val edge = min(radiusKm * 1.3, 20_000.0)
    val path = Path().apply { fillType = PathFillType.EvenOdd }
    for (ring in land.rings) {
        val points = ArrayList<Offset>()
        for (i in ring.indices step 2) {
            val j = (i + 2) % ring.size
            // Long sides, e.g. along the south pole, are bent on this map.
            val parts = max(1, ceil(max(abs(ring[j] - ring[i]), abs(ring[j + 1] - ring[i + 1])) / 2).toInt())
            for (k in 0 until parts) {
                val f = k.toDouble() / parts
                val (x, y) = map.at(ring[i + 1] + (ring[j + 1] - ring[i + 1]) * f, ring[i] + (ring[j] - ring[i]) * f)
                val far = hypot(x, y)
                val s = (if (far > edge) edge / far else 1.0) / radiusKm
                points += Offset((x * s).toFloat(), (-y * s).toFloat())
            }
        }
        path.moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { path.lineTo(it.x, it.y) }
        path.close()
    }
    // When the far side of the earth is land, its outline was turned inside out.
    val far = if (longitude > 0) longitude - 180 else longitude + 180
    if (land.has(-latitude, far)) path.addOval(Rect(Offset.Zero, (edge / radiusKm * 1.001).toFloat()))
    return path
}

/** The way to the Kaaba on a map with the user in the middle, drawn from data inside the app. North is up. */
@Composable
internal fun QiblaMap(place: QiblaPlace, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val context = LocalContext.current
    val radius = min(place.distance * 1.3, WIDEST_KM)
    val land by produceState<Path?>(null, place) {
        value = withContext(Dispatchers.Default) { landAround(Land.load(context), place.latitude, place.longitude, radius) }
    }
    Canvas(modifier) {
        val r = min(size.width, size.height) / 2 - 1.dp.toPx()
        drawCircle(c.secondaryContainer, r)
        val round = Path().apply { addOval(Rect(center, r)) }
        clipPath(round) {
            land?.let { path ->
                translate(center.x, center.y) {
                    scale(r, r, Offset.Zero) {
                        drawPath(path, c.surfaceContainerLow)
                        drawPath(path, c.outline, style = Stroke(1.dp.toPx() / r))
                    }
                }
            }
            val (x, y) = CentredMap(place.latitude, place.longitude).at(Qibla.LATITUDE, Qibla.LONGITUDE)
            val kaaba = center + Offset((x / radius * r).toFloat(), (-y / radius * r).toFloat())
            drawLine(c.surfaceContainerLow, center, kaaba, 6.dp.toPx(), StrokeCap.Round)
            drawLine(c.primary, center, kaaba, 3.dp.toPx(), StrokeCap.Round)
            drawCircle(c.surfaceContainerLow, 9.dp.toPx(), center)
            drawCircle(c.primary, 6.dp.toPx(), center)
            drawCircle(Color.White, 14.dp.toPx(), kaaba)
            kaaba(kaaba, 17.dp.toPx())
        }
        drawCircle(c.outlineVariant, r, style = Stroke(1.dp.toPx()))
    }
}
