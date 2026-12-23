package com.limonatalp4.glasscalcproject.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import com.limonatalp4.glasscalcproject.R

enum class DisplayFont(val labelResId: Int) {
    SYSTEM_DEFAULT(R.string.font_system_default),
    MONOSPACE(R.string.font_monospace),
    SERIF(R.string.font_serif),
    CUSTOM(R.string.font_custom);

    fun toFontFamily(customFontFamily: FontFamily? = null): FontFamily = when (this) {
        SYSTEM_DEFAULT -> FontFamily.Default
        MONOSPACE -> FontFamily.Monospace
        SERIF -> FontFamily.Serif
        CUSTOM -> customFontFamily ?: FontFamily.Default
    }
}

enum class AppTheme(val stringResId: Int, val requiresMinApi: Int = 0) {
    MATERIAL_YOU(R.string.theme_material_you, requiresMinApi = 31),
    AUTOMATIC(R.string.theme_automatic, requiresMinApi = 0),
    WHITE_MODE(R.string.theme_white_mode, requiresMinApi = 0),
    STANDARD_DARK(R.string.theme_standard_dark, requiresMinApi = 0),
    DARK_MODE(R.string.theme_dark_mode, requiresMinApi = 0)
}

enum class AngleMode {
    DEG, RAD
}

enum class Language(val stringResId: Int, val localeTag: String) {
    SYSTEM(R.string.language_system, "SYSTEM"),
    GERMAN(R.string.language_german, "de"),
    ENGLISH(R.string.language_english, "en"),
    SPANISH(R.string.language_spanish, "es"),
    FRENCH(R.string.language_french, "fr"),
    JAPANESE(R.string.language_japanese, "ja"),
    CHINESE(R.string.language_chinese, "zh"),
    KLINGON(R.string.language_klingon, "tlh"),
    RUSSIAN(R.string.language_russian, "ru"),
    PORTUGUESE(R.string.language_portuguese, "pt"),
    HINDI(R.string.language_hindi, "hi"),
    KURDISH(R.string.language_kurdish, "ku")
}

@Immutable
data class CalculationHistoryItem(
    val id: Long = System.currentTimeMillis(),
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class AppIconOption(
    val aliasClassName: String,
    val labelResId: Int,
    val descriptionResId: Int? = null,
    val iconResId: Int,
    val foregroundResId: Int,
    val backgroundResId: Int,
    val isMonochromeMaterialYou: Boolean = false,
    val requiresMinApi: Int = 0
) {
    CLASSIC(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityClassic",
        labelResId = R.string.app_icon_classic,
        iconResId = R.mipmap.ic_launcher,
        foregroundResId = R.drawable.ic_launcher_foreground,
        backgroundResId = R.drawable.ic_launcher_background
    ),
    MATERIAL_YOU(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityMaterialYou",
        labelResId = R.string.app_icon_material_you,
        descriptionResId = R.string.app_icon_material_you_desc,
        iconResId = R.mipmap.ic_launcher_material_you,
        foregroundResId = R.drawable.ic_launcher_foreground_material_you,
        backgroundResId = R.drawable.ic_launcher_background_material_you,
        isMonochromeMaterialYou = true,
        requiresMinApi = 33
    ),
    BLUE(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityBlue",
        labelResId = R.string.app_icon_blue,
        iconResId = R.mipmap.ic_launcher_blue,
        foregroundResId = R.drawable.ic_launcher_foreground_blue,
        backgroundResId = R.drawable.ic_launcher_background_blue
    ),
    PURPLE(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityPurple",
        labelResId = R.string.app_icon_purple,
        iconResId = R.mipmap.ic_launcher_purple,
        foregroundResId = R.drawable.ic_launcher_foreground_purple,
        backgroundResId = R.drawable.ic_launcher_background_purple
    ),
    GREEN(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityGreen",
        labelResId = R.string.app_icon_green,
        iconResId = R.mipmap.ic_launcher_green,
        foregroundResId = R.drawable.ic_launcher_foreground_green,
        backgroundResId = R.drawable.ic_launcher_background_green
    ),
    RED(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityRed",
        labelResId = R.string.app_icon_red,
        iconResId = R.mipmap.ic_launcher_red,
        foregroundResId = R.drawable.ic_launcher_foreground_red,
        backgroundResId = R.drawable.ic_launcher_background_red
    ),
    ORANGE(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityOrange",
        labelResId = R.string.app_icon_orange,
        iconResId = R.mipmap.ic_launcher_orange,
        foregroundResId = R.drawable.ic_launcher_foreground_orange,
        backgroundResId = R.drawable.ic_launcher_background_orange
    ),
    CYAN(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityCyan",
        labelResId = R.string.app_icon_cyan,
        iconResId = R.mipmap.ic_launcher_cyan,
        foregroundResId = R.drawable.ic_launcher_foreground_cyan,
        backgroundResId = R.drawable.ic_launcher_background_cyan
    ),
    GOLD(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityGold",
        labelResId = R.string.app_icon_gold,
        iconResId = R.mipmap.ic_launcher_gold,
        foregroundResId = R.drawable.ic_launcher_foreground_gold,
        backgroundResId = R.drawable.ic_launcher_background_gold
    ),
    PINK(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityPink",
        labelResId = R.string.app_icon_pink,
        iconResId = R.mipmap.ic_launcher_pink,
        foregroundResId = R.drawable.ic_launcher_foreground_pink,
        backgroundResId = R.drawable.ic_launcher_background_pink
    ),
    INDIGO(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityIndigo",
        labelResId = R.string.app_icon_indigo,
        iconResId = R.mipmap.ic_launcher_indigo,
        foregroundResId = R.drawable.ic_launcher_foreground_indigo,
        backgroundResId = R.drawable.ic_launcher_background_indigo
    ),
    TEAL(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityTeal",
        labelResId = R.string.app_icon_teal,
        iconResId = R.mipmap.ic_launcher_teal,
        foregroundResId = R.drawable.ic_launcher_foreground_teal,
        backgroundResId = R.drawable.ic_launcher_background_teal
    ),
    LIME(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityLime",
        labelResId = R.string.app_icon_lime,
        iconResId = R.mipmap.ic_launcher_lime,
        foregroundResId = R.drawable.ic_launcher_foreground_lime,
        backgroundResId = R.drawable.ic_launcher_background_lime
    ),
    CORAL(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityCoral",
        labelResId = R.string.app_icon_coral,
        iconResId = R.mipmap.ic_launcher_coral,
        foregroundResId = R.drawable.ic_launcher_foreground_coral,
        backgroundResId = R.drawable.ic_launcher_background_coral
    ),
    MAGENTA(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityMagenta",
        labelResId = R.string.app_icon_magenta,
        iconResId = R.mipmap.ic_launcher_magenta,
        foregroundResId = R.drawable.ic_launcher_foreground_magenta,
        backgroundResId = R.drawable.ic_launcher_background_magenta
    ),
    LAVENDER(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityLavender",
        labelResId = R.string.app_icon_lavender,
        iconResId = R.mipmap.ic_launcher_lavender,
        foregroundResId = R.drawable.ic_launcher_foreground_lavender,
        backgroundResId = R.drawable.ic_launcher_background_lavender
    ),
    BRONZE(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivityBronze",
        labelResId = R.string.app_icon_bronze,
        iconResId = R.mipmap.ic_launcher_bronze,
        foregroundResId = R.drawable.ic_launcher_foreground_bronze,
        backgroundResId = R.drawable.ic_launcher_background_bronze
    ),
    SLATE(
        aliasClassName = "com.limonatalp4.glasscalcproject.MainActivitySlate",
        labelResId = R.string.app_icon_slate,
        iconResId = R.mipmap.ic_launcher_slate,
        foregroundResId = R.drawable.ic_launcher_foreground_slate,
        backgroundResId = R.drawable.ic_launcher_background_slate
    )
}

enum class AccentColorOption(
    val colorArgb: Int?,
    val labelResId: Int
) {
    DEFAULT(
        colorArgb = null,
        labelResId = R.string.accent_color_default
    ),
    INDIGO(
        colorArgb = 0xFF4F46E5.toInt(),
        labelResId = R.string.accent_color_indigo
    ),
    PURPLE(
        colorArgb = 0xFF9333EA.toInt(),
        labelResId = R.string.accent_color_purple
    ),
    TEAL(
        colorArgb = 0xFF0D9488.toInt(),
        labelResId = R.string.accent_color_teal
    ),
    GREEN(
        colorArgb = 0xFF16A34A.toInt(),
        labelResId = R.string.accent_color_green
    ),
    AMBER(
        colorArgb = 0xFFD97706.toInt(),
        labelResId = R.string.accent_color_amber
    ),
    CORAL(
        colorArgb = 0xFFEA580C.toInt(),
        labelResId = R.string.accent_color_coral
    ),
    PINK(
        colorArgb = 0xFFDB2777.toInt(),
        labelResId = R.string.accent_color_pink
    );

    companion object {
        fun fromArgb(argb: Int?): AccentColorOption {
            if (argb == null) return DEFAULT
            return entries.firstOrNull { it.colorArgb == argb } ?: DEFAULT
        }

        fun findPresetOrNull(argb: Int?): AccentColorOption? {
            if (argb == null) return DEFAULT
            return entries.firstOrNull { it.colorArgb == argb }
        }
    }
}

enum class PerformanceTier(
    val level: Int,
    val labelResId: Int
) {
    LOW_END(0, R.string.dev_perf_tier_low),
    MID_RANGE(1, R.string.dev_perf_tier_mid),
    HIGH_END(2, R.string.dev_perf_tier_high);

    companion object {
        fun fromLevel(level: Int): PerformanceTier = when (level.coerceIn(0, 2)) {
            0 -> LOW_END
            1 -> MID_RANGE
            else -> HIGH_END
        }
    }
}

enum class BorderGlowMode(
    val labelResId: Int,
    val descResId: Int,
    val isAnimated: Boolean
) {
    OFF(
        labelResId = R.string.border_glow_mode_off,
        descResId = R.string.border_glow_mode_off_desc,
        isAnimated = false
    ),
    STATIC(
        labelResId = R.string.border_glow_mode_static,
        descResId = R.string.border_glow_mode_static_desc,
        isAnimated = false
    ),
    PULSE(
        labelResId = R.string.border_glow_mode_pulse,
        descResId = R.string.border_glow_mode_pulse_desc,
        isAnimated = true
    ),
    AURORA(
        labelResId = R.string.border_glow_mode_aurora,
        descResId = R.string.border_glow_mode_aurora_desc,
        isAnimated = true
    );

    companion object {
        fun fromName(name: String?): BorderGlowMode {
            if (name.isNullOrBlank()) return AURORA
            return entries.firstOrNull { it.name == name } ?: AURORA
        }
    }
}

enum class BorderGlowPauseReason {
    NONE,
    FORCED_LOW_END_API,
    LOW_END_TIER,
    POWER_SAVE_MODE
}

@Immutable
data class BorderGlowSettings(
    val mode: BorderGlowMode = BorderGlowMode.AURORA,
    val intensity: Float = 0.60f,
    val speed: Float = 1.0f,
    val isAllowedByPerformance: Boolean = true,
    val isAnimationPaused: Boolean = false,
    val pauseReason: BorderGlowPauseReason = BorderGlowPauseReason.NONE,
    val qualityMultiplier: Float = 1.0f,
    val allowSpecularCore: Boolean = true
)
