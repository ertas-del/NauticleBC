package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.content.OralScenario
import ca.nauticlebc.app.oral.ScenarioScoring

/**
 * Examiner-style oral practice: the situation, then each follow-up prompt in turn. The learner types or
 * dictates (with the keyboard's microphone) an answer, or answers out loud and leaves it blank. At the end
 * the expected points are ticked where the answer mentions them, and the learner corrects the ticks.
 */
@Composable
internal fun ScenarioPractice(scenarios: List<OralScenario>) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val scenario = scenarios[index.coerceIn(0, scenarios.lastIndex)]
    var step by rememberSaveable(scenario.id) { mutableIntStateOf(0) }
    var answers by rememberSaveable(scenario.id) { mutableStateOf(ArrayList<String>()) }
    var draft by rememberSaveable(scenario.id, step) { mutableStateOf("") }
    var ticked by rememberSaveable(scenario.id) { mutableStateOf<ArrayList<Int>?>(null) }
    val prompts = scenario.examinerPrompts
    val finished = step >= prompts.size

    fun restart(next: Int) {
        index = next
        step = 0
        answers = ArrayList()
        draft = ""
        ticked = null
    }

    Text(stringResource(R.string.scenario_progress, index + 1, scenarios.size), style = MaterialTheme.typography.labelLarge)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.scenario_situation), style = MaterialTheme.typography.labelLarge)
            Text(scenario.situation, style = MaterialTheme.typography.bodyLarge)
        }
    }

    // What has been asked and answered so far.
    prompts.take(step.coerceAtMost(prompts.size)).forEachIndexed { i, p ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(p, style = MaterialTheme.typography.titleSmall)
            val a = answers.getOrNull(i).orEmpty()
            Text(
                if (a.isBlank()) stringResource(R.string.scenario_answered_aloud) else a,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (!finished) {
        Text(
            prompts[step],
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.scenario_answer_hint), style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text(stringResource(R.string.scenario_answer_label)) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                answers = ArrayList(answers + draft.trim())
                step += 1
                if (step >= prompts.size) {
                    val all = answers.joinToString(" ")
                    ticked = ArrayList(ScenarioScoring.autoMarks(scenario.expectedPoints, all).sorted())
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(if (step == prompts.lastIndex) R.string.scenario_finish else R.string.scenario_next_prompt))
        }
        return
    }

    // Debrief
    val marks = ticked.orEmpty().toSet()
    val result = ScenarioScoring.result(scenario.expectedPoints, marks)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (result.pass) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(if (result.pass) R.string.scenario_result_pass else R.string.scenario_result_work),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.scenario_result_score, result.covered, result.total, result.percent), style = MaterialTheme.typography.bodyLarge)
            if (result.requiredMissed.isNotEmpty()) {
                Text(stringResource(R.string.scenario_result_required, result.requiredMissed.size), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Text(stringResource(R.string.scenario_debrief_hint), style = MaterialTheme.typography.bodyMedium)
    scenario.expectedPoints.forEachIndexed { i, p ->
        val checked = i in marks
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Checkbox) { on ->
                    ticked = ArrayList(if (on) (marks + i).sorted() else (marks - i).sorted())
                }
                .padding(vertical = 4.dp),
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            Column(Modifier.padding(start = 12.dp)) {
                Text(p.point, style = MaterialTheme.typography.bodyLarge)
                if (p.required) {
                    Text(
                        stringResource(R.string.scenario_must_cover),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
    if (scenario.reviewStatus != "expert_reviewed") {
        Text(stringResource(R.string.review_draft), style = MaterialTheme.typography.bodySmall)
    }
    Button(onClick = { restart((index + 1) % scenarios.size) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.scenario_next))
    }
    OutlinedButton(onClick = { restart(index) }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(stringResource(R.string.scenario_again))
    }
}
