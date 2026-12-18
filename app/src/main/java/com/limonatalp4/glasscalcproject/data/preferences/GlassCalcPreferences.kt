package com.limonatalp4.glasscalcproject.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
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

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "glass_calc_preferences")

class GlassCalcPreferences(private val context: Context) {

    internal val appContext: Context
        get() = context.applicationContext ?: context

    private object PreferencesKeys {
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
    }

    private val safeDataFlow: Flow<Preferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val themeFlow: Flow<AppTheme?> = safeDataFlow.map { prefs ->
        val name = prefs[PreferencesKeys.APP_THEME] ?: return@map null
        try {
            if (name == "AMOLED_DARK") {
                AppTheme.DARK_MODE
            } else {
                AppTheme.valueOf(name)
            }
        } catch (_: Exception) {
            null
        }
    }

    val angleModeFlow: Flow<AngleMode> = safeDataFlow.map { prefs ->
        val name = prefs[PreferencesKeys.ANGLE_MODE] ?: AngleMode.DEG.name
        try {
            AngleMode.valueOf(name)
        } catch (_: Exception) {
            AngleMode.DEG
        }
    }

    val savedStateFlow: Flow<Pair<String, String>> = safeDataFlow.map { prefs ->
        val expr = prefs[PreferencesKeys.SAVED_EXPRESSION] ?: ""
        val res = prefs[PreferencesKeys.SAVED_RESULT] ?: "0"
        Pair(expr, res)
    }

    val historyFlow: Flow<List<CalculationHistoryItem>> = safeDataFlow.map { prefs ->
        val raw = prefs[PreferencesKeys.CALCULATION_HISTORY] ?: "[]"
        parseHistoryJson(raw)
    }

    val simulatedApiEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.SIMULATED_API_ENABLED] ?: false
    }

    val simulatedApiLevelFlow: Flow<Int> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.SIMULATED_API_LEVEL] ?: 30
    }

    val defaultLengthUnitFlow: Flow<String> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.DEFAULT_LENGTH_UNIT] ?: "m"
    }

    val defaultMassUnitFlow: Flow<String> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.DEFAULT_MASS_UNIT] ?: "kg"
    }

    val hapticFeedbackEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.HAPTIC_FEEDBACK_ENABLED] ?: true
    }

    val hapticIntensityFlow: Flow<Int> = safeDataFlow.map { prefs ->
        (prefs[PreferencesKeys.HAPTIC_INTENSITY] ?: 5).coerceIn(1, 10)
    }

    val autoResultEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.AUTO_RESULT_ENABLED] ?: true
    }

    val languageFlow: Flow<String> = safeDataFlow.map { prefs ->
        val saved = prefs[PreferencesKeys.LANGUAGE]
        if (saved == null || saved.isBlank() || saved.equals("SYSTEM", ignoreCase = true)) {
            "SYSTEM"
        } else {
            saved
        }
    }

    val appIconFlow: Flow<AppIconOption> = safeDataFlow.map { prefs ->
        val name = prefs[PreferencesKeys.APP_ICON] ?: return@map AppIconOption.CLASSIC
        try {
            AppIconOption.valueOf(name)
        } catch (_: Exception) {
            AppIconOption.CLASSIC
        }
    }

    val customAccentColorFlow: Flow<Int?> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.CUSTOM_ACCENT_COLOR]
    }

    val recentAccentColorsFlow: Flow<List<Int>> = safeDataFlow.map { prefs ->
        val raw = prefs[PreferencesKeys.RECENT_ACCENT_COLORS] ?: "[]"
        parseRecentColorsJson(raw)
    }

    val cachedCurrencyRatesFlow: Flow<CachedCurrencyRates?> = safeDataFlow.map { prefs ->
        val raw = prefs[PreferencesKeys.CACHED_CURRENCY_RATES] ?: return@map null
        parseCurrencyRatesJson(raw)
    }

    val customBackgroundUriFlow: Flow<String?> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.CUSTOM_BACKGROUND_URI]?.takeIf { it.isNotBlank() }
    }

    val backgroundScrimAlphaFlow: Flow<Float> = safeDataFlow.map { prefs ->
        (prefs[PreferencesKeys.BACKGROUND_SCRIM_ALPHA] ?: DEFAULT_BACKGROUND_SCRIM_ALPHA)
            .coerceIn(0f, MAX_BACKGROUND_SCRIM_ALPHA)
    }

    val useSystemLiveWallpaperFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.USE_SYSTEM_LIVE_WALLPAPER] ?: false
    }

    val autoWallpaperAccentEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.AUTO_WALLPAPER_ACCENT_ENABLED] ?: false
    }

    val displayFontFlow: Flow<DisplayFont> = safeDataFlow.map { prefs ->
        val raw = prefs[PreferencesKeys.DISPLAY_FONT] ?: DisplayFont.SYSTEM_DEFAULT.name
        try {
            DisplayFont.valueOf(raw)
        } catch (_: Exception) {
            DisplayFont.SYSTEM_DEFAULT
        }
    }

    val customFontPathFlow: Flow<String?> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.CUSTOM_FONT_PATH]?.takeIf { it.isNotBlank() }
    }

    val customFontNameFlow: Flow<String?> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.CUSTOM_FONT_NAME]?.takeIf { it.isNotBlank() }
    }

    val copyOnEqualsEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.COPY_ON_EQUALS_ENABLED] ?: false
    }

    val legacyHistoryMigratedFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.LEGACY_HISTORY_MIGRATED] ?: false
    }

    val performanceOverrideEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED] ?: false
    }

    val performanceManualTierFlow: Flow<PerformanceTier?> = safeDataFlow.map { prefs ->
        val raw = prefs[PreferencesKeys.PERFORMANCE_MANUAL_TIER] ?: return@map null
        try {
            PerformanceTier.valueOf(raw)
        } catch (_: Exception) {
            null
        }
    }

    val currencySyncEnabledFlow: Flow<Boolean> = safeDataFlow.map { prefs ->
        prefs[PreferencesKeys.CURRENCY_SYNC_ENABLED] ?: true
    }

    val currencySyncIntervalHoursFlow: Flow<Int> = safeDataFlow.map { prefs ->
        (prefs[PreferencesKeys.CURRENCY_SYNC_INTERVAL_HOURS] ?: DEFAULT_CURRENCY_SYNC_INTERVAL_HOURS)
            .coerceIn(MIN_CURRENCY_SYNC_INTERVAL_HOURS, MAX_CURRENCY_SYNC_INTERVAL_HOURS)
    }

    val borderGlowModeFlow: Flow<BorderGlowMode> = safeDataFlow.map { prefs ->
        BorderGlowMode.fromName(prefs[PreferencesKeys.BORDER_GLOW_MODE])
    }

    val borderGlowIntensityFlow: Flow<Float> = safeDataFlow.map { prefs ->
        (prefs[PreferencesKeys.BORDER_GLOW_INTENSITY] ?: DEFAULT_BORDER_GLOW_INTENSITY)
            .coerceIn(0f, 1f)
    }

    val borderGlowSpeedFlow: Flow<Float> = safeDataFlow.map { prefs ->
        (prefs[PreferencesKeys.BORDER_GLOW_SPEED] ?: DEFAULT_BORDER_GLOW_SPEED)
            .coerceIn(MIN_BORDER_GLOW_SPEED, MAX_BORDER_GLOW_SPEED)
    }

    val widgetAppSettingsFlow: Flow<WidgetAppSettings> = safeDataFlow.map { prefs ->
        val themeName = prefs[PreferencesKeys.APP_THEME]
        val savedTheme = if (themeName != null) {
            try {
                if (themeName == "AMOLED_DARK") AppTheme.DARK_MODE else AppTheme.valueOf(themeName)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val angleName = prefs[PreferencesKeys.ANGLE_MODE] ?: AngleMode.DEG.name
        val angleMode = try {
            AngleMode.valueOf(angleName)
        } catch (_: Exception) {
            AngleMode.DEG
        }
        val rawLang = prefs[PreferencesKeys.LANGUAGE]
        val language = if (rawLang.isNullOrBlank() || rawLang.equals("SYSTEM", ignoreCase = true)) {
            "SYSTEM"
        } else {
            rawLang
        }
        val rawTier = prefs[PreferencesKeys.PERFORMANCE_MANUAL_TIER]
        val manualTier = if (rawTier != null) {
            try {
                PerformanceTier.valueOf(rawTier)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        WidgetAppSettings(
            savedTheme = savedTheme,
            customAccentColorArgb = prefs[PreferencesKeys.CUSTOM_ACCENT_COLOR],
            simulatedApiEnabled = prefs[PreferencesKeys.SIMULATED_API_ENABLED] ?: false,
            simulatedApiLevel = prefs[PreferencesKeys.SIMULATED_API_LEVEL] ?: 30,
            languageTag = language,
            angleMode = angleMode,
            performanceOverrideEnabled = prefs[PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED] ?: false,
            performanceManualTier = manualTier
        )
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.HAPTIC_FEEDBACK_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setHapticIntensity(intensity: Int) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.HAPTIC_INTENSITY] = intensity.coerceIn(1, 10)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setAutoResultEnabled(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.AUTO_RESULT_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setLanguage(languageTag: String) {
        try {
            context.dataStore.edit { prefs ->
                if (languageTag.isBlank() || languageTag.equals("SYSTEM", ignoreCase = true)) {
                    prefs[PreferencesKeys.LANGUAGE] = "SYSTEM"
                } else {
                    prefs[PreferencesKeys.LANGUAGE] = languageTag.trim()
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setTheme(theme: AppTheme) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.APP_THEME] = theme.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setAppIcon(icon: AppIconOption) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.APP_ICON] = icon.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setCustomAccentColor(colorArgb: Int?) {
        try {
            context.dataStore.edit { prefs ->
                if (colorArgb == null) {
                    prefs.remove(PreferencesKeys.CUSTOM_ACCENT_COLOR)
                } else {
                    prefs[PreferencesKeys.CUSTOM_ACCENT_COLOR] = colorArgb
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun saveRecentAccentColors(colors: List<Int>) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.RECENT_ACCENT_COLORS] = serializeRecentColorsJson(colors.take(5))
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun addRecentAccentColor(colorArgb: Int) {
        try {
            context.dataStore.edit { prefs ->
                val raw = prefs[PreferencesKeys.RECENT_ACCENT_COLORS] ?: "[]"
                val updated = (listOf(colorArgb) + parseRecentColorsJson(raw).filter { it != colorArgb }).take(5)
                prefs[PreferencesKeys.RECENT_ACCENT_COLORS] = serializeRecentColorsJson(updated)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun saveCachedCurrencyRates(
        base: String,
        date: String,
        rates: Map<String, Double>,
        fetchedAtMillis: Long
    ) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CACHED_CURRENCY_RATES] =
                    serializeCurrencyRatesJson(CachedCurrencyRates(base, date, rates, fetchedAtMillis))
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setCustomBackgroundUri(uriString: String?) {
        try {
            context.dataStore.edit { prefs ->
                val cleaned = uriString?.trim()?.takeIf { it.isNotEmpty() }
                if (cleaned == null) {
                    prefs.remove(PreferencesKeys.CUSTOM_BACKGROUND_URI)
                } else {
                    prefs[PreferencesKeys.CUSTOM_BACKGROUND_URI] = cleaned
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setBackgroundScrimAlpha(alpha: Float) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BACKGROUND_SCRIM_ALPHA] = alpha.coerceIn(0f, MAX_BACKGROUND_SCRIM_ALPHA)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setBorderGlowMode(mode: BorderGlowMode) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BORDER_GLOW_MODE] = mode.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setBorderGlowIntensity(intensity: Float) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BORDER_GLOW_INTENSITY] = intensity.coerceIn(0f, 1f)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setBorderGlowSpeed(speed: Float) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.BORDER_GLOW_SPEED] = speed.coerceIn(MIN_BORDER_GLOW_SPEED, MAX_BORDER_GLOW_SPEED)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setUseSystemLiveWallpaper(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.USE_SYSTEM_LIVE_WALLPAPER] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setAutoWallpaperAccentEnabled(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.AUTO_WALLPAPER_ACCENT_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setDisplayFont(font: DisplayFont) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.DISPLAY_FONT] = font.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setCustomFont(path: String?, name: String?) {
        try {
            context.dataStore.edit { prefs ->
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
        }
    }

    suspend fun setCopyOnEqualsEnabled(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.COPY_ON_EQUALS_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun markLegacyHistoryMigrated() {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.LEGACY_HISTORY_MIGRATED] = true
                prefs[PreferencesKeys.CALCULATION_HISTORY] = "[]"
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setAngleMode(mode: AngleMode) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.ANGLE_MODE] = mode.name
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun saveCalculationState(expression: String, result: String) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.SAVED_EXPRESSION] = expression
                prefs[PreferencesKeys.SAVED_RESULT] = result
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun addHistoryItem(item: CalculationHistoryItem) {
        try {
            context.dataStore.edit { prefs ->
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
        }
    }

    suspend fun clearHistory() {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CALCULATION_HISTORY] = "[]"
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setSimulatedApi(enabled: Boolean, level: Int) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.SIMULATED_API_ENABLED] = enabled
                prefs[PreferencesKeys.SIMULATED_API_LEVEL] = level
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setPerformanceProfile(overrideEnabled: Boolean, tier: PerformanceTier?) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.PERFORMANCE_OVERRIDE_ENABLED] = overrideEnabled
                if (tier == null) {
                    prefs.remove(PreferencesKeys.PERFORMANCE_MANUAL_TIER)
                } else {
                    prefs[PreferencesKeys.PERFORMANCE_MANUAL_TIER] = tier.name
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setDefaultUnits(lengthUnit: String, massUnit: String) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.DEFAULT_LENGTH_UNIT] = lengthUnit
                prefs[PreferencesKeys.DEFAULT_MASS_UNIT] = massUnit
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setCurrencySyncEnabled(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CURRENCY_SYNC_ENABLED] = enabled
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun setCurrencySyncIntervalHours(hours: Int) {
        try {
            context.dataStore.edit { prefs ->
                prefs[PreferencesKeys.CURRENCY_SYNC_INTERVAL_HOURS] = hours.coerceIn(
                    MIN_CURRENCY_SYNC_INTERVAL_HOURS,
                    MAX_CURRENCY_SYNC_INTERVAL_HOURS
                )
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }

    suspend fun resetAll() {
        try {
            context.dataStore.edit { prefs ->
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
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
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
    }

    private fun parseHistoryJson(jsonStr: String): List<CalculationHistoryItem> {
        val list = mutableListOf<CalculationHistoryItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    CalculationHistoryItem(
                        id = obj.optLong("id", System.currentTimeMillis()),
                        expression = obj.optString("expression", ""),
                        result = obj.optString("result", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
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
                val value = array.optInt(i)
                if (value != 0 && value !in list) {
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

    private fun parseCurrencyRatesJson(jsonStr: String): CachedCurrencyRates? {
        return try {
            val obj = JSONObject(jsonStr)
            val base = obj.optString("base", "EUR")
            val date = obj.optString("date", "")
            val fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L)
            val ratesObj = obj.optJSONObject("rates") ?: return null
            val rates = mutableMapOf<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val code = keys.next()
                val value = ratesObj.optDouble(code, Double.NaN)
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

    private fun serializeCurrencyRatesJson(data: CachedCurrencyRates): String {
        val obj = JSONObject()
        obj.put("base", data.base)
        obj.put("date", data.date)
        obj.put("fetchedAtMillis", data.fetchedAtMillis)
        val ratesObj = JSONObject()
        data.rates.forEach { (k, v) -> ratesObj.put(k, v) }
        obj.put("rates", ratesObj)
        return obj.toString()
    }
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
