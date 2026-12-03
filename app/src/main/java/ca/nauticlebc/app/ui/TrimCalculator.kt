package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.TrimCalc
import ca.nauticlebc.app.drills.TrimHydro
import ca.nauticlebc.app.drills.TrimWeight
import kotlin.math.abs

private fun tnum(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

private fun tfmt(v: Double, places: Int = 2) = "%.${places}f".format(v)

private fun blankWeight() = arrayListOf("", "", "")

/**
 * A practice trim table: drafts, the hydrostatics at the mean draft and the weights loaded, discharged or
 * shifted, giving sinkage, the change of trim and the new drafts. Uses the method in the SCS 3 trim lesson.
 */
@Composable
internal fun TrimCalculator() {
    val loadName = stringResource(R.string.trim_ex_load)
    var fwd by rememberSaveable { mutableStateOf("") }
    var aft by rememberSaveable { mutableStateOf("") }
    var lbp by rememberSaveable { mutableStateOf("") }
    var tpc by rememberSaveable { mutableStateOf("") }
    var mctc by rememberSaveable { mutableStateOf("") }
    var lcf by rememberSaveable { mutableStateOf("") }
    var rows by rememberSaveable { mutableStateOf(arrayListOf(blankWeight())) }
    var shiftW by rememberSaveable { mutableStateOf("") }
    var shiftCm by rememberSaveable { mutableStateOf("") }

    fun update(i: Int, field: Int, value: String) {
        rows = ArrayList(rows.mapIndexed { j, r -> if (j == i) ArrayList(r).also { it[field] = value } else r })
    }

    Text(stringResource(R.string.trim_intro), style = MaterialTheme.typography.bodyLarge)
    TextButton(onClick = {
        fwd = tfmt(TrimCalc.EX_FWD); aft = tfmt(TrimCalc.EX_AFT)
        lbp = tfmt(TrimCalc.EX_LBP, 1); tpc = tfmt(TrimCalc.EX_TPC); mctc = tfmt(TrimCalc.EX_MCTC); lcf = tfmt(TrimCalc.EX_LCF)
        rows = ArrayList(TrimCalc.example.map { arrayListOf(loadName, tfmt(it.weight, 1), tfmt(it.fromAp, 1)) })
    }) {
        Text(stringResource(R.string.trim_load_example))
    }

    Heading(R.string.trim_drafts_heading)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TrimField(fwd, { fwd = it }, R.string.trim_fwd, Modifier.weight(1f))
        TrimField(aft, { aft = it }, R.string.trim_aft, Modifier.weight(1f))
    }
    Heading(R.string.trim_hydro_heading)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TrimField(lbp, { lbp = it }, R.string.trim_lbp, Modifier.weight(1f))
        TrimField(lcf, { lcf = it }, R.string.trim_lcf, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TrimField(tpc, { tpc = it }, R.string.trim_tpc, Modifier.weight(1f))
        TrimField(mctc, { mctc = it }, R.string.trim_mctc, Modifier.weight(1f))
    }

    Heading(R.string.trim_weights_heading)
    rows.forEachIndexed { i, r ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = r[0], onValueChange = { update(i, 0, it) },
                    label = { Text(stringResource(R.string.calc_item)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrimField(r[1], { update(i, 1, it) }, R.string.calc_weight, Modifier.weight(1f), signed = true)
                    TrimField(r[2], { update(i, 2, it) }, R.string.trim_from_ap, Modifier.weight(1f))
                }
                if (rows.size > 1) {
                    TextButton(onClick = { rows = ArrayList(rows.filterIndexed { j, _ -> j != i }) }) {
                        Text(stringResource(R.string.calc_remove))
                    }
                }
            }
        }
    }
    OutlinedButton(onClick = { rows = ArrayList(rows + listOf(blankWeight())) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.calc_add))
    }

    val hydro = run {
        val l = tnum(lbp); val t = tnum(tpc); val m = tnum(mctc); val c = tnum(lcf)
        if (l != null && t != null && m != null && c != null) TrimHydro(l, t, m, c) else null
    }
    val weights = rows.mapNotNull { r ->
        val w = tnum(r[1]) ?: return@mapNotNull null
        val x = tnum(r[2]) ?: return@mapNotNull null
        TrimWeight(r[0], w, x)
    }
    val f = tnum(fwd)
    val a = tnum(aft)
    val result = if (hydro != null && f != null && a != null) TrimCalc.compute(f, a, hydro, weights) else null

    ResultCard {
        when {
            hydro != null && !TrimCalc.valid(hydro) -> Body(stringResource(R.string.trim_bad_hydro))
            result == null -> Body(stringResource(R.string.trim_need_input))
            else -> {
                Body(stringResource(R.string.trim_sinkage, tfmt(result.netWeight, 1), tfmt(result.sinkageCm, 1)))
                val head = result.trimmingMoment > 0
                val way = stringResource(if (head) R.string.trim_by_head else R.string.trim_by_stern)
                Body(stringResource(R.string.trim_moment, tfmt(abs(result.trimmingMoment), 1), way))
                Body(stringResource(R.string.trim_cot, tfmt(abs(result.changeOfTrimCm), 1), way))
                Body(endChange(R.string.trim_end_fwd, result.changeForwardCm))
                Body(endChange(R.string.trim_end_aft, result.changeAftCm))
                Text(
                    stringResource(R.string.trim_new_drafts, tfmt(result.newForward), tfmt(result.newAft)),
                    style = MaterialTheme.typography.titleMedium,
                )
                val t = result.newTrimByStern
                Body(
                    when {
                        abs(t) < 0.005 -> stringResource(R.string.trim_even_keel)
                        t > 0 -> stringResource(R.string.trim_new_trim, tfmt(t), stringResource(R.string.trim_by_stern))
                        else -> stringResource(R.string.trim_new_trim, tfmt(-t), stringResource(R.string.trim_by_head))
                    },
                )
            }
        }
    }

    Heading(R.string.trim_shift_heading)
    Text(stringResource(R.string.trim_shift_intro), style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TrimField(shiftW, { shiftW = it }, R.string.trim_shift_weight, Modifier.weight(1f))
        TrimField(shiftCm, { shiftCm = it }, R.string.trim_shift_cm, Modifier.weight(1f), signed = true)
    }
    val sw = tnum(shiftW)
    val sc = tnum(shiftCm)
    val m = tnum(mctc)
    // The field asks for trim by the stern, so a positive answer from shiftFor (by the head) is negated.
    val d = if (sw != null && sc != null && m != null) TrimCalc.shiftFor(sw, -sc, m) else null
    if (d != null && sc != 0.0) {
        ResultCard {
            val dir = stringResource(if (d > 0) R.string.trim_forward else R.string.trim_aftward)
            Body(stringResource(R.string.trim_shift_result, tfmt(sw!!, 1), tfmt(abs(d), 1), dir))
        }
    } else if (m == null) {
        Text(stringResource(R.string.trim_shift_need_mctc), style = MaterialTheme.typography.bodyMedium)
    }

    Text(stringResource(R.string.trim_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 16.dp))
}

@Composable
private fun endChange(label: Int, cm: Double): String {
    val end = stringResource(label)
    return when {
        abs(cm) < 0.05 -> stringResource(R.string.trim_end_same, end)
        cm > 0 -> stringResource(R.string.trim_end_sinks, end, tfmt(cm, 1))
        else -> stringResource(R.string.trim_end_rises, end, tfmt(-cm, 1))
    }
}

@Composable
private fun Heading(res: Int) {
    Text(stringResource(res), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun ResultCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.calc_results), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@Composable
private fun TrimField(value: String, onChange: (String) -> Unit, label: Int, modifier: Modifier, signed: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        // Many decimal keypads have no minus key, so signed fields use the full keyboard.
        keyboardOptions = KeyboardOptions(keyboardType = if (signed) KeyboardType.Text else KeyboardType.Decimal),
        modifier = modifier,
    )
}
