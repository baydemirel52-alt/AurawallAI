package com.aurawall.ai.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class CloudflareApiException(message: String) : Exception(message)

class CloudflareAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(accountId: String, apiToken: String): String = withContext(Dispatchers.IO) {
        val cleanAcc = accountId.trim()
        val cleanTok = apiToken.trim()
        requireCredentials(cleanAcc, cleanTok)

        val url = "https://api.cloudflare.com/client/v4/accounts/$cleanAcc/ai/models/search?per_page=1"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $cleanTok")
            .get()
            .build()

        val response = try {
            client.newCall(req).execute()
        } catch (e: IOException) {
            throw CloudflareApiException("Cloudflare sunucusuna bağlanılamadı: ${e.localizedMessage ?: "Ağ hatası"}")
        }

        response.use { res ->
            val body = res.body?.string().orEmpty()
            if (res.isSuccessful) {
                val ok = runCatching { JSONObject(body).optBoolean("success", true) }.getOrDefault(true)
                if (ok) {
                    return@withContext "Cloudflare Workers AI bağlantısı başarılı! Ücretsiz Flux hazır."
                }
            }
            throw CloudflareApiException(formatCloudflareError(res.code, body))
        }
    }

    suspend fun generateWallpaperImage(
        accountId: String,
        apiToken: String,
        modelId: String,
        prompt: String,
        steps: Int = 6
    ): Bitmap = withContext(Dispatchers.IO) {
        val cleanAcc = accountId.trim()
        val cleanTok = apiToken.trim()
        val cleanModel = modelId.trim()
        requireCredentials(cleanAcc, cleanTok)
        if (cleanModel.isBlank()) {
            throw CloudflareApiException("Cloudflare model adı boş olamaz.")
        }

        val isFluxSchnell = cleanModel.contains("flux-1-schnell", ignoreCase = true)
        val isSdxl = cleanModel.contains("stable-diffusion-xl", ignoreCase = true) ||
            cleanModel.contains("dreamshaper", ignoreCase = true)

        val primaryPayload = JSONObject().apply {
            put("prompt", prompt)
            if (isFluxSchnell) {
                put("steps", steps.coerceIn(1, 8))
            } else if (isSdxl) {
                // Native 9:16 portrait safely within 1024px cap
                put("width", 576)
                put("height", 1024)
            }
        }

        val (contentType, rawBytes) = try {
            executeRunRequest(cleanAcc, cleanTok, cleanModel, primaryPayload)
        } catch (e: CloudflareApiException) {
            // Automatic fallback to bare prompt if a custom model rejects extra params
            if (!isFluxSchnell && e.message.orEmpty().contains("(400)")) {
                val barePayload = JSONObject().put("prompt", prompt)
                executeRunRequest(cleanAcc, cleanTok, cleanModel, barePayload)
            } else {
                throw e
            }
        }

        decodeCloudflareImage(contentType, rawBytes)
    }

    private fun executeRunRequest(
        accountId: String,
        apiToken: String,
        modelId: String,
        payload: JSONObject
    ): Pair<String, ByteArray> {
        val url = "https://api.cloudflare.com/client/v4/accounts/$accountId/ai/run/$modelId"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val response = try {
            client.newCall(req).execute()
        } catch (e: IOException) {
            throw CloudflareApiException("Cloudflare ağına ulaşılamadı: ${e.localizedMessage ?: "Ağ hatası"}")
        }

        response.use { res ->
            val bytes = res.body?.bytes() ?: ByteArray(0)
            val contentType = res.header("Content-Type").orEmpty()
            if (!res.isSuccessful) {
                val text = bytes.toString(Charsets.UTF_8)
                throw CloudflareApiException(formatCloudflareError(res.code, text))
            }
            if (bytes.isEmpty()) {
                throw CloudflareApiException("Cloudflare boş görsel yanıtı döndürdü. Tekrar dene.")
            }
            return contentType to bytes
        }
    }

    private fun decodeCloudflareImage(contentType: String, rawBytes: ByteArray): Bitmap {
        val looksLikeJson = contentType.contains("json", ignoreCase = true) ||
            (rawBytes.isNotEmpty() && rawBytes[0].toInt().toChar() == '{')

        if (looksLikeJson) {
            val text = rawBytes.toString(Charsets.UTF_8)
            val json = runCatching { JSONObject(text) }.getOrNull()
                ?: throw CloudflareApiException("Cloudflare yanıtı çözümlenemedi.")

            if (json.has("success") && !json.optBoolean("success", true)) {
                throw CloudflareApiException(formatCloudflareError(400, text))
            }

            val resultObj = json.optJSONObject("result")
            var b64 = resultObj?.optString("image", "").orEmpty()
            if (b64.isBlank()) {
                b64 = json.optString("image", "")
            }
            if (b64.isBlank()) {
                throw CloudflareApiException("Cloudflare yanıtında görsel verisi bulunamadı.")
            }
            val cleanedB64 = b64.substringAfter("base64,", b64).trim()
            val imgBytes = Base64.decode(cleanedB64, Base64.DEFAULT)
            return BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                ?: throw CloudflareApiException("Base64 görsel çözümlenemedi.")
        }

        return BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: throw CloudflareApiException("Cloudflare görseli çözümlenemedi ($contentType).")
    }

    private fun formatCloudflareError(code: Int, body: String): String {
        val cfDetail = runCatching {
            val errors = JSONObject(body).optJSONArray("errors")
            if (errors != null && errors.length() > 0) {
                val first = errors.getJSONObject(0)
                val errCode = first.optInt("code", 0)
                val errMsg = first.optString("message", "")
                if (errCode != 0) "[$errCode] $errMsg" else errMsg
            } else {
                ""
            }
        }.getOrNull().orEmpty()

        return when (code) {
            400 -> "Cloudflare geçersiz istek (400): ${cfDetail.ifBlank { "Account ID veya model adını kontrol et." }}"
            401, 403 -> "Cloudflare yetki hatası ($code): API Token geçersiz veya 'Workers AI: Edit' izni eksik. $cfDetail"
            404 -> "Cloudflare hesap veya model bulunamadı (404): 32 karakterlik Account ID'yi ve model adını kontrol et. $cfDetail"
            429 -> "Günlük ücretsiz Cloudflare Neuron kotası (10.000) doldu (429). Gece TR 03:00'te sıfırlanır. $cfDetail"
            in 500..599 -> "Cloudflare sunucuları geçici olarak yoğun ($code). Biraz sonra tekrar dene."
            else -> "Cloudflare Hatası ($code): ${cfDetail.ifBlank { body.take(180) }}"
        }
    }

    private fun requireCredentials(accountId: String, apiToken: String) {
        if (accountId.isBlank() || apiToken.isBlank()) {
            throw CloudflareApiException(
                "Önce Ayarlar sekmesinden Cloudflare Account ID ve Workers AI API Token bilgilerini gir."
            )
        }
    }
}
