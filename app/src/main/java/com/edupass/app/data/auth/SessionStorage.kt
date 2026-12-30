package com.edupass.app.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Abstraction for encrypted session persistence (injectable for unit testing).
 */
interface SessionStorage {
    fun save(session: PersistedSession)
    fun load(): PersistedSession?
    fun clear()
}

/**
 * Stores the complete [PersistedSession] encrypted with a non-exportable
 * AES-256-GCM key held in the Android Keystore.
 *
 * Only Base64-encoded ciphertext and its random IV are persisted in private
 * SharedPreferences ([PREFS_NAME]), which is excluded from Android Auto Backup
 * and device-to-device transfer in `backup_rules.xml` and
 * `data_extraction_rules.xml`.
 *
 * Tokens and ciphertext are never logged.
 */
class KeystoreSessionStorage(
    context: Context
) : SessionStorage {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val gson = Gson()
    private val lock = Any()

    override fun save(session: PersistedSession) {
        synchronized(lock) {
            val plaintext = gson.toJson(session).toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext)

            prefs.edit()
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .commit()
        }
    }

    override fun load(): PersistedSession? {
        synchronized(lock) {
            val ivEncoded = prefs.getString(KEY_IV, null) ?: return null
            val ciphertextEncoded = prefs.getString(KEY_CIPHERTEXT, null) ?: return null

            return try {
                val iv = Base64.decode(ivEncoded, Base64.NO_WRAP)
                val ciphertext = Base64.decode(ciphertextEncoded, Base64.NO_WRAP)
                val secretKey = getExistingSecretKey() ?: run {
                    clearInternal()
                    return null
                }

                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
                val plaintext = cipher.doFinal(ciphertext)
                val json = String(plaintext, Charsets.UTF_8)
                val session = gson.fromJson(json, PersistedSession::class.java)

                if (session == null ||
                    session.accessToken.isBlank() ||
                    session.refreshToken.isBlank() ||
                    session.profile.id.isBlank()
                ) {
                    clearInternal()
                    null
                } else {
                    session
                }
            } catch (_: Exception) {
                // Unreadable or tampered ciphertext (e.g., key invalidated after OS reset)
                clearInternal()
                null
            }
        }
    }

    override fun clear() {
        synchronized(lock) {
            clearInternal()
        }
    }

    private fun clearInternal() {
        prefs.edit()
            .remove(KEY_IV)
            .remove(KEY_CIPHERTEXT)
            .commit()
    }

    private fun getExistingSecretKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateSecretKey(): SecretKey {
        getExistingSecretKey()?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_SIZE_BITS)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        const val PREFS_NAME = "edupass_secure_session"
        private const val KEY_IV = "session_iv"
        private const val KEY_CIPHERTEXT = "session_ciphertext"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "edupass_session_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val AES_KEY_SIZE_BITS = 256
    }
}
