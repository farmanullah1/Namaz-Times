package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface CloudAuthState {
    data object SignedOut : CloudAuthState
    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String
    ) : CloudAuthState
}

/**
 * Optional Google Sign-In using Jetpack CredentialManager + Firebase Auth.
 * Local offline usage works identically when signed out.
 */
class GoogleAuthRepository(context: Context) {

    private val appContext = context.applicationContext
    private val credentialManager: CredentialManager by lazy { CredentialManager.create(appContext) }

    private fun resolveAuth(): FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        Firebase.auth
    }.getOrNull()

    private val _authState = MutableStateFlow(toAuthState(resolveAuth()?.currentUser))
    val authState: StateFlow<CloudAuthState> = _authState.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _authState.value = toAuthState(firebaseAuth.currentUser)
    }

    private val auth: FirebaseAuth? by lazy {
        resolveAuth()?.also { instance ->
            instance.addAuthStateListener(authListener)
        }
    }

    init {
        auth
    }

    fun currentUser(): FirebaseUser? = auth?.currentUser

    suspend fun signInWithGoogle(activityContext: Context): Result<CloudAuthState.SignedIn> {
        val webClientId = runCatching { appContext.getString(R.string.default_web_client_id) }
            .getOrDefault("")
            .trim()
        if (webClientId.isEmpty() || webClientId.startsWith("REPLACE")) {
            return Result.failure(
                IllegalStateException("Google Sign-In client ID is not configured in this build.")
            )
        }
        val activity = activityContext.findActivity()
            ?: return Result.failure(IllegalStateException("An active window is required for Google Sign-In."))

        return try {
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val authInstance = auth
                    ?: return Result.failure(IllegalStateException("Firebase Auth is not initialized in this environment."))
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = authInstance.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Google Sign-In completed without a user account."))
                val signedIn = CloudAuthState.SignedIn(
                    uid = user.uid,
                    displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Signed-in user",
                    email = user.email.orEmpty()
                )
                _authState.value = signedIn
                Result.success(signedIn)
            } else {
                Result.failure(IllegalStateException("Unsupported credential type returned."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In", e)
            Result.failure(IllegalStateException("Sign-in cancelled."))
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials found on device", e)
            Result.failure(
                IllegalStateException(
                    "No Google account is available on this device. Add one in Android Settings or continue offline."
                )
            )
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Sign-In credential error", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google Sign-In failed."))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Failed to parse Google ID token", e)
            Result.failure(IllegalStateException("Could not verify Google account token."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase auth failed after Google Sign-In", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Sign-in failed."))
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }
            auth?.signOut()
            _authState.value = CloudAuthState.SignedOut
        }
    }

    private fun toAuthState(user: FirebaseUser?): CloudAuthState =
        if (user == null) {
            CloudAuthState.SignedOut
        } else {
            CloudAuthState.SignedIn(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Signed-in user",
                email = user.email.orEmpty()
            )
        }

    companion object {
        private const val TAG = "GoogleAuthRepo"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
