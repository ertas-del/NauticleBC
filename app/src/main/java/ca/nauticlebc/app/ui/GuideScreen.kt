package ca.nauticlebc.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R

/** One part of the guide: a heading, a few sentences, and sometimes a button that goes straight there. */
private data class GuidePart(@StringRes val title: Int, @StringRes val body: Int, @StringRes val action: Int? = null, val onAction: (() -> Unit)? = null)

/**
 * A short guide to the app, written as full sentences rather than tips, one part per card. Opens from the welcome
 * sheet on first install and from Home, under The app.
 */
@Composable
fun GuideScreen(onBack: () -> Unit, onOpenMap: () -> Unit, onOpenTickets: () -> Unit) {
    val parts = listOf(
        GuidePart(R.string.guide_h_ticket, R.string.guide_b_ticket, R.string.guide_a_ticket, onOpenTickets),
        GuidePart(R.string.guide_h_today, R.string.guide_b_today),
        GuidePart(R.string.guide_h_lessons, R.string.guide_b_lessons),
        GuidePart(R.string.guide_h_learn, R.string.guide_b_learn),
        GuidePart(R.string.guide_h_map, R.string.guide_b_map, R.string.guide_a_map, onOpenMap),
        GuidePart(R.string.guide_h_practise, R.string.guide_b_practise),
        GuidePart(R.string.guide_h_records, R.string.guide_b_records),
        GuidePart(R.string.guide_h_comfort, R.string.guide_b_comfort),
        GuidePart(R.string.guide_h_help, R.string.guide_b_help),
    )
    NauticleScaffold(title = stringResource(R.string.guide_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.guide_intro), style = MaterialTheme.typography.bodyLarge)
            for (part in parts) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(part.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                        Text(stringResource(part.body), style = MaterialTheme.typography.bodyLarge)
                        if (part.action != null && part.onAction != null) {
                            OutlinedButton(onClick = part.onAction) { Text(stringResource(part.action)) }
                        }
                    }
                }
            }
            Text(stringResource(R.string.study_aid_notice), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
        }
    }
}
