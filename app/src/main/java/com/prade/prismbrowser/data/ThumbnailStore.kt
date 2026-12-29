package com.prade.prismbrowser.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.WebView
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Captures and caches lightweight JPEG thumbnails for visited pages so Recently Opened,
 * Bookmarks, and Open Tabs display real visual page previews.
 */
class ThumbnailStore(context: Context) {

    private val dir = File(context.cacheDir, "page_thumbnails").apply {
        if (!exists()) mkdirs()
    }

    suspend fun captureAndSave(
        webView: WebView,
        url: String,
        forceRefresh: Boolean = false,
    ): String? {
        if (!url.startsWith("http") || !webView.isAttachedToWindow) return null
        val file = File(dir, "${hashUrl(url)}.jpg")
        // Skip redundant software draw + JPEG encode if we have a recent preview (< 15 min)
        if (!forceRefresh && file.exists() && System.currentTimeMillis() - file.lastModified() < 15 * 60_000L) {
            return file.absolutePath
        }
        val width = webView.width
        val height = webView.height
        if (width <= 0 || height <= 0) return null

        val targetW = 360
        val targetH = ((targetW.toFloat() / width) * height).toInt().coerceIn(200, 380)

        val bitmap = runCatching {
            Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565).also { bmp ->
                val canvas = Canvas(bmp)
                val scale = targetW.toFloat() / width.toFloat()
                canvas.scale(scale, scale)
                webView.draw(canvas)
            }
        }.getOrNull() ?: return null

        return withContext(Dispatchers.IO) {
            runCatching {
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 74, out)
                }
                bitmap.recycle()
                pruneOldThumbnailsIfNeeded()
                file.absolutePath
            }.getOrElse {
                bitmap.recycle()
                null
            }
        }
    }

    private fun pruneOldThumbnailsIfNeeded() {
        val files = dir.listFiles() ?: return
        if (files.size <= MAX_CACHED_THUMBNAILS) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHED_THUMBNAILS)
            .forEach { it.delete() }
    }

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }

    companion object {
        private const val MAX_CACHED_THUMBNAILS = 120
    }

    private fun hashUrl(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
