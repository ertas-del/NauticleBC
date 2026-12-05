package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.map.Mercator
import ca.nauticlebc.app.map.VtsPoint
import kotlin.math.cos
import kotlin.math.sin

/** Calling-in points in a violet that stands apart from the lights' magenta. */
internal val VTS_COLOUR = Color(0xFF6A3FB5)

/** Zoom from which calling-in lines are drawn, and from which their names are written. */
internal const val VTS_ZOOM = 7.0
internal const val VTS_NAME_ZOOM = 9.0

private const val NM = 1852.0

/**
 * VTS calling-in points: the reporting line, arc or circle as a dashed violet line, with the point's number in a
 * circle at its first position and, closer in, its name and VHF channel.
 */
internal fun DrawScope.vtsPoints(
    points: List<VtsPoint>, zoom: Double, cx: Double, cy: Double, s: Double, selected: String?, ink: Color,
    measurer: TextMeasurer, halo: Color, channelWord: String, placed: MutableList<androidx.compose.ui.geometry.Rect>,
) {
    if (zoom < VTS_ZOOM) return
    val w = size.width
    val h = size.height
    fun sx(x: Double) = ((x - cx) * s + w / 2).toFloat()
    fun sy(y: Double) = ((y - cy) * s + h / 2).toFloat()
    val dash = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 5.dp.toPx()))
    val width = 2.5.dp.toPx()
    val numStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
    val nameStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VTS_COLOUR)
    for (p in points) {
        val ax = sx(p.x)
        val ay = sy(p.y)
        val pxPerMetre = s / Mercator.metresPerWorld(p.lat)
        if (ax < -600 || ax > w + 600 || ay < -600 || ay > h + 600) continue
        when (p.kind) {
            "line" -> for ((a, b) in p.points.zipWithNext()) {
                drawLine(VTS_COLOUR, Offset(sx(Mercator.x(a[1])), sy(Mercator.y(a[0]))), Offset(sx(Mercator.x(b[1])), sy(Mercator.y(b[0]))), width, pathEffect = dash)
            }
            "through", "from" -> {
                val len = ((if (p.kind == "from") 4.0 else 1.5) * NM * pxPerMetre).toFloat()
                for (b in p.bearings) {
                    val r = Math.toRadians(b.toDouble())
                    drawLine(VTS_COLOUR, Offset(ax, ay), Offset(ax + sin(r).toFloat() * len, ay - cos(r).toFloat() * len), width, pathEffect = dash)
                }
            }
            "circle" -> {
                val r = ((p.radiusNm ?: 3.0) * NM * pxPerMetre).toFloat()
                drawCircle(VTS_COLOUR, r, Offset(ax, ay), style = Stroke(width = width, pathEffect = dash))
            }
            "arc" -> if (p.bearings.size == 2) {
                // The arc lies on the observer's side: bearings are from seaward, so draw on their reciprocals.
                val r = ((p.radiusNm ?: 3.0) * NM * pxPerMetre).toFloat()
                val from = p.bearings[0].toDouble()
                val sweep = (((p.bearings[1] - p.bearings[0]) % 360 + 360) % 360).toFloat().let { if (it == 0f) 360f else it }
                drawArc(VTS_COLOUR, (from + 180.0 - 90.0).toFloat(), sweep, false, Offset(ax - r, ay - r), Size(r * 2, r * 2), style = Stroke(width = width, pathEffect = dash))
            }
        }
        // The number in a circle at the point's first position.
        val num = measurer.measure(p.no, numStyle)
        val rr = maxOf(num.size.width, num.size.height) / 2f + 4.dp.toPx()
        drawCircle(VTS_COLOUR, rr, Offset(ax, ay))
        if (p.id == selected) drawCircle(ink, rr + 3.dp.toPx(), Offset(ax, ay), style = Stroke(width = 2.dp.toPx()))
        drawText(num, topLeft = Offset(ax - num.size.width / 2f, ay - num.size.height / 2f))
        placed.add(androidx.compose.ui.geometry.Rect(ax - rr, ay - rr, ax + rr, ay + rr))
        if (zoom >= VTS_NAME_ZOOM) {
            val text = p.channel?.let { "${p.name} · $channelWord $it" } ?: p.name
            val layout = measurer.measure(text, nameStyle)
            val at = Offset(ax + rr + 3.dp.toPx(), ay - layout.size.height / 2f)
            val rect = androidx.compose.ui.geometry.Rect(at.x, at.y, at.x + layout.size.width + 4f, at.y + layout.size.height)
            if (placed.none { it.overlaps(rect) }) {
                placed.add(rect)
                drawRect(halo, at, Size(layout.size.width + 4f, layout.size.height.toFloat()))
                drawText(layout, topLeft = at + Offset(2f, 0f))
            }
        }
    }
}

/** The card for a calling-in point. */
@Composable
internal fun VtsCard(point: VtsPoint, positionText: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp).heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.vts_title, point.no, point.name), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.vts_zone, point.zone), style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.light_close)) }
            }
            point.channel?.let { Text(stringResource(R.string.vts_channel, it, point.sector), style = MaterialTheme.typography.bodyLarge) }
            if (point.desc.isNotBlank()) Text(stringResource(R.string.vts_line, point.desc), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.vts_who), style = MaterialTheme.typography.bodyMedium)
            Text(positionText, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.vts_check), style = MaterialTheme.typography.bodySmall)
        }
    }
}
