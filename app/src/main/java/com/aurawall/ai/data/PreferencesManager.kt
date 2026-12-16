package com.aurawall.ai.data

import android.content.Context

class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("aurawall_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val modeName = prefs.getString(KEY_AUTO_MODE, AutoChangeMode.AI_GENERATE.name)
        val targetName = prefs.getString(KEY_AUTO_TARGET, WallpaperTarget.LOCK.name)
        val styleName = prefs.getString(KEY_AUTO_STYLE, WallpaperStyle.AMOLED.name)

        return AppSettings(
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            textModel = prefs.getString(KEY_TEXT_MODEL, AppSettings.DEFAULT_TEXT_MODEL)
                ?: AppSettings.DEFAULT_TEXT_MODEL,
            imageModel = prefs.getString(KEY_IMAGE_MODEL, AppSettings.DEFAULT_IMAGE_MODEL)
                ?: AppSettings.DEFAULT_IMAGE_MODEL,
            clockSafeDefault = prefs.getBoolean(KEY_CLOCK_SAFE, true),
            enhancePromptEnabled = prefs.getBoolean(KEY_ENHANCE_PROMPT, true),
            exactScreenFit = prefs.getBoolean(KEY_EXACT_FIT, true),
            autoChangeEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, false),
            autoChangeIntervalHours = prefs.getInt(KEY_AUTO_INTERVAL, 24),
            autoChangeMode = runCatching { AutoChangeMode.valueOf(modeName ?: "") }
                .getOrDefault(AutoChangeMode.AI_GENERATE),
            autoChangeTarget = runCatching { WallpaperTarget.valueOf(targetName ?: "") }
                .getOrDefault(WallpaperTarget.LOCK),
            autoChangeStyle = runCatching { WallpaperStyle.valueOf(styleName ?: "") }
                .getOrDefault(WallpaperStyle.AMOLED),
            autoChangeThemeHint = prefs.getString(KEY_AUTO_HINT, "") ?: "",
            autoChangeWifiOnly = prefs.getBoolean(KEY_AUTO_WIFI_ONLY, true)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_API_KEY, settings.apiKey.trim())
            .putString(KEY_TEXT_MODEL, settings.textModel.trim().ifBlank { AppSettings.DEFAULT_TEXT_MODEL })
            .putString(KEY_IMAGE_MODEL, settings.imageModel.trim().ifBlank { AppSettings.DEFAULT_IMAGE_MODEL })
            .putBoolean(KEY_CLOCK_SAFE, settings.clockSafeDefault)
            .putBoolean(KEY_ENHANCE_PROMPT, settings.enhancePromptEnabled)
            .putBoolean(KEY_EXACT_FIT, settings.exactScreenFit)
            .putBoolean(KEY_AUTO_ENABLED, settings.autoChangeEnabled)
            .putInt(KEY_AUTO_INTERVAL, settings.autoChangeIntervalHours)
            .putString(KEY_AUTO_MODE, settings.autoChangeMode.name)
            .putString(KEY_AUTO_TARGET, settings.autoChangeTarget.name)
            .putString(KEY_AUTO_STYLE, settings.autoChangeStyle.name)
            .putString(KEY_AUTO_HINT, settings.autoChangeThemeHint.trim())
            .putBoolean(KEY_AUTO_WIFI_ONLY, settings.autoChangeWifiOnly)
            .apply()
    }

    companion object {
        private const val KEY_API_KEY = "api_key"
        private const val KEY_TEXT_MODEL = "text_model"
        private const val KEY_IMAGE_MODEL = "image_model"
        private const val KEY_CLOCK_SAFE = "clock_safe"
        private const val KEY_ENHANCE_PROMPT = "enhance_prompt"
        private const val KEY_EXACT_FIT = "exact_fit"
        private const val KEY_AUTO_ENABLED = "auto_enabled"
        private const val KEY_AUTO_INTERVAL = "auto_interval"
        private const val KEY_AUTO_MODE = "auto_mode"
        private const val KEY_AUTO_TARGET = "auto_target"
        private const val KEY_AUTO_STYLE = "auto_style"
        private const val KEY_AUTO_HINT = "auto_hint"
        private const val KEY_AUTO_WIFI_ONLY = "auto_wifi_only"
    }
}
