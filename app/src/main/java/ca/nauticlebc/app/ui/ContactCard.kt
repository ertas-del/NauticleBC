package ca.nauticlebc.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.update.UpdateCheck

/**
 * "Contact us" on the account screen: the project's email address, and buttons that open the phone's email app with
 * a subject filled in. A bug report also starts the email with the app version and the phone model, which the person
 * sees and can change before sending.
 */
@Composable
internal fun ContactCard() {
    val context = LocalContext.current
    val address = stringResource(R.string.contact_email)
    var noMailApp by remember { mutableStateOf(false) }
    val bugSubject = stringResource(R.string.contact_bug_subject)
    val bugBody = stringResource(
        R.string.contact_bug_body,
        UpdateCheck.installedName,
        "${Build.MANUFACTURER} ${Build.MODEL}",
        Build.VERSION.RELEASE ?: "",
    )
    val feedbackSubject = stringResource(R.string.contact_feedback_subject)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.contact_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.contact_body), style = MaterialTheme.typography.bodyLarge)
            SelectionContainer { Text(address, style = MaterialTheme.typography.titleSmall) }
            Button(onClick = { noMailApp = !email(context, address, bugSubject, bugBody) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.contact_bug))
            }
            OutlinedButton(onClick = { noMailApp = !email(context, address, feedbackSubject, "") }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.contact_feedback))
            }
            Text(stringResource(R.string.contact_note), style = MaterialTheme.typography.bodyMedium)
            if (noMailApp) {
                Text(
                    stringResource(R.string.contact_no_mail_app, address),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

/** Opens an email app addressed to [to]; false when the phone has none. */
private fun email(context: Context, to: String, subject: String, body: String): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (body.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, body)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
