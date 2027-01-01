package com.limonatalp4.glasscalcproject.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.data.model.AppIconOption
import com.limonatalp4.glasscalcproject.data.model.AppTheme
import com.limonatalp4.glasscalcproject.data.model.BorderGlowMode
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.data.model.DisplayFont
import com.limonatalp4.glasscalcproject.data.model.PerformanceTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "glass_calc_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class GlassCalcPreferences(context: Context) {

    internal val appContext: Context = context.applicationContext ?: context

    internal object PreferencesKeys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val ANGLE_MODE = stringPreferencesKey("angle_mode")
        val SAVED_EXPRESSION = stringPreferencesKey("saved_expression")
        val SAVED_RESULT = stringPreferencesKey("saved_result")
        val CALCULATION_HISTORY = stringPreferencesKey("calculation_history")
        val SIMULATED_API_ENABLED = booleanPreferencesKey("simulated_api_enabled")
        val SIMULATED_API_LEVEL = intPreferencesKey("simulated_api_level")
        val DEFAULT_LENGTH_UNIT = stringPreferencesKey("default_length_unit")
        val DEFAULT_MASS_UNIT = stringPreferencesKey("default_mass_unit")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val HAPTIC_INTENSITY = intPreferencesKey("haptic_intensity")
        val AUTO_RESULT_ENABLED = booleanPreferencesKey("auto_result_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val APP_ICON = stringPreferencesKey("app_icon")
        val CUSTOM_ACCENT_COLOR = intPreferencesKey("custom_accent_color")
        val RECENT_ACCENT_COLORS = stringPreferencesKey("recent_accent_colors")
        val CACHED_CURRENCY_RATES = stringPreferencesKey("cached_currency_rates")
        val CUSTOM_BACKGROUND_URI = stringPreferencesKey("custom_background_uri")
        val BACKGROUND_SCRIM_ALPHA = floatPreferencesKey("background_scrim_alpha")
        val USE_SYSTEM_LIVE_WALLPAPER = booleanPreferencesKey("use_system_live_wallpaper")
        val DISPLAY_FONT = stringPreferencesKey("display_font")
        val CUSTOM_FONT_PATH = stringPreferencesKey("custom_font_path")
        val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val COPY_ON_EQUALS_ENABLED = booleanPreferencesKey("copy_on_equals_enabled")
        val LEGACY_HISTORY_MIGRATED = booleanPreferencesKey("legacy_history_migrated")
        val PERFORMANCE_OVERRIDE_ENABLED = booleanPreferencesKey("performance_override_enabled")
        val PERFORMANCE_MANUAL_TIER = stringPreferencesKey("performance_manual_tier")
        val CURRENCY_SYNC_ENABLED = booleanPreferencesKey("currency_sync_enabled")
        val CURRENCY_SYNC_INTERVAL_HOURS = intPreferencesKey("currency_sync_interval_hours")
        val BORDER_GLOW_MODE = stringPreferencesKey("border_glow_mode")
        val BORDER_GLOW_INTENSITY = floatPreferencesKey("border_glow_intensity")
        val BORDER_GLOW_SPEED = floatPreferencesKey("border_glow_speed")
        val AUTO_WALLPAPER_ACCENT_ENABLED = booleanPreferencesKey("auto_wallpaper_accent_enabled")
        val STORAGE_SCHEMA_VERSION = intPreferencesKey("storage_schema_version")
        val LAST_SANITIZED_VERSION_CODE = intPreferencesKey("last_sanitized_version_code")
    }

    private val safeDataFlow: Flow<Preferences> = appContext.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val themeFlow: Flow<AppTheme?> = safeDataFlow.map { prefs ->
        StorageSanitizer.filterThemeName(prefs.safeGet(PreferencesKeys.APP_THEME))
    }

    val angleModeFlow: Flow<AngleMode> = safeDataFlow.map { prefs ->
        val name = prefs.safeGet(PreferencesKeys.ANGLE_MODE) ?: return@map AngleMode.DEG
        AngleMode.entries.firstOrNull { it.name == name } ?: AngleMode.DEG
    }

    val savedStateFlow: Flow<Pair<String, String>> = safeDataFlow.map { prefs ->
        val expr = (prefs.safeGet(PreferencesKeys.SAVED_EXPRESSION) ?: "")
            .replace("\u0000", "")
            .take(512)
        val res = (prefs.safeGet(PreferencesKeys.SAVED_RESULT) ?: "0")
            .replace("\u0000", "")
            .take(128)
        Pair(expr, res)
    }

    val historyFlow: Flow<List<CalculationHistoryItem>> = safeDataFlow.map { prefs ->
        if (prefs.safeGet(PreferencesKeys.LEGACY_HISTORY_MIGRATED) == true) {
            return@map emptyList()
        }
        val raw = prefs.safeGet(PreferencesKeys.CALCULATION_HISTORY) ?: "[]"
        parseHistoryJson(raw)
    }

    val simulatedApiEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.SIMULATED_API_ENABLED) ?: false
    }

    val simulatedApiLevelFlow: Flow<Int> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.SIMULATED_API_LEVEL)?.takeIf { it in 21..40 } ?: 30
    }

    val defaultLengthUnitFlow: Flow<String> = safeDataFlow.map { prefs ->
        StorageSanitizer.filterLengthUnit(prefs.safeGet(PreferencesKeys.DEFAULT_LENGTH_UNIT))
    }

    val defaultMassUnitFlow: Flow<String> = safeDataFlow.map { prefs ->
        StorageSanitizer.filterMassUnit(prefs.safeGet(PreferencesKeys.DEFAULT_MASS_UNIT))
    }

    val hapticFeedbackEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.HAPTIC_FEEDBACK_ENABLED) ?: true
    }

    val hapticIntensityFlow: Flow<Int> = safeDataFlow.map { prefs ->
        (prefs.safeGet(PreferencesKeys.HAPTIC_INTENSITY) ?: 5).coerceIn(1, 10)
    }

    val autoResultEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.AUTO_RESULT_ENABLED) ?: true
    }

    val languageFlow: Flow<String> = safeDataFlow.map { prefs ->
        val saved = prefs.safeGet(PreferencesKeys.LANGUAGE)
        if (saved == null) "SYSTEM" else (StorageSanitizer.filterLanguageTag(saved) ?: "SYSTEM")
    }

    val appIconFlow: Flow<AppIconOption> = safeDataFlow.map { prefs ->
        val name = prefs.safeGet(PreferencesKeys.APP_ICON) ?: return@map AppIconOption.CLASSIC
        AppIconOption.entries.firstOrNull { it.name == name } ?: AppIconOption.CLASSIC
    }

    val customAccentColorFlow: Flow<Int?> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.CUSTOM_ACCENT_COLOR)
            ?.takeIf { StorageSanitizer.isValidColorArgb(it) }
    }

    val recentAccentColorsFlow: Flow<List<Int>> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.RECENT_ACCENT_COLORS) ?: "[]"
        parseRecentColorsJson(raw)
    }

    val cachedCurrencyRatesFlow: Flow<CachedCurrencyRates?> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.CACHED_CURRENCY_RATES) ?: return@map null
        parseCurrencyRatesJson(raw)
    }

    val customBackgroundUriFlow: Flow<String?> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.CUSTOM_BACKGROUND_URI)?.takeIf { it.isNotBlank() }
    }

    val backgroundScrimAlphaFlow: Flow<Float> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.BACKGROUND_SCRIM_ALPHA) ?: DEFAULT_BACKGROUND_SCRIM_ALPHA
        if (raw.isFinite()) raw.coerceIn(0f, MAX_BACKGROUND_SCRIM_ALPHA) else DEFAULT_BACKGROUND_SCRIM_ALPHA
    }

    val useSystemLiveWallpaperFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.USE_SYSTEM_LIVE_WALLPAPER) ?: false
    }

    val autoWallpaperAccentEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.AUTO_WALLPAPER_ACCENT_ENABLED) ?: false
    }

    val displayFontFlow: Flow<DisplayFont> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.DISPLAY_FONT) ?: return@map DisplayFont.SYSTEM_DEFAULT
        DisplayFont.entries.firstOrNull { it.name == raw } ?: DisplayFont.SYSTEM_DEFAULT
    }

    val customFontPathFlow: Flow<String?> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.CUSTOM_FONT_PATH)?.takeIf { it.isNotBlank() }
    }

    val customFontNameFlow: Flow<String?> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.CUSTOM_FONT_NAME)?.takeIf { it.isNotBlank() }
    }

    val copyOnEqualsEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.COPY_ON_EQUALS_ENABLED) ?: false
    }

    val legacyHistoryMigratedFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.LEGACY_HISTORY_MIGRATED) ?: false
    }

    val performanceOverrideEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED) ?: false
    }

    val performanceManualTierFlow: Flow<PerformanceTier?> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.PERFORMANCE_MANUAL_TIER) ?: return@map null
        PerformanceTier.entries.firstOrNull { it.name == raw }
    }

    val currencySyncEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs.safeGet(PreferencesKeys.CURRENCY_SYNC_ENABLED) ?: true
    }

    val currencySyncIntervalHoursFlow: Flow<Int> = safeDataFlow.map { prefs ->
        (prefs.safeGet(PreferencesKeys.CURRENCY_SYNC_INTERVAL_HOURS) ?: DEFAULT_CURRENCY_SYNC_INTERVAL_HOURS)
            .coerceIn(MIN_CURRENCY_SYNC_INTERVAL_HOURS, MAX_CURRENCY_SYNC_INTERVAL_HOURS)
    }

    val borderGlowModeFlow: Flow<BorderGlowMode> = safeDataFlow.map { prefs ->
        BorderGlowMode.fromName(prefs.safeGet(PreferencesKeys.BORDER_GLOW_MODE))
    }

    val borderGlowIntensityFlow: Flow<Float> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.BORDER_GLOW_INTENSITY) ?: DEFAULT_BORDER_GLOW_INTENSITY
        if (raw.isFinite()) raw.coerceIn(0f, 1f) else DEFAULT_BORDER_GLOW_INTENSITY
    }

    val borderGlowSpeedFlow: Flow<Float> = safeDataFlow.map { prefs ->
        val raw = prefs.safeGet(PreferencesKeys.BORDER_GLOW_SPEED) ?: DEFAULT_BORDER_GLOW_SPEED
        if (raw.isFinite()) raw.coerceIn(MIN_BORDER_GLOW_SPEED, MAX_BORDER_GLOW_SPEED) else DEFAULT_BORDER_GLOW_SPEED
    }

    val widgetAppSettingsFlow: Flow<WidgetAppSettings> = safeDataFlow.map { prefs ->
        val savedTheme = StorageSanitizer.filterThemeName(prefs.safeGet(PreferencesKeys.APP_THEME))
        val angleName = prefs.safeGet(PreferencesKeys.ANGLE_MODE)
        val angleMode = if (angleName != null) {
            AngleMode.entries.firstOrNull { it.name == angleName } ?: AngleMode.DEG
        } else {
            AngleMode.DEG
        }
        val rawLang = prefs.safeGet(PreferencesKeys.LANGUAGE)
        val language = if (rawLang == null) "SYSTEM" else (StorageSanitizer.filterLanguageTag(rawLang) ?: "SYSTEM")
        val rawTier = prefs.safeGet(PreferencesKeys.PERFORMANCE_MANUAL_TIER)
        val manualTier = if (rawTier != null) {
            PerformanceTier.entries.firstOrNull { it.name == rawTier }
        } else {
            null
        }
        val customAccent = prefs.safeGet(PreferencesKeys.CUSTOM_ACCENT_COLOR)
            ?.takeIf { StorageSanitizer.isValidColorArgb(it) }
        val simulatedApi = prefs.safeGet(PreferencesKeys.SIMULATED_API_LEVEL)?.takeIf { it in 21..40 } ?: 30
        WidgetAppSettings(
            savedTheme = savedTheme,
            customAccentColorArgb = customAccent,
            simulatedApiEnabled = prefs.safeGet(PreferencesKeys.SIMULATED_API_ENABLED) ?: false,
            simulatedApiLevel = simulatedApi,
            languageTag = language,
            angleMode = angleMode,
            performanceOverrideEnabled = prefs.safeGet(PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED) ?: false,
            performanceManualTier = manualTier
        )
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.HAPTIC_FEEDBACK_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setHapticIntensity(intensity: Int) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.HAPTIC_INTENSITY] = intensity.coerceIn(1, 10)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setAutoResultEnabled(enabled: Boolean) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.AUTO_RESULT_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setLanguage(languageTag: String) {
        val normalized = StorageSanitizer.filterLanguageTag(languageTag) ?: "SYSTEM"
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.LANGUAGE] = normalized
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setTheme(theme: AppTheme) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.APP_THEME] = theme.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setAppIcon(icon: AppIconOption) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.APP_ICON] = icon.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setCustomAccentColor(colorArgb: Int?) {
        try {
            appContext.dataStore.edit { prefs ->
                if (colorArgb == null || !StorageSanitizer.isValidColorArgb(colorArgb)) {
                    prefs.remove(PreferencesKeys.CUSTOM_ACCENT_COLOR)
                } else {
                    prefs[PreferencesKeys.CUSTOM_ACCENT_COLOR] = colorArgb
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun saveRecentAccentColors(colors: List<Int>) {
        val sanitized = colors
            .filter { StorageSanitizer.isValidColorArgb(it) }
            .distinct()
            .take(5)
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.RECENT_ACCENT_COLORS] = serializeRecentColorsJson(sanitized)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun addRecentAccentColor(colorArgb: Int) {
        if (!StorageSanitizer.isValidColorArgb(colorArgb)) return
        try {
            appContext.dataStore.edit { prefs ->
                val raw = prefs[PreferencesKeys.RECENT_ACCENT_COLORS] ?: "[]"
                val updated = (listOf(colorArgb) + parseRecentColorsJson(raw).filter { it != colorArgb }).take(5)
                prefs[PreferencesKeys.RECENT_ACCENT_COLORS] = serializeRecentColorsJson(updated)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun saveCachedCurrencyRates(
        base: String,
        date: String,
        rates: Map<String, Double>,
        fetchedAtMillis: Long
    ) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CACHED_CURRENCY_RATES] =
                    serializeCurrencyRatesJson(CachedCurrencyRates(base, date, rates, fetchedAtMillis))
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setCustomBackgroundUri(uriString: String?) {
        try {
            appContext.dataStore.edit { prefs ->
                val cleaned = uriString?.trim()?.takeIf { it.isNotEmpty() }
                if (cleaned == null) {
                    prefs.remove(PreferencesKeys.CUSTOM_BACKGROUND_URI)
                } else {
                    prefs[PreferencesKeys.CUSTOM_BACKGROUND_URI] = cleaned
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setBackgroundScrimAlpha(alpha: Float) {
        val safeAlpha = if (alpha.isFinite()) {
            alpha.coerceIn(0f, MAX_BACKGROUND_SCRIM_ALPHA)
        } else {
            DEFAULT_BACKGROUND_SCRIM_ALPHA
        }
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BACKGROUND_SCRIM_ALPHA] = safeAlpha
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setBorderGlowMode(mode: BorderGlowMode) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BORDER_GLOW_MODE] = mode.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setBorderGlowIntensity(intensity: Float) {
        val safeIntensity = if (intensity.isFinite()) {
            intensity.coerceIn(0f, 1f)
        } else {
            DEFAULT_BORDER_GLOW_INTENSITY
        }
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BORDER_GLOW_INTENSITY] = safeIntensity
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setBorderGlowSpeed(speed: Float) {
        val safeSpeed = if (speed.isFinite()) {
            speed.coerceIn(MIN_BORDER_GLOW_SPEED, MAX_BORDER_GLOW_SPEED)
        } else {
            DEFAULT_BORDER_GLOW_SPEED
        }
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BORDER_GLOW_SPEED] = safeSpeed
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setUseSystemLiveWallpaper(enabled: Boolean) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.USE_SYSTEM_LIVE_WALLPAPER] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setAutoWallpaperAccentEnabled(enabled: Boolean) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.AUTO_WALLPAPER_ACCENT_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setDisplayFont(font: DisplayFont) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.DISPLAY_FONT] = font.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setCustomFont(path: String?, name: String?) {
        try {
            appContext.dataStore.edit { prefs ->
                if (path.isNullOrBlank()) {
                    prefs.remove(PreferencesKeys.CUSTOM_FONT_PATH)
                } else {
                    prefs[PreferencesKeys.CUSTOM_FONT_PATH] = path.trim()
                }
                if (name.isNullOrBlank()) {
                    prefs.remove(PreferencesKeys.CUSTOM_FONT_NAME)
                } else {
                    prefs[PreferencesKeys.CUSTOM_FONT_NAME] = name.trim()
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setCopyOnEqualsEnabled(enabled: Boolean) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.COPY_ON_EQUALS_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun markLegacyHistoryMigrated() {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.LEGACY_HISTORY_MIGRATED] = true
                prefs[PreferencesKeys.CALCULATION_HISTORY] = "[]"
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setAngleMode(mode: AngleMode) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.ANGLE_MODE] = mode.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun saveCalculationState(expression: String, result: String) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.SAVED_EXPRESSION] = expression
                prefs[PreferencesKeys.SAVED_RESULT] = result
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    /**
     * Legacy DataStore history writer retained solely for migration tests; runtime writes go through
     * HistoryRepository (encrypted Room/SQLCipher).
     */
    internal suspend fun addHistoryItem(item: CalculationHistoryItem) {
        try {
            appContext.dataStore.edit { prefs ->
                if (prefs[PreferencesKeys.LEGACY_HISTORY_MIGRATED] == true) {
                    return@edit
                }
                val raw = prefs[PreferencesKeys.CALCULATION_HISTORY] ?: "[]"
                val currentList = parseHistoryJson(raw).toMutableList()
                if (currentList.isNotEmpty() &&
                    currentList[0].expression.trim() == item.expression.trim() &&
                    currentList[0].result.trim() == item.result.trim()
                ) {
                    return@edit
                }
                currentList.add(0, item)
                val trimmed = currentList.take(20)
                prefs[PreferencesKeys.CALCULATION_HISTORY] = serializeHistoryJson(trimmed)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    /**
     * Legacy DataStore history clearer retained for completeness; runtime clears go through
     * HistoryRepository (encrypted Room/SQLCipher).
     */
    internal suspend fun clearHistory() {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CALCULATION_HISTORY] = "[]"
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setSimulatedApi(enabled: Boolean, level: Int) {
        val safeLevel = level.coerceIn(21, 40)
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.SIMULATED_API_ENABLED] = enabled
                prefs[PreferencesKeys.SIMULATED_API_LEVEL] = safeLevel
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setPerformanceProfile(overrideEnabled: Boolean, tier: PerformanceTier?) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED] = overrideEnabled
                if (tier == null) {
                    prefs.remove(PreferencesKeys.PERFORMANCE_MANUAL_TIER)
                } else {
                    prefs[PreferencesKeys.PERFORMANCE_MANUAL_TIER] = tier.name
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setDefaultUnits(lengthUnit: String, massUnit: String) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.DEFAULT_LENGTH_UNIT] = lengthUnit
                prefs[PreferencesKeys.DEFAULT_MASS_UNIT] = massUnit
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setCurrencySyncEnabled(enabled: Boolean) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CURRENCY_SYNC_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun setCurrencySyncIntervalHours(hours: Int) {
        try {
            appContext.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CURRENCY_SYNC_INTERVAL_HOURS] = hours.coerceIn(
                    MIN_CURRENCY_SYNC_INTERVAL_HOURS,
                    MAX_CURRENCY_SYNC_INTERVAL_HOURS
                )
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    suspend fun resetAll() {
        try {
            appContext.dataStore.edit { prefs ->
                prefs.clear()
                prefs[PreferencesKeys.SAVED_EXPRESSION] = ""
                prefs[PreferencesKeys.SAVED_RESULT] = "0"
                prefs[PreferencesKeys.CALCULATION_HISTORY] = "[]"
                prefs[PreferencesKeys.DEFAULT_LENGTH_UNIT] = "m"
                prefs[PreferencesKeys.DEFAULT_MASS_UNIT] = "kg"
                prefs[PreferencesKeys.HAPTIC_FEEDBACK_ENABLED] = true
                prefs[PreferencesKeys.HAPTIC_INTENSITY] = 5
                prefs[PreferencesKeys.AUTO_RESULT_ENABLED] = true
                prefs[PreferencesKeys.APP_ICON] = AppIconOption.CLASSIC.name
                prefs[PreferencesKeys.BACKGROUND_SCRIM_ALPHA] = DEFAULT_BACKGROUND_SCRIM_ALPHA
                prefs[PreferencesKeys.USE_SYSTEM_LIVE_WALLPAPER] = false
                prefs[PreferencesKeys.DISPLAY_FONT] = DisplayFont.SYSTEM_DEFAULT.name
                prefs.remove(PreferencesKeys.CUSTOM_FONT_PATH)
                prefs.remove(PreferencesKeys.CUSTOM_FONT_NAME)
                prefs[PreferencesKeys.COPY_ON_EQUALS_ENABLED] = false
                prefs[PreferencesKeys.LEGACY_HISTORY_MIGRATED] = true
                prefs[PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED] = false
                prefs.remove(PreferencesKeys.PERFORMANCE_MANUAL_TIER)
                prefs[PreferencesKeys.CURRENCY_SYNC_ENABLED] = true
                prefs[PreferencesKeys.CURRENCY_SYNC_INTERVAL_HOURS] = DEFAULT_CURRENCY_SYNC_INTERVAL_HOURS
                prefs[PreferencesKeys.BORDER_GLOW_MODE] = BorderGlowMode.AURORA.name
                prefs[PreferencesKeys.BORDER_GLOW_INTENSITY] = DEFAULT_BORDER_GLOW_INTENSITY
                prefs[PreferencesKeys.BORDER_GLOW_SPEED] = DEFAULT_BORDER_GLOW_SPEED
                prefs[PreferencesKeys.AUTO_WALLPAPER_ACCENT_ENABLED] = false
                prefs[PreferencesKeys.STORAGE_SCHEMA_VERSION] = StorageSanitizer.STORAGE_SCHEMA_VERSION
                prefs[PreferencesKeys.LAST_SANITIZED_VERSION_CODE] = com.limonatalp4.glasscalcproject.BuildConfig.VERSION_CODE
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w("GlassCalcPreferences", "Failed to persist preference change", e)
        }
    }

    companion object {
        const val DEFAULT_BACKGROUND_SCRIM_ALPHA: Float = 0.35f
        const val MAX_BACKGROUND_SCRIM_ALPHA: Float = 0.85f
        const val DEFAULT_CURRENCY_SYNC_INTERVAL_HOURS: Int = 24
        const val MIN_CURRENCY_SYNC_INTERVAL_HOURS: Int = 1
        const val MAX_CURRENCY_SYNC_INTERVAL_HOURS: Int = 24
        const val DEFAULT_BORDER_GLOW_INTENSITY: Float = 0.60f
        const val DEFAULT_BORDER_GLOW_SPEED: Float = 1.0f
        const val MIN_BORDER_GLOW_SPEED: Float = 0.4f
        const val MAX_BORDER_GLOW_SPEED: Float = 2.0f
        private const val MAX_LEGACY_HISTORY_ITEMS = 20
        private const val MAX_SAVED_EXPRESSION_LENGTH = 512
        private const val MAX_SAVED_RESULT_LENGTH = 128

        internal fun serializeCurrencyRatesJson(data: CachedCurrencyRates): String {
            val obj = JSONObject()
            val cleanBase = data.base.trim().uppercase(Locale.ROOT).ifEmpty { "EUR" }
            obj.put("base", cleanBase)
            obj.put("date", data.date.trim())
            obj.put("fetchedAtMillis", data.fetchedAtMillis.coerceAtLeast(0L))
            val ratesObj = JSONObject()
            data.rates.forEach { (k, v) ->
                val code = k.trim().uppercase(Locale.ROOT)
                if (code.isNotEmpty() && v.isFinite() && v > 0.0) {
                    ratesObj.put(code, v)
                }
            }
            obj.put("rates", ratesObj)
            return obj.toString()
        }
    }

    private fun parseHistoryJson(jsonStr: String): List<CalculationHistoryItem> {
        val list = mutableListOf<CalculationHistoryItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val expr = obj.optString("expression", "").replace("\u0000", "").trim()
                val res = obj.optString("result", "").replace("\u0000", "").trim()
                if (expr.isEmpty() || res.isEmpty()) continue
                list.add(
                    CalculationHistoryItem(
                        id = obj.optLong("id", System.currentTimeMillis()),
                        expression = expr.take(MAX_SAVED_EXPRESSION_LENGTH),
                        result = res.take(MAX_SAVED_RESULT_LENGTH),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
                if (list.size >= MAX_LEGACY_HISTORY_ITEMS) break
            }
        } catch (_: Exception) {
            // Ignore parse errors
        }
        return list
    }

    private fun serializeHistoryJson(list: List<CalculationHistoryItem>): String {
        val array = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("expression", item.expression)
            obj.put("result", item.result)
            obj.put("timestamp", item.timestamp)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseRecentColorsJson(jsonStr: String): List<Int> {
        val list = mutableListOf<Int>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val raw = array.opt(i)
                val value = when (raw) {
                    is Int -> raw
                    is Long -> if (raw in Int.MIN_VALUE..Int.MAX_VALUE) raw.toInt() else continue
                    else -> continue
                }
                if (StorageSanitizer.isValidColorArgb(value) && value !in list) {
                    list.add(value)
                }
                if (list.size == 5) break
            }
        } catch (_: Exception) {
            // Ignore malformed JSON
        }
        return list
    }

    private fun serializeRecentColorsJson(colors: List<Int>): String {
        val array = JSONArray()
        colors.take(5).forEach { array.put(it) }
        return array.toString()
    }

    private fun parseCurrencyRatesJson(jsonStr: String): CachedCurrencyRates? =
        StorageSanitizer.parseValidatedCurrencyRatesJson(jsonStr)
}

data class CachedCurrencyRates(
    val base: String,
    val date: String,
    val rates: Map<String, Double>,
    val fetchedAtMillis: Long
)

data class WidgetAppSettings(
    val savedTheme: AppTheme? = null,
    val customAccentColorArgb: Int? = null,
    val simulatedApiEnabled: Boolean = false,
    val simulatedApiLevel: Int = 30,
    val languageTag: String = "SYSTEM",
    val angleMode: AngleMode = AngleMode.DEG,
    val performanceOverrideEnabled: Boolean = false,
    val performanceManualTier: PerformanceTier? = null
)
