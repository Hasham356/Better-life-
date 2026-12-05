package com.example.data.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object AppCheckDiagnostics {
    @Volatile
    var mode: String = if (BuildConfig.DEBUG) "Debug" else "Release (reCAPTCHA)"
        internal set

    @Volatile
    var isProviderInstalled: Boolean = false
        internal set

    @Volatile
    var initError: String? = null
        internal set
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            AppCheckDiagnostics.mode = "Debug"
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures DebugAppCheckProviderFactory reads the secret immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckDiagnostics.isProviderInstalled = true
            AppCheckDiagnostics.initError = null
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            AppCheckDiagnostics.mode = "Release (reCAPTCHA)"
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    AppCheckDiagnostics.isProviderInstalled = true
                    AppCheckDiagnostics.initError = null
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    AppCheckDiagnostics.isProviderInstalled = false
                    AppCheckDiagnostics.initError = "recaptcha_site_key resource string is blank."
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                AppCheckDiagnostics.isProviderInstalled = false
                AppCheckDiagnostics.initError = "recaptcha_site_key string resource not found in package."
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.isProviderInstalled = false
        AppCheckDiagnostics.initError = e.localizedMessage ?: e.javaClass.simpleName
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

suspend fun probeAppCheckDiagnostic(): String? {
    AppCheckDiagnostics.initError?.let { initErr ->
        return "${AppCheckDiagnostics.mode} initialization error: $initErr"
    }
    if (!AppCheckDiagnostics.isProviderInstalled) {
        return "${AppCheckDiagnostics.mode} provider was not installed."
    }
    return try {
        val result = withTimeoutOrNull(5_000L) {
            FirebaseAppCheck.getInstance().getAppCheckToken(false).await()
        }
        if (result == null) {
            "${AppCheckDiagnostics.mode} token check timed out."
        } else {
            null
        }
    } catch (e: Exception) {
        val detail = e.localizedMessage ?: e.message ?: e.javaClass.simpleName
        "${AppCheckDiagnostics.mode} attestation failed: $detail"
    }
}
