package com.aurawall.ai.data

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class WallpaperRepository(private val context: Context) {

    private val wallpapersDir: File
        get() = File(context.filesDir, "wallpapers").apply { if (!exists()) mkdirs() }

    private val indexFile: File
        get() = File(context.filesDir, "wallpapers_index.json")

    suspend fun loadAll(): List<WallpaperItem> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        try {
            val raw = indexFile.readText()
            val array = JSONArray(raw)
            val result = mutableListOf<WallpaperItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val path = obj.optString("filePath")
                if (path.isNotBlank() && File(path).exists()) {
                    result.add(
                        WallpaperItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            userPrompt = obj.optString("userPrompt", ""),
                            enhancedPrompt = obj.optString("enhancedPrompt", ""),
                            styleName = obj.optString("styleName", WallpaperStyle.AUTO.label),
                            filePath = path,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            isFavorite = obj.optBoolean("isFavorite", false),
                            widthPx = obj.optInt("widthPx", 0),
                            heightPx = obj.optInt("heightPx", 0)
                        )
                    )
                }
            }
            result.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveWallpaper(
        bitmap: Bitmap,
        userPrompt: String,
        enhancedPrompt: String,
        styleName: String
    ): WallpaperItem = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val outFile = File(wallpapersDir, "wall_$id.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        val item = WallpaperItem(
            id = id,
            userPrompt = userPrompt,
            enhancedPrompt = enhancedPrompt,
            styleName = styleName,
            filePath = outFile.absolutePath,
            createdAt = System.currentTimeMillis(),
            isFavorite = false,
            widthPx = bitmap.width,
            heightPx = bitmap.height
        )

        val current = loadAll().toMutableList()
        current.add(0, item)
        persistIndex(current)
        item
    }

    suspend fun toggleFavorite(id: String): List<WallpaperItem> = withContext(Dispatchers.IO) {
        val updated = loadAll().map {
            if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
        }
        persistIndex(updated)
        updated
    }

    suspend fun deleteWallpaper(id: String): List<WallpaperItem> = withContext(Dispatchers.IO) {
        val current = loadAll()
        current.find { it.id == id }?.let { item ->
            runCatching { File(item.filePath).delete() }
        }
        val remaining = current.filterNot { it.id == id }
        persistIndex(remaining)
        remaining
    }

    private fun persistIndex(items: List<WallpaperItem>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("userPrompt", item.userPrompt)
                put("enhancedPrompt", item.enhancedPrompt)
                put("styleName", item.styleName)
                put("filePath", item.filePath)
                put("createdAt", item.createdAt)
                put("isFavorite", item.isFavorite)
                put("widthPx", item.widthPx)
                put("heightPx", item.heightPx)
            }
            array.put(obj)
        }
        val tmpFile = File(context.filesDir, "wallpapers_index.json.tmp")
        tmpFile.writeText(array.toString())
        tmpFile.renameTo(indexFile)
    }
}
