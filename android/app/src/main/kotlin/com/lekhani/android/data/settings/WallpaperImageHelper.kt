package com.lekhani.android.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Memory-safe helper for importing, persisting, and decoding custom keyboard wallpapers.
 * Persists a downsampled copy inside app-private storage with a unique filename so IME
 * processes never lose temporary SAF/ContentResolver read permissions and Compose caches
 * always refresh when a new image is selected.
 */
object WallpaperImageHelper {
    private const val WALLPAPER_PREFIX = "keyboard_wallpaper_"
    private const val WALLPAPER_EXT = ".jpg"
    private const val DEFAULT_MAX_DIM = 1080

    fun savePickedWallpaper(context: Context, sourceUri: Uri): String? {
        val appContext = context.applicationContext
        val decoded = decodeDownsampledFromUri(appContext, sourceUri, DEFAULT_MAX_DIM) ?: return null
        return try {
            deleteStoredWallpaper(appContext)
            val outFile = File(appContext.filesDir, "${WALLPAPER_PREFIX}${System.currentTimeMillis()}$WALLPAPER_EXT")
            FileOutputStream(outFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            decoded.recycle()
            Uri.fromFile(outFile).toString()
        } catch (_: Exception) {
            decoded.recycle()
            null
        }
    }

    fun deleteStoredWallpaper(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            appContext.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(WALLPAPER_PREFIX) || file.name == "keyboard_wallpaper.jpg") {
                    file.delete()
                }
            }
        }
    }

    fun loadWallpaperBitmap(
        context: Context,
        uriString: String,
        maxDim: Int = DEFAULT_MAX_DIM,
    ): Bitmap? {
        if (uriString.isBlank()) return null
        return if (uriString.startsWith("file:") || uriString.startsWith("/")) {
            val path = if (uriString.startsWith("/")) uriString else Uri.parse(uriString).path ?: return null
            decodeDownsampledFromFile(path, maxDim)
        } else {
            runCatching {
                decodeDownsampledFromUri(context.applicationContext, Uri.parse(uriString), maxDim)
            }.getOrNull()
        }
    }

    private fun decodeDownsampledFromFile(path: String, maxDim: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, boundsOpts)
        val sampleSize = computeSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(path, decodeOpts)
    }

    private fun decodeDownsampledFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val sampleSize = computeSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        var w = width
        var h = height
        while (w > maxDim || h > maxDim) {
            sample *= 2
            w /= 2
            h /= 2
        }
        return sample.coerceAtLeast(1)
    }
}
