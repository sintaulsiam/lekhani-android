package com.lekhani.android.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import java.io.File
import java.io.FileOutputStream

/**
 * Memory-safe helper for importing, persisting, and decoding custom keyboard wallpapers.
 * Copies the picked stream once to a temp file, decodes downsampled, and persists a
 * compressed JPEG inside app-private storage with a unique filename so IME processes
 * never lose temporary SAF/ContentResolver read permissions and Compose caches refresh.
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
            val outFile = File(
                LekhaniDictionaryManager.getStorageFilesDir(appContext),
                "${WALLPAPER_PREFIX}${System.currentTimeMillis()}$WALLPAPER_EXT",
            )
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

    /**
     * Persists a wallpaper into an isolated per-theme directory (`wallpapers/wp_<id>_<ts>.jpg`)
     * so deleting or replacing the global wallpaper never breaks saved custom photo themes.
     */
    fun savePickedWallpaperForTheme(context: Context, sourceUri: Uri, themeKey: String): String? {
        val appContext = context.applicationContext
        val decoded = decodeDownsampledFromUri(appContext, sourceUri, DEFAULT_MAX_DIM) ?: return null
        return try {
            val dir = File(LekhaniDictionaryManager.getStorageFilesDir(appContext), "wallpapers").apply { mkdirs() }
            val safe = themeKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "custom" }
            val outFile = File(dir, "wp_${safe}_${System.currentTimeMillis()}$WALLPAPER_EXT")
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

    /**
     * Deletes an isolated per-theme wallpaper file (`wallpapers/wp_*.jpg`) only when no
     * other saved custom theme still references it.
     */
    fun deleteThemeWallpaperIfUnreferenced(
        context: Context,
        uriString: String,
        remainingUris: Set<String>,
    ) {
        if (uriString.isBlank() || uriString in remainingUris) return
        val appContext = context.applicationContext
        runCatching {
            val file = File(Uri.parse(uriString).path ?: return)
            val wpDir = File(LekhaniDictionaryManager.getStorageFilesDir(appContext), "wallpapers").canonicalPath
            if (file.canonicalPath.startsWith(wpDir) && file.exists()) {
                file.delete()
            }
        }
    }

    fun deleteStoredWallpaper(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            LekhaniDictionaryManager.getStorageFilesDir(appContext).listFiles()?.forEach { file ->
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
        blurAmount: Float = 0f,
    ): Bitmap? {
        if (uriString.isBlank()) return null
        val raw = if (uriString.startsWith("file:") || uriString.startsWith("/")) {
            val path = if (uriString.startsWith("/")) uriString else Uri.parse(uriString).path ?: return null
            decodeDownsampledFromFile(path, maxDim)
        } else {
            runCatching {
                decodeDownsampledFromUri(context.applicationContext, Uri.parse(uriString), maxDim)
            }.getOrNull()
        } ?: return null
        return if (blurAmount > 0.02f) applyFrostedBlur(raw, blurAmount) else raw
    }

    /**
     * Zero-dependency frosted blur baked once on decode (works on all Android API levels,
     * zero per-frame cost inside `onDraw()`).
     */
    private fun applyFrostedBlur(source: Bitmap, amount: Float): Bitmap {
        val clamped = amount.coerceIn(0f, 1f)
        val scale = (1f - clamped * 0.88f).coerceIn(0.08f, 1f)
        val smallW = (source.width * scale).toInt().coerceAtLeast(12)
        val smallH = (source.height * scale).toInt().coerceAtLeast(12)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val blurred = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        if (small !== source && small !== blurred) small.recycle()
        return blurred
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
        val tempFile = File(context.cacheDir, "wallpaper_import_tmp")
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
            if (!copied || !tempFile.exists() || tempFile.length() == 0L) return null
            decodeDownsampledFromFile(tempFile.absolutePath, maxDim)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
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
