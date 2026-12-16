package com.aurawall.ai.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aurawall.ai.data.AppSettings
import com.aurawall.ai.data.AutoChangeMode
import com.aurawall.ai.data.ImageProvider
import com.aurawall.ai.data.PreferencesManager
import com.aurawall.ai.data.ReferenceMode
import com.aurawall.ai.data.WallpaperRepository
import com.aurawall.ai.network.CloudflareAiClient
import com.aurawall.ai.network.GeminiApiClient
import com.aurawall.ai.util.ScreenUtils
import com.aurawall.ai.util.WallpaperApplier
import java.util.concurrent.TimeUnit

class AutoWallpaperWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesManager(applicationContext)
        val settings = prefs.load()
        if (!settings.autoChangeEnabled) return Result.success()

        val repo = WallpaperRepository(applicationContext)

        return try {
            when (settings.autoChangeMode) {
                AutoChangeMode.ROTATE_FAVORITES -> {
                    val all = repo.loadAll()
                    val pool = all.filter { it.isFavorite }.ifEmpty { all }
                    if (pool.isEmpty()) return Result.success()
                    val chosen = pool.random()
                    WallpaperApplier.applyFromFile(
                        context = applicationContext,
                        filePath = chosen.filePath,
                        target = settings.autoChangeTarget,
                        exactFit = settings.exactScreenFit
                    ).getOrThrow()
                    Result.success()
                }

                AutoChangeMode.AI_GENERATE -> {
                    if (!settings.isImageEngineConfigured) return Result.failure()
                    val geminiApi = GeminiApiClient()
                    val cfApi = CloudflareAiClient()
                    val screen = ScreenUtils.getScreenInfo(applicationContext)

                    val isSquareFlux = settings.imageProvider == ImageProvider.CLOUDFLARE_FREE &&
                        settings.cloudflareModel.contains("flux-1-schnell", ignoreCase = true)

                    val prompt = if (settings.apiKey.isNotBlank()) {
                        geminiApi.craftWallpaperPrompt(
                            apiKey = settings.apiKey,
                            textModel = settings.textModel,
                            userPrompt = settings.autoChangeThemeHint,
                            isRandomMode = true,
                            style = settings.autoChangeStyle,
                            screenInfo = screen,
                            clockSafe = settings.clockSafeDefault,
                            referenceImage = null,
                            referenceMode = ReferenceMode.STYLE_INSPIRE,
                            optimizeForSquareCrop = isSquareFlux
                        )
                    } else {
                        val hintPart = settings.autoChangeThemeHint.ifBlank { "stunning atmospheric artistic scene" }
                        "$hintPart, ${settings.autoChangeStyle.promptDirective}, centered focal subject, clean uncluttered upper sky for clock, ultra detailed mobile wallpaper, no text, no watermark"
                    }

                    val rawBitmap = when (settings.imageProvider) {
                        ImageProvider.CLOUDFLARE_FREE -> cfApi.generateWallpaperImage(
                            accountId = settings.cloudflareAccountId,
                            apiToken = settings.cloudflareApiToken,
                            modelId = settings.cloudflareModel,
                            prompt = prompt,
                            steps = settings.cloudflareSteps
                        )

                        ImageProvider.GEMINI_PAID -> geminiApi.generateWallpaperImage(
                            apiKey = settings.apiKey,
                            imageModel = settings.imageModel,
                            prompt = prompt,
                            screenInfo = screen,
                            referenceImage = null,
                            referenceMode = ReferenceMode.STYLE_INSPIRE
                        )
                    }

                    val fitted = ScreenUtils.fitBitmapToScreen(rawBitmap, screen.widthPx, screen.heightPx)
                    if (fitted !== rawBitmap) rawBitmap.recycle()

                    val saved = repo.saveWallpaper(
                        bitmap = fitted,
                        userPrompt = settings.autoChangeThemeHint.ifBlank {
                            "Otomatik Sürpriz (${settings.autoChangeStyle.label})"
                        },
                        enhancedPrompt = prompt,
                        styleName = settings.autoChangeStyle.label
                    )
                    WallpaperApplier.applyBitmap(
                        context = applicationContext,
                        bitmap = fitted,
                        target = settings.autoChangeTarget,
                        exactFit = settings.exactScreenFit
                    )
                    fitted.recycle()
                    if (saved.id.isNotBlank()) Result.success() else Result.retry()
                }
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "aurawall_auto_wallpaper_work"

        fun syncSchedule(context: Context, settings: AppSettings) {
            val wm = WorkManager.getInstance(context)
            if (!settings.autoChangeEnabled) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }

            val constraints = if (settings.autoChangeMode == AutoChangeMode.AI_GENERATE) {
                Constraints.Builder()
                    .setRequiredNetworkType(
                        if (settings.autoChangeWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                    )
                    .setRequiresBatteryNotLow(true)
                    .build()
            } else {
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build()
            }

            val interval = settings.autoChangeIntervalHours.coerceAtLeast(1).toLong()
            val request = PeriodicWorkRequestBuilder<AutoWallpaperWorker>(interval, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
