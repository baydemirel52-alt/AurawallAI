package com.aurawall.ai.util

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.aurawall.ai.data.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WallpaperApplier {

    suspend fun applyFromFile(
        context: Context,
        filePath: String,
        target: WallpaperTarget,
        exactFit: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = BitmapFactory.decodeFile(filePath)
                ?: throw IllegalStateException("Görsel dosyası okunamadı.")
            try {
                applyBitmap(context, bitmap, target, exactFit)
            } finally {
                bitmap.recycle()
            }
        }
    }

    fun applyBitmap(
        context: Context,
        bitmap: Bitmap,
        target: WallpaperTarget,
        exactFit: Boolean
    ) {
        val wm = WallpaperManager.getInstance(context)
        val screen = ScreenUtils.getScreenInfo(context)

        val finalBitmap = if (exactFit) {
            runCatching { wm.suggestDesiredDimensions(screen.widthPx, screen.heightPx) }
            ScreenUtils.fitBitmapToScreen(bitmap, screen.widthPx, screen.heightPx)
        } else {
            bitmap
        }

        val flags = when (target) {
            WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
            WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
            WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }

        try {
            wm.setBitmap(finalBitmap, null, true, flags)
        } finally {
            if (finalBitmap !== bitmap) {
                finalBitmap.recycle()
            }
        }
    }

    suspend fun exportToGallery(context: Context, filePath: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val srcFile = File(filePath)
                if (!srcFile.exists()) throw IllegalStateException("Dosya bulunamadı.")
                val fileName = "AuraWall_${System.currentTimeMillis()}.png"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/AuraWall"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Galeri kaydı oluşturulamadı.")

                    resolver.openOutputStream(uri)?.use { out ->
                        srcFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: throw IllegalStateException("Galeriye yazılamadı.")

                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Pictures/AuraWall/$fileName"
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "AuraWall"
                    ).apply { if (!exists()) mkdirs() }
                    val dst = File(dir, fileName)
                    FileOutputStream(dst).use { out ->
                        srcFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    dst.absolutePath
                }
            }
        }
}
