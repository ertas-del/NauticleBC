package ca.nauticlebc.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.map.MapLight
import ca.nauticlebc.app.map.Mercator
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Zoom at which light sectors and visibility arcs are drawn. */
internal const val SECTOR_ZOOM = 10.0

/** Zoom at which leading lines (range lights) are drawn. */
internal const val RANGE_ZOOM = 11.0

private const val NM = 1852.0

/** Screen direction (unit vector, y down) of a true bearing. */
private fun dir(bearing: Double): Pair<Float, Float> {
    val r = Math.toRadians(bearing)
    return sin(r).toFloat() to (-cos(r)).toFloat()
}

/** A bearing written the way the List of Lights writes it, e.g. 049°38′. */
internal fun bearingText(b: Double): String {
    var d = b.toInt()
    var m = ((b - d) * 60.0).roundToInt()
    if (m == 60) { d += 1; m = 0 }
    return if (m == 0) "%03d°".format(d % 360) else "%03d°%02d′".format(d % 360, m)
}

/**
 * Light sectors, visibility arcs and leading lines, as a chart shows them, drawn under the light symbols.
 *
 * The List of Lights gives sector limits as bearings from seaward: an observer who sees the light on a bearing inside
 * the sector sees that colour. So each sector is drawn from the light out towards the observer, on the reciprocal
 * bearings. A leading line runs from the rear light through the front light and on out to seaward.
 */
internal fun DrawScope.lightPilotage(
    lights: List<MapLight>, zoom: Double, cx: Double, cy: Double, s: Double, ink: Color,
    measurer: TextMeasurer, style: TextStyle, halo: Color, placed: MutableList<androidx.compose.ui.geometry.Rect>,
    sectors: Boolean = true, ranges: Boolean = true,
) {
    if (zoom < SECTOR_ZOOM) return
    val w = size.width
    val h = size.height
    val margin = 160.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
    for (l in lights) {
        val px = ((l.x - cx) * s + w / 2).toFloat()
        val py = ((l.y - cy) * s + h / 2).toFloat()
        val pxPerMetre = s / Mercator.metresPerWorld(l.lat)

        // Sectors and arcs: a wedge about a nautical mile long, kept readable at any zoom.
        if (sectors && (l.sectors.isNotEmpty() || l.arcs.isNotEmpty()) && px > -margin && px < w + margin && py > -margin && py < h + margin) {
            val radius = (NM * pxPerMetre).toFloat().coerceIn(36.dp.toPx(), 110.dp.toPx())
            val topLeft = Offset(px - radius, py - radius)
            val box = Size(radius * 2, radius * 2)
            for (a in l.arcs) {
                val start = (a.from + 90.0).toFloat()
                val sweep = (((a.to - a.from) % 360.0 + 360.0) % 360.0).toFloat().let { if (it == 0f) 360f else it }
                if (!a.visible) drawArc(Color(0xFF7A8590).copy(alpha = 0.35f), start, sweep, true, topLeft, box)
                for (b in listOf(a.from, a.to)) {
                    val (dx, dy) = dir(b + 180.0)
                    drawLine(ink.copy(alpha = 0.7f), Offset(px, py), Offset(px + dx * radius, py + dy * radius), 1.5.dp.toPx(), pathEffect = dash)
                }
            }
            for (sec in l.sectors) {
                val colour = lightColour(sec.colour)
                val start = (sec.from + 90.0).toFloat()
                val sweep = sec.sweep.toFloat()
                drawArc(colour.copy(alpha = 0.32f), start, sweep, true, topLeft, box)
                drawArc(colour, start, sweep, false, topLeft, box, style = Stroke(width = 3.dp.toPx()))
                for (b in listOf(sec.from, sec.to)) {
                    val (dx, dy) = dir(b + 180.0)
                    drawLine(ink.copy(alpha = 0.8f), Offset(px, py), Offset(px + dx * radius, py + dy * radius), 1.dp.toPx())
                }
            }
        }

        // Leading line: from the rear light, through the front light, a nautical mile on to seaward.
        val range = l.range
        if (ranges && range != null && zoom >= RANGE_ZOOM) {
            val (dx, dy) = dir(range.bearing + 180.0)
            val toFront = (range.metres * pxPerMetre).toFloat()
            val beyond = (NM * pxPerMetre).toFloat()
            val front = Offset(px + dx * toFront, py + dy * toFront)
            val end = Offset(px + dx * (toFront + beyond), py + dy * (toFront + beyond))
            val minX = minOf(px, end.x); val maxX = maxOf(px, end.x); val minY = minOf(py, end.y); val maxY = maxOf(py, end.y)
            if (maxX < 0 || minX > w || maxY < 0 || minY > h) continue
            drawLine(ink, Offset(px, py), front, 2.dp.toPx())
            drawLine(ink, front, end, 2.dp.toPx(), pathEffect = dash)
            val layout = measurer.measure(bearingText(range.bearing), style)
            val mid = Offset(front.x + (end.x - front.x) * 0.6f, front.y + (end.y - front.y) * 0.6f)
            val at = Offset(mid.x - layout.size.width / 2f, mid.y - layout.size.height - 4.dp.toPx())
            val rect = androidx.compose.ui.geometry.Rect(at.x, at.y, at.x + layout.size.width + 4f, at.y + layout.size.height)
            if (placed.none { it.overlaps(rect) }) {
                placed.add(rect)
                drawRect(halo, at, Size(layout.size.width + 4f, layout.size.height.toFloat()))
                drawText(layout, topLeft = at + Offset(2f, 0f))
            }
        }
    }
}

/** A fog signal, drawn the way charts do: short arcs spreading out from the light. */
internal fun DrawScope.fogSignal(at: Offset, colour: Color) {
    val stroke = Stroke(width = 1.6.dp.toPx())
    for (i in 1..3) {
        val r = (5 + i * 4).dp.toPx()
        drawArc(colour, 200f, 50f, false, Offset(at.x - r, at.y - r), Size(r * 2, r * 2), style = stroke)
    }
}
