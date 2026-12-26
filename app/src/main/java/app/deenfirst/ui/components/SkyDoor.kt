// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.deenfirst.data.ThemeMode
import app.deenfirst.domain.DayPart
import app.deenfirst.ui.theme.DeenFirstTheme
import app.deenfirst.ui.theme.DoorSky
import app.deenfirst.ui.theme.Palette
import app.deenfirst.ui.theme.doorSkyOf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp

// The drawing of design/SPEC.md, section 4: 390 wide and 332 high, 1 unit = 1 dp. The light on the page reaches below it.
private const val WIDTH = 390f
private const val HEIGHT = 332f
private const val MIDDLE = WIDTH / 2

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private const val OUTLINE = "M96 328C87 328 80 321 80 312V150.8C80 98.4 130.6 77.4 195 46C259.4 77.4 310 98.4 310 150.8V312C310 321 303 328 294 328Z"
private const val WAY = "M80 242V150.8C80 98.4 130.6 77.4 195 46C259.4 77.4 310 98.4 310 150.8V242"
private const val STAR = "M46 23L39.26 29.73V39.26H29.73L23 46L16.27 39.26H6.74V29.73L0 23L6.74 16.27V6.74H16.27L23 0L29.73 6.74H39.26V16.27Z"
private const val HILL_BACK = "M78 296C112 280 150 288 196 297S276 281 312 290V332H78Z"
private const val HILL_FRONT = "M78 312C124 296 168 304 214 309S284 298 312 303V332H78Z"
private const val PATH_OF_LIGHT = "M207 306.5C214 312 184 315 178 321C176 324 172 328 168 332H232C226 328 212 325 210 321C209 316 220 312 211 306.7Z"
private const val SPARKS = "M134 104l1.4 4.6 4.6 1.4-4.6 1.4-1.4 4.6-1.4-4.6-4.6-1.4 4.6-1.4zM268 112l1.2 3.8 3.8 1.2-3.8 1.2-1.2 3.8-1.2-3.8-3.8-1.2 3.8-1.2z"
private val STARS = listOf(
    Offset(150f, 96f) to 1.2f, Offset(166f, 80f) to .9f, Offset(232f, 84f) to 1.3f, Offset(250f, 104f) to .9f, Offset(118f, 122f) to 1.2f, Offset(104f, 160f) to .9f,
    Offset(282f, 132f) to 1.3f, Offset(292f, 172f) to .9f, Offset(96f, 200f) to 1.1f, Offset(298f, 214f) to 1.1f, Offset(112f, 262f) to .9f, Offset(284f, 256f) to 1f,
)
private val MOON = Offset(MIDDLE, 92f)
private const val MOON_RADIUS = 11.5f

/** The way of the day on the frame of the door. A share of 0 is Fajr, 1 is Isha (see [DayPart.onDoor]). */
internal class DoorWay {
    val path = path(WAY)
    private val measure = PathMeasure().apply { setPath(path, false) }

    fun at(share: Float): Offset = measure.getPosition(measure.length * share.coerceIn(0f, 1f))

    /** The direction across the way. */
    fun across(share: Float): Offset = measure.getTangent(measure.length * share.coerceIn(0f, 1f)).let { Offset(-it.y, it.x) }

    fun walked(share: Float, into: Path) {
        into.reset()
        measure.getSegment(0f, measure.length * share.coerceIn(0f, 1f), into, true)
    }
}

/**
 * How strong the glow around the sun is while the sun stands at height [y]. Near the top it is as drawn (1).
 * Low at the side it comes close to the words in the door, and there it is weaker, so that they stay readable.
 */
internal fun sunStrength(y: Float): Float {
    val steps = listOf(66f to 1f, 91f to .72f, 104f to .66f, 151f to .66f, 180f to .46f, 200f to .36f, 242f to .28f)
    if (y <= steps.first().first) return 1f
    val (from, to) = steps.zipWithNext().firstOrNull { y <= it.second.first } ?: return steps.last().second
    return from.second + (to.second - from.second) * (y - from.first) / (to.first - from.first)
}

/** The lit part of the moon on [day] of a Hijri month. A drawing for the eye, not a sighting and not a calculation of one. */
internal fun moonShare(day: Int): Float = ((1 - cos(moonAngle(day))) / 2).toFloat()

private fun moonAngle(day: Int) = 2 * PI * day / 29.53

/** What is lit, around [MOON]: from the right while it grows, from the left after the middle of the month. */
private fun moonPath(day: Int): Path = Path().apply {
    val r = MOON_RADIUS
    val inner = (r * cos(moonAngle(day))).toFloat()
    val grows = day < 15
    arcTo(Rect(-r, -r, r, r), -90f, if (grows) 180f else -180f, true)
    // The edge of the shadow goes back up as half an ellipse, bent towards the light while less than half is lit.
    val half = kotlin.math.abs(inner).coerceAtLeast(0.01f)
    arcTo(Rect(-half, -r, half, r), 90f, if (grows == (inner > 0)) -180f else 180f, false)
    close()
    translate(MOON)
}

/** Everything of the door that stays the same while its light and the day move: built once for one sky and one theme. */
private class DoorArt(private val look: DoorSky, private val day: Int?, private val page: Color, private val track: Color, private val sunrise: Color, private val dark: Boolean) {
    private val outline = path(OUTLINE)
    private val way = DoorWay()
    private val walkedPath = Path()
    private val back = path(HILL_BACK)
    private val front = path(HILL_FRONT)
    private val light = path(PATH_OF_LIGHT)
    private val sparks = path(SPARKS)
    private val sky = Brush.verticalGradient(*DoorSky.STOPS.zip(look.sky).toTypedArray(), startY = 46f, endY = 304f)
    private val glow = Brush.radialGradient(listOf(look.glow, look.glow.copy(alpha = 0f)), Offset.Zero, look.glowRadius)
    private val patternInk = Brush.verticalGradient(listOf(Color.White.copy(alpha = .26f), Color.White.copy(alpha = 0f)), 46f, 250f)
    private val pattern = Path().apply {
        val star = path(STAR)
        for (x in -2..3) for (y in 0..5) addPath(star, Offset(172f + 46 * x, 6f + 46 * y))
    }
    private val moon = day?.let(::moonPath)
    private val spill = spillOfLight(spillColor(dark))

    /** [hills] is how far the two hills still have to rise, [spillShown] and [sunShown] how much of the two lights is there. */
    fun DrawScope.draw(share: Float, walked: Float?, sunriseAt: Float?, hills: Pair<Float, Float>, spillShown: Float, sunShown: Float, mirrored: Boolean) {
        val sun = look.glowAt == null && walked != null
        val unit = density
        withTransform({
            translate((size.width - WIDTH * unit) / 2, 0f)
            scale(unit, unit, Offset.Zero)
        }) {
            // In Arabic the day goes from right to left, and the light with it. Only the moon keeps its side.
            fun turned(block: DrawScope.() -> Unit) = if (mirrored) scale(-1f, 1f, Offset(MIDDLE, 0f), block) else block()
            val onPage = spillAlpha(share, dark)
            drawImage(spill, dstOffset = IntOffset(SPILL_LEFT, SPILL_TOP), dstSize = IntSize(spill.width * CELL, spill.height * CELL), alpha = (onPage * spillShown).coerceIn(0f, 1f))
            clipPath(outline) {
                drawRect(sky, Offset(78f, 44f), Size(234f, 288f))
                drawPath(pattern, patternInk, style = Stroke(1f))
                turned {
                    val at = if (sun) way.at(walked) else look.glowAt
                    if (at != null) translate(at.x, at.y) {
                        drawCircle(glow, look.glowRadius, Offset.Zero, alpha = if (sun) look.glowStrength * sunStrength(at.y) * sunShown else look.glowStrength)
                    }
                    if (look.stars > 0f) {
                        STARS.forEach { (where, r) -> drawCircle(STAR_LIGHT, r, where, alpha = look.stars) }
                        drawPath(sparks, STAR_LIGHT, alpha = look.stars)
                    }
                }
                if (look.stars > .9f && moon != null) {
                    drawCircle(MOON_LIGHT, 20f, MOON, alpha = .14f * moonShare(day!!))
                    drawPath(moon, MOON_LIGHT)
                    clipPath(moon) { MOON_MARKS.forEach { (where, r) -> drawCircle(Color(0xFFE5D3A0), r, where, alpha = .7f) } }
                }
                turned {
                    translate(0f, hills.first) { drawPath(back, look.hillBack) }
                    translate(0f, hills.second) {
                        drawPath(front, look.hillFront)
                        drawPath(light, Color(0xFFFFD98A), alpha = .15f + .85f * share)
                    }
                }
            }
            turned {
                // Without the times of a place there is no way of the light, only the door.
                if (walked != null) {
                    drawPath(way.path, page, style = Stroke(11f))
                    drawPath(way.path, track, style = Stroke(3f, cap = StrokeCap.Round))
                }
                if (walked != null && walked > 0f) {
                    way.walked(walked, walkedPath)
                    drawPath(walkedPath, Palette.Gold, style = Stroke(3f, cap = StrokeCap.Round))
                }
                // Sunrise is no prayer: a short stroke across the way, where the time of Fajr ends.
                if (sunriseAt != null) (way.at(sunriseAt) to way.across(sunriseAt) * 6f).let { (at, side) -> drawLine(sunrise, at - side, at + side, 2.5f, StrokeCap.Round) }
                if (sun) way.at(walked).let { at ->
                    drawCircle(Palette.Gold, 15f, at, alpha = .22f * sunShown)
                    drawCircle(page, 9.25f, at, alpha = sunShown)
                    drawCircle(Palette.Gold, 6.75f, at, alpha = sunShown)
                }
            }
        }
    }
}

private val STAR_LIGHT = Color(0xFFFFF6DF)
private val MOON_LIGHT = Color(0xFFFFF1CC)
private val MOON_MARKS = listOf(Offset(191f, 89f) to 2.6f, Offset(198.5f, 95.5f) to 1.9f, Offset(199f, 87f) to 1.2f)

/** The light on the page below the door, and how much of it is there. */
internal fun spillColor(dark: Boolean) = if (dark) Color(0xFFC99B45) else Color(0xFFFFCF73)
internal fun spillAlpha(share: Float, dark: Boolean) = .18f + share * if (dark) .5f else .82f

private const val CELL = 2
private const val SPILL_LEFT = 20
private const val SPILL_TOP = 308

/**
 * The light that falls through the door onto the page: M96 322H294L346 384H44Z, fading to nothing at the bottom, with edges as soft
 * as a blur of 5. Blurring needs Android 12, so the soft shape is worked out here in a small picture, which is drawn larger.
 */
private fun spillOfLight(color: Color) = run {
    val w = (WIDTH.toInt() - 2 * SPILL_LEFT) / CELL
    val h = (400 - SPILL_TOP) / CELL
    val blur = 5f
    // Close to the integral of a normal distribution.
    fun step(d: Float) = 1f / (1f + exp(-1.7f * d / blur))
    fun lit(y: Float) = if (y < 322f || y > 384f) 0f else ((384f - y) / 60f).coerceAtMost(1f)
    val around = (-7..7).map { it * 2f }.associateWith { exp(-it * it / (2 * blur * blur)) }
    val all = around.values.sum()
    val base = color.toArgb() and 0xFFFFFF
    val cells = IntArray(w * h)
    for (row in 0 until h) {
        val y = SPILL_TOP + (row + .5f) * CELL
        val down = around.entries.sumOf { (dy, weight) -> (lit(y + dy) * weight).toDouble() }.toFloat() / all
        val out = 52f * ((y - 322f) / 62f).coerceIn(0f, 1.2f)
        for (column in 0 until w) {
            val x = SPILL_LEFT + (column + .5f) * CELL
            // .766: the edges are slanted, so a point is nearer to them than it is sideways.
            val a = down * step((x - (96f - out)) * .766f) * step((294f + out - x) * .766f)
            cells[row * w + column] = ((a * 255).toInt().coerceIn(0, 255) shl 24) or base
        }
    }
    Bitmap.createBitmap(cells, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * The living door: the sky of this hour inside the door of Deen First, the way of the day on its frame, and light that grows with [share],
 * the finished goals of today of all goals of today. It says how far the user's own list is, never how good someone's worship is.
 *
 * [part] is null while no place is set. [way] and [sunrise] are places on the frame from [DayPart.onDoor], or null where the times are not known.
 * The moon follows [hijriDay], the date that is shown; without one there is no moon. All of it is decoration: the words belong into [content].
 */
@Composable
internal fun SkyDoor(
    part: DayPart?, share: Float, modifier: Modifier = Modifier, way: Float? = null, sunrise: Float? = null, hijriDay: Int? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    // The door comes to life once, when it is first seen; a preview shows it as it is afterwards.
    val still = LocalInspectionMode.current
    var seen by rememberSaveable { mutableStateOf(still) }
    LaunchedEffect(Unit) { seen = true }
    val there = if (seen) 1f else 0f
    val walked = animateFloatAsState(there, tween(1300, easing = FastOutSlowInEasing), label = "way")
    val hillBack = animateFloatAsState(there, tween(1000, easing = LinearOutSlowInEasing), label = "hill behind")
    val hillFront = animateFloatAsState(there, tween(1000, 120, LinearOutSlowInEasing), label = "hill in front")
    val onPage = animateFloatAsState(there, tween(600, 700), label = "light on the page")
    val sun = animateFloatAsState(there, tween(400, 1100), label = "sun")
    // Afterwards only the light of the goals moves.
    val light = animateFloatAsState(share.coerceIn(0f, 1f), tween(600), label = "light")
    // Read while drawing, so that a new minute draws again without building anything again.
    val wayNow = rememberUpdatedState(way)
    val sunriseNow = rememberUpdatedState(sunrise)

    val c = MaterialTheme.colorScheme
    val page = c.background
    val track = c.surfaceContainerHighest
    val tick = c.tertiary
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier.fillMaxWidth().height(HEIGHT.dp).drawWithCache {
            val art = DoorArt(doorSkyOf(part), hijriDay, page, track, tick, dark = page.luminance() < 0.5f)
            onDrawBehind {
                with(art) {
                    draw(
                        light.value, wayNow.value?.let { it * walked.value }, sunriseNow.value,
                        26f * (1 - hillBack.value) to 26f * (1 - hillFront.value), onPage.value, sun.value, mirrored,
                    )
                }
            }
        },
        Alignment.TopCenter, content = content,
    )
}

/** All six skies, each with no goal, half of the goals and all goals done. The places are those of design/screens/01 to 05. */
@Preview(widthDp = 1170, heightDp = 2400)
@Preview(widthDp = 1170, heightDp = 2400, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
internal fun SkyDoorPreview() = DeenFirstTheme(ThemeMode.SYSTEM) {
    val ways = listOf(DayPart.DAWN to .019f, DayPart.DAY to .412f, DayPart.AFTERNOON to .558f, DayPart.DUSK to .73f, DayPart.NIGHT to 1f, null to null)
    Column(Modifier.background(MaterialTheme.colorScheme.background)) {
        ways.forEach { (part, way) ->
            Row { listOf(0f, .5f, 1f).forEach { share -> Box(Modifier.size(390.dp, 400.dp)) { SkyDoor(part, share, way = way, sunrise = way?.let { .064f }, hijriDay = 16) } } }
        }
    }
}
