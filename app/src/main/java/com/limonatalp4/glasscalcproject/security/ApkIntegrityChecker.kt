package com.limonatalp4.glasscalcproject.security

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import androidx.compose.runtime.Immutable
import com.limonatalp4.glasscalcproject.BuildConfig
import java.security.MessageDigest
import java.util.Locale

@Immutable
data class IntegrityCheckResult(
    val isValid: Boolean,
    val isTampered: Boolean,
    val actualSha256: String?,
    val isDebugBuild: Boolean
)

/**
 * Verifies the APK signing certificate against the expected release SHA-256 fingerprint.
 *
 * Uses [PackageManager.GET_SIGNING_CERTIFICATES] on Android 9+ (API 28–37) and falls back
 * cleanly to [PackageManager.GET_SIGNATURES] on Android 8.0–8.1 (API 26–27).
 * Uses SHA-256 exclusively (no MD5) and constant-time digest comparison via [MessageDigest.isEqual].
 */
object ApkIntegrityChecker {

    /**
     * Expected SHA-256 fingerprint (uppercase hex without colons) of the official release signing key.
     * Automatically populated at build time from the release signing keystore via BuildConfig,
     * and can also be verified externally via: `apksigner verify --print-certs <apk>`.
     */
    val EXPECTED_RELEASE_CERT_SHA256: String = BuildConfig.RELEASE_CERT_SHA256

    fun verifyAppSignature(
        context: Context,
        expectedReleaseSha256: String = EXPECTED_RELEASE_CERT_SHA256,
        allowDebugBypass: Boolean = BuildConfig.DEBUG
    ): IntegrityCheckResult {
        if (allowDebugBypass) {
            return IntegrityCheckResult(
                isValid = true,
                isTampered = false,
                actualSha256 = null,
                isDebugBuild = true
            )
        }
        val signatures = readPackageSignatures(context)
        val certBytesList = signatures.map { it.toByteArray() }
        return verifyCertificates(
            certificateBytesList = certBytesList,
            expectedReleaseSha256 = expectedReleaseSha256,
            allowDebugBypass = false
        )
    }

    internal fun verifyCertificates(
        certificateBytesList: List<ByteArray>,
        expectedReleaseSha256: String = EXPECTED_RELEASE_CERT_SHA256,
        allowDebugBypass: Boolean = BuildConfig.DEBUG
    ): IntegrityCheckResult {
        if (allowDebugBypass) {
            val firstSha = certificateBytesList.firstOrNull()?.let { computeSha256Hex(it) }
            return IntegrityCheckResult(
                isValid = true,
                isTampered = false,
                actualSha256 = firstSha,
                isDebugBuild = true
            )
        }

        if (certificateBytesList.isEmpty()) {
            return IntegrityCheckResult(
                isValid = false,
                isTampered = true,
                actualSha256 = null,
                isDebugBuild = false
            )
        }

        val normalizedExpected = normalizeSha256Hex(expectedReleaseSha256)
        val expectedBytes = decodeHexOrNull(normalizedExpected)
        var firstActualHex: String? = null
        var anyMatch = false

        for (certBytes in certificateBytesList) {
            val digestBytes = computeSha256Bytes(certBytes)
            if (firstActualHex == null) {
                firstActualHex = digestBytes.toUppercaseHex()
            }
            if (expectedBytes != null && MessageDigest.isEqual(digestBytes, expectedBytes)) {
                anyMatch = true
                break
            }
        }

        return IntegrityCheckResult(
            isValid = anyMatch,
            isTampered = !anyMatch,
            actualSha256 = firstActualHex,
            isDebugBuild = false
        )
    }

    @Suppress("DEPRECATION")
    private fun readPackageSignatures(context: Context): List<Signature> {
        val appContext = context.applicationContext ?: context
        val pm = appContext.packageManager ?: return emptyList()
        val packageName = appContext.packageName ?: return emptyList()

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES
                val packageInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(flags.toLong())
                    )
                } else {
                    pm.getPackageInfo(packageName, flags)
                }
                val signingInfo = packageInfo.signingInfo ?: return@runCatching emptyList()
                val signers = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners?.toList().orEmpty()
                } else {
                    // On rotated v3 signatures, only trust the current active signer (last entry),
                    // not older retired keys in signingCertificateHistory.
                    signingInfo.signingCertificateHistory?.lastOrNull()?.let { listOf(it) }.orEmpty()
                }
                signers
            } else {
                val packageInfo = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                packageInfo.signatures?.toList().orEmpty()
            }
        }.getOrDefault(emptyList())
    }

    internal fun computeSha256Hex(bytes: ByteArray): String =
        computeSha256Bytes(bytes).toUppercaseHex()

    private fun computeSha256Bytes(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)

    internal fun normalizeSha256Hex(raw: String): String =
        raw.replace(":", "").replace(" ", "").trim().uppercase(Locale.ROOT)

    private fun decodeHexOrNull(hex: String): ByteArray? {
        if (hex.length != 64) return null
        val out = ByteArray(32)
        for (i in 0 until 32) {
            val hi = Character.digit(hex[i * 2], 16)
            val lo = Character.digit(hex[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun ByteArray.toUppercaseHex(): String {
        val hexChars = "0123456789ABCDEF"
        val sb = StringBuilder(size * 2)
        for (b in this) {
            val v = b.toInt() and 0xFF
            sb.append(hexChars[v ushr 4])
            sb.append(hexChars[v and 0x0F])
        }
        return sb.toString()
    }
}
