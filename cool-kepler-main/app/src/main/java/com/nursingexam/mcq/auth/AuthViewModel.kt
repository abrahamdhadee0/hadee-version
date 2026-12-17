package com.nursingexam.mcq.auth

import android.app.Application
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.FirebaseTooManyRequestsException
import com.nursingexam.mcq.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** The signed-in person, as far as the UI needs to know. Nothing else is kept. */
data class SignedInUser(
    /** Firebase user id. Used only to bind purchases to the account (hashed before it leaves the phone). */
    val uid: String,
    val email: String,
    val displayName: String,
    val usesPassword: Boolean,
    val usesGoogle: Boolean
)

data class AuthUiState(
    /** False until Firebase has reported the stored session once (avoids flashing the sign-in screen). */
    val ready: Boolean = false,
    val user: SignedInUser? = null,
    val guest: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    /** True right after the person signed in or signed up on this phone (not when a saved session resumes). */
    val freshSignIn: Boolean = false
) {
    /** The sign-in / sign-up screen is shown when nobody is signed in and they haven't chosen guest. */
    val needsAuthScreen: Boolean get() = ready && user == null && !guest
}

/**
 * Email/password and Google sign-in using Firebase Authentication.
 * Passwords are only passed to Firebase; they are never stored or logged by the app.
 */
class AuthViewModel(app: Application) : AndroidViewModel(app) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val prefs = app.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(AuthUiState(guest = prefs.getBoolean(KEY_GUEST, false)))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private val listener = FirebaseAuth.AuthStateListener { fa ->
        val user = fa.currentUser?.toSignedIn()
        _state.update { it.copy(ready = true, user = user, guest = if (user != null) false else it.guest) }
    }

    init {
        auth.addAuthStateListener(listener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(listener)
        super.onCleared()
    }

    fun clearMessages() = _state.update { it.copy(error = null, info = null) }

    /** The paywall server has taken note of this sign-in; stop flagging it as fresh. */
    fun consumeFreshSignIn() = _state.update { it.copy(freshSignIn = false) }

    /**
     * Signs this phone out because the account became active on another phone
     * (one purchase, one active sign-in).
     */
    fun signOutBecauseReplaced(activityContext: Context) {
        signOut(activityContext)
        _state.update {
            it.copy(info = "You were signed out because this account was signed in on another phone. Sign in again to use it here.")
        }
    }

    fun continueAsGuest() {
        prefs.edit().putBoolean(KEY_GUEST, true).apply()
        _state.update { it.copy(guest = true, error = null, info = null) }
    }

    /** Guest wants to sign in or sign up: show the auth screen again. */
    fun showAuthScreen() {
        prefs.edit().putBoolean(KEY_GUEST, false).apply()
        _state.update { it.copy(guest = false, error = null, info = null) }
    }

    fun signUp(email: String, password: String, confirm: String) {
        val e = email.trim()
        AuthValidation.email(e)?.let { return fail(it) }
        AuthValidation.newPassword(password, confirm)?.let { return fail(it) }
        run(fresh = true) {
            auth.createUserWithEmailAndPassword(e, password).awaitTask()
        }
    }

    fun signIn(email: String, password: String) {
        val e = email.trim()
        AuthValidation.email(e)?.let { return fail(it) }
        if (password.isEmpty()) return fail("Please enter your password.")
        run(fresh = true) {
            auth.signInWithEmailAndPassword(e, password).awaitTask()
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        run(fresh = true) {
            val credential = googleAuthCredential(activityContext)
            auth.signInWithCredential(credential).awaitTask()
        }
    }

    /** Always answers the same way, so it can't be used to find out which emails have accounts. */
    fun sendPasswordReset(email: String) {
        val e = email.trim()
        AuthValidation.email(e)?.let { return fail(it) }
        _state.update { it.copy(loading = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                auth.sendPasswordResetEmail(e).awaitTask()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                if (ex is FirebaseNetworkException) {
                    _state.update { it.copy(loading = false, error = describe(ex)) }
                    return@launch
                }
                // Any other outcome (including "no such user") is reported the same way on purpose.
            }
            _state.update {
                it.copy(
                    loading = false,
                    info = "If an account exists for $e, we've sent a link to reset the password. Check your inbox and spam folder."
                )
            }
        }
    }

    fun signOut(activityContext: Context) {
        auth.signOut()
        viewModelScope.launch {
            try {
                CredentialManager.create(activityContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (_: Exception) {
                // Signing out of Firebase already worked; clearing the Google hint is best effort.
            }
        }
        prefs.edit().putBoolean(KEY_GUEST, false).apply()
        _state.update { it.copy(guest = false, error = null, info = null) }
    }

    /**
     * Deletes the Firebase account. Firebase requires a recent sign-in for this, so the person
     * is asked to confirm: with their password (email accounts) or with Google (Google accounts).
     * The password is only handed to Firebase for the check and is not kept.
     */
    fun deleteAccount(activityContext: Context, password: String?, onDone: () -> Unit) {
        val user = auth.currentUser ?: return fail("You're not signed in.")
        _state.update { it.copy(loading = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                val email = user.email
                val credential: AuthCredential = if (_state.value.user?.usesPassword == true) {
                    if (password.isNullOrEmpty() || email.isNullOrEmpty()) {
                        _state.update { it.copy(loading = false, error = "Enter your password to confirm.") }
                        return@launch
                    }
                    EmailAuthProvider.getCredential(email, password)
                } else {
                    googleAuthCredential(activityContext)
                }
                user.reauthenticate(credential).awaitTask()
                user.delete().awaitTask()
                try {
                    CredentialManager.create(activityContext).clearCredentialState(ClearCredentialStateRequest())
                } catch (_: Exception) {
                }
                prefs.edit().putBoolean(KEY_GUEST, false).apply()
                _state.update {
                    it.copy(loading = false, user = null, guest = false, info = "Your account has been deleted.")
                }
                onDone()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                _state.update { it.copy(loading = false, error = describe(ex, deleting = true)) }
            }
        }
    }

    // ---- internals -------------------------------------------------------------------------

    private fun run(fresh: Boolean = false, block: suspend () -> Unit) {
        _state.update { it.copy(loading = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                block()
                _state.update { it.copy(loading = false, freshSignIn = fresh) }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: GetCredentialCancellationException) {
                _state.update { it.copy(loading = false) } // person closed the Google sheet: not an error
            } catch (ex: Exception) {
                _state.update { it.copy(loading = false, error = describe(ex)) }
            }
        }
    }

    private fun fail(message: String) {
        _state.update { it.copy(loading = false, error = message, info = null) }
    }

    private suspend fun googleAuthCredential(activityContext: Context): AuthCredential {
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
        val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
        val cred = result.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = try {
                GoogleIdTokenCredential.createFrom(cred.data).idToken
            } catch (e: GoogleIdTokenParsingException) {
                throw IllegalStateException("Google sign-in returned an unreadable response.", e)
            }
            return GoogleAuthProvider.getCredential(token, null)
        }
        throw IllegalStateException("Google sign-in returned an unexpected result.")
    }

    private fun describe(ex: Throwable, deleting: Boolean = false): String = when (ex) {
        is FirebaseAuthWeakPasswordException -> "That password is too weak. Use at least ${AuthValidation.MIN_PASSWORD} characters."
        is FirebaseAuthUserCollisionException ->
            "We couldn't create an account with that email. Try signing in, or use \"Forgot password\"."
        is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException ->
            // Same message for wrong password and unknown email (email enumeration protection).
            if (deleting) "That password isn't correct." else "Incorrect email or password."
        is FirebaseAuthRecentLoginRequiredException -> "Please sign in again, then try once more."
        is FirebaseNetworkException -> "No internet connection. Check your connection and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a few minutes and try again."
        is NoCredentialException ->
            "No Google account is available on this phone. Add a Google account in Settings and try again."
        is GetCredentialException -> "Google sign-in didn't complete. Please try again."
        else -> if (deleting) "We couldn't delete your account. Please try again."
        else "Something went wrong. Please try again."
    }

    private fun FirebaseUser.toSignedIn(): SignedInUser {
        val providers = providerData.map { it.providerId }
        return SignedInUser(
            uid = uid,
            email = email.orEmpty(),
            displayName = displayName.orEmpty(),
            usesPassword = EmailAuthProvider.PROVIDER_ID in providers,
            usesGoogle = GoogleAuthProvider.PROVIDER_ID in providers
        )
    }

    private companion object {
        const val KEY_GUEST = "guest_chosen"
    }
}

/** Waits for a Firebase Task without needing the coroutines-play-services library. */
private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T =
    suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) cont.resume(task.result)
            else cont.resumeWithException(task.exception ?: IllegalStateException("Task failed"))
        }
    }
