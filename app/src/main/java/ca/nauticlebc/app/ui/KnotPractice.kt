package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.Knot
import ca.nauticlebc.app.drills.KnotSkill
import ca.nauticlebc.app.drills.KnotStore

/**
 * A practice checklist for the knots an examiner may ask for. The learner rates each one after tying it with a
 * real piece of rope. "Step by step" opens the knot's page in the Knots module; "watch how" opens the
 * animation on Animated Knots.
 */
@Composable
internal fun KnotPractice(onOpenLesson: (String) -> Unit, lessonIds: Set<String> = emptySet()) {
    val context = LocalContext.current
    val store = remember { KnotStore(context) }
    val skills = remember { mutableStateMapOf<Knot, KnotSkill>().apply { Knot.entries.forEach { put(it, store.get(it)) } } }
    val uri = LocalUriHandler.current
    val blind = skills.values.count { it == KnotSkill.BLIND }

    Text(stringResource(R.string.knot_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Text(stringResource(R.string.knot_help), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.knot_count, blind, Knot.entries.size), style = MaterialTheme.typography.titleSmall)
    Knot.entries.forEach { knot ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(knot.label), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(knot.job), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KnotSkill.entries.forEach { s ->
                        FilterChip(
                            selected = skills[knot] == s,
                            onClick = { skills[knot] = s; store.set(knot, s) },
                            label = { Text(stringResource(s.label)) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Only for knots whose page is in the content bundle yet.
                    if (knot.lesson in lessonIds) {
                        TextButton(onClick = { onOpenLesson(knot.lesson) }) { Text(stringResource(R.string.knot_steps)) }
                    }
                    TextButton(onClick = { runCatching { uri.openUri(knot.animation) } }) { Text(stringResource(R.string.knot_watch)) }
                }
            }
        }
    }
    Text(stringResource(R.string.knot_credit), style = MaterialTheme.typography.bodySmall)
}
