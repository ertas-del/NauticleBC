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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import ca.nauticlebc.app.map.PilotStation

/** Marker colour for pilot boarding stations (charts print pilotage information in magenta). */
internal val PILOT_COLOUR = Color(0xFF9C2A8C)

/** Pilot boarding stations: a magenta tag with the word for pilot on it, pointing at the station. */
internal fun DrawScope.pilotMarkers(
    stations: List<PilotStation>, cx: Double, cy: Double, s: Double, selected: String?, ink: Color, label: String,
    measurer: TextMeasurer, placed: MutableList<androidx.compose.ui.geometry.Rect>,
) {
    val w = size.width
    val h = size.height
    val style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
    val layout = measurer.measure(label, style)
    for (st in stations) {
        val px = ((st.x - cx) * s + w / 2).toFloat()
        val py = ((st.y - cy) * s + h / 2).toFloat()
        if (px < -80 || px > w + 80 || py < -60 || py > h + 60) continue
        val pw = layout.size.width + 10.dp.toPx()
        val ph = layout.size.height + 4.dp.toPx()
        val tip = 6.dp.toPx()
        val tl = Offset(px - pw / 2, py - tip - ph)
        placed.add(androidx.compose.ui.geometry.Rect(tl.x, tl.y, tl.x + pw, py))
        drawPath(Path().apply { moveTo(px, py); lineTo(px - tip, py - tip - 1); lineTo(px + tip, py - tip - 1); close() }, PILOT_COLOUR)
        drawRoundRect(PILOT_COLOUR, tl, Size(pw, ph), CornerRadius(3.dp.toPx()))
        if (st.name == selected) drawRoundRect(ink, tl, Size(pw, ph), CornerRadius(3.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
        drawText(layout, topLeft = tl + Offset(5.dp.toPx(), 2.dp.toPx()))
        drawCircle(ink, 2.5.dp.toPx(), Offset(px, py))
    }
}

/** The card for a pilot boarding station. */
@Composable
internal fun PilotCard(station: PilotStation, positionText: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp).heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(station.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.pilot_kind), style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.light_close)) }
            }
            if (station.where.isNotBlank()) Text(station.where, style = MaterialTheme.typography.bodyLarge)
            if (station.notice.isNotBlank()) Text(station.notice, style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.pilot_who), style = MaterialTheme.typography.bodyMedium)
            Text(positionText, style = MaterialTheme.typography.bodyMedium)
            if (station.note.isNotBlank()) Text(station.note, style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.pilot_check), style = MaterialTheme.typography.bodySmall)
        }
    }
}
