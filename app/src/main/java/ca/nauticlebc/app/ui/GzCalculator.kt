package ca.nauticlebc.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.Criterion
import ca.nauticlebc.app.drills.GzCurve
import ca.nauticlebc.app.drills.GzResult
import kotlin.math.ceil
import kotlin.math.floor

private fun gnum(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

private fun gfmt(v: Double, places: Int = 3) = "%.${places}f".format(v)

private val KN_ANGLES = GzCurve.ANGLES.filter { it > 0 }

/**
 * A practice GZ curve: KN from the cross curves and the fluid KG give GZ at each angle, drawn as a curve, with
 * the areas by Simpson's first rule and the general intact criteria ticked or crossed. Follows the SCS 3 lesson.
 */
@Composable
internal fun GzCalculator() {
    var kg by rememberSaveable { mutableStateOf("") }
    var gm by rememberSaveable { mutableStateOf("") }
    var flood by rememberSaveable { mutableStateOf("") }
    var kn by rememberSaveable { mutableStateOf(ArrayList(KN_ANGLES.map { "" })) }

    Text(stringResource(R.string.gz_intro), style = MaterialTheme.typography.bodyLarge)
    TextButton(onClick = {
        kg = gfmt(GzCurve.EXAMPLE_KG, 2)
        gm = gfmt(GzCurve.EXAMPLE_GM, 2)
        flood = ""
        kn = ArrayList(KN_ANGLES.map { a -> GzCurve.EXAMPLE_KN[a]?.let { gfmt(it, 2) }.orEmpty() })
    }) {
        Text(stringResource(R.string.gz_load_example))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GzField(kg, { kg = it }, stringResource(R.string.gz_kg), Modifier.weight(1f))
        GzField(gm, { gm = it }, stringResource(R.string.gz_gm), Modifier.weight(1f), signed = true)
    }
    GzField(flood, { flood = it }, stringResource(R.string.gz_flood), Modifier.fillMaxWidth())

    Text(stringResource(R.string.gz_kn_heading), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
    KN_ANGLES.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { a ->
                val i = KN_ANGLES.indexOf(a)
                val label = if (a in GzCurve.REQUIRED) R.string.gz_kn_at else R.string.gz_kn_at_optional
                GzField(
                    kn[i],
                    { v -> kn = ArrayList(kn.mapIndexed { j, old -> if (j == i) v else old }) },
                    stringResource(label, a.toInt()),
                    Modifier.weight(1f),
                )
            }
        }
    }

    val knMap = KN_ANGLES.mapIndexedNotNull { i, a -> gnum(kn[i])?.let { a to it } }.toMap()
    val result = gnum(kg)?.let { GzCurve.compute(knMap, it, gnum(gm), gnum(flood)) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.calc_results), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            if (result == null) {
                Text(stringResource(R.string.gz_need_input), style = MaterialTheme.typography.bodyLarge)
            } else {
                GzResults(result, gnum(gm))
            }
        }
    }
    Text(stringResource(R.string.gz_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 16.dp))
}

@Composable
private fun GzResults(r: GzResult, gm: Double?) {
    r.points.filter { it.heel > 0 }.forEach { p ->
        Text(stringResource(R.string.gz_row, p.heel.toInt(), gfmt(p.kn, 2), gfmt(p.gz)), style = MaterialTheme.typography.bodyLarge)
    }
    GzChart(r, gm)
    Text(stringResource(R.string.gz_max, gfmt(r.maxGz, 2), gfmt(r.maxAngle, 0)), style = MaterialTheme.typography.bodyLarge)
    Text(
        r.vanishingAngle?.let { stringResource(R.string.gz_vanish, gfmt(it, 0)) }
            ?: stringResource(R.string.gz_vanish_beyond, r.points.last().heel.toInt()),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (r.areaLimit < 40.0) {
        Text(stringResource(R.string.gz_flood_used, gfmt(r.areaLimit, 0)), style = MaterialTheme.typography.bodyMedium)
    }
    Text(stringResource(R.string.gz_criteria_heading), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
    r.criteria.forEach { c ->
        val limit = gfmt(r.areaLimit, 0)
        val name = when (c.kind) {
            Criterion.Kind.AREA_0_30 -> stringResource(R.string.gz_c_030)
            Criterion.Kind.AREA_0_40 -> stringResource(R.string.gz_c_040, limit)
            Criterion.Kind.AREA_30_40 -> stringResource(R.string.gz_c_3040, limit)
            Criterion.Kind.GZ_30 -> stringResource(R.string.gz_c_gz30)
            Criterion.Kind.MAX_ANGLE -> stringResource(R.string.gz_c_maxangle)
            Criterion.Kind.GM -> stringResource(R.string.gz_c_gm)
        }
        val places = if (c.kind == Criterion.Kind.MAX_ANGLE) 0 else 3
        val line = c.value?.let { value ->
            val verdict = stringResource(if (c.pass == true) R.string.gz_pass else R.string.gz_fail)
            stringResource(R.string.gz_criterion, name, gfmt(c.minimum, places), gfmt(value, places), verdict)
        } ?: stringResource(R.string.gz_criterion_unchecked, name, gfmt(c.minimum, places))
        Text(
            line,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (c.pass == false) FontWeight.Bold else null,
            color = if (c.pass == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
    Text(
        stringResource(if (GzCurve.allPass(r)) R.string.gz_all_pass else R.string.gz_some_fail),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun GzChart(r: GzResult, gm: Double?) {
    val curve = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outline
    val tangent = MaterialTheme.colorScheme.tertiary
    val floodColour = MaterialTheme.colorScheme.error
    val labelColour = MaterialTheme.colorScheme.onPrimaryContainer
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 11.sp, color = labelColour)
    val description = stringResource(R.string.gz_chart_words, gfmt(r.maxGz, 2), gfmt(r.maxAngle, 0))
    val xMax = r.points.last().heel.coerceAtLeast(40.0)
    val yTop = ceil((maxOf(r.maxGz, gm ?: 0.0, 0.1)) * 10) / 10
    val yBottom = floor(minOf(0.0, r.points.minOf { it.gz }) * 10) / 10

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(vertical = 8.dp)
            .semantics { contentDescription = description },
    ) {
        val left = 40f
        val bottom = size.height - 24f
        val w = size.width - left - 8f
        val h = bottom - 8f
        fun x(deg: Double) = left + (deg / xMax * w).toFloat()
        fun y(v: Double) = bottom - ((v - yBottom) / (yTop - yBottom) * h).toFloat()

        // Grid and axis labels.
        var a = 0.0
        while (a <= xMax + 1e-6) {
            drawLine(grid, Offset(x(a), y(yBottom)), Offset(x(a), y(yTop)), strokeWidth = 1f)
            drawText(measurer, a.toInt().toString() + "°", Offset(x(a) - 8f, bottom + 4f), labelStyle)
            a += 10.0
        }
        var v = yBottom
        while (v <= yTop + 1e-6) {
            drawLine(grid, Offset(x(0.0), y(v)), Offset(x(xMax), y(v)), strokeWidth = if (kotlin.math.abs(v) < 1e-6) 2f else 1f)
            drawText(measurer, "%.1f".format(v), Offset(0f, y(v) - 8f), labelStyle)
            v += 0.1
        }
        // GM tangent: reaches GM at one radian.
        if (gm != null && gm > 0) {
            val end = minOf(57.3, xMax)
            drawLine(
                tangent, Offset(x(0.0), y(0.0)), Offset(x(end), y(gm * end / 57.3)),
                strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
        }
        if (r.areaLimit < 40.0) {
            drawLine(
                floodColour, Offset(x(r.areaLimit), y(yBottom)), Offset(x(r.areaLimit), y(yTop)),
                strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }
        val path = Path()
        r.points.forEachIndexed { i, p ->
            if (i == 0) path.moveTo(x(p.heel), y(p.gz)) else path.lineTo(x(p.heel), y(p.gz))
        }
        drawPath(path, curve, style = Stroke(width = 5f))
        r.points.forEach { p -> drawCircle(curve, 7f, Offset(x(p.heel), y(p.gz))) }
    }
    Text(stringResource(R.string.gz_chart_key), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun GzField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier, signed: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        // Many decimal keypads have no minus key, so signed fields use the full keyboard.
        keyboardOptions = KeyboardOptions(keyboardType = if (signed) KeyboardType.Text else KeyboardType.Decimal),
        modifier = modifier,
    )
}
