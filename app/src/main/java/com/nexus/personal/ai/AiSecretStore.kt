package com.nexus.personal.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface AiSecretStore {
    fun getApiKey(): String?
    fun saveApiKey(apiKey: String)
    fun clearApiKey()
    fun hasApiKey(): Boolean = !getApiKey().isNullOrBlank()
}

/**
 * Encrypts the user-supplied cloud AI API key using an AES-256-GCM key stored in AndroidKeyStore.
 *
 * Security note (honesty rule): Direct mobile-to-provider API calls do NOT provide the same
 * secret isolation as a private backend proxy. A rooted/compromised device can still inspect
 * runtime memory. Never log or commit the key.
 */
class AndroidKeystoreSecretStore(context: Context) : AiSecretStore {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getApiKey(): String? {
        val ivB64 = prefs.getString(KEY_IV, null) ?: return null
        val ctB64 = prefs.getString(KEY_CIPHERTEXT, null) ?: return null
        return try {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val ct = Base64.decode(ctB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8).takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    override fun saveApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs.edit()
            .putString(KEY_IV, ivB64)
            .putString(KEY_CIPHERTEXT, ctB64)
            .apply()
    }

    override fun clearApiKey() {
        prefs.edit()
            .remove(KEY_IV)
            .remove(KEY_CIPHERTEXT)
            .apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "nexus_ai_secret_prefs"
        private const val KEY_IV = "api_key_iv"
        private const val KEY_CIPHERTEXT = "api_key_ct"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "nexus_ai_api_key_aes_gcm"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
    }
}

interface AiSettingsStore {
    fun loadConfig(): AiConfig
    fun saveConfig(config: AiConfig)
}

class SharedPrefsAiSettingsStore(context: Context) : AiSettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadConfig(): AiConfig = AiConfig(
        endpointUrl = prefs.getString(KEY_ENDPOINT, AiConfig.DEFAULT_ENDPOINT_URL)
            ?.takeIf { it.isNotBlank() } ?: AiConfig.DEFAULT_ENDPOINT_URL,
        modelName = prefs.getString(KEY_MODEL, AiConfig.DEFAULT_MODEL_NAME)
            ?.takeIf { it.isNotBlank() } ?: AiConfig.DEFAULT_MODEL_NAME,
        // Finance sharing is strictly OFF by default
        allowFinanceContext = prefs.getBoolean(KEY_ALLOW_FINANCE, false)
    )

    override fun saveConfig(config: AiConfig) {
        prefs.edit()
            .putString(KEY_ENDPOINT, config.endpointUrl.trim())
            .putString(KEY_MODEL, config.modelName.trim())
            .putBoolean(KEY_ALLOW_FINANCE, config.allowFinanceContext)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "nexus_ai_settings"
        private const val KEY_ENDPOINT = "endpoint_url"
        private const val KEY_MODEL = "model_name"
        private const val KEY_ALLOW_FINANCE = "allow_finance_context"
    }
}
