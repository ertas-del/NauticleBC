package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import ca.nauticlebc.app.R
import ca.nauticlebc.app.news.NewsEntry
import ca.nauticlebc.app.update.ReleaseInfo
import ca.nauticlebc.app.update.UpdateCheck

/** Where an update check stands, for the what's new dialog. */
/** [STORE]: installed from Google Play, which handles updates itself, so the app does not check GitHub. */
enum class UpdateState { CHECKING, LATEST, AVAILABLE, OFFLINE, STORE }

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
 * whether a newer one is out, so this doubles as the "check for updates" place. A tall sheet rather than a small
 * alert, with the title and buttons fixed and only the notes scrolling, so nothing crowds the top bar.
 */
@Composable
fun WhatsNewDialog(
    welcome: String?,
    thanksTo: String?,
    testers: List<String>,
    entries: List<NewsEntry>,
    update: UpdateState,
    latest: ReleaseInfo?,
    onCheck: () -> Unit,
    onDismiss: () -> Unit,
    onOpenGuide: (() -> Unit)? = null,
) {
    val uri = LocalUriHandler.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.82f),
        ) {
            Column {
                Text(
                    stringResource(if (welcome != null) R.string.news_welcome_title else R.string.news_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp).semantics { heading() },
                )
                HorizontalDivider()
                Box(Modifier.weight(1f)) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        thanksTo?.let { name ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        if (name.isBlank()) stringResource(R.string.thanks_title) else stringResource(R.string.thanks_title_named, name),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(stringResource(R.string.thanks_body), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        welcome?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        onOpenGuide?.let { open ->
                            OutlinedButton(onClick = open, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.news_guide)) }
                        }
                        Text(
                            stringResource(R.string.dedication),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (testers.isNotEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.testers_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                                    Text(stringResource(R.string.testers_body), style = MaterialTheme.typography.bodyMedium)
                                    Text(testers.joinToString("  ·  "), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        entries.forEach { e ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(e.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                                    e.items.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.news_version, UpdateCheck.installedName), style = MaterialTheme.typography.labelLarge)
                            Text(
                                when (update) {
                                    UpdateState.CHECKING -> stringResource(R.string.news_checking)
                                    UpdateState.LATEST -> stringResource(R.string.news_latest)
                                    UpdateState.AVAILABLE -> stringResource(R.string.news_available, latest?.versionName ?: "")
                                    UpdateState.OFFLINE -> stringResource(R.string.news_offline)
                                    UpdateState.STORE -> stringResource(R.string.news_play)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    // A soft fade at the bottom edge shows there is more to scroll to.
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.surface))),
                    )
                }
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (update) {
                        UpdateState.AVAILABLE -> TextButton(onClick = { runCatching { uri.openUri(UpdateCheck.APK_URL) } }) {
                            Text(stringResource(R.string.update_button))
                        }
                        UpdateState.CHECKING, UpdateState.STORE -> {}
                        else -> TextButton(onClick = onCheck) { Text(stringResource(R.string.news_check)) }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onDismiss) { Text(stringResource(R.string.news_ok)) }
                }
            }
        }
    }
}
