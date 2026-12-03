package ca.nauticlebc.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import ca.nauticlebc.app.markdown.MdText
import ca.nauticlebc.app.oral.OralResultStore
import ca.nauticlebc.app.oral.ScenarioScoring
import ca.nauticlebc.app.reading.ReadAloud
import ca.nauticlebc.app.reading.ReadingPrefsStore

private const val ORAL_PREFS = "oral"
private const val KEY_VOICE = "examiner_voice"

private fun speechInputIntent(prompt: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-CA")
    putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
}

private fun canTakeSpeech(context: Context): Boolean =
    speechInputIntent("").resolveActivity(context.packageManager) != null

/** What the examiner says at this step: the situation first, then the question. */
private fun examinerItems(scenario: OralScenario, step: Int): List<MdText.SpeechItem> = buildList {
    if (step == 0) add(MdText.SpeechItem(MdText.speakable(scenario.situation), 900))
    scenario.examinerPrompts.getOrNull(step)?.let { add(MdText.SpeechItem(MdText.speakable(it), 0)) }
}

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

    // The examiner's voice: the phone's own text-to-speech, switched on or off here and remembered.
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(ORAL_PREFS, Context.MODE_PRIVATE) }
    var voiceOn by remember { mutableStateOf(prefs.getBoolean(KEY_VOICE, false)) }
    val rate = remember { ReadingPrefsStore(context).load().speechRate }
    val voice = remember { ReadAloud(context) }
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }
    LaunchedEffect(scenario.id, step, voiceOn) {
        if (voiceOn && !finished) voice.speak(examinerItems(scenario, step), rate) else voice.stop()
    }
    val results = remember { OralResultStore(context) }
    var saved by remember { mutableIntStateOf(0) } // bumps after each save so the counts below refresh
    val passedCount = remember(saved, scenarios) { scenarios.count { results.passed(it.id) } }
    val best = remember(saved, scenario.id) { results.best(scenario.id) }
    val speechInput = remember { canTakeSpeech(context) }
    val listen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().trim()
            if (heard.isNotEmpty()) draft = if (draft.isBlank()) heard else draft.trimEnd() + " " + heard
        }
    }

    fun restart(next: Int) {
        index = next
        step = 0
        answers = ArrayList()
        draft = ""
        ticked = null
    }

    Text(stringResource(R.string.scenario_progress, index + 1, scenarios.size), style = MaterialTheme.typography.labelLarge)
    Text(
        buildString {
            append(stringResource(R.string.scenario_passed_count, passedCount, scenarios.size))
            if (best != null) {
                append(" ")
                append(stringResource(if (results.passed(scenario.id)) R.string.scenario_best_passed else R.string.scenario_best, best))
            }
        },
        style = MaterialTheme.typography.bodyMedium,
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = voiceOn, role = Role.Switch) { on ->
                voiceOn = on
                prefs.edit().putBoolean(KEY_VOICE, on).apply()
            },
    ) {
        Text(stringResource(R.string.scenario_voice_toggle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = voiceOn, onCheckedChange = null)
    }
    if (voiceOn && voice.unavailable) {
        Text(stringResource(R.string.scenario_voice_unavailable), style = MaterialTheme.typography.bodyMedium)
    }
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
        if (voiceOn && !voice.unavailable) {
            TextButton(onClick = { voice.speak(examinerItems(scenario, step), rate) }) {
                Text(stringResource(R.string.scenario_hear_again))
            }
        }
        Text(
            stringResource(if (speechInput) R.string.scenario_answer_hint_mic else R.string.scenario_answer_hint),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (speechInput) {
            val promptText = prompts[step]
            OutlinedButton(
                onClick = {
                    voice.stop()
                    try {
                        listen.launch(speechInputIntent(promptText))
                    } catch (_: ActivityNotFoundException) {
                        // The check above found a speech service; if it has gone since, typing still works.
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.scenario_speak_answer))
            }
        }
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
    LaunchedEffect(scenario.id, result) {
        results.record(scenario.id, result)
        saved += 1
    }
    val nextUnpassed = remember(saved, index) {
        (1 until scenarios.size).map { (index + it) % scenarios.size }.firstOrNull { !results.passed(scenarios[it].id) }
    }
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
    if (nextUnpassed != null && nextUnpassed != (index + 1) % scenarios.size) {
        OutlinedButton(onClick = { restart(nextUnpassed) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.scenario_next_unpassed))
        }
    }
    OutlinedButton(onClick = { restart(index) }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(stringResource(R.string.scenario_again))
    }
}
