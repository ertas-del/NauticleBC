package ca.nauticlebc.app.account

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import ca.nauticlebc.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await

/**
 * Optional account. Nothing here is needed to use the app: everything still works on the phone alone.
 * Firebase is only switched on when the build has a google-services.json (see app/build.gradle.kts).
 */
object Cloud {
    /** True when this build was made with Firebase settings. */
    val configured: Boolean get() = BuildConfig.FIREBASE_APP_ID.isNotEmpty() && BuildConfig.FIREBASE_API_KEY.isNotEmpty()

    /** True when Google sign-in can be offered (needs the web client id from Firebase). */
    val googleEnabled: Boolean get() = configured && BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotEmpty()

    /** Starts Firebase once. Returns false (and does nothing) when the build has no Firebase settings. */
    fun init(context: Context): Boolean {
        if (!configured) return false
        val app = context.applicationContext
        if (FirebaseApp.getApps(app).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                .apply { if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotEmpty()) setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET) }
                .build()
            FirebaseApp.initializeApp(app, options)
        }
        return true
    }
}

/** What the account screen needs to know about the signed-in person. */
data class AccountUser(val uid: String, val email: String?, val name: String?)

/** Why a sign-in attempt did not work, in terms the screen can turn into a plain message. */
enum class AccountProblem { CANCELLED, NO_NETWORK, BAD_EMAIL, WRONG_PASSWORD, WEAK_PASSWORD, EMAIL_IN_USE, NO_ACCOUNT, NEEDS_RECENT_SIGN_IN, OTHER }

class AccountException(val problem: AccountProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/** Sign-in, sign-out and the current user. Call only when [Cloud.init] returned true. */
class AccountRepository(private val context: Context) {
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    fun current(): AccountUser? = auth.currentUser?.toAccountUser()

    fun addListener(onChange: (AccountUser?) -> Unit): () -> Unit {
        val listener = FirebaseAuth.AuthStateListener { onChange(it.currentUser?.toAccountUser()) }
        auth.addAuthStateListener(listener)
        return { auth.removeAuthStateListener(listener) }
    }

    /** Shows Google's own "Sign in with Google" sheet, then signs in to Firebase with the result. */
    suspend fun signInWithGoogle(activity: Activity): AccountUser = guard {
        val signed = auth.signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken(activity), null)).await()
        signed.user?.toAccountUser() ?: throw AccountException(AccountProblem.OTHER)
    }

    private suspend fun googleIdToken(activity: Activity): String {
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = try {
            CredentialManager.create(activity).getCredential(activity, request)
        } catch (e: GetCredentialCancellationException) {
            throw AccountException(AccountProblem.CANCELLED, e)
        }
        val credential = result.credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw AccountException(AccountProblem.OTHER)
        }
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }

    /** True when the signed-in person uses Google, so deleting asks Google (not a password) to confirm. */
    fun signsInWithGoogle(): Boolean =
        auth.currentUser?.providerData?.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } == true

    /**
     * Deletes the account and its cloud copy for good. Firebase only deletes an account right after a fresh
     * sign-in, so this first asks the person to prove it is them: Google's sheet, or their [password].
     * The study data on this phone is left alone.
     */
    suspend fun deleteAccount(activity: Activity, password: String?) = guard {
        val user = auth.currentUser ?: throw AccountException(AccountProblem.OTHER)
        val credential = if (signsInWithGoogle()) {
            GoogleAuthProvider.getCredential(googleIdToken(activity), null)
        } else {
            val email = user.email ?: throw AccountException(AccountProblem.OTHER)
            if (password.isNullOrEmpty()) throw AccountException(AccountProblem.WRONG_PASSWORD)
            EmailAuthProvider.getCredential(email, password)
        }
        user.reauthenticate(credential).await()
        // Hold the sync lock so a background save cannot write the document back between the two deletes.
        CloudSync.exclusive {
            FirebaseFirestore.getInstance().collection("users").document(user.uid).delete().await()
            CloudSync.forget(context)
            user.delete().await()
        }
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
        Unit
    }

    suspend fun signInWithEmail(email: String, password: String): AccountUser = guard {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        result.user?.toAccountUser() ?: throw AccountException(AccountProblem.OTHER)
    }

    suspend fun createWithEmail(email: String, password: String): AccountUser = guard {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        result.user?.toAccountUser() ?: throw AccountException(AccountProblem.OTHER)
    }

    suspend fun sendPasswordReset(email: String) = guard {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    /** Signs out of the account. The study data stays on this phone. */
    suspend fun signOut() {
        auth.signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    private suspend fun <T> guard(block: suspend () -> T): T = try {
        block()
    } catch (e: AccountException) {
        throw e
    } catch (e: FirebaseAuthException) {
        throw AccountException(problemFor(e.errorCode), e)
    } catch (e: com.google.firebase.FirebaseNetworkException) {
        throw AccountException(AccountProblem.NO_NETWORK, e)
    } catch (e: FirebaseFirestoreException) {
        val offline = e.code == FirebaseFirestoreException.Code.UNAVAILABLE || e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
        throw AccountException(if (offline) AccountProblem.NO_NETWORK else AccountProblem.OTHER, e)
    } catch (e: androidx.credentials.exceptions.NoCredentialException) {
        throw AccountException(AccountProblem.NO_ACCOUNT, e)
    } catch (e: Exception) {
        throw AccountException(AccountProblem.OTHER, e)
    }

    companion object {
        /** Firebase Auth error codes mapped to the few cases the screen explains. */
        fun problemFor(code: String?): AccountProblem = when (code) {
            "ERROR_INVALID_EMAIL" -> AccountProblem.BAD_EMAIL
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS" -> AccountProblem.WRONG_PASSWORD
            "ERROR_WEAK_PASSWORD" -> AccountProblem.WEAK_PASSWORD
            "ERROR_EMAIL_ALREADY_IN_USE" -> AccountProblem.EMAIL_IN_USE
            "ERROR_USER_NOT_FOUND" -> AccountProblem.NO_ACCOUNT
            "ERROR_REQUIRES_RECENT_LOGIN" -> AccountProblem.NEEDS_RECENT_SIGN_IN
            "ERROR_NETWORK_REQUEST_FAILED" -> AccountProblem.NO_NETWORK
            else -> AccountProblem.OTHER
        }
    }
}

private fun FirebaseUser.toAccountUser() = AccountUser(uid = uid, email = email, name = displayName)
