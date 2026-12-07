package com.lekhani.android.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Memory-safe helper for importing, persisting, and decoding custom keyboard wallpapers.
 * Persists a downsampled copy inside app-private storage so IME processes never lose
 * temporary SAF/ContentResolver read permissions across restarts or Direct Boot.
 */
object WallpaperImageHelper {
    private const val WALLPAPER_FILENAME = "keyboard_wallpaper.jpg"
    private const val DEFAULT_MAX_DIM = 1080

    fun savePickedWallpaper(context: Context, sourceUri: Uri): String? {
        val decoded = decodeDownsampledFromUri(context, sourceUri, DEFAULT_MAX_DIM) ?: return null
        return try {
            val outFile = File(context.filesDir, WALLPAPER_FILENAME)
            FileOutputStream(outFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            decoded.recycle()
            outFile.toURI().toString()
        } catch (_: Exception) {
            decoded.recycle()
            null
        }
    }

    fun deleteStoredWallpaper(context: Context) {
        runCatching {
            val file = File(context.filesDir, WALLPAPER_FILENAME)
            if (file.exists()) file.delete()
        }
    }

    fun loadWallpaperBitmap(
        context: Context,
        uriString: String,
        maxDim: Int = DEFAULT_MAX_DIM,
    ): Bitmap? {
        if (uriString.isBlank()) return null
        return if (uriString.startsWith("file://")) {
            val path = Uri.parse(uriString).path ?: return null
            decodeDownsampledFromFile(path, maxDim)
        } else {
            runCatching {
                decodeDownsampledFromUri(context, Uri.parse(uriString), maxDim)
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
