package ca.nauticlebc.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.map.SstStation
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

internal fun monthName(m: Int, short: Boolean = false): String =
    Month.of(m.coerceIn(1, 12)).getDisplayName(if (short) TextStyle.SHORT else TextStyle.FULL, Locale.getDefault())

/** A colour for a sea temperature, cold blue through to warm orange, for the map markers. */
internal fun seaTempColour(t: Double): Color {
    val f = ((t - 6.0) / 12.0).coerceIn(0.0, 1.0).toFloat()
    val cold = Color(0xFF2F6FB5)
    val mid = Color(0xFF3FA796)
    val warm = Color(0xFFE0842B)
    fun mix(a: Color, b: Color, k: Float) = Color(a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k, a.blue + (b.blue - a.blue) * k)
    return if (f < 0.5f) mix(cold, mid, f * 2) else mix(mid, warm, (f - 0.5f) * 2)
}

private fun one(v: Double) = "%.1f".format(v)

/**
 * The card for a lightstation: the latest monthly sea temperature against its 1991-2020 normal in words, a small
 * chart of the normal year with the latest twelve months on it, and the salinity.
 */
@Composable
internal fun SstCard(station: SstStation, positionText: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val latest = station.latest
    val diff = station.latestDifference()
    Card(modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp).heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(station.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.sst_kind), style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.light_close)) }
            }
            if (latest != null) {
                Text(
                    stringResource(R.string.sst_latest, monthName(latest.m), latest.y, one(latest.t)),
                    style = MaterialTheme.typography.bodyLarge,
                )
                val normal = station.normalFor(latest.m)
                if (normal != null && diff != null) {
                    Text(
                        when {
                            abs(diff) < 0.25 -> stringResource(R.string.sst_vs_normal_same, monthName(latest.m), one(normal))
                            diff > 0 -> stringResource(R.string.sst_vs_normal_warm, one(diff), monthName(latest.m), one(normal))
                            else -> stringResource(R.string.sst_vs_normal_cool, one(-diff), monthName(latest.m), one(normal))
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                latest.s?.let { Text(stringResource(R.string.sst_salinity, one(it)), style = MaterialTheme.typography.bodyMedium) }
            }
            val normals = station.normal
            if (normals.count { it != null } >= 6) {
                val words = normals.mapIndexedNotNull { i, v -> v?.let { "${monthName(i + 1)} ${one(it)}" } }.joinToString(", ")
                val chartWords = stringResource(R.string.sst_chart_description, words)
                SstChart(station, Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = chartWords })
                Text(stringResource(R.string.sst_chart_key), style = MaterialTheme.typography.bodySmall)
                val coldest = normals.withIndex().filter { it.value != null }.minBy { it.value!! }
                val warmest = normals.withIndex().filter { it.value != null }.maxBy { it.value!! }
                Text(
                    stringResource(
                        R.string.sst_range, monthName(coldest.index + 1), one(coldest.value!!), monthName(warmest.index + 1), one(warmest.value!!),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(positionText, style = MaterialTheme.typography.bodyMedium)
            if (station.from > 0) Text(stringResource(R.string.sst_record, station.from, station.to), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.sst_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Normal year as a line, the latest twelve months as dots placed on their months. */
@Composable
private fun SstChart(station: SstStation, modifier: Modifier) {
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    val axis = MaterialTheme.colorScheme.outlineVariant
    val measurer = rememberTextMeasurer()
    val letterStyle = MaterialTheme.typography.labelSmall.copy(color = line)
    val letters = remember { (1..12).map { monthName(it, short = true).take(1) } }
    Canvas(modifier) {
        val vals = station.normal.filterNotNull() + station.recent.map { it.t }
        if (vals.isEmpty()) return@Canvas
        val lo = kotlin.math.floor(vals.min()) - 0.5
        val hi = kotlin.math.ceil(vals.max()) + 0.5
        val pad = 8.dp.toPx()
        val bottom = 18.dp.toPx()  // room for the month letters
        fun x(month: Int) = pad + (size.width - 2 * pad) * (month - 1) / 11f
        fun y(t: Double) = (pad + (size.height - pad - bottom) * (1 - (t - lo) / (hi - lo))).toFloat()
        drawLine(axis, Offset(pad, size.height - bottom), Offset(size.width - pad, size.height - bottom), strokeWidth = 1.dp.toPx())
        letters.forEachIndexed { i, l ->
            val layout = measurer.measure(l, letterStyle)
            drawText(layout, topLeft = Offset(x(i + 1) - layout.size.width / 2f, size.height - bottom + 2.dp.toPx()))
        }
        val path = Path()
        var started = false
        station.normal.forEachIndexed { i, v ->
            if (v == null) { started = false; return@forEachIndexed }
            if (!started) path.moveTo(x(i + 1), y(v)) else path.lineTo(x(i + 1), y(v))
            started = true
        }
        drawPath(path, line, style = Stroke(width = 2.dp.toPx()))
        for (r in station.recent) drawCircle(seaTempColour(r.t), 4.5.dp.toPx(), Offset(x(r.m), y(r.t)))
    }
}
