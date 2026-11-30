package ca.nauticlebc.app.ui

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.account.AccountException
import ca.nauticlebc.app.account.AccountProblem
import ca.nauticlebc.app.account.AccountRepository
import ca.nauticlebc.app.account.AccountUser
import ca.nauticlebc.app.account.Cloud
import ca.nauticlebc.app.account.CloudSync
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

/** The optional account: sign in to keep study progress and the sea time log in the cloud. */
@Composable
fun AccountScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    NauticleScaffold(title = stringResource(R.string.account_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!Cloud.init(context)) {
                InfoCard(stringResource(R.string.account_not_set_up_title), stringResource(R.string.account_not_set_up_body))
                return@Column
            }
            val repo = remember { AccountRepository(context.applicationContext) }
            var user by remember { mutableStateOf(repo.current()) }
            DisposableEffect(repo) {
                val remove = repo.addListener { user = it }
                onDispose { remove() }
            }
            val signedIn = user
            if (signedIn == null) SignedOut(repo) else SignedIn(repo, signedIn)
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun SignedOut(repo: AccountRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val problemText = problemMessages()

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                block()
                if (CloudSync.sync(context).localReplaced) (context as? Activity)?.recreate()
            } catch (e: AccountException) {
                message = problemText(e.problem)
            } finally {
                busy = false
            }
        }
    }

    InfoCard(stringResource(R.string.account_why_title), stringResource(R.string.account_why_body))

    if (Cloud.googleEnabled) {
        Button(
            onClick = { (context as? Activity)?.let { act -> run { repo.signInWithGoogle(act) } } },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.account_google)) }
        HorizontalDivider()
    }

    Text(
        stringResource(R.string.account_email_heading),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text(stringResource(R.string.account_email)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text(stringResource(R.string.account_password)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { run { repo.signInWithEmail(email, password) } },
        enabled = !busy && email.isNotBlank() && password.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.account_sign_in)) }
    OutlinedButton(
        onClick = { run { repo.createWithEmail(email, password) } },
        enabled = !busy && email.isNotBlank() && password.length >= 6,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.account_create)) }
    val resetSent = stringResource(R.string.account_reset_sent)
    TextButton(
        onClick = { run { repo.sendPasswordReset(email); message = resetSent } },
        enabled = !busy && email.isNotBlank(),
    ) { Text(stringResource(R.string.account_forgot)) }
    Text(stringResource(R.string.account_password_rule), style = MaterialTheme.typography.bodyMedium)

    message?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun SignedIn(repo: AccountRepository, user: AccountUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var lastSynced by remember { mutableStateOf(CloudSync.lastSyncedAt(context)) }
    var failed by remember { mutableStateOf(false) }
    InfoCard(
        stringResource(R.string.account_signed_in_title),
        stringResource(R.string.account_signed_in_as, user.email ?: user.name ?: user.uid),
    )
    Text(stringResource(R.string.account_signed_in_body), style = MaterialTheme.typography.bodyLarge)
    Text(
        if (lastSynced > 0L) stringResource(R.string.account_last_saved, DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastSynced)))
        else stringResource(R.string.account_never_saved),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    if (failed) {
        Text(stringResource(R.string.account_save_failed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
    Button(
        onClick = {
            busy = true
            failed = false
            scope.launch {
                val result = CloudSync.sync(context)
                busy = false
                failed = !result.ok
                lastSynced = CloudSync.lastSyncedAt(context)
                if (result.localReplaced) (context as? Activity)?.recreate()
            }
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(if (busy) R.string.account_saving else R.string.account_save_now)) }
    OutlinedButton(
        onClick = {
            scope.launch {
                CloudSync.sync(context, pushOnly = true)
                CloudSync.forget(context)
                repo.signOut()
            }
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.account_sign_out)) }
    Text(stringResource(R.string.account_sign_out_note), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun problemMessages(): (AccountProblem) -> String? {
    val cancelled = null
    val network = stringResource(R.string.account_err_network)
    val badEmail = stringResource(R.string.account_err_email)
    val wrong = stringResource(R.string.account_err_wrong)
    val weak = stringResource(R.string.account_err_weak)
    val inUse = stringResource(R.string.account_err_in_use)
    val none = stringResource(R.string.account_err_no_account)
    val recent = stringResource(R.string.account_err_recent)
    val other = stringResource(R.string.account_err_other)
    return { p ->
        when (p) {
            AccountProblem.CANCELLED -> cancelled
            AccountProblem.NO_NETWORK -> network
            AccountProblem.BAD_EMAIL -> badEmail
            AccountProblem.WRONG_PASSWORD -> wrong
            AccountProblem.WEAK_PASSWORD -> weak
            AccountProblem.EMAIL_IN_USE -> inUse
            AccountProblem.NO_ACCOUNT -> none
            AccountProblem.NEEDS_RECENT_SIGN_IN -> recent
            AccountProblem.OTHER -> other
        }
    }
}
