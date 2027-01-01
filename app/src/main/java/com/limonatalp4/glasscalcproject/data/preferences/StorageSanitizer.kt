package com.limonatalp4.glasscalcproject.data.preferences

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.limonatalp4.glasscalcproject.BuildConfig
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.model.Language
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import com.limonatalp4.glasscalcproject.domain.converter.UnitCategory
import com.limonatalp4.glasscalcproject.domain.converter.UnitConverter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Release-upgrade storage and cache filter.
 *
 * Eliminates stale, removed, renamed, type-mismatched, or corrupted entries left behind by older
 * APK releases across DataStore preferences, wallpaper SharedPreferences, disposable caches, and
 * orphaned internal asset files.
 *
 * This sanitizer itself does not read, modify, or delete the SQLCipher-encrypted Room database
 * (`glass_calc_history_encrypted.db`) or its Android Keystore passphrase vault
 * (`glasscalc_db_key_vault`). Note, however, that the encrypted database may still be purged
 * independently by [com.limonatalp4.glasscalcproject.data.local.DatabaseKeyManager] if the stored
 * passphrase cannot be decrypted from the vault/Keystore.
 */
object StorageSanitizer {

    private const val TAG = "StorageSanitizer"

    /**
     * Bump whenever persisted preference keys or serialized formats change incompatibly.
     * Release APK upgrades are also detected automatically via [BuildConfig.VERSION_CODE].
     */
    const val STORAGE_SCHEMA_VERSION: Int = 1

    internal const val WALLPAPER_WINDOW_PREFS = "wallpaper_window_prefs"
    internal const val KEY_LIVE_WALLPAPER_ENABLED = "live_wallpaper_enabled"
    private const val CUSTOM_BG_FILE_PREFIX = "custom_background_"
    private const val FONTS_DIR_NAME = "fonts"
    private const val MAX_SAVED_EXPRESSION_LENGTH = 512
    private const val MAX_SAVED_RESULT_LENGTH = 128
    private const val MAX_FONT_NAME_LENGTH = 128
    private const val MAX_RECENT_COLORS = 5
    private const val MAX_HISTORY_ITEMS = 20
    private const val MAX_CURRENCY_DATE_LENGTH = 32
    internal const val MAX_CACHED_RATES_AGE_MS = 30L * 24L * 60L * 60L * 1000L
    internal const val DEFAULT_ORPHAN_MIN_AGE_MS = 60L * 1000L
    private const val MAX_FUTURE_CLOCK_SKEW_MS = 24L * 60L * 60L * 1000L
    private const val MIN_VALID_API_LEVEL = 21
    private const val MAX_VALID_API_LEVEL = 40
    private const val MIN_FONT_BYTES = 12L

    private val sanitizeMutex = Mutex()
    private val ISO_CURRENCY_REGEX = Regex("^[A-Z]{3}$")

    private val VALID_THEMES: Set<String> = AppTheme.entries.map { it.name }.toSet()
    private val VALID_ANGLE_MODES: Set<String> = AngleMode.entries.map { it.name }.toSet()
    private val VALID_APP_ICONS: Set<String> = AppIconOption.entries.map { it.name }.toSet()
    private val VALID_DISPLAY_FONTS: Set<String> = DisplayFont.entries.map { it.name }.toSet()
    private val VALID_PERFORMANCE_TIERS: Set<String> = PerformanceTier.entries.map { it.name }.toSet()
    private val VALID_BORDER_GLOW_MODES: Set<String> = BorderGlowMode.entries.map { it.name }.toSet()
    private val VALID_LANGUAGE_TAGS: Set<String> = Language.entries.map { it.localeTag }.toSet()

    private val VALID_LENGTH_UNITS: Set<String> by lazy {
        UnitConverter.CONVERSIONS
            .asSequence()
            .filter { it.category == UnitCategory.LENGTH }
            .flatMap { sequenceOf(it.unitFrom, it.unitTo) }
            .toSet()
    }

    private val VALID_MASS_UNITS: Set<String> by lazy {
        UnitConverter.CONVERSIONS
            .asSequence()
            .filter { it.category == UnitCategory.MASS }
            .flatMap { sequenceOf(it.unitFrom, it.unitTo) }
            .toSet()
    }

    /**
     * Exact allowlist of active DataStore keys and their required runtime value types.
     * Any key missing from this map (removed/renamed in a newer APK) or stored with a mismatched
     * type is automatically filtered out on upgrade and ignored on reads.
     */
    internal val ALLOWED_PREFERENCE_TYPES: Map<String, Class<*>> = mapOf(
        GlassCalcPreferences.PreferencesKeys.APP_THEME.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.ANGLE_MODE.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.SAVED_EXPRESSION.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.SAVED_RESULT.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CALCULATION_HISTORY.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.SIMULATED_API_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.SIMULATED_API_LEVEL.name to Int::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.DEFAULT_LENGTH_UNIT.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.DEFAULT_MASS_UNIT.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.HAPTIC_FEEDBACK_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.HAPTIC_INTENSITY.name to Int::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.AUTO_RESULT_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.LANGUAGE.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.APP_ICON.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CUSTOM_ACCENT_COLOR.name to Int::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.RECENT_ACCENT_COLORS.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CACHED_CURRENCY_RATES.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CUSTOM_BACKGROUND_URI.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.BACKGROUND_SCRIM_ALPHA.name to Float::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.USE_SYSTEM_LIVE_WALLPAPER.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.DISPLAY_FONT.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CUSTOM_FONT_PATH.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CUSTOM_FONT_NAME.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.COPY_ON_EQUALS_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.LEGACY_HISTORY_MIGRATED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.PERFORMANCE_MANUAL_TIER.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CURRENCY_SYNC_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.CURRENCY_SYNC_INTERVAL_HOURS.name to Int::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.BORDER_GLOW_MODE.name to String::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.BORDER_GLOW_INTENSITY.name to Float::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.BORDER_GLOW_SPEED.name to Float::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.AUTO_WALLPAPER_ACCENT_ENABLED.name to Boolean::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.STORAGE_SCHEMA_VERSION.name to Int::class.javaObjectType,
        GlassCalcPreferences.PreferencesKeys.LAST_SANITIZED_VERSION_CODE.name to Int::class.javaObjectType
    )

    data class SanitizationReport(
        val wasUpgradeRun: Boolean,
        val removedOrFixedKeys: Int,
        val clearedCacheEntries: Int,
        val removedOrphanFiles: Int
    )

    /**
     * Runs once per APK versionCode or storage schema version change (safe to invoke on every
     * app startup). Only filters preferences, disposable caches, and orphaned files; SQLCipher
     * database lifecycle and key recovery are handled separately by
     * [com.limonatalp4.glasscalcproject.data.local.DatabaseKeyManager].
     */
    suspend fun sanitizeIfNeeded(
        context: Context,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentSchemaVersion: Int = STORAGE_SCHEMA_VERSION,
        nowMillis: Long = System.currentTimeMillis(),
        minOrphanAgeMs: Long = DEFAULT_ORPHAN_MIN_AGE_MS,
        force: Boolean = false
    ): SanitizationReport = sanitizeMutex.withLock {
        val appContext = context.applicationContext ?: context
        var wasUpgradeRun = false
        var removedOrFixedKeys = 0
        var removedOrphanFiles = 0

        try {
            appContext.dataStore.edit { prefs ->
                val savedSchema = prefs.safeGet(GlassCalcPreferences.PreferencesKeys.STORAGE_SCHEMA_VERSION)
                val savedVersionCode = prefs.safeGet(GlassCalcPreferences.PreferencesKeys.LAST_SANITIZED_VERSION_CODE)
                val needsUpgradeCleanup = force ||
                    savedSchema != currentSchemaVersion ||
                    savedVersionCode != currentVersionCode

                wasUpgradeRun = needsUpgradeCleanup
                removedOrFixedKeys = sanitizePreferences(
                    prefs = prefs,
                    appContext = appContext,
                    nowMillis = nowMillis
                )

                if (needsUpgradeCleanup) {
                    val activeBgFileName = extractInternalBackgroundFileName(
                        appContext = appContext,
                        uriString = prefs.safeGet(GlassCalcPreferences.PreferencesKeys.CUSTOM_BACKGROUND_URI)
                    )
                    val activeFontCanonicalPath = prefs.safeGet(GlassCalcPreferences.PreferencesKeys.CUSTOM_FONT_PATH)
                        ?.let { resolveSafeInternalPath(appContext.filesDir, it) }
                    removedOrphanFiles = clearOrphanedInternalFiles(
                        appContext = appContext,
                        activeBackgroundFileName = activeBgFileName,
                        activeFontCanonicalPath = activeFontCanonicalPath,
                        nowMillis = nowMillis,
                        minOrphanAgeMs = minOrphanAgeMs
                    )
                    prefs[GlassCalcPreferences.PreferencesKeys.STORAGE_SCHEMA_VERSION] = currentSchemaVersion
                    prefs[GlassCalcPreferences.PreferencesKeys.LAST_SANITIZED_VERSION_CODE] = currentVersionCode
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(
                TAG,
                "Failed to sanitize DataStore preferences on upgrade (message=${e.message})",
                e
            )
        }

        // Always keep wallpaper SharedPreferences filtered so cold launch reads stay crash-free.
        val wallpaperPrefsCleaned = sanitizeWallpaperWindowPrefs(appContext)
        removedOrFixedKeys += wallpaperPrefsCleaned

        var clearedCacheEntries = 0
        if (wasUpgradeRun) {
            clearedCacheEntries = clearDisposableCaches(
                context = appContext,
                cleanOrphanedFiles = false
            ).first
        }

        SanitizationReport(
            wasUpgradeRun = wasUpgradeRun,
            removedOrFixedKeys = removedOrFixedKeys,
            clearedCacheEntries = clearedCacheEntries,
            removedOrphanFiles = removedOrphanFiles
        )
    }

    /**
     * Filters unknown keys, type-mismatched keys, invalid enums, out-of-range numbers, malformed
     * JSON payloads, expired currency caches, and broken internal file references in-place.
     *
     * @return number of keys removed or normalized.
     */
    internal fun sanitizePreferences(
        prefs: MutablePreferences,
        appContext: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val keys = GlassCalcPreferences.PreferencesKeys
        var changes = 0

        // 1. Strip any unknown/obsolete keys or keys whose runtime value type changed across APKs.
        for ((key, value) in prefs.asMap().toList()) {
            val expectedType = ALLOWED_PREFERENCE_TYPES[key.name]
            if (expectedType == null || !expectedType.isInstance(value)) {
                prefs.remove(key)
                changes++
            }
        }

        // 2. Enum and domain string filters.
        prefs.safeGet(keys.APP_THEME)?.let { raw ->
            when {
                raw == "AMOLED_DARK" -> {
                    prefs[keys.APP_THEME] = AppTheme.DARK_MODE.name
                    changes++
                }
                raw !in VALID_THEMES -> {
                    prefs.remove(keys.APP_THEME)
                    changes++
                }
            }
        }

        prefs.safeGet(keys.ANGLE_MODE)?.let { raw ->
            if (raw !in VALID_ANGLE_MODES) {
                prefs.remove(keys.ANGLE_MODE)
                changes++
            }
        }

        prefs.safeGet(keys.LANGUAGE)?.let { raw ->
            val normalized = filterLanguageTag(raw)
            if (normalized == null) {
                prefs.remove(keys.LANGUAGE)
                changes++
            } else if (normalized != raw) {
                prefs[keys.LANGUAGE] = normalized
                changes++
            }
        }

        prefs.safeGet(keys.APP_ICON)?.let { raw ->
            if (raw !in VALID_APP_ICONS) {
                prefs.remove(keys.APP_ICON)
                changes++
            }
        }

        prefs.safeGet(keys.PERFORMANCE_MANUAL_TIER)?.let { raw ->
            if (raw !in VALID_PERFORMANCE_TIERS) {
                prefs.remove(keys.PERFORMANCE_MANUAL_TIER)
                changes++
            }
        }

        prefs.safeGet(keys.BORDER_GLOW_MODE)?.let { raw ->
            if (raw !in VALID_BORDER_GLOW_MODES) {
                prefs.remove(keys.BORDER_GLOW_MODE)
                changes++
            }
        }

        prefs.safeGet(keys.DEFAULT_LENGTH_UNIT)?.let { raw ->
            if (raw !in VALID_LENGTH_UNITS) {
                prefs.remove(keys.DEFAULT_LENGTH_UNIT)
                changes++
            }
        }

        prefs.safeGet(keys.DEFAULT_MASS_UNIT)?.let { raw ->
            if (raw !in VALID_MASS_UNITS) {
                prefs.remove(keys.DEFAULT_MASS_UNIT)
                changes++
            }
        }

        // 3. Expression / result sanity filter (cap length, strip NUL control bytes).
        prefs.safeGet(keys.SAVED_EXPRESSION)?.let { raw ->
            val cleaned = raw.replace("\u0000", "").take(MAX_SAVED_EXPRESSION_LENGTH)
            if (cleaned != raw) {
                prefs[keys.SAVED_EXPRESSION] = cleaned
                changes++
            }
        }
        prefs.safeGet(keys.SAVED_RESULT)?.let { raw ->
            val cleaned = raw.replace("\u0000", "").take(MAX_SAVED_RESULT_LENGTH)
            if (cleaned != raw) {
                prefs[keys.SAVED_RESULT] = cleaned
                changes++
            }
        }

        // 4. Numeric range and NaN/Infinity filters.
        prefs.safeGet(keys.SIMULATED_API_LEVEL)?.let { api ->
            if (api !in MIN_VALID_API_LEVEL..MAX_VALID_API_LEVEL) {
                prefs.remove(keys.SIMULATED_API_LEVEL)
                changes++
            }
        }
        prefs.safeGet(keys.HAPTIC_INTENSITY)?.let { value ->
            val clamped = value.coerceIn(1, 10)
            if (clamped != value) {
                prefs[keys.HAPTIC_INTENSITY] = clamped
                changes++
            }
        }
        prefs.safeGet(keys.CURRENCY_SYNC_INTERVAL_HOURS)?.let { value ->
            val clamped = value.coerceIn(
                GlassCalcPreferences.MIN_CURRENCY_SYNC_INTERVAL_HOURS,
                GlassCalcPreferences.MAX_CURRENCY_SYNC_INTERVAL_HOURS
            )
            if (clamped != value) {
                prefs[keys.CURRENCY_SYNC_INTERVAL_HOURS] = clamped
                changes++
            }
        }
        prefs.safeGet(keys.CUSTOM_ACCENT_COLOR)?.let { colorArgb ->
            if (!isValidColorArgb(colorArgb)) {
                prefs.remove(keys.CUSTOM_ACCENT_COLOR)
                changes++
            }
        }
        prefs.safeGet(keys.BACKGROUND_SCRIM_ALPHA)?.let { value ->
            if (!value.isFinite()) {
                prefs.remove(keys.BACKGROUND_SCRIM_ALPHA)
                changes++
            } else {
                val clamped = value.coerceIn(0f, GlassCalcPreferences.MAX_BACKGROUND_SCRIM_ALPHA)
                if (clamped != value) {
                    prefs[keys.BACKGROUND_SCRIM_ALPHA] = clamped
                    changes++
                }
            }
        }
        prefs.safeGet(keys.BORDER_GLOW_INTENSITY)?.let { value ->
            if (!value.isFinite()) {
                prefs.remove(keys.BORDER_GLOW_INTENSITY)
                changes++
            } else {
                val clamped = value.coerceIn(0f, 1f)
                if (clamped != value) {
                    prefs[keys.BORDER_GLOW_INTENSITY] = clamped
                    changes++
                }
            }
        }
        prefs.safeGet(keys.BORDER_GLOW_SPEED)?.let { value ->
            if (!value.isFinite()) {
                prefs.remove(keys.BORDER_GLOW_SPEED)
                changes++
            } else {
                val clamped = value.coerceIn(
                    GlassCalcPreferences.MIN_BORDER_GLOW_SPEED,
                    GlassCalcPreferences.MAX_BORDER_GLOW_SPEED
                )
                if (clamped != value) {
                    prefs[keys.BORDER_GLOW_SPEED] = clamped
                    changes++
                }
            }
        }

        // 5. JSON payload filters.
        prefs.safeGet(keys.RECENT_ACCENT_COLORS)?.let { raw ->
            val sanitizedJson = sanitizeRecentColorsJson(raw)
            if (sanitizedJson == null) {
                prefs.remove(keys.RECENT_ACCENT_COLORS)
                changes++
            } else if (sanitizedJson != raw) {
                prefs[keys.RECENT_ACCENT_COLORS] = sanitizedJson
                changes++
            }
        }

        prefs.safeGet(keys.CACHED_CURRENCY_RATES)?.let { raw ->
            if (parseValidatedCurrencyRatesJson(raw, nowMillis) == null) {
                prefs.remove(keys.CACHED_CURRENCY_RATES)
                changes++
            }
        }

        val legacyHistoryMigrated = prefs.safeGet(keys.LEGACY_HISTORY_MIGRATED) ?: false
        prefs.safeGet(keys.CALCULATION_HISTORY)?.let { raw ->
            if (legacyHistoryMigrated) {
                if (raw != "[]") {
                    prefs[keys.CALCULATION_HISTORY] = "[]"
                    changes++
                }
            } else {
                val sanitizedJson = sanitizeLegacyHistoryJson(raw)
                if (sanitizedJson != raw) {
                    prefs[keys.CALCULATION_HISTORY] = sanitizedJson
                    changes++
                }
            }
        }

        // 6. Internal file reference filters (never touching SQLCipher DB files).
        prefs.safeGet(keys.CUSTOM_BACKGROUND_URI)?.let { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || !isValidBackgroundReference(appContext, trimmed)) {
                prefs.remove(keys.CUSTOM_BACKGROUND_URI)
                changes++
            } else if (trimmed != raw) {
                prefs[keys.CUSTOM_BACKGROUND_URI] = trimmed
                changes++
            }
        }

        val customFontPathRaw = prefs.safeGet(keys.CUSTOM_FONT_PATH)
        val hasValidCustomFont = if (customFontPathRaw != null) {
            val trimmed = customFontPathRaw.trim()
            val validFile = resolveValidInternalFontFile(appContext.filesDir, trimmed)
            if (validFile == null) {
                prefs.remove(keys.CUSTOM_FONT_PATH)
                changes++
                if (prefs.safeGet(keys.CUSTOM_FONT_NAME) != null) {
                    prefs.remove(keys.CUSTOM_FONT_NAME)
                    changes++
                }
                false
            } else {
                if (trimmed != customFontPathRaw) {
                    prefs[keys.CUSTOM_FONT_PATH] = trimmed
                    changes++
                }
                true
            }
        } else {
            if (prefs.safeGet(keys.CUSTOM_FONT_NAME) != null) {
                prefs.remove(keys.CUSTOM_FONT_NAME)
                changes++
            }
            false
        }

        prefs.safeGet(keys.CUSTOM_FONT_NAME)?.let { raw ->
            val cleaned = raw.replace("\u0000", "").trim().take(MAX_FONT_NAME_LENGTH)
            if (cleaned.isEmpty()) {
                prefs.remove(keys.CUSTOM_FONT_NAME)
                changes++
            } else if (cleaned != raw) {
                prefs[keys.CUSTOM_FONT_NAME] = cleaned
                changes++
            }
        }

        prefs.safeGet(keys.DISPLAY_FONT)?.let { raw ->
            if (raw !in VALID_DISPLAY_FONTS || (raw == DisplayFont.CUSTOM.name && !hasValidCustomFont)) {
                prefs.remove(keys.DISPLAY_FONT)
                changes++
            }
        }

        return changes
    }

    /**
     * Filters `wallpaper_window_prefs` SharedPreferences so only valid keys/types survive.
     */
    internal fun sanitizeWallpaperWindowPrefs(context: Context): Int {
        val prefs = runCatching {
            context.getSharedPreferences(WALLPAPER_WINDOW_PREFS, Context.MODE_PRIVATE)
        }.getOrNull() ?: return 0
        var changes = 0
        val all = runCatching { prefs.all }.getOrDefault(emptyMap())
        val keysToRemove = mutableListOf<String>()
        for ((key, value) in all) {
            if (key != KEY_LIVE_WALLPAPER_ENABLED || value !is Boolean) {
                keysToRemove.add(key)
            }
        }
        if (keysToRemove.isNotEmpty()) {
            prefs.edit(commit = true) {
                keysToRemove.forEach { remove(it) }
            }
            changes = keysToRemove.size
        }
        return changes
    }

    /**
     * Safely reads the live wallpaper window flag without crashing if an older APK stored it with
     * an incompatible type.
     */
    internal fun readSafeLiveWallpaperFlag(context: Context): Boolean {
        val prefs = runCatching {
            context.getSharedPreferences(WALLPAPER_WINDOW_PREFS, Context.MODE_PRIVATE)
        }.getOrNull() ?: return false
        return try {
            prefs.getBoolean(KEY_LIVE_WALLPAPER_ENABLED, false)
        } catch (_: ClassCastException) {
            prefs.edit(commit = true) { remove(KEY_LIVE_WALLPAPER_ENABLED) }
            false
        }
    }

    /**
     * Clears disposable caches (`cacheDir`, `codeCacheDir`, `externalCacheDir`) and optionally
     * removes orphaned internal temp/background/font files. Does not access `databases/` (SQLCipher),
     * `shared_prefs/glasscalc_db_key_vault.xml`, or `datastore/`.
     */
    fun clearDisposableCaches(
        context: Context,
        cleanOrphanedFiles: Boolean = false,
        activeBackgroundFileName: String? = null,
        activeFontCanonicalPath: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
        minOrphanAgeMs: Long = DEFAULT_ORPHAN_MIN_AGE_MS
    ): Pair<Int, Int> {
        val appContext = context.applicationContext ?: context
        var clearedCacheCount = 0

        listOfNotNull(
            runCatching { appContext.cacheDir }.getOrNull(),
            runCatching { appContext.codeCacheDir }.getOrNull(),
            runCatching { appContext.externalCacheDir }.getOrNull()
        ).forEach { dir ->
            clearedCacheCount += deleteDirectoryContents(dir)
        }

        val removedOrphanCount = if (cleanOrphanedFiles) {
            clearOrphanedInternalFiles(
                appContext = appContext,
                activeBackgroundFileName = activeBackgroundFileName,
                activeFontCanonicalPath = activeFontCanonicalPath,
                nowMillis = nowMillis,
                minOrphanAgeMs = minOrphanAgeMs
            )
        } else {
            0
        }

        return clearedCacheCount to removedOrphanCount
    }

    private fun clearOrphanedInternalFiles(
        appContext: Context,
        activeBackgroundFileName: String?,
        activeFontCanonicalPath: String?,
        nowMillis: Long,
        minOrphanAgeMs: Long
    ): Int {
        var removedOrphanCount = 0
        val filesDir = runCatching { appContext.filesDir }.getOrNull() ?: return 0
        if (!filesDir.exists()) return 0

        fun isOldEnough(file: File): Boolean =
            minOrphanAgeMs <= 0L || (nowMillis - file.lastModified()) >= minOrphanAgeMs

        filesDir.listFiles()?.forEach { file ->
            val isOrphanBackground = file.isFile &&
                file.name.startsWith(CUSTOM_BG_FILE_PREFIX) &&
                file.name != activeBackgroundFileName &&
                isOldEnough(file)
            val isTempFile = file.isFile &&
                file.name.endsWith(".tmp", ignoreCase = true) &&
                isOldEnough(file)
            if (isOrphanBackground || isTempFile) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removedOrphanCount++
                }
            }
        }

        val fontsDir = File(filesDir, FONTS_DIR_NAME)
        if (fontsDir.exists() && fontsDir.isDirectory) {
            fontsDir.listFiles()?.forEach { file ->
                val canonical = runCatching { file.canonicalPath }.getOrNull()
                if (file.isFile && canonical != null && canonical != activeFontCanonicalPath && isOldEnough(file)) {
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        removedOrphanCount++
                    }
                }
            }
        }
        return removedOrphanCount
    }

    internal fun filterLanguageTag(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.equals("SYSTEM", ignoreCase = true)) {
            return "SYSTEM"
        }
        return VALID_LANGUAGE_TAGS.firstOrNull { it.equals(trimmed, ignoreCase = true) }
    }

    internal fun filterThemeName(raw: String?): AppTheme? {
        if (raw.isNullOrBlank()) return null
        if (raw == "AMOLED_DARK") return AppTheme.DARK_MODE
        return AppTheme.entries.firstOrNull { it.name == raw }
    }

    internal fun filterLengthUnit(raw: String?): String =
        raw?.takeIf { it in VALID_LENGTH_UNITS } ?: "m"

    internal fun filterMassUnit(raw: String?): String =
        raw?.takeIf { it in VALID_MASS_UNITS } ?: "kg"

    internal fun isValidColorArgb(colorArgb: Int): Boolean =
        colorArgb != 0 && (colorArgb ushr 24) != 0

    internal fun parseValidatedCurrencyRatesJson(
        jsonStr: String,
        nowMillis: Long = System.currentTimeMillis()
    ): CachedCurrencyRates? {
        return try {
            val obj = JSONObject(jsonStr)
            val base = obj.optString("base", "").trim().uppercase(Locale.ROOT)
            if (!ISO_CURRENCY_REGEX.matches(base)) return null
            val date = obj.optString("date", "").replace("\u0000", "").trim()
            if (date.length > MAX_CURRENCY_DATE_LENGTH) return null
            val fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L)
            if (fetchedAtMillis <= 0L) return null
            val ageMs = nowMillis - fetchedAtMillis
            if (ageMs < -MAX_FUTURE_CLOCK_SKEW_MS || ageMs > MAX_CACHED_RATES_AGE_MS) {
                return null
            }
            val ratesObj = obj.optJSONObject("rates") ?: return null
            val rates = mutableMapOf<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val rawKey = keys.next()
                val code = rawKey.trim().uppercase(Locale.ROOT)
                if (!ISO_CURRENCY_REGEX.matches(code)) continue
                val valueObj = ratesObj.opt(rawKey) ?: continue
                if (valueObj !is Number) continue
                val value = valueObj.toDouble()
                if (value.isFinite() && value > 0.0) {
                    rates[code] = value
                }
            }
            if (rates.isEmpty()) return null
            CachedCurrencyRates(
                base = base,
                date = date,
                rates = rates,
                fetchedAtMillis = fetchedAtMillis
            )
        } catch (_: Exception) {
            null
        }
    }

    internal fun sanitizeRecentColorsJson(jsonStr: String): String? {
        return try {
            val array = JSONArray(jsonStr)
            val out = JSONArray()
            val seen = mutableSetOf<Int>()
            for (i in 0 until array.length()) {
                val raw = array.opt(i)
                val value = when (raw) {
                    is Int -> raw
                    is Long -> if (raw in Int.MIN_VALUE..Int.MAX_VALUE) raw.toInt() else continue
                    else -> continue
                }
                if (isValidColorArgb(value) && seen.add(value)) {
                    out.put(value)
                }
                if (seen.size >= MAX_RECENT_COLORS) break
            }
            out.toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun sanitizeLegacyHistoryJson(jsonStr: String): String {
        val out = JSONArray()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val expr = obj.optString("expression", "").replace("\u0000", "").trim()
                val res = obj.optString("result", "").replace("\u0000", "").trim()
                if (expr.isEmpty() || res.isEmpty()) continue
                val id = obj.optLong("id", System.currentTimeMillis())
                val ts = obj.optLong("timestamp", System.currentTimeMillis())
                out.put(
                    JSONObject().apply {
                        put("id", id)
                        put("expression", expr.take(MAX_SAVED_EXPRESSION_LENGTH))
                        put("result", res.take(MAX_SAVED_RESULT_LENGTH))
                        put("timestamp", ts)
                    }
                )
                if (out.length() >= MAX_HISTORY_ITEMS) break
            }
        } catch (_: Exception) {
            return "[]"
        }
        return out.toString()
    }

    private fun isValidBackgroundReference(appContext: Context, uriString: String): Boolean {
        val parsed = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme == "file") {
            val rawPath = parsed.path ?: return false
            val safeCanonical = resolveSafeInternalPath(appContext.filesDir, rawPath) ?: return false
            val file = File(safeCanonical)
            return file.exists() && file.isFile && file.length() > 0L
        }
        if (scheme == "content") {
            val resolver = appContext.contentResolver ?: return false
            return runCatching {
                resolver.openAssetFileDescriptor(parsed, "r")?.use { true } == true
            }.getOrDefault(false)
        }
        return false
    }

    private fun extractInternalBackgroundFileName(appContext: Context, uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val parsed = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        if (!parsed.scheme.equals("file", ignoreCase = true)) return null
        val rawPath = parsed.path ?: return null
        val file = File(rawPath)
        val filesDir = runCatching { appContext.filesDir.canonicalPath }.getOrNull() ?: return null
        val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return null
        if (!canonical.startsWith(filesDir + File.separator)) return null
        return file.name.takeIf { it.startsWith(CUSTOM_BG_FILE_PREFIX) }
    }

    private fun resolveValidInternalFontFile(filesDir: File, rawPath: String): File? {
        if (rawPath.isBlank()) return null
        val safeCanonical = resolveSafeInternalPath(filesDir, rawPath) ?: return null
        val file = File(safeCanonical)
        return file.takeIf { it.exists() && it.isFile && it.length() >= MIN_FONT_BYTES }
    }

    private fun resolveSafeInternalPath(filesDir: File, rawPath: String): String? {
        val baseCanonical = runCatching { filesDir.canonicalPath }.getOrNull() ?: return null
        val targetCanonical = runCatching { File(rawPath).canonicalPath }.getOrNull() ?: return null
        return targetCanonical.takeIf { it.startsWith(baseCanonical + File.separator) }
    }

    private fun deleteDirectoryContents(dir: File): Int {
        if (!dir.exists() || !dir.isDirectory) return 0
        var deleted = 0
        dir.listFiles()?.forEach { child ->
            if (runCatching { child.deleteRecursively() }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
    }
}

/**
 * Type-safe DataStore reader that checks the actual runtime type inside [Preferences.asMap]
 * instead of relying on unchecked generic casts that crash after schema changes.
 */
internal inline fun <reified T : Any> Preferences.safeGet(key: Preferences.Key<T>): T? {
    val map = asMap()
    val direct = map[key]
    if (direct != null) return direct as? T
    val byName = map.entries.firstOrNull { it.key.name == key.name }?.value
    return byName as? T
}
