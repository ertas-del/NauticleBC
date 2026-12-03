package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.PassPlans
import kotlin.random.Random

/** When must you leave to meet slack at the pass? Built on tides.tides-08-planning-a-pass. */
@Composable
internal fun PassPlanDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val p = remember(seed) { PassPlans.next(Random(seed)) }
    val answer = p.choices.indexOf(p.answer)
    val checked = picked >= 0
    val distance = "%.1f".format(p.distanceTenths / 10.0)

    Text(stringResource(R.string.pass_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.pass_table, PassPlans.clock(p.slackPst)), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(if (p.daylight) R.string.pass_dst_on else R.string.pass_dst_off), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.pass_trip, distance, p.speed, p.marginMinutes), style = MaterialTheme.typography.bodyLarge)
        }
    }
    Text(stringResource(R.string.pass_ask), style = MaterialTheme.typography.titleMedium)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        p.choices.forEachIndexed { i, t ->
            val label = PassPlans.clock(t)
            ChoiceCard(
                selected = picked == i,
                revealRight = checked && i == answer,
                revealWrong = checked && picked == i && i != answer,
                onClick = { if (!checked) { picked = i; asked++; if (i == answer) right++ } },
                description = label,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(label, style = MaterialTheme.typography.titleMedium) }
        }
    }
    if (checked) {
        Verdict(
            correct = picked == answer,
            detail = stringResource(
                if (p.daylight) R.string.pass_working_dst else R.string.pass_working,
                PassPlans.clock(p.slackPst), PassPlans.clock(p.slackClock), p.marginMinutes, PassPlans.clock(p.arrive),
                distance, p.speed, p.travelMinutes, PassPlans.clock(p.answer),
            ),
        )
        Text(stringResource(R.string.pass_note), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}
