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
import ca.nauticlebc.app.drills.LoadItem
import ca.nauticlebc.app.drills.LoadingCalc
import kotlin.math.abs

private fun num(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

private fun fmt(v: Double, places: Int = 2) = "%.${places}f".format(v)

private fun emptyRow() = arrayListOf("", "", "", "", "")

private fun exampleRows(names: List<String>): ArrayList<ArrayList<String>> = ArrayList(
    LoadingCalc.example.mapIndexed { i, item ->
        arrayListOf(names.getOrElse(i) { item.name }, fmt(item.weight, 1), fmt(item.kg), if (item.fsm == 0.0) "" else fmt(item.fsm, 1), "")
    },
)

/**
 * A practice loading table: weights, heights of their centres, free surface moments and side offsets,
 * giving KG, the free surface correction, fluid GM and the list. Uses the method taught in the SCS 3 lessons.
 */
@Composable
internal fun LoadingCalculator() {
    val lightship = stringResource(R.string.calc_ex_lightship)
    val exampleNames = listOf(
        lightship,
        stringResource(R.string.calc_ex_fuel),
        stringResource(R.string.calc_ex_water),
        stringResource(R.string.calc_ex_stores),
        stringResource(R.string.calc_ex_deck),
    )
    var rows by rememberSaveable { mutableStateOf(arrayListOf(arrayListOf(lightship, "", "", "", ""), emptyRow(), emptyRow())) }
    var km by rememberSaveable { mutableStateOf("") }

    fun update(i: Int, field: Int, value: String) {
        rows = ArrayList(rows.mapIndexed { j, r -> if (j == i) ArrayList(r).also { it[field] = value } else r })
    }

    Text(stringResource(R.string.calc_intro), style = MaterialTheme.typography.bodyLarge)
    TextButton(onClick = { rows = exampleRows(exampleNames); km = fmt(LoadingCalc.EXAMPLE_KM) }) {
        Text(stringResource(R.string.calc_load_example))
    }

    rows.forEachIndexed { i, r ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = r[0], onValueChange = { update(i, 0, it) },
                    label = { Text(stringResource(R.string.calc_item)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(r[1], { update(i, 1, it) }, R.string.calc_weight, Modifier.weight(1f), signed = true)
                    NumberField(r[2], { update(i, 2, it) }, R.string.calc_kg, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(r[3], { update(i, 3, it) }, R.string.calc_fsm, Modifier.weight(1f))
                    NumberField(r[4], { update(i, 4, it) }, R.string.calc_tcg, Modifier.weight(1f), signed = true)
                }
                if (rows.size > 1) {
                    TextButton(onClick = { rows = ArrayList(rows.filterIndexed { j, _ -> j != i }) }) {
                        Text(stringResource(R.string.calc_remove))
                    }
                }
            }
        }
    }
    OutlinedButton(onClick = { rows = ArrayList(rows + listOf(emptyRow())) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.calc_add))
    }
    NumberField(km, { km = it }, R.string.calc_km, Modifier.fillMaxWidth())

    val items = rows.mapNotNull { r ->
        val w = num(r[1]) ?: return@mapNotNull null
        val kg = num(r[2]) ?: return@mapNotNull null
        LoadItem(r[0], w, kg, num(r[3]) ?: 0.0, num(r[4]) ?: 0.0)
    }
    val result = LoadingCalc.compute(items, num(km))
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
                Text(stringResource(R.string.calc_need_rows), style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(stringResource(R.string.calc_disp, fmt(result.displacement, 1)), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.calc_vm, fmt(result.verticalMoments, 1)), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.calc_kg_solid, fmt(result.kgSolid)), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.calc_fsc, fmt(result.freeSurfaceMoments, 1), fmt(result.freeSurfaceCorrection)), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.calc_kg_fluid, fmt(result.kgFluid)), style = MaterialTheme.typography.bodyLarge)
                result.gm?.let { gm ->
                    Text(stringResource(R.string.calc_gm, fmt(gm)), style = MaterialTheme.typography.titleMedium)
                    if (gm <= 0) Text(stringResource(R.string.calc_gm_negative), style = MaterialTheme.typography.bodyLarge)
                } ?: Text(stringResource(R.string.calc_need_km), style = MaterialTheme.typography.bodyMedium)
                result.listDegrees?.let { list ->
                    if (abs(list) >= 0.05) {
                        val side = stringResource(if (list > 0) R.string.calc_stbd else R.string.calc_port)
                        Text(stringResource(R.string.calc_list, fmt(abs(list), 1), side, fmt(result.transverseMoment, 1)), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
    Text(stringResource(R.string.calc_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 16.dp))
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: Int, modifier: Modifier, signed: Boolean = false) {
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
