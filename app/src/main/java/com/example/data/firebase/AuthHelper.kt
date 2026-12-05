package com.example.data.firebase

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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthWebException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun isCertificateMismatchError(message: String?): Boolean {
    val lower = message?.lowercase().orEmpty()
    return "certificate hash" in lower ||
        "package certificate" in lower ||
        "cert_hash" in lower ||
        "invalid_cert" in lower ||
        "fingerprint" in lower ||
        "sha-1" in lower ||
        "sha-256" in lower ||
        "28444" in lower ||
        "10:" in lower ||
        "whitelisted" in lower ||
        "developer" in lower
}

private fun formatAuthError(error: Throwable): String {
    val raw = ((error as? GetCredentialException)?.errorMessage?.toString()
        ?: error.message
        ?: error.localizedMessage
        ?: "").trim()
    val lower = raw.lowercase()
    val authCode = (error as? FirebaseAuthException)?.errorCode?.lowercase().orEmpty()
    return when {
        error is TimeoutCancellationException ->
            "Sign-in timed out. Check your internet connection and try again or use Browser Sign-In below."
        error is FirebaseNetworkException || "network" in lower ->
            "Network error during sign-in. Check your internet connection and try again."
        isCertificateMismatchError(lower) || isCertificateMismatchError(authCode) ->
            "This APK's signing fingerprint (SHA-1/SHA-256) isn't registered in Firebase Console yet. Add your keystore's SHA-1 and SHA-256 to Firebase Console, download google-services.json, and rebuild."
        "28436" in lower || "blocked" in lower ->
            "Google account prompt is temporarily paused by Play Services. Use Browser Sign-In below to continue right away."
        error is FirebaseAuthWebException -> when (error.errorCode) {
            "ERROR_WEB_CONTEXT_CANCELED" ->
                "Browser sign-in was closed before completing. Tap Browser Sign-In to try again."
            "ERROR_WEB_CONTEXT_ALREADY_PRESENTED" ->
                "A sign-in browser window is already open. Finish signing in there or close it and try again."
            "ERROR_WEB_STORAGE_UNSUPPORTED" ->
                "Your browser has cookies or web storage disabled. Enable cookies in your browser or use the Google button above."
            else ->
                "Browser sign-in failed (${error.errorCode}): ${error.localizedMessage ?: "Please try again."}"
        }
        error is FirebaseAuthException ->
            "Account sign-in failed (${error.errorCode}): ${error.localizedMessage ?: "Please try again."}"
        error is GetCredentialCancellationException -> {
            val detail = raw.ifBlank { "Google prompt closed before finishing" }
            "Google Sign-In did not complete ($detail). Try again or use Browser Sign-In below."
        }
        error is GetCredentialException && raw.isNotBlank() ->
            "Google Sign-In error (${error.type}): $raw. You can also use Browser Sign-In below."
        raw.isNotBlank() -> raw
        else -> "Sign-in failed. Try again or use Browser Sign-In below."
    }
}

private suspend fun signInWithGoogleCredential(
    cred: androidx.credentials.Credential,
    onStatus: (String) -> Unit = {},
): Boolean {
    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        onStatus("Completing sign-in...")
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        withTimeout(25_000L) {
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        }
        return true
    }
    return false
}

/**
 * Automatically checks for authorized Google accounts first, then falls back to fetching any
 * existing Google accounts on the device via Credential Manager (one option per request).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    onAuthError: (String) -> Unit = {},
    onStatusUpdate: (String) -> Unit = {},
    scope: CoroutineScope,
): Job? {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return null
    }
    val activity = context.findActivity()
    if (activity == null) {
        onUnauthenticated()
        return null
    }

    return scope.launch {
        try {
            val pending = Firebase.auth.pendingAuthResult
            if (pending != null) {
                onStatusUpdate("Completing browser sign-in...")
                try {
                    withTimeout(25_000L) { pending.await() }
                    if (Firebase.auth.currentUser != null) {
                        onAuthSuccess()
                        return@launch
                    }
                } catch (e: FirebaseAuthWebException) {
                    Log.w("Auth", "Pending browser sign-in did not complete (${e.errorCode}): ${e.message}")
                }
            }

            onStatusUpdate("Checking Google accounts...")
            // 1. Try previously authorized account silently first
            val authorizedOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val authorizedRequest = GetCredentialRequest.Builder()
                .addCredentialOption(authorizedOption)
                .build()

            try {
                val cred = credentialManager.getCredential(activity, authorizedRequest).credential
                if (signInWithGoogleCredential(cred, onStatusUpdate)) {
                    onAuthSuccess()
                    return@launch
                }
            } catch (_: NoCredentialException) {
                // No previously authorized account yet; fetch device Google accounts below
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Silent authorized Google check skipped: ${e.message}", e)
                val detail = (e.errorMessage?.toString() ?: e.message ?: "").lowercase()
                if ("10:" in detail || "28444" in detail || "28436" in detail || "developer" in detail || "whitelisted" in detail || "sha" in detail || "blocked" in detail) {
                    onAuthError(formatAuthError(e))
                    onUnauthenticated()
                    return@launch
                }
            }

            // 2. Fetch existing Google accounts on the device so the user can pick in 1 tap
            val allAccountsOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            val allAccountsRequest = GetCredentialRequest.Builder()
                .addCredentialOption(allAccountsOption)
                .build()

            try {
                val cred = credentialManager.getCredential(activity, allAccountsRequest).credential
                if (signInWithGoogleCredential(cred, onStatusUpdate)) {
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected Google credential (${cred.type}). Try Browser Sign-In below.")
                    onUnauthenticated()
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google account picker closed before sign-in: ${e.message}", e)
                onAuthError(formatAuthError(e))
                onUnauthenticated()
            }
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No device Google credential auto-fetched: ${e.message}")
            onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google auto sign-in failed", e)
            onAuthError(formatAuthError(e))
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onStatusUpdate: (String) -> Unit = {},
    onAuthCancelled: () -> Unit = {},
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    scope.launch {
        try {
            val activity = context.findActivity()
                ?: throw IllegalStateException("Google Sign-In requires an Activity context.")

            onStatusUpdate("Opening Google accounts...")
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val signInRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val cred = try {
                credentialManager.getCredential(activity, signInRequest).credential
            } catch (_: NoCredentialException) {
                // Fallback to fetching device Google accounts directly
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }

            if (signInWithGoogleCredential(cred, onStatusUpdate)) {
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential (${cred.type}). Try Browser Sign-In below.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            // Always surface why the interactive flow did not complete so it never fails silently
            onAuthError(formatAuthError(e))
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account available via CredentialManager: ${e.message}", e)
            onAuthError("No Google account credential returned by Play Services. Use Browser Sign-In below to log in.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(formatAuthError(e))
        }
    }
}

/**
 * Reliable Firebase OAuth browser sign-in fallback for devices or custom APK builds where
 * Play Services Credential Manager fails after account selection.
 */
fun signInWithGoogleBrowserFallback(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    scope.launch {
        try {
            val activity = context.findActivity()
                ?: throw IllegalStateException("Google Sign-In requires an Activity context.")
            val provider = OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .build()
            val pending = Firebase.auth.pendingAuthResult
            if (pending != null) {
                try {
                    pending.await()
                } catch (e: FirebaseAuthWebException) {
                    Log.w("Auth", "Cleared stale browser sign-in attempt (${e.errorCode}): ${e.message}")
                }
            }
            if (Firebase.auth.currentUser == null) {
                Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            if (Firebase.auth.currentUser != null) {
                onAuthSuccess()
            } else {
                onAuthError("Browser sign-in did not return an active user. Please try again.")
            }
        } catch (e: FirebaseAuthWebException) {
            val isUserCancelled = e.errorCode == "ERROR_WEB_CONTEXT_CANCELED" ||
                "canceled" in (e.message ?: "").lowercase() ||
                "cancelled" in (e.message ?: "").lowercase()
            if (isUserCancelled) {
                Log.w("Auth", "Google browser sign-in cancelled by user (${e.errorCode}): ${e.message}")
                onAuthCancelled()
            } else {
                Log.e("Auth", "Google browser fallback failed (${e.errorCode})", e)
                onAuthError(formatAuthError(e))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google browser fallback failed", e)
            onAuthError(formatAuthError(e))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
