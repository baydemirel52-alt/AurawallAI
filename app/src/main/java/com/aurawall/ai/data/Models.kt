package com.aurawall.ai.data

import java.util.UUID

enum class ImageProvider(val label: String, val badge: String) {
    CLOUDFLARE_FREE("Cloudflare AI (Ücretsiz)", "CF Flux"),
    GEMINI_PAID("Gemini / Imagen (Faturalı)", "Gemini")
}

data class CloudflareModelPreset(
    val id: String,
    val label: String,
    val note: String
)

object CloudflarePresets {
    const val FLUX_SCHNELL = "@cf/black-forest-labs/flux-1-schnell"
    const val SDXL_LIGHTNING = "@cf/bytedance/stable-diffusion-xl-lightning"
    const val SDXL_BASE = "@cf/stabilityai/stable-diffusion-xl-base-1.0"

    val list = listOf(
        CloudflareModelPreset(
            id = FLUX_SCHNELL,
            label = "Flux 1 Schnell (Önerilen)",
            note = "En keskin kalite ve ışık; kare üretir, uygulama merkezden ekrana oturtur"
        ),
        CloudflareModelPreset(
            id = SDXL_LIGHTNING,
            label = "SDXL Lightning (9:16 Dikey)",
            note = "Doğrudan dikey 9:16 üretir, çok hızlıdır"
        ),
        CloudflareModelPreset(
            id = SDXL_BASE,
            label = "SDXL Base (9:16 Detaylı)",
            note = "Doğrudan dikey 9:16 üretir, biraz daha yavaştır"
        )
    )
}

enum class WallpaperStyle(
    val label: String,
    val promptDirective: String
) {
    AUTO("Otomatik", "visually striking modern high-resolution digital wallpaper art"),
    AMOLED("AMOLED Siyah", "pure true OLED black background (#000000) covering at least 55% of the frame, vibrant glowing minimalist subject with crisp contrast, battery-friendly AMOLED aesthetic"),
    CINEMATIC("Sinematik", "photorealistic cinematic film still, dramatic moody lighting, rich atmosphere, shot on 35mm lens, ultra-detailed 8K texture"),
    MINIMAL("Minimalist", "ultra-clean minimalist composition, refined geometry, subtle gradients, calm balanced negative space, Scandinavian design sensibility"),
    CYBERPUNK("Siberpunk", "futuristic rain-soaked cyberpunk neon aesthetic, cyan and magenta reflections, atmospheric fog, blade-runner mood, razor-sharp detail"),
    NATURE("Doğa", "breathtaking landscape photography, golden hour natural lighting, crisp foliage and atmospheric depth, National Geographic quality"),
    SPACE("Uzay", "deep space cosmic nebula, crisp starfields, planetary horizon glow, awe-inspiring astronomical scale, deep blacks and luminous dust"),
    ABSTRACT_3D("Soyut 3D", "sleek 3D abstract glassmorphism and liquid metal sculptures, ray-traced studio lighting, smooth organic curves, Octane render aesthetic"),
    ANIME("Anime", "high-budget Japanese anime background art, Makoto Shinkai inspired sky and lighting, rich painterly clouds, emotional atmosphere"),
    RETRO("Retro / Synth", "nostalgic 80s synthwave vaporwave aesthetic, subtle analog film grain, sunset horizon, warm retro color grading")
}

enum class WallpaperTarget(val label: String) {
    HOME("Ana Ekran"),
    LOCK("Kilit Ekranı"),
    BOTH("Ana + Kilit Ekranı")
}

enum class ReferenceMode(val label: String, val description: String) {
    STYLE_INSPIRE("Tarz & Renk İlhamı", "Fotoğrafın renk paletini ve ruhunu alıp sıfırdan yeni duvar kağıdı üretir"),
    REIMAGINE("Sahneyi Yorumla", "Fotoğrafın ana konusunu ve yapısını seçtiğin tarzda yeniden yorumlar")
}

enum class AutoChangeMode(val label: String) {
    AI_GENERATE("AI ile Yeni Üret"),
    ROTATE_FAVORITES("Favorilerden Döndür (Ücretsiz)")
}

data class ScreenInfo(
    val widthPx: Int,
    val heightPx: Int,
    val apiAspectRatio: String,
    val readableRatio: String
)

data class WallpaperItem(
    val id: String = UUID.randomUUID().toString(),
    val userPrompt: String,
    val enhancedPrompt: String,
    val styleName: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val widthPx: Int = 0,
    val heightPx: Int = 0
)

data class AppSettings(
    val imageProvider: ImageProvider = ImageProvider.CLOUDFLARE_FREE,
    val apiKey: String = "",
    val textModel: String = DEFAULT_TEXT_MODEL,
    val imageModel: String = DEFAULT_GEMINI_IMAGE_MODEL,
    val cloudflareAccountId: String = "",
    val cloudflareApiToken: String = "",
    val cloudflareModel: String = CloudflarePresets.FLUX_SCHNELL,
    val cloudflareSteps: Int = 6,
    val clockSafeDefault: Boolean = true,
    val enhancePromptEnabled: Boolean = true,
    val exactScreenFit: Boolean = true,
    val autoChangeEnabled: Boolean = false,
    val autoChangeIntervalHours: Int = 24,
    val autoChangeMode: AutoChangeMode = AutoChangeMode.AI_GENERATE,
    val autoChangeTarget: WallpaperTarget = WallpaperTarget.LOCK,
    val autoChangeStyle: WallpaperStyle = WallpaperStyle.AMOLED,
    val autoChangeThemeHint: String = "",
    val autoChangeWifiOnly: Boolean = true
) {
    val isImageEngineConfigured: Boolean
        get() = when (imageProvider) {
            ImageProvider.CLOUDFLARE_FREE ->
                cloudflareAccountId.isNotBlank() && cloudflareApiToken.isNotBlank()
            ImageProvider.GEMINI_PAID ->
                apiKey.isNotBlank()
        }

    companion object {
        const val DEFAULT_TEXT_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_GEMINI_IMAGE_MODEL = "gemini-3.1-flash-image"
    }
}
