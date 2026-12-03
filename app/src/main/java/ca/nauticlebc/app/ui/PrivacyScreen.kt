package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R

/** What the app keeps, where, and how to remove it. Mirrors docs/privacy-policy.md. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val sections = listOf(
        R.string.privacy_h_phone to R.string.privacy_b_phone,
        R.string.privacy_h_account to R.string.privacy_b_account,
        R.string.privacy_h_where to R.string.privacy_b_where,
        R.string.privacy_h_testers to R.string.privacy_b_testers,
        R.string.privacy_h_never to R.string.privacy_b_never,
        R.string.privacy_h_delete to R.string.privacy_b_delete,
        R.string.privacy_h_contact to R.string.privacy_b_contact,
    )
    NauticleScaffold(title = stringResource(R.string.privacy_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.privacy_intro), style = MaterialTheme.typography.bodyLarge)
            for ((titleRes, bodyRes) in sections) {
                Text(
                    stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(bodyRes), style = MaterialTheme.typography.bodyLarge)
            }
            Text(stringResource(R.string.privacy_updated), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
