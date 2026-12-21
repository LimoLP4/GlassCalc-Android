package com.limonatalp4.glasscalcproject.ui.util

import android.app.WallpaperInfo
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.wallpaper.WallpaperService

/**
 * Verified status of the Android system wallpaper with respect to real live wallpapers.
 *
 * Unlike checking only [WallpaperManager.isWallpaperSupported], this distinguishes between
 * a genuinely active [WallpaperService] live wallpaper, a static image wallpaper, unsupported
 * API/device configurations, and cases where system visibility prevented verification.
 */
sealed interface SystemLiveWallpaperStatus {
    val label: String? get() = null
    val componentName: ComponentName? get() = null
    val packageName: String? get() = null
    val serviceName: String? get() = null
    val isLiveWallpaperDetected: Boolean get() = this is Active && serviceVerified
    val canActivate: Boolean get() = isLiveWallpaperDetected

    /** A real [WallpaperService] live wallpaper is currently active on the system home screen. */
    data class Active(
        override val label: String?,
        override val packageName: String,
        override val serviceName: String,
        override val componentName: ComponentName?,
        val serviceVerified: Boolean
    ) : SystemLiveWallpaperStatus

    /**
     * Device supports live wallpapers, but only a static image / default wallpaper is currently set
     * (no active [WallpaperInfo] service component).
     */
    data class StaticWallpaperOnly(
        val wallpaperId: Int? = null
    ) : SystemLiveWallpaperStatus

    /** Current or simulated Android API level is below Android 12 (API 31). */
    data class ApiUnsupported(val currentApiLevel: Int) : SystemLiveWallpaperStatus

    /** Device lacks `FEATURE_LIVE_WALLPAPER` or reports `isWallpaperSupported == false`. */
    data object DeviceUnsupported : SystemLiveWallpaperStatus

    /** Live wallpaper status could not be verified due to a system or security restriction. */
    data object VerificationUnavailable : SystemLiveWallpaperStatus
}

object SystemLiveWallpaperHelper {

    /**
     * Single source of truth determining whether live wallpaper transparency mode should be active.
     */
    fun shouldRenderLiveWallpaper(
        useSystemLiveWallpaper: Boolean,
        status: SystemLiveWallpaperStatus,
        effectiveApiLevel: Int
    ): Boolean = useSystemLiveWallpaper &&
        effectiveApiLevel >= Build.VERSION_CODES.S &&
        status.canActivate

    /**
     * Inspects the Android system wallpaper and verifies whether an actual live wallpaper
     * (`WallpaperService` with valid `WallpaperInfo` metadata) is currently active.
     */
    fun detectStatus(
        context: Context,
        effectiveApiLevel: Int = Build.VERSION.SDK_INT
    ): SystemLiveWallpaperStatus {
        if (effectiveApiLevel < Build.VERSION_CODES.S) {
            return SystemLiveWallpaperStatus.ApiUnsupported(effectiveApiLevel)
        }

        val appContext = context.applicationContext ?: context
        val packageManager = runCatching { appContext.packageManager }.getOrNull()
        val hasLiveWallpaperFeature = packageManager?.let { pm ->
            runCatching { pm.hasSystemFeature(PackageManager.FEATURE_LIVE_WALLPAPER) }.getOrDefault(false)
        } ?: false
        if (!hasLiveWallpaperFeature) {
            return SystemLiveWallpaperStatus.DeviceUnsupported
        }

        val wallpaperManager = runCatching { WallpaperManager.getInstance(appContext) }.getOrNull()
            ?: return SystemLiveWallpaperStatus.VerificationUnavailable

        val isWallpaperSupported = runCatching { wallpaperManager.isWallpaperSupported }.getOrDefault(false)
        if (!isWallpaperSupported) {
            return SystemLiveWallpaperStatus.DeviceUnsupported
        }

        val wallpaperInfo: WallpaperInfo? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                wallpaperManager.getWallpaperInfo(WallpaperManager.FLAG_SYSTEM)
            } else {
                @Suppress("DEPRECATION")
                wallpaperManager.wallpaperInfo
            }
        } catch (_: SecurityException) {
            return SystemLiveWallpaperStatus.VerificationUnavailable
        } catch (_: Throwable) {
            return SystemLiveWallpaperStatus.VerificationUnavailable
        }

        val staticWallpaperId = runCatching {
            wallpaperManager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()

        val component = runCatching { wallpaperInfo?.component }.getOrNull()
        val resolvedPackage = runCatching { wallpaperInfo?.packageName?.trim().orEmpty() }.getOrDefault("")
        val resolvedService = runCatching { wallpaperInfo?.serviceName?.trim().orEmpty() }.getOrDefault("")
        val hasServiceInfo = runCatching { wallpaperInfo?.serviceInfo != null }.getOrDefault(false)
        val serviceMatchesWallpaperInterface = if (packageManager != null && component != null) {
            isWallpaperServiceComponent(packageManager, component)
        } else {
            false
        }
        val label = if (packageManager != null && wallpaperInfo != null) {
            runCatching {
                wallpaperInfo.loadLabel(packageManager)
                    ?.toString()
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }.getOrNull()
        } else {
            null
        }

        return evaluateStatus(
            effectiveApiLevel = effectiveApiLevel,
            hasLiveWallpaperFeature = hasLiveWallpaperFeature,
            isWallpaperSupported = isWallpaperSupported,
            packageName = if (wallpaperInfo != null) resolvedPackage else null,
            serviceName = if (wallpaperInfo != null) resolvedService else null,
            componentName = component,
            serviceVerified = serviceMatchesWallpaperInterface || hasServiceInfo,
            label = label,
            staticWallpaperId = staticWallpaperId
        )
    }

    /**
     * Pure evaluation helper separating Android binder calls from verification rules.
     */
    internal fun evaluateStatus(
        effectiveApiLevel: Int,
        hasLiveWallpaperFeature: Boolean,
        isWallpaperSupported: Boolean,
        packageName: String?,
        serviceName: String?,
        componentName: ComponentName?,
        serviceVerified: Boolean,
        label: String?,
        staticWallpaperId: Int? = null,
        securityError: Boolean = false
    ): SystemLiveWallpaperStatus {
        if (effectiveApiLevel < Build.VERSION_CODES.S) {
            return SystemLiveWallpaperStatus.ApiUnsupported(effectiveApiLevel)
        }
        if (!hasLiveWallpaperFeature || !isWallpaperSupported) {
            return SystemLiveWallpaperStatus.DeviceUnsupported
        }
        if (securityError) {
            return SystemLiveWallpaperStatus.VerificationUnavailable
        }

        val cleanPkg = packageName?.trim().orEmpty()
        val cleanService = serviceName?.trim().orEmpty()
        if (cleanPkg.isEmpty() || cleanService.isEmpty() || !serviceVerified) {
            return SystemLiveWallpaperStatus.StaticWallpaperOnly(wallpaperId = staticWallpaperId)
        }

        return SystemLiveWallpaperStatus.Active(
            label = label?.trim()?.takeIf { it.isNotEmpty() },
            packageName = cleanPkg,
            serviceName = cleanService,
            componentName = componentName ?: ComponentName(cleanPkg, cleanService),
            serviceVerified = true
        )
    }

    /**
     * Verifies via [PackageManager] that [component] implements [WallpaperService.SERVICE_INTERFACE].
     */
    internal fun isWallpaperServiceComponent(
        packageManager: PackageManager,
        component: ComponentName
    ): Boolean = runCatching {
        val intent = Intent(WallpaperService.SERVICE_INTERFACE).setComponent(component)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveService(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            ) != null
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveService(intent, 0) != null
        }
    }.getOrDefault(false)

    /**
     * Returns an intent to launch the system live wallpaper picker if available on the device.
     */
    fun createLiveWallpaperChooserIntent(context: Context): Intent? {
        val pm = runCatching { context.packageManager }.getOrNull() ?: return null
        val intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        val canResolve = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L)) != null
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, 0) != null
            }
        }.getOrDefault(false)
        return if (canResolve) intent else null
    }
}
