package com.aurawall.ai.data

import android.content.Context

class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("aurawall_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val providerName = prefs.getString(KEY_IMAGE_PROVIDER, ImageProvider.CLOUDFLARE_FREE.name)
        val modeName = prefs.getString(KEY_AUTO_MODE, AutoChangeMode.AI_GENERATE.name)
        val targetName = prefs.getString(KEY_AUTO_TARGET, WallpaperTarget.LOCK.name)
        val styleName = prefs.getString(KEY_AUTO_STYLE, WallpaperStyle.AMOLED.name)

        val savedTextModel = prefs.getString(KEY_TEXT_MODEL, AppSettings.DEFAULT_TEXT_MODEL)
            ?.takeIf { it.isNotBlank() && it != "gemini-2.5-flash" }
            ?: AppSettings.DEFAULT_TEXT_MODEL

        return AppSettings(
            imageProvider = runCatching { ImageProvider.valueOf(providerName ?: "") }
                .getOrDefault(ImageProvider.CLOUDFLARE_FREE),
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            textModel = savedTextModel,
            imageModel = prefs.getString(KEY_IMAGE_MODEL, AppSettings.DEFAULT_GEMINI_IMAGE_MODEL)
                ?: AppSettings.DEFAULT_GEMINI_IMAGE_MODEL,
            cloudflareAccountId = prefs.getString(KEY_CF_ACCOUNT_ID, "") ?: "",
            cloudflareApiToken = prefs.getString(KEY_CF_API_TOKEN, "") ?: "",
            cloudflareModel = prefs.getString(KEY_CF_MODEL, CloudflarePresets.FLUX_SCHNELL)
                ?: CloudflarePresets.FLUX_SCHNELL,
            cloudflareSteps = prefs.getInt(KEY_CF_STEPS, 6).coerceIn(4, 8),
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
            .putString(KEY_IMAGE_PROVIDER, settings.imageProvider.name)
            .putString(KEY_API_KEY, settings.apiKey.trim())
            .putString(KEY_TEXT_MODEL, settings.textModel.trim().ifBlank { AppSettings.DEFAULT_TEXT_MODEL })
            .putString(KEY_IMAGE_MODEL, settings.imageModel.trim().ifBlank { AppSettings.DEFAULT_GEMINI_IMAGE_MODEL })
            .putString(KEY_CF_ACCOUNT_ID, settings.cloudflareAccountId.trim())
            .putString(KEY_CF_API_TOKEN, settings.cloudflareApiToken.trim())
            .putString(KEY_CF_MODEL, settings.cloudflareModel.trim().ifBlank { CloudflarePresets.FLUX_SCHNELL })
            .putInt(KEY_CF_STEPS, settings.cloudflareSteps.coerceIn(4, 8))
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
        private const val KEY_IMAGE_PROVIDER = "image_provider"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_TEXT_MODEL = "text_model"
        private const val KEY_IMAGE_MODEL = "image_model"
        private const val KEY_CF_ACCOUNT_ID = "cf_account_id"
        private const val KEY_CF_API_TOKEN = "cf_api_token"
        private const val KEY_CF_MODEL = "cf_model"
        private const val KEY_CF_STEPS = "cf_steps"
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
