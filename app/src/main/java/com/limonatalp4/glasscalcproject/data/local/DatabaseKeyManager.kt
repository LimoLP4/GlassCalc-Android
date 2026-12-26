package com.limonatalp4.glasscalcproject.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.core.content.edit
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Generates and protects the SQLCipher database passphrase using the hardware-backed
 * Android Keystore (`AES/GCM/NoPadding`, 256-bit key).
 *
 * The raw passphrase never appears in source code or plaintext preferences: a 32-byte
 * CSPRNG secret is generated once per installation, encrypted via the Android Keystore
 * master key, and only decrypted in memory when opening the encrypted Room database.
 */
object DatabaseKeyManager {

    private const val TAG = "DatabaseKeyManager"
    internal const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    internal const val KEYSTORE_ALIAS = "glasscalc_room_db_key_v1"
    private const val PREFS_NAME = "glasscalc_db_key_vault"
    private const val KEY_WRAPPED_PASSPHRASE = "wrapped_db_passphrase_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val PASSPHRASE_ENTROPY_BYTES = 32

    private val secureRandom = SecureRandom()

    @Synchronized
    fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val masterKey = getOrCreateKeystoreSecretKey()

        val encodedPayload = readWrappedPassphrasePayload(prefs)
        if (!encodedPayload.isNullOrBlank()) {
            val decrypted = runCatching {
                decryptPassphrase(encodedPayload, masterKey)
            }.getOrNull()
            if (decrypted != null && decrypted.isNotEmpty()) {
                return decrypted
            }
        }

        // If no decryptable passphrase exists, purge any orphaned encrypted DB file
        // before generating a fresh CSPRNG passphrase to avoid SQLCipher open errors.
        return regeneratePassphraseVault(appContext, prefs, masterKey)
    }

    /**
     * Deletes the existing encrypted history database ([GlassCalcDatabase.ENCRYPTED_DATABASE_NAME]
     * along with its `-wal`, `-shm`, and `-journal` files) and generates a fresh 256-bit passphrase
     * wrapped by the Android Keystore master key.
     *
     * This runs whenever [getOrCreateDatabasePassphrase] cannot recover a valid non-empty
     * passphrase, specifically when:
     * 1. `wrapped_db_passphrase_v1` in `glasscalc_db_key_vault` is missing or blank (for example
     *    after a partial backup/restore that restored database files without SharedPreferences, or
     *    when vault preferences were cleared).
     * 2. Decrypting `wrapped_db_passphrase_v1` fails (for example because the Android Keystore key
     *    `glasscalc_room_db_key_v1` was not transferred during a device restore, was invalidated by
     *    system security/lock-screen changes, or the Base64/AES-GCM payload was corrupted) or yields
     *    an empty byte array.
     */
    private fun regeneratePassphraseVault(
        appContext: Context,
        prefs: android.content.SharedPreferences,
        initialMasterKey: SecretKey
    ): ByteArray {
        Log.w(
            TAG,
            "Purging encrypted history database '${GlassCalcDatabase.ENCRYPTED_DATABASE_NAME}' before regenerating passphrase vault (missing or undecryptable Keystore-wrapped passphrase)."
        )
        GlassCalcDatabase.purgeDatabaseFiles(appContext, GlassCalcDatabase.ENCRYPTED_DATABASE_NAME)
        prefs.edit(commit = true) {
            remove(KEY_WRAPPED_PASSPHRASE)
        }

        // Generate a fresh 256-bit CSPRNG secret and convert to hex ASCII bytes
        // (avoids null bytes in native SQLCipher C-string passphrase binding).
        val entropy = ByteArray(PASSPHRASE_ENTROPY_BYTES)
        secureRandom.nextBytes(entropy)
        val hexPassphrase = entropy.toHexBytes()
        entropy.fill(0)

        val wrappedPayload = try {
            try {
                encryptPassphrase(hexPassphrase, initialMasterKey)
            } catch (_: Exception) {
                // Master key may have been invalidated by OS lock-screen/security changes; recreate it.
                val freshMasterKey = resetKeystoreSecretKey()
                encryptPassphrase(hexPassphrase, freshMasterKey)
            }
        } catch (t: Throwable) {
            hexPassphrase.fill(0)
            throw t
        }
        try {
            prefs.edit(commit = true) {
                putString(KEY_WRAPPED_PASSPHRASE, wrappedPayload)
            }
        } catch (t: Throwable) {
            hexPassphrase.fill(0)
            throw t
        }
        return hexPassphrase
    }

    internal fun readWrappedPassphrasePayload(prefs: android.content.SharedPreferences): String? =
        runCatching { prefs.getString(KEY_WRAPPED_PASSPHRASE, null) }.getOrNull()

    internal fun clearKeyVault(context: Context) {
        val appContext = context.applicationContext ?: context
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            clear()
        }
    }

    internal fun encryptPassphrase(plainBytes: ByteArray, secretKey: SecretKey): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        require(iv.size == GCM_IV_LENGTH_BYTES) {
            "Unexpected GCM IV length: ${iv.size}"
        }
        val cipherText = cipher.doFinal(plainBytes)
        val combined = ByteArray(iv.size + cipherText.size)
        return try {
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } finally {
            cipherText.fill(0)
            combined.fill(0)
        }
    }

    internal fun decryptPassphrase(encodedPayload: String, secretKey: SecretKey): ByteArray {
        val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
        var cipherText: ByteArray? = null
        return try {
            require(combined.size > GCM_IV_LENGTH_BYTES) {
                "Corrupted encrypted passphrase payload"
            }
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val encrypted = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            cipherText = encrypted
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)
            cipher.doFinal(encrypted)
        } finally {
            cipherText?.fill(0)
            combined.fill(0)
        }
    }

    private fun getOrCreateKeystoreSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply {
            load(null)
        }
        val existingKey = runCatching {
            (keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        }.getOrNull()
        if (existingKey != null) {
            return existingKey
        }
        runCatching {
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_ALIAS)
            }
        }
        return createNewKeystoreSecretKey()
    }

    private fun resetKeystoreSecretKey(): SecretKey {
        runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply {
                load(null)
            }
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_ALIAS)
            }
        }
        return createNewKeystoreSecretKey()
    }

    private fun createNewKeystoreSecretKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun ByteArray.toHexBytes(): ByteArray {
        val hexChars = "0123456789abcdef"
        val out = ByteArray(size * 2)
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            out[i * 2] = hexChars[v ushr 4].code.toByte()
            out[i * 2 + 1] = hexChars[v and 0x0F].code.toByte()
        }
        return out
    }
}
