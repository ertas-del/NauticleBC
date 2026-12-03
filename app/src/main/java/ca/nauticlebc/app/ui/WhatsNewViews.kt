package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.news.NewsEntry
import ca.nauticlebc.app.update.ReleaseInfo
import ca.nauticlebc.app.update.UpdateCheck

/** Where an update check stands, for the what's new dialog. */
enum class UpdateState { CHECKING, LATEST, AVAILABLE, OFFLINE }

/** The banner on Home when a newer build is out. The download replaces the app and keeps the learner's data. */
@Composable
fun UpdateBanner(info: ReleaseInfo) {
    val uri = LocalUriHandler.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.update_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.update_body, info.versionName, UpdateCheck.installedName), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { runCatching { uri.openUri(UpdateCheck.APK_URL) } }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.update_button))
            }
        }
    }
}

/**
 * Welcome (first install) and what changed in the updates the learner has not seen. Also shows the version and
 * whether a newer one is out, so this doubles as the "check for updates" place.
 */
@Composable
fun WhatsNewDialog(
    welcome: String?,
    entries: List<NewsEntry>,
    update: UpdateState,
    latest: ReleaseInfo?,
    onCheck: () -> Unit,
    onDismiss: () -> Unit,
) {
    val uri = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (welcome != null) R.string.news_welcome_title else R.string.news_title)) },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                welcome?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                entries.forEach { e ->
                    Text(e.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    e.items.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                }
                Text(stringResource(R.string.news_version, UpdateCheck.installedName), style = MaterialTheme.typography.labelMedium)
                Text(
                    when (update) {
                        UpdateState.CHECKING -> stringResource(R.string.news_checking)
                        UpdateState.LATEST -> stringResource(R.string.news_latest)
                        UpdateState.AVAILABLE -> stringResource(R.string.news_available, latest?.versionName ?: "")
                        UpdateState.OFFLINE -> stringResource(R.string.news_offline)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (update == UpdateState.AVAILABLE) {
                    Button(onClick = { runCatching { uri.openUri(UpdateCheck.APK_URL) } }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.update_button))
                    }
                } else if (update != UpdateState.CHECKING) {
                    TextButton(onClick = onCheck) { Text(stringResource(R.string.news_check)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.news_ok)) } },
    )
}
