package com.aurawall.ai.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.aurawall.ai.data.ReferenceMode
import com.aurawall.ai.data.ScreenInfo
import com.aurawall.ai.data.WallpaperStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ModelInfo(
    val id: String,
    val displayName: String,
    val methods: List<String>
)

class GeminiApiException(message: String) : Exception(message)

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val baseUrl = "https://generativelanguage.googleapis.com/v1beta"

    suspend fun listAvailableModels(apiKey: String): List<ModelInfo> = withContext(Dispatchers.IO) {
        requireKey(apiKey)
        val request = Request.Builder()
            .url("$baseUrl/models?pageSize=100&key=${apiKey.trim()}")
            .get()
            .build()

        val bodyText = executeAndValidate(request)
        val json = JSONObject(bodyText)
        val arr = json.optJSONArray("models") ?: JSONArray()
        val list = mutableListOf<ModelInfo>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val fullName = item.optString("name", "")
            val id = fullName.removePrefix("models/")
            val displayName = item.optString("displayName", id)
            val methodsArr = item.optJSONArray("supportedGenerationMethods") ?: JSONArray()
            val methods = (0 until methodsArr.length()).map { methodsArr.getString(it) }
            if (id.contains("gemini", ignoreCase = true) || id.contains("imagen", ignoreCase = true)) {
                list.add(ModelInfo(id = id, displayName = displayName, methods = methods))
            }
        }
        list.sortedBy { it.id }
    }

    suspend fun testConnection(apiKey: String, textModel: String): String = withContext(Dispatchers.IO) {
        requireKey(apiKey)
        val url = "$baseUrl/models/${textModel.trim()}:generateContent?key=${apiKey.trim()}"
        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", "Sadece 'OK' yaz.")))
            }))
        }
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        executeAndValidate(req)
        "Gemini bağlantısı başarılı! ($textModel hazır)"
    }

    /**
     * Generates a rich, wallpaper-optimized English prompt using Gemini Text/Vision Model.
     * When optimizeForSquareCrop is true (e.g., Flux 1 Schnell 1:1 output), keeps the hero
     * subject tightly framed in the central vertical third so tall phone CenterCrop keeps everything intact.
     */
    suspend fun craftWallpaperPrompt(
        apiKey: String,
        textModel: String,
        userPrompt: String,
        isRandomMode: Boolean,
        style: WallpaperStyle,
        screenInfo: ScreenInfo,
        clockSafe: Boolean,
        referenceImage: Pair<String, String>?,
        referenceMode: ReferenceMode,
        optimizeForSquareCrop: Boolean
    ): String = withContext(Dispatchers.IO) {
        requireKey(apiKey)

        val clockRule = if (clockSafe) {
            "Keep the upper 30% of the composition clean, calm, and uncluttered with gentle negative space so the smartphone lockscreen clock and widgets remain effortlessly legible."
        } else {
            "Use the entire canvas dynamically with balanced focal weight."
        }

        val framingRule = if (optimizeForSquareCrop) {
            "CRITICAL FRAMING: Keep the main focal subject strictly centered inside the middle 45% vertical strip of the frame with generous atmospheric background extending seamlessly to the left and right edges so tall smartphone center-cropping never cuts off the subject."
        } else {
            "Compose specifically for a tall vertical phone display (${screenInfo.widthPx}x${screenInfo.heightPx}, ratio ${screenInfo.readableRatio})."
        }

        val refDirective = when {
            referenceImage == null -> ""
            referenceMode == ReferenceMode.STYLE_INSPIRE ->
                "Analyze the attached reference image's color palette, lighting mood, and artistic atmosphere, and weave those exact aesthetic qualities into a brand-new original composition."
            else ->
                "Study the attached reference image carefully and describe its core subject, key visual elements, colors, and spatial layout reimagined in the requested style as an ultra-crisp smartphone wallpaper."
        }

        val instruction = buildString {
            appendLine("You are an elite smartphone wallpaper art director.")
            appendLine(framingRule)
            appendLine("Style direction: ${style.promptDirective}.")
            appendLine(clockRule)
            if (refDirective.isNotBlank()) appendLine(refDirective)
            if (isRandomMode) {
                val hint = if (userPrompt.isNotBlank()) {
                    "Incorporate this subtle theme hint: \"$userPrompt\"."
                } else {
                    "Invent a completely original, jaw-dropping, non-cliche visual concept."
                }
                appendLine(hint)
            } else {
                appendLine("Transform the user's idea into a vivid, rich image generation prompt: \"$userPrompt\".")
            }
            appendLine("Strict rules:")
            appendLine("- Output ONLY the final English image generation prompt (1 single cohesive paragraph, 50-85 words).")
            appendLine("- No markdown, no quotes, no preamble, no explanations.")
            appendLine("- Explicitly forbid watermarks, text, UI elements, logos, or borders inside the artwork.")
        }

        val parts = JSONArray()
        parts.put(JSONObject().put("text", instruction))
        if (referenceImage != null) {
            parts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().apply {
                        put("mimeType", referenceImage.first)
                        put("data", referenceImage.second)
                    }
                )
            )
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            put("generationConfig", JSONObject().apply {
                put("temperature", if (isRandomMode) 1.05 else 0.75)
                put("maxOutputTokens", 220)
            })
        }

        val url = "$baseUrl/models/${textModel.trim()}:generateContent?key=${apiKey.trim()}"
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val responseStr = executeAndValidate(request)
        val text = extractTextFromGenerateContent(responseStr)
        text.trim().removeSurrounding("\"").ifBlank {
            throw GeminiApiException("Prompt oluşturulamadı, tekrar dene.")
        }
    }

    suspend fun generateWallpaperImage(
        apiKey: String,
        imageModel: String,
        prompt: String,
        screenInfo: ScreenInfo,
        referenceImage: Pair<String, String>?,
        referenceMode: ReferenceMode
    ): Bitmap = withContext(Dispatchers.IO) {
        requireKey(apiKey)
        val cleanModel = imageModel.trim()

        val rawBytes = if (cleanModel.startsWith("imagen", ignoreCase = true)) {
            generateWithImagenPredict(apiKey, cleanModel, prompt, screenInfo.apiAspectRatio)
        } else {
            generateWithGeminiMultimodal(
                apiKey = apiKey,
                model = cleanModel,
                prompt = prompt,
                aspectRatio = screenInfo.apiAspectRatio,
                referenceImage = if (referenceMode == ReferenceMode.REIMAGINE) referenceImage else null
            )
        }

        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: throw GeminiApiException("Üretilen görsel çözümlenemedi.")
    }

    private fun generateWithImagenPredict(
        apiKey: String,
        model: String,
        prompt: String,
        aspectRatio: String
    ): ByteArray {
        val url = "$baseUrl/models/$model:predict?key=${apiKey.trim()}"
        val payload = JSONObject().apply {
            put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
            put("parameters", JSONObject().apply {
                put("sampleCount", 1)
                put("aspectRatio", aspectRatio)
                put("outputOptions", JSONObject().put("mimeType", "image/png"))
            })
        }

        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val body = executeAndValidate(req)
        val json = JSONObject(body)
        val predictions = json.optJSONArray("predictions")
        if (predictions == null || predictions.length() == 0) {
            throw GeminiApiException("Görsel üretilemedi (güvenlik filtresi veya boş yanıt). Farklı bir tarif dene.")
        }
        val b64 = predictions.getJSONObject(0).optString("bytesBase64Encoded", "")
        if (b64.isBlank()) {
            throw GeminiApiException("API yanıtında görsel verisi bulunamadı.")
        }
        return Base64.decode(b64, Base64.DEFAULT)
    }

    private fun generateWithGeminiMultimodal(
        apiKey: String,
        model: String,
        prompt: String,
        aspectRatio: String,
        referenceImage: Pair<String, String>?
    ): ByteArray {
        val fullPrompt = "Generate a stunning vertical $aspectRatio mobile wallpaper image with no text, no watermark, edge-to-edge artwork: $prompt"

        fun buildPayload(includeImageConfig: Boolean): JSONObject {
            val parts = JSONArray()
            parts.put(JSONObject().put("text", fullPrompt))
            if (referenceImage != null) {
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", referenceImage.first)
                            put("data", referenceImage.second)
                        }
                    )
                )
            }
            val genConfig = JSONObject().apply {
                put("responseModalities", JSONArray().put("TEXT").put("IMAGE"))
                if (includeImageConfig) {
                    put("imageConfig", JSONObject().put("aspectRatio", aspectRatio))
                }
            }
            return JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                put("generationConfig", genConfig)
            }
        }

        val url = "$baseUrl/models/$model:generateContent?key=${apiKey.trim()}"

        val responseBody = try {
            val req = Request.Builder()
                .url(url)
                .post(buildPayload(includeImageConfig = true).toString().toRequestBody(jsonMediaType))
                .build()
            executeAndValidate(req)
        } catch (e: GeminiApiException) {
            val msg = e.message.orEmpty()
            if (msg.contains("imageConfig", ignoreCase = true) || msg.contains("Unknown name", ignoreCase = true)) {
                val fallbackReq = Request.Builder()
                    .url(url)
                    .post(buildPayload(includeImageConfig = false).toString().toRequestBody(jsonMediaType))
                    .build()
                executeAndValidate(fallbackReq)
            } else {
                throw e
            }
        }

        val b64 = extractImageBase64FromGenerateContent(responseBody)
            ?: throw GeminiApiException(
                "Model görsel yerine sadece metin döndürdü veya güvenlik filtresine takıldı. Ayarlardan görsel modelini kontrol et ya da tarifi değiştir."
            )
        return Base64.decode(b64, Base64.DEFAULT)
    }

    private fun extractTextFromGenerateContent(responseBody: String): String {
        val json = JSONObject(responseBody)
        val candidates = json.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val text = parts.getJSONObject(i).optString("text", "")
            if (text.isNotBlank()) sb.append(text)
        }
        return sb.toString()
    }

    private fun extractImageBase64FromGenerateContent(responseBody: String): String? {
        val json = JSONObject(responseBody)
        val candidates = json.optJSONArray("candidates") ?: return null
        for (c in 0 until candidates.length()) {
            val parts = candidates.getJSONObject(c)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: continue
            for (p in 0 until parts.length()) {
                val part = parts.getJSONObject(p)
                val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                val data = inline?.optString("data", "")
                if (!data.isNullOrBlank()) return data
            }
        }
        return null
    }

    private fun executeAndValidate(request: Request): String {
        val response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw GeminiApiException("İnternet bağlantısı kurulamadı: ${e.localizedMessage ?: "Ağ hatası"}")
        }

        response.use { res ->
            val body = res.body?.string().orEmpty()
            if (res.isSuccessful) return body

            val apiErrorMessage = runCatching {
                JSONObject(body).optJSONObject("error")?.optString("message", "")
            }.getOrNull().orEmpty()

            val friendly = when (res.code) {
                400 -> "Geçersiz istek (400): ${apiErrorMessage.ifBlank { "API anahtarını veya model adını kontrol et." }}"
                401, 403 -> "Yetki hatası (${res.code}): API anahtarı geçersiz veya bu modele erişim izni yok. $apiErrorMessage"
                404 -> "Model bulunamadı (404): Ayarlar > 'Modelleri Tara' ile güncel model adını seçebilirsin. ($apiErrorMessage)"
                429 -> "Kota limiti aşıldı (429): Ücretsiz kullanım kotan doldu veya bu görsel modeli için Google AI Studio'da faturalandırma gerekiyor. ($apiErrorMessage)"
                in 500..599 -> "Google sunucuları geçici olarak yoğun (${res.code}). Birkaç saniye sonra tekrar dene."
                else -> "API Hatası (${res.code}): ${apiErrorMessage.ifBlank { body.take(180) }}"
            }
            throw GeminiApiException(friendly)
        }
    }

    private fun requireKey(apiKey: String) {
        if (apiKey.isBlank()) {
            throw GeminiApiException("Önce Ayarlar sekmesinden Google AI Studio API anahtarını girmelisin.")
        }
    }
}
