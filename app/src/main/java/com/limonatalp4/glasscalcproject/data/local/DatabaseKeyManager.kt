package com.limonatalp4.glasscalcproject.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.core.content.edit
import java.security.KeyStore
import java.security.SecureRandom
import java.security.UnrecoverableKeyException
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

    internal enum class VaultInitAction {
        INITIALIZE_NEW,
        PURGE_AND_REGENERATE_MISSING_PAYLOAD,
        REGENERATE_DECRYPT_FAILED,
        PURGE_AND_REGENERATE_DECRYPT_FAILED
    }

    internal fun resolveVaultInitAction(
        hasStoredPayload: Boolean,
        hasExistingDbFiles: Boolean
    ): VaultInitAction = when {
        !hasStoredPayload && !hasExistingDbFiles -> VaultInitAction.INITIALIZE_NEW
        !hasStoredPayload -> VaultInitAction.PURGE_AND_REGENERATE_MISSING_PAYLOAD
        hasExistingDbFiles -> VaultInitAction.PURGE_AND_REGENERATE_DECRYPT_FAILED
        else -> VaultInitAction.REGENERATE_DECRYPT_FAILED
    }

    @Synchronized
    fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val appContext = context.applicationContext ?: context
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val masterKey = getOrCreateKeystoreSecretKey()

        val encodedPayload = readWrappedPassphrasePayload(prefs)
        val hasStoredPayload = !encodedPayload.isNullOrBlank()
        var decryptFailureReason: String? = null
        if (!encodedPayload.isNullOrBlank()) {
            try {
                val decrypted = decryptPassphrase(encodedPayload, masterKey)
                if (decrypted.isNotEmpty()) {
                    return decrypted
                }
                decryptFailureReason = "decrypted passphrase was empty"
            } catch (e: Exception) {
                decryptFailureReason = e.javaClass.simpleName + (e.message?.let { ": $it" } ?: "")
            }
        }

        val hasExistingDbFiles = GlassCalcDatabase.hasAnyDatabaseFiles(
            appContext,
            GlassCalcDatabase.ENCRYPTED_DATABASE_NAME
        )
        val action = resolveVaultInitAction(
            hasStoredPayload = hasStoredPayload,
            hasExistingDbFiles = hasExistingDbFiles
        )
        return regeneratePassphraseVault(appContext, prefs, masterKey, action, decryptFailureReason)
    }

    /**
     * Initializes or regenerates the 256-bit passphrase wrapped by the Android Keystore master key,
     * purging any orphaned encrypted history database ([GlassCalcDatabase.ENCRYPTED_DATABASE_NAME]
     * along with its `-wal`, `-shm`, and `-journal` files) only when database files already exist.
     */
    private fun regeneratePassphraseVault(
        appContext: Context,
        prefs: android.content.SharedPreferences,
        initialMasterKey: SecretKey,
        action: VaultInitAction,
        decryptFailureReason: String?
    ): ByteArray {
        // Generate a fresh 256-bit CSPRNG secret and convert to hex ASCII bytes
        // (avoids null bytes in native SQLCipher C-string passphrase binding).
        val entropy = ByteArray(PASSPHRASE_ENTROPY_BYTES)
        secureRandom.nextBytes(entropy)
        val hexPassphrase = entropy.toHexBytes()
        entropy.fill(0)

        // Encrypt BEFORE purging existing database files or removing the previous wrapped key,
        // so a transient Keystore failure does not irreversibly destroy existing data.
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

        when (action) {
            VaultInitAction.INITIALIZE_NEW -> {
                Log.i(
                    TAG,
                    "Initializing new Keystore-wrapped passphrase vault for '${GlassCalcDatabase.ENCRYPTED_DATABASE_NAME}'."
                )
            }
            VaultInitAction.PURGE_AND_REGENERATE_MISSING_PAYLOAD -> {
                Log.w(
                    TAG,
                    "Purging encrypted history database '${GlassCalcDatabase.ENCRYPTED_DATABASE_NAME}' before regenerating passphrase vault (missing Keystore-wrapped passphrase)."
                )
                GlassCalcDatabase.purgeDatabaseFiles(appContext, GlassCalcDatabase.ENCRYPTED_DATABASE_NAME)
            }
            VaultInitAction.REGENERATE_DECRYPT_FAILED -> {
                Log.w(
                    TAG,
                    "Regenerating passphrase vault because existing Keystore-wrapped passphrase could not be decrypted ($decryptFailureReason)."
                )
            }
            VaultInitAction.PURGE_AND_REGENERATE_DECRYPT_FAILED -> {
                Log.w(
                    TAG,
                    "Purging encrypted history database '${GlassCalcDatabase.ENCRYPTED_DATABASE_NAME}' before regenerating passphrase vault (undecryptable Keystore-wrapped passphrase: $decryptFailureReason)."
                )
                GlassCalcDatabase.purgeDatabaseFiles(appContext, GlassCalcDatabase.ENCRYPTED_DATABASE_NAME)
            }
        }

        val committed = try {
            prefs.edit().putString(KEY_WRAPPED_PASSPHRASE, wrappedPayload).commit()
        } catch (t: Throwable) {
            hexPassphrase.fill(0)
            throw t
        }
        if (!committed) {
            hexPassphrase.fill(0)
            Log.e(TAG, "Failed to persist wrapped database passphrase to SharedPreferences vault.")
            throw IllegalStateException("Failed to persist wrapped database passphrase")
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
        if (!keyStore.containsAlias(KEYSTORE_ALIAS)) {
            return createNewKeystoreSecretKey()
        }
        val existingKey = try {
            (keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        } catch (e: UnrecoverableKeyException) {
            Log.w(TAG, "Keystore master key '$KEYSTORE_ALIAS' is unrecoverable; recreating.", e)
            null
        } catch (e: KeyPermanentlyInvalidatedException) {
            Log.w(TAG, "Keystore master key '$KEYSTORE_ALIAS' was permanently invalidated; recreating.", e)
            null
        }
        if (existingKey != null) {
            return existingKey
        }
        return resetKeystoreSecretKey()
    }

    private fun resetKeystoreSecretKey(): SecretKey {
        try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply {
                load(null)
            }
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_ALIAS)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete stale Keystore alias '$KEYSTORE_ALIAS'.", e)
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
