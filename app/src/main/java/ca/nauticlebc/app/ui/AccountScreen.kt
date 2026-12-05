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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
import ca.nauticlebc.app.account.Testers
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The optional account: sign in to keep study progress and the sea time log in the cloud. */
@Composable
fun AccountScreen(onBack: () -> Unit, onOpenPrivacy: () -> Unit) {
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
                ContactCard()
                PrivacyLink(onOpenPrivacy)
                return@Column
            }
            val repo = remember { AccountRepository(context.applicationContext) }
            var user by remember { mutableStateOf(repo.current()) }
            DisposableEffect(repo) {
                val remove = repo.addListener { user = it }
                onDispose { remove() }
            }
            var deleted by remember { mutableStateOf(false) }
            // Lives as long as this screen, so a delete can finish after the signed-in part has gone.
            val screenScope = rememberCoroutineScope()
            val signedIn = user
            if (deleted && signedIn == null) {
                InfoCard(stringResource(R.string.account_deleted_title), stringResource(R.string.account_deleted_body))
            }
            if (signedIn == null) SignedOut(repo) else SignedIn(repo, signedIn, screenScope, onDeleted = { deleted = true })
            ContactCard()
            PrivacyLink(onOpenPrivacy)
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
    var nickname by remember { mutableStateOf("") }
    var listMe by remember { mutableStateOf(false) }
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
    Text(
        stringResource(R.string.account_new_heading),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
    )
    NicknameField(nickname) { nickname = it }
    TesterOptIn(checked = listMe, enabled = Testers.clean(nickname).isNotEmpty()) { listMe = it }
    OutlinedButton(
        onClick = { run { repo.createWithEmail(email, password, nickname, listMe && Testers.clean(nickname).isNotEmpty()) } },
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
private fun SignedIn(repo: AccountRepository, user: AccountUser, screenScope: CoroutineScope, onDeleted: () -> Unit) {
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
    NicknameCard(repo, user)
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
    HorizontalDivider()
    DeleteAccount(repo, busy = busy, scope = screenScope, onDeleted = onDeleted)
}

@Composable
private fun NicknameField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 30) onChange(it) },
        label = { Text(stringResource(R.string.account_nickname)) },
        supportingText = { Text(stringResource(R.string.account_nickname_help)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Opt-in, off by default: put the nickname (and nothing else) on the public beta testers list. */
@Composable
private fun TesterOptIn(checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked && enabled, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
    ) {
        Checkbox(checked = checked && enabled, onCheckedChange = null, enabled = enabled)
        Column(Modifier.padding(start = 12.dp)) {
            Text(stringResource(R.string.account_list_me), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(if (enabled) R.string.account_list_me_note else R.string.account_list_me_needs_name),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Change the nickname after signing up, and join or leave the public beta testers list. */
@Composable
private fun NicknameCard(repo: AccountRepository, user: AccountUser) {
    val scope = rememberCoroutineScope()
    var saved by remember(user.uid) { mutableStateOf(user.name.orEmpty()) }
    var nickname by remember(user.uid) { mutableStateOf(user.name.orEmpty()) }
    var listed by remember(user.uid) { mutableStateOf<Boolean?>(null) }
    var working by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(user.uid) { listed = Testers.isListed(user.uid) }
    val savedText = stringResource(R.string.account_nickname_saved)
    val failText = stringResource(R.string.account_nickname_failed)
    val clean = Testers.clean(nickname)

    fun work(block: suspend () -> Unit) {
        if (working) return
        working = true
        note = null
        scope.launch {
            note = try { block(); savedText } catch (e: Exception) { failText }
            working = false
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.account_nickname_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            NicknameField(nickname) { nickname = it }
            Button(
                onClick = { work { repo.setNickname(nickname); saved = clean } },
                enabled = !working && clean != saved,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.account_nickname_save)) }
            listed?.let { isListed ->
                TesterOptIn(checked = isListed, enabled = saved.isNotEmpty()) { want ->
                    work {
                        if (want) Testers.join(user.uid, saved) else Testers.leave(user.uid)
                        listed = want
                    }
                }
            }
            note?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}

@Composable
private fun PrivacyLink(onOpenPrivacy: () -> Unit) {
    TextButton(onClick = onOpenPrivacy, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.account_privacy))
    }
}

/** The delete button and its confirm dialog. Asks Google or the password again before anything is removed. */
@Composable
private fun DeleteAccount(repo: AccountRepository, busy: Boolean, scope: CoroutineScope, onDeleted: () -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val google = remember { repo.signsInWithGoogle() }
    val problemText = problemMessages()

    OutlinedButton(
        onClick = { open = true; message = null; password = "" },
        enabled = !busy,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.account_delete)) }
    Text(stringResource(R.string.account_delete_note), style = MaterialTheme.typography.bodyMedium)

    if (!open) return
    AlertDialog(
        onDismissRequest = { if (!working) open = false },
        title = { Text(stringResource(R.string.account_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.account_delete_body), style = MaterialTheme.typography.bodyLarge)
                if (google) {
                    Text(stringResource(R.string.account_delete_google), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(stringResource(R.string.account_delete_password), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.account_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                message?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val activity = context as? Activity ?: return@TextButton
                    working = true
                    message = null
                    scope.launch {
                        try {
                            repo.deleteAccount(activity, password.ifEmpty { null })
                            open = false
                            onDeleted()
                        } catch (e: AccountException) {
                            message = problemText(e.problem)
                        } finally {
                            working = false
                        }
                    }
                },
                enabled = !working && (google || password.isNotEmpty()),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(if (working) R.string.account_deleting else R.string.account_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = { open = false }, enabled = !working) { Text(stringResource(R.string.account_delete_cancel)) }
        },
    )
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
