package com.example.lumina.core.database

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabaseHook
import java.io.File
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
 * and transparently migrates legacy databases from the old hardcoded fallback key.
 */
object SecurityUtils {
    private const val TAG = "SecurityUtils"
    private const val KEY_ALIAS = "lumina_db_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val PREFS_NAME = "lumina_security_prefs"
    private const val PREF_ENCRYPTED_KEY = "encrypted_db_key"
    private const val PREF_KEY_IV = "encrypted_db_key_iv"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val KEY_BYTES_LENGTH = 32

    internal val LEGACY_FALLBACK_KEY = "default_fallback_key_not_secure".toByteArray()

    fun getOrCreateDatabaseKey(context: Context, dbName: String): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val masterKey = getOrCreateMasterKey()

        val savedCipherB64 = prefs.getString(PREF_ENCRYPTED_KEY, null)
        val savedIvB64 = prefs.getString(PREF_KEY_IV, null)
        if (!savedCipherB64.isNullOrEmpty() && !savedIvB64.isNullOrEmpty()) {
            val decrypted = runCatching {
                unwrapKey(
                    masterKey = masterKey,
                    ciphertext = Base64.decode(savedCipherB64, Base64.NO_WRAP),
                    iv = Base64.decode(savedIvB64, Base64.NO_WRAP)
                )
            }.getOrNull()
            if (decrypted != null && decrypted.isNotEmpty()) {
                return decrypted
            }
        }

        val newKey = generateRandomKeyBytes()
        val dbFile = context.getDatabasePath(dbName)
        if (dbFile.exists()) {
            val migrated = rekeyLegacyDatabase(dbFile, newKey)
            if (!migrated) {
                Log.w(TAG, "Legacy database rekey failed; keeping legacy key for existing DB")
                return LEGACY_FALLBACK_KEY.copyOf()
            }
        }

        val (ciphertext, iv) = wrapKey(masterKey, newKey)
        prefs.edit()
            .putString(PREF_ENCRYPTED_KEY, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .putString(PREF_KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()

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

    private fun rekeyLegacyDatabase(dbFile: File, newKey: ByteArray): Boolean {
        return runCatching {
            val db = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                LEGACY_FALLBACK_KEY,
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null as SQLiteDatabaseHook?
            )
            db.use {
                it.changePassword(newKey)
            }
            true
        }.getOrElse { e ->
            Log.e(TAG, "Failed to rekey legacy database: ${e.message}")
            false
        }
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
        return keyStore.getKey(KEY_ALIAS, null) as SecretKey
    }
}
