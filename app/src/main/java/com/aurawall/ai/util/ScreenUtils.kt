package com.aurawall.ai.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.DisplayMetrics
import android.view.WindowManager
import com.aurawall.ai.data.ScreenInfo
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ScreenUtils {

    fun getScreenInfo(context: Context): ScreenInfo {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val width: Int
        val height: Int

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            width = bounds.width()
            height = bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            width = metrics.widthPixels
            height = metrics.heightPixels
        }

        val portraitW = minOf(width, height).coerceAtLeast(720)
        val portraitH = maxOf(width, height).coerceAtLeast(1280)

        val ratio = portraitW.toFloat() / portraitH.toFloat()
        val apiRatio = pickClosestApiRatio(ratio)
        val readable = formatReadableRatio(portraitW, portraitH)

        return ScreenInfo(
            widthPx = portraitW,
            heightPx = portraitH,
            apiAspectRatio = apiRatio,
            readableRatio = readable
        )
    }

    private fun pickClosestApiRatio(targetRatio: Float): String {
        val supported = listOf(
            "9:16" to (9f / 16f),
            "2:3" to (2f / 3f),
            "3:4" to (3f / 4f),
            "4:5" to (4f / 5f),
            "1:1" to 1f
        )
        return supported.minByOrNull { abs(it.second - targetRatio) }?.first ?: "9:16"
    }

    private fun formatReadableRatio(w: Int, h: Int): String {
        val scaledH = (h.toFloat() / w.toFloat()) * 9f
        val rounded = (scaledH * 10f).roundToInt() / 10f
        return if (rounded % 1f == 0f) "9:${rounded.toInt()}" else "9:$rounded"
    }

    /**
     * Aspect-ratio-preserving high-quality CenterCrop + smooth scaling
     * to match exact device pixels with zero stretching.
     */
    fun fitBitmapToScreen(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        if (source.width == targetWidth && source.height == targetHeight) {
            return source
        }
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val scale = max(
            targetWidth.toFloat() / source.width.toFloat(),
            targetHeight.toFloat() / source.height.toFloat()
        )
        val scaledW = source.width * scale
        val scaledH = source.height * scale
        val dx = (targetWidth - scaledW) / 2f
        val dy = (targetHeight - scaledH) / 2f

        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return output
    }

    fun uriToCompressedBase64(context: Context, uri: Uri, maxDim: Int = 1024): Pair<String, String>? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val scale = minOf(
                1f,
                maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat()
            )
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).roundToInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                rawBitmap
            }

            val baos = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            if (resized != rawBitmap) resized.recycle()
            rawBitmap.recycle()

            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            "image/jpeg" to b64
        } catch (_: Exception) {
            null
        }
    }
}
