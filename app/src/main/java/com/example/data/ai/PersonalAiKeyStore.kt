package com.example.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class PersonalAiKeyStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedKey: String? = readStoredKey()

    private val _hasPersonalKey = MutableStateFlow(!cachedKey.isNullOrBlank())
    val hasPersonalKey: StateFlow<Boolean> = _hasPersonalKey.asStateFlow()

    private val _maskedKeyPreview = MutableStateFlow(maskKey(cachedKey))
    val maskedKeyPreview: StateFlow<String?> = _maskedKeyPreview.asStateFlow()

    fun getApiKey(): String? = cachedKey?.takeIf { it.isNotBlank() }

    fun validateFormat(rawKey: String): Result<String> {
        val cleaned = rawKey.trim().replace(Regex("\\s+"), "")
        return when {
            cleaned.isBlank() -> Result.failure(IllegalArgumentException("Please paste your API key first."))
            !cleaned.startsWith("AIza") || cleaned.length < 25 -> {
                Result.failure(
                    IllegalArgumentException(
                        "That doesn't look like a valid Google AI Studio key (it should start with \"AIza\" and be at least 25 characters)."
                    )
                )
            }
            else -> Result.success(cleaned)
        }
    }

    fun saveApiKey(rawKey: String): Result<Unit> {
        val cleanedResult = validateFormat(rawKey)
        val cleaned = cleanedResult.getOrElse { return Result.failure(it) }
        return try {
            val encryptedPayload = encryptWithKeystore(cleaned)
            if (encryptedPayload != null) {
                prefs.edit()
                    .putString(KEY_CIPHERTEXT, encryptedPayload.first)
                    .putString(KEY_IV, encryptedPayload.second)
                    .remove(KEY_FALLBACK)
                    .apply()
            } else {
                // Fallback for environments where AndroidKeyStore is unavailable (e.g. unit test runners)
                val encoded = Base64.encodeToString(
                    cleaned.toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP,
                )
                prefs.edit()
                    .putString(KEY_FALLBACK, encoded)
                    .remove(KEY_CIPHERTEXT)
                    .remove(KEY_IV)
                    .apply()
            }
            cachedKey = cleaned
            _hasPersonalKey.value = true
            _maskedKeyPreview.value = maskKey(cleaned)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving personal AI key", e)
            Result.failure(IllegalStateException("Could not save key on device: ${e.message}"))
        }
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_CIPHERTEXT)
            .remove(KEY_IV)
            .remove(KEY_FALLBACK)
            .apply()
        cachedKey = null
        _hasPersonalKey.value = false
        _maskedKeyPreview.value = null
    }

    private fun readStoredKey(): String? {
        val cipherB64 = prefs.getString(KEY_CIPHERTEXT, null)
        val ivB64 = prefs.getString(KEY_IV, null)
        if (!cipherB64.isNullOrBlank() && !ivB64.isNullOrBlank()) {
            val decrypted = decryptWithKeystore(cipherB64, ivB64)
            if (!decrypted.isNullOrBlank()) {
                return decrypted
            }
        }
        val fallbackB64 = prefs.getString(KEY_FALLBACK, null)
        if (!fallbackB64.isNullOrBlank()) {
            return runCatching {
                String(Base64.decode(fallbackB64, Base64.NO_WRAP), StandardCharsets.UTF_8)
            }.getOrNull()
        }
        return null
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (e: Exception) {
            Log.w(TAG, "AndroidKeyStore unavailable; using private preferences fallback", e)
            null
        }
    }

    private fun encryptWithKeystore(plainText: String): Pair<String, String>? {
        return try {
            val secretKey = getOrCreateSecretKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val cipherB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            cipherB64 to ivB64
        } catch (e: Exception) {
            Log.w(TAG, "Keystore encryption failed; falling back", e)
            null
        }
    }

    private fun decryptWithKeystore(cipherB64: String, ivB64: String): String? {
        return try {
            val secretKey = getOrCreateSecretKey() ?: return null
            val cipherBytes = Base64.decode(cipherB64, Base64.NO_WRAP)
            val ivBytes = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_BITS, ivBytes)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            val plain = cipher.doFinal(cipherBytes)
            String(plain, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Keystore decryption failed; clearing stale ciphertext", e)
            null
        }
    }

    private companion object {
        const val TAG = "PersonalAiKeyStore"
        const val PREFS_NAME = "better_life_secure_prefs"
        const val KEYSTORE_ALIAS = "better_life_personal_ai_key"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128

        const val KEY_CIPHERTEXT = "personal_ai_cipher"
        const val KEY_IV = "personal_ai_iv"
        const val KEY_FALLBACK = "personal_ai_fallback"

        fun maskKey(key: String?): String? {
            if (key.isNullOrBlank()) return null
            return if (key.length <= 10) {
                "••••••"
            } else {
                "${key.take(6)}••••••${key.takeLast(4)}"
            }
        }
    }
}
