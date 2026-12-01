package com.example.lumina.core.database

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cryptographic utilities for SQLCipher database key management.
 *
 * Generates a random 256-bit passphrase wrapped with an Android Keystore AES-GCM key
 * and refuses to overwrite an existing key wrapping if unwrapping fails.
 */
object SecurityUtils {
    private const val KEY_ALIAS = "lumina_db_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val PREFS_NAME = "lumina_security_prefs"
    private const val PREF_ENCRYPTED_KEY = "encrypted_db_key"
    private const val PREF_KEY_IV = "encrypted_db_key_iv"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val KEY_BYTES_LENGTH = 32

    @Synchronized
    fun getOrCreateDatabaseKey(context: Context, dbName: String? = null): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val masterKey = getOrCreateMasterKey()

        val savedCipherB64 = prefs.getString(PREF_ENCRYPTED_KEY, null)
        val savedIvB64 = prefs.getString(PREF_KEY_IV, null)
        if (!savedCipherB64.isNullOrEmpty() || !savedIvB64.isNullOrEmpty()) {
            if (savedCipherB64.isNullOrEmpty() || savedIvB64.isNullOrEmpty()) {
                throw IllegalStateException("Corrupted wrapped database key metadata; refusing to overwrite key")
            }
            val decrypted = try {
                unwrapKey(
                    masterKey = masterKey,
                    ciphertext = Base64.decode(savedCipherB64, Base64.NO_WRAP),
                    iv = Base64.decode(savedIvB64, Base64.NO_WRAP)
                )
            } catch (e: Exception) {
                throw IllegalStateException("Failed to unwrap database key from Android Keystore", e)
            }
            if (decrypted.isEmpty()) {
                throw IllegalStateException("Unwrapped database key is empty")
            }
            return decrypted
        }

        if (dbName != null && context.getDatabasePath(dbName).exists()) {
            throw IllegalStateException("Encrypted database exists without wrapped key metadata; refusing to generate a mismatched key")
        }

        val newKey = generateRandomKeyBytes()
        val (ciphertext, iv) = wrapKey(masterKey, newKey)
        val committed = prefs.edit()
            .putString(PREF_ENCRYPTED_KEY, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .putString(PREF_KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .commit()
        if (!committed) {
            throw IllegalStateException("Failed to persist wrapped database key")
        }

        return newKey
    }

    internal fun generateRandomKeyBytes(random: SecureRandom = SecureRandom()): ByteArray {
        return ByteArray(KEY_BYTES_LENGTH).also { random.nextBytes(it) }
    }

    internal fun wrapKey(masterKey: SecretKey, rawKey: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val ciphertext = cipher.doFinal(rawKey)
        return ciphertext to cipher.iv
    }

    internal fun unwrapKey(masterKey: SecretKey, ciphertext: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(KEY_ALIAS)) {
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
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw IllegalStateException("Android Keystore key '$KEY_ALIAS' is missing or invalid")
    }
}
