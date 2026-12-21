package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.util.AutoFillHelper
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SiteCredentials(
    val origin: String,
    val username: String,
    val password: String
)

/**
 * Clean native bridge contract for encrypted on-device credential storage.
 * Credentials are NEVER stored in Room plaintext, localStorage, or written to logs.
 */
interface CredentialVaultBridge {
    fun saveCredentials(siteId: Long, savedUrl: String, username: String, password: String): Boolean
    fun getCredentialsForUrl(siteId: Long, currentUrl: String): SiteCredentials?
    fun hasCredentials(siteId: Long): Boolean
    fun deleteCredentials(siteId: Long)
}

interface CredentialCipher {
    fun encrypt(plaintext: ByteArray): ByteArray?
    fun decrypt(ciphertext: ByteArray): ByteArray?
}

/**
 * Uses Android Keystore AES-256-GCM so encryption keys stay strictly inside the
 * device Keystore (never serialized to disk or SharedPreferences).
 */
class AndroidKeystoreCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : CredentialCipher {

    override fun encrypt(plaintext: ByteArray): ByteArray? {
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            if (iv == null || iv.size != GCM_IV_LENGTH_BYTES) return null
            val encrypted = cipher.doFinal(plaintext)
            // Format: [1 byte ivLength][iv bytes][ciphertext+tag bytes]
            ByteArray(1 + iv.size + encrypted.size).apply {
                this[0] = iv.size.toByte()
                System.arraycopy(iv, 0, this, 1, iv.size)
                System.arraycopy(encrypted, 0, this, 1 + iv.size, encrypted.size)
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray? {
        return try {
            if (ciphertext.size <= 1 + GCM_IV_LENGTH_BYTES) return null
            val ivLength = ciphertext[0].toInt() and 0xFF
            if (ivLength != GCM_IV_LENGTH_BYTES || ciphertext.size <= 1 + ivLength) return null
            val iv = ciphertext.copyOfRange(1, 1 + ivLength)
            val payload = ciphertext.copyOfRange(1 + ivLength, ciphertext.size)
            val secretKey = getExistingSecretKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            cipher.doFinal(payload)
        } catch (_: Exception) {
            null
        }
    }

    private fun getExistingSecretKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(keyAlias, null) as? SecretKey
    }

    private fun getOrCreateSecretKey(): SecretKey {
        getExistingSecretKey()?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "opendock_autofill_aes_gcm_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}

class SecureCredentialStore(
    context: Context,
    private val cipher: CredentialCipher = AndroidKeystoreCipher()
) : CredentialVaultBridge {

    private val prefs = context.applicationContext.getSharedPreferences(
        VAULT_PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun saveCredentials(
        siteId: Long,
        savedUrl: String,
        username: String,
        password: String
    ): Boolean {
        val origin = AutoFillHelper.extractOrigin(savedUrl) ?: return false
        if (siteId <= 0L) return false
        val jsonPayload = JSONObject().apply {
            put(KEY_ORIGIN, origin)
            put(KEY_USERNAME, username)
            put(KEY_PASSWORD, password)
        }.toString()

        val plainBytes = jsonPayload.toByteArray(StandardCharsets.UTF_8)
        val encrypted = cipher.encrypt(plainBytes)
        plainBytes.fill(0)
        if (encrypted == null) return false

        val encoded = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return prefs.edit().putString(entryKey(siteId), encoded).commit()
    }

    override fun getCredentialsForUrl(siteId: Long, currentUrl: String): SiteCredentials? {
        if (siteId <= 0L) return null
        val currentOrigin = AutoFillHelper.extractOrigin(currentUrl) ?: return null
        val encoded = prefs.getString(entryKey(siteId), null) ?: return null

        val plainBytes = try {
            val encrypted = Base64.decode(encoded, Base64.NO_WRAP)
            cipher.decrypt(encrypted)
        } catch (_: IllegalArgumentException) {
            null
        } ?: return null

        return try {
            val json = JSONObject(String(plainBytes, StandardCharsets.UTF_8))
            val storedOrigin = json.optString(KEY_ORIGIN, "")
            // Strictly enforce exact scheme + host + port origin match before releasing secrets.
            if (storedOrigin.isEmpty() || !storedOrigin.equals(currentOrigin, ignoreCase = false)) {
                null
            } else {
                SiteCredentials(
                    origin = storedOrigin,
                    username = json.optString(KEY_USERNAME, ""),
                    password = json.optString(KEY_PASSWORD, "")
                )
            }
        } catch (_: Exception) {
            null
        } finally {
            plainBytes.fill(0)
        }
    }

    override fun hasCredentials(siteId: Long): Boolean {
        if (siteId <= 0L) return false
        return prefs.contains(entryKey(siteId))
    }

    override fun deleteCredentials(siteId: Long) {
        if (siteId <= 0L) return
        prefs.edit().remove(entryKey(siteId)).commit()
    }

    private fun entryKey(siteId: Long): String = "site_$siteId"

    companion object {
        const val VAULT_PREFS_NAME = "opendock_vault_prefs"
        private const val KEY_ORIGIN = "origin"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
    }
}
