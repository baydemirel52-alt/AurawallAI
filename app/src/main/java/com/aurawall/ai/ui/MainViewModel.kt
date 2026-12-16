package com.aurawall.ai.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aurawall.ai.data.AppSettings
import com.aurawall.ai.data.ImageProvider
import com.aurawall.ai.data.PreferencesManager
import com.aurawall.ai.data.ReferenceMode
import com.aurawall.ai.data.ScreenInfo
import com.aurawall.ai.data.WallpaperItem
import com.aurawall.ai.data.WallpaperRepository
import com.aurawall.ai.data.WallpaperStyle
import com.aurawall.ai.data.WallpaperTarget
import com.aurawall.ai.network.CloudflareAiClient
import com.aurawall.ai.network.GeminiApiClient
import com.aurawall.ai.network.ModelInfo
import com.aurawall.ai.util.ScreenUtils
import com.aurawall.ai.util.WallpaperApplier
import com.aurawall.ai.worker.AutoWallpaperWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val screenInfo: ScreenInfo,
    val settings: AppSettings,
    val promptText: String = "",
    val selectedStyle: WallpaperStyle = WallpaperStyle.AMOLED,
    val clockSafe: Boolean = true,
    val referenceImageUri: Uri? = null,
    val referenceMode: ReferenceMode = ReferenceMode.STYLE_INSPIRE,
    val isGenerating: Boolean = false,
    val generationStage: String = "",
    val currentWallpaper: WallpaperItem? = null,
    val previewWallpaper: WallpaperItem? = null,
    val history: List<WallpaperItem> = emptyList(),
    val showFavoritesOnly: Boolean = false,
    val availableModels: List<ModelInfo> = emptyList(),
    val isCheckingApi: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)
    private val repository = WallpaperRepository(application)
    private val geminiClient = GeminiApiClient()
    private val cloudflareClient = CloudflareAiClient()

    private val initialSettings = prefs.load()
    private val _uiState = MutableStateFlow(
        MainUiState(
            screenInfo = ScreenUtils.getScreenInfo(application),
            settings = initialSettings,
            clockSafe = initialSettings.clockSafeDefault
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.loadAll()
            _uiState.update {
                it.copy(
                    history = saved,
                    currentWallpaper = saved.firstOrNull()
                )
            }
        }
    }

    fun updatePrompt(text: String) {
        _uiState.update { it.copy(promptText = text) }
    }

    fun selectStyle(style: WallpaperStyle) {
        _uiState.update { it.copy(selectedStyle = style) }
    }

    fun toggleClockSafe(enabled: Boolean) {
        _uiState.update { it.copy(clockSafe = enabled) }
    }

    fun setReferenceImage(uri: Uri?) {
        _uiState.update { it.copy(referenceImageUri = uri) }
    }

    fun setReferenceMode(mode: ReferenceMode) {
        _uiState.update { it.copy(referenceMode = mode) }
    }

    fun toggleFavoritesFilter(onlyFavorites: Boolean) {
        _uiState.update { it.copy(showFavoritesOnly = onlyFavorites) }
    }

    fun openPreview(item: WallpaperItem) {
        _uiState.update { it.copy(previewWallpaper = item) }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewWallpaper = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun reusePrompt(item: WallpaperItem) {
        val matchedStyle = WallpaperStyle.entries.find { it.label == item.styleName } ?: WallpaperStyle.AUTO
        _uiState.update {
            it.copy(
                promptText = item.userPrompt,
                selectedStyle = matchedStyle,
                statusMessage = "Tarif Üret ekranına kopyalandı."
            )
        }
    }

    fun generateWallpaper(isRandom: Boolean) {
        val state = _uiState.value
        if (state.isGenerating) return

        if (!state.settings.isImageEngineConfigured) {
            val missingMsg = when (state.settings.imageProvider) {
                ImageProvider.CLOUDFLARE_FREE ->
                    "Önce Ayarlar sekmesinden Cloudflare Account ID ve Workers AI API Token bilgilerini ekle."
                ImageProvider.GEMINI_PAID ->
                    "Önce Ayarlar sekmesinden Google AI Studio API anahtarını ekle."
            }
            _uiState.update { it.copy(errorMessage = missingMsg) }
            return
        }

        if (!isRandom && state.promptText.isBlank() && state.referenceImageUri == null) {
            _uiState.update {
                it.copy(errorMessage = "Bir duvar kağıdı tarifi yaz, fotoğraf seç ya da 'Şaşırt Beni' butonuna bas.")
            }
            return
        }

        if (state.referenceImageUri != null && state.settings.apiKey.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Referans fotoğraf analizi için Ayarlar'da ücretsiz Gemini API anahtarı ekli olmalı.")
            }
            return
        }

        viewModelScope.launch {
            val isSquareFlux = state.settings.imageProvider == ImageProvider.CLOUDFLARE_FREE &&
                state.settings.cloudflareModel.contains("flux-1-schnell", ignoreCase = true)

            _uiState.update {
                it.copy(
                    isGenerating = true,
                    generationStage = if (isRandom) {
                        "Gemini benzersiz bir konsept düşünüyor..."
                    } else {
                        "Tarif ekranına göre optimize ediliyor..."
                    },
                    errorMessage = null,
                    statusMessage = null
                )
            }

            try {
                val appCtx = getApplication<Application>()
                val refData = state.referenceImageUri?.let { uri ->
                    withContext(Dispatchers.IO) {
                        ScreenUtils.uriToCompressedBase64(appCtx, uri)
                    }
                }

                val canUseGeminiBrain = state.settings.apiKey.isNotBlank()
                val shouldUseGeminiBrain = canUseGeminiBrain &&
                    (isRandom || state.settings.enhancePromptEnabled || refData != null)

                val finalPrompt = if (shouldUseGeminiBrain) {
                    geminiClient.craftWallpaperPrompt(
                        apiKey = state.settings.apiKey,
                        textModel = state.settings.textModel,
                        userPrompt = state.promptText.trim(),
                        isRandomMode = isRandom,
                        style = state.selectedStyle,
                        screenInfo = state.screenInfo,
                        clockSafe = state.clockSafe,
                        referenceImage = refData,
                        referenceMode = state.referenceMode,
                        optimizeForSquareCrop = isSquareFlux
                    )
                } else {
                    buildLocalFallbackPrompt(
                        userPrompt = state.promptText.trim(),
                        isRandom = isRandom,
                        style = state.selectedStyle,
                        clockSafe = state.clockSafe,
                        centeredForSquare = isSquareFlux
                    )
                }

                val engineLabel = when (state.settings.imageProvider) {
                    ImageProvider.CLOUDFLARE_FREE -> "Cloudflare Flux çiziyor"
                    ImageProvider.GEMINI_PAID -> "Gemini görseli çiziyor"
                }

                _uiState.update {
                    it.copy(generationStage = "$engineLabel (${state.screenInfo.widthPx}×${state.screenInfo.heightPx})...")
                }

                val rawBitmap = when (state.settings.imageProvider) {
                    ImageProvider.CLOUDFLARE_FREE -> cloudflareClient.generateWallpaperImage(
                        accountId = state.settings.cloudflareAccountId,
                        apiToken = state.settings.cloudflareApiToken,
                        modelId = state.settings.cloudflareModel,
                        prompt = finalPrompt,
                        steps = state.settings.cloudflareSteps
                    )

                    ImageProvider.GEMINI_PAID -> geminiClient.generateWallpaperImage(
                        apiKey = state.settings.apiKey,
                        imageModel = state.settings.imageModel,
                        prompt = finalPrompt,
                        screenInfo = state.screenInfo,
                        referenceImage = refData,
                        referenceMode = state.referenceMode
                    )
                }

                _uiState.update {
                    it.copy(generationStage = "Ekran boyutuna kusursuz oturtuluyor...")
                }

                val fittedBitmap = withContext(Dispatchers.Default) {
                    ScreenUtils.fitBitmapToScreen(
                        rawBitmap,
                        state.screenInfo.widthPx,
                        state.screenInfo.heightPx
                    )
                }
                if (fittedBitmap !== rawBitmap) rawBitmap.recycle()

                val displayUserPrompt = when {
                    isRandom && state.promptText.isBlank() -> "Sürpriz • ${state.selectedStyle.label}"
                    isRandom -> "Sürpriz (${state.promptText.trim()})"
                    state.promptText.isBlank() -> "Referans Görsel • ${state.selectedStyle.label}"
                    else -> state.promptText.trim()
                }

                val savedItem = repository.saveWallpaper(
                    bitmap = fittedBitmap,
                    userPrompt = displayUserPrompt,
                    enhancedPrompt = finalPrompt,
                    styleName = state.selectedStyle.label
                )
                fittedBitmap.recycle()

                val updatedList = repository.loadAll()
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        generationStage = "",
                        currentWallpaper = savedItem,
                        previewWallpaper = savedItem,
                        history = updatedList,
                        statusMessage = "Duvar kağıdı hazır! Önizleyip tek tuşla uygulayabilirsin."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        generationStage = "",
                        errorMessage = e.message ?: "Beklenmeyen bir hata oluştu."
                    )
                }
            }
        }
    }

    private fun buildLocalFallbackPrompt(
        userPrompt: String,
        isRandom: Boolean,
        style: WallpaperStyle,
        clockSafe: Boolean,
        centeredForSquare: Boolean
    ): String {
        val randomSeeds = listOf(
            "solitary glowing lighthouse on a dramatic obsidian cliff under an aurora borealis night sky",
            "bioluminescent deep forest river winding through misty mossy stones at twilight",
            "floating crystalline monolith suspended above calm reflective black water under a crescent moon",
            "lone motorcyclist silhouette overlooking neon rain-soaked metropolis skyline at midnight",
            "ethereal cosmic eclipse with golden corona dust swirling over deep indigo space"
        )
        val core = if (isRandom && userPrompt.isBlank()) randomSeeds.random() else userPrompt
        val clockPart = if (clockSafe) "clean calm uncluttered dark upper sky for clock legibility, " else ""
        val centerPart = if (centeredForSquare) "main focal subject tightly centered vertically, " else ""
        return "$core, ${style.promptDirective}, $centerPart${clockPart}ultra detailed mobile wallpaper, no text, no watermark"
    }

    fun applyWallpaper(item: WallpaperItem, target: WallpaperTarget) {
        viewModelScope.launch {
            val res = WallpaperApplier.applyFromFile(
                context = getApplication(),
                filePath = item.filePath,
                target = target,
                exactFit = _uiState.value.settings.exactScreenFit
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(statusMessage = "${target.label} başarıyla güncellendi!")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = "Uygulanamadı: ${err.localizedMessage}")
                }
            }
        }
    }

    fun exportToGallery(item: WallpaperItem) {
        viewModelScope.launch {
            val res = WallpaperApplier.exportToGallery(getApplication(), item.filePath)
            res.onSuccess { path ->
                _uiState.update {
                    it.copy(statusMessage = "Galeriye kaydedildi ($path)")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = "Galeriye kaydedilemedi: ${err.localizedMessage}")
                }
            }
        }
    }

    fun toggleFavorite(item: WallpaperItem) {
        viewModelScope.launch {
            val updated = repository.toggleFavorite(item.id)
            val refreshedCurrent = updated.find { it.id == _uiState.value.currentWallpaper?.id }
            val refreshedPreview = updated.find { it.id == _uiState.value.previewWallpaper?.id }
            _uiState.update {
                it.copy(
                    history = updated,
                    currentWallpaper = refreshedCurrent ?: it.currentWallpaper,
                    previewWallpaper = refreshedPreview
                )
            }
        }
    }

    fun deleteWallpaper(item: WallpaperItem) {
        viewModelScope.launch {
            val remaining = repository.deleteWallpaper(item.id)
            _uiState.update { state ->
                state.copy(
                    history = remaining,
                    currentWallpaper = if (state.currentWallpaper?.id == item.id) remaining.firstOrNull() else state.currentWallpaper,
                    previewWallpaper = if (state.previewWallpaper?.id == item.id) null else state.previewWallpaper,
                    statusMessage = "Duvar kağıdı silindi."
                )
            }
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        prefs.save(newSettings)
        AutoWallpaperWorker.syncSchedule(getApplication(), newSettings)
        _uiState.update {
            it.copy(
                settings = newSettings,
                clockSafe = newSettings.clockSafeDefault,
                statusMessage = "Ayarlar kaydedildi."
            )
        }
    }

    fun testGeminiConnection(apiKey: String, textModel: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingApi = true, errorMessage = null, statusMessage = null) }
            try {
                val msg = geminiClient.testConnection(apiKey, textModel)
                _uiState.update { it.copy(isCheckingApi = false, statusMessage = msg) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isCheckingApi = false, errorMessage = e.message) }
            }
        }
    }

    fun testCloudflareConnection(accountId: String, apiToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingApi = true, errorMessage = null, statusMessage = null) }
            try {
                val msg = cloudflareClient.testConnection(accountId, apiToken)
                _uiState.update { it.copy(isCheckingApi = false, statusMessage = msg) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isCheckingApi = false, errorMessage = e.message) }
            }
        }
    }

    fun fetchAvailableModels(apiKey: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingApi = true, errorMessage = null, statusMessage = null) }
            try {
                val models = geminiClient.listAvailableModels(apiKey)
                _uiState.update {
                    it.copy(
                        isCheckingApi = false,
                        availableModels = models,
                        statusMessage = "${models.size} Gemini modeli bulundu. İstediğine dokunup seçebilirsin."
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isCheckingApi = false, errorMessage = e.message) }
            }
        }
    }
}
