package com.limonatalp4.glasscalcproject

import android.app.Application
import com.limonatalp4.glasscalcproject.data.preferences.StorageSanitizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GlassCalcApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // mXparser Dual License Non-Commercial Confirmation
        try {
            org.mariuszgromada.math.mxparser.License.iConfirmNonCommercialUse("limonatalp4")
        } catch (t: Throwable) {
            // Ignore license confirmation failures in release
        }

        // Automatically sanitize stale preferences & disposable caches after APK upgrades
        // (SQLCipher database and Keystore passphrase vault are strictly preserved).
        appScope.launch {
            StorageSanitizer.sanitizeIfNeeded(this@GlassCalcApplication)
        }
    }
}
