package com.lekhani.android.theme

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.edit
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * CustomThemeManager
 * Manages user-created, forked, and imported keyboard themes in Device Protected Storage.
 * Ensures zero network usage and 100% on-device offline persistence with per-entry fault isolation.
 */
class CustomThemeManager private constructor(context: Context) {

    private val appContext = context.applicationContext

    private val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
        context.createDeviceProtectedStorageContext()
    } else {
        context
    }

    private val prefs = deviceContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val storageFile = File(deviceContext.filesDir, "custom_themes.json")
    @Volatile private var cachedThemes: List<KeyboardTheme> = emptyList()
    @Volatile private var cachedLastModified: Long = -1L

    fun getAllCustomThemes(): List<KeyboardTheme> {
        // Cross-process safe: reload from real file whenever :settings or IME writes an update.
        val fileExists = storageFile.exists()
        val mod = if (fileExists) storageFile.lastModified() else 0L
        if (fileExists && mod == cachedLastModified && cachedLastModified > 0L) {
            return cachedThemes
        }
        val jsonStr = if (fileExists) {
            try {
                storageFile.readText(Charsets.UTF_8)
            } catch (_: Exception) {
                null
            }
        } else {
            // One-time migration from legacy SharedPreferences (which was stale across :settings & IME)
            prefs.getString(KEY_CUSTOM_THEMES_JSON, null)?.also { legacy ->
                try {
                    storageFile.parentFile?.mkdirs()
                    storageFile.writeText(legacy, Charsets.UTF_8)
                } catch (_: Exception) {}
            }
        } ?: return emptyList()
        val parsed = try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<KeyboardTheme>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                try {
                    val t = ThemeSchema.parseThemeObject(obj).theme
                    list.add(if (!t.isCustom) t.copy(isCustom = true) else t)
                } catch (_: Exception) {
                    // Isolate corrupted entry so other saved themes remain intact
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
        cachedThemes = parsed
        cachedLastModified = if (storageFile.exists()) storageFile.lastModified() else 0L
        return parsed
    }

    fun getCustomTheme(id: String): KeyboardTheme? {
        return getAllCustomThemes().find { it.id == id }
    }

    fun saveCustomTheme(theme: KeyboardTheme): KeyboardTheme {
        val current = getAllCustomThemes().toMutableList()
        val presetIds = ThemeRegistry.PRESET_THEMES.mapTo(HashSet()) { it.id }
        val safeTheme = if (theme.id in presetIds || theme.id.isBlank()) {
            ThemeSchema.mintImportedTheme(theme, existingIds = presetIds + current.map { it.id })
        } else if (!theme.isCustom) {
            theme.copy(isCustom = true)
        } else {
            theme
        }
        val index = current.indexOfFirst { it.id == safeTheme.id }
        if (index >= 0) {
            current[index] = safeTheme
        } else {
            current.add(0, safeTheme)
        }
        persistThemes(current)
        return safeTheme
    }

    /**
     * Imports one or more themes with collision-free IDs so existing themes and
     * built-in presets are never overwritten or shadowed.
     */
    fun importThemes(themes: List<KeyboardTheme>): List<KeyboardTheme> {
        if (themes.isEmpty()) return emptyList()
        val current = getAllCustomThemes().toMutableList()
        val existingIds = HashSet<String>().apply {
            ThemeRegistry.PRESET_THEMES.forEach { add(it.id) }
            current.forEach { add(it.id) }
        }
        val imported = mutableListOf<KeyboardTheme>()
        for (raw in themes) {
            val minted = ThemeSchema.mintImportedTheme(raw, existingIds)
            existingIds.add(minted.id)
            imported.add(minted)
        }
        // Prepend imported themes preserving their original order
        current.addAll(0, imported)
        persistThemes(current)
        return imported
    }

    fun deleteCustomTheme(id: String) {
        val all = getAllCustomThemes()
        val removed = all.firstOrNull { it.id == id }
        val current = all.filterNot { it.id == id }
        persistThemes(current)
        if (removed != null && removed.wallpaperUri.isNotBlank()) {
            val remainingUris = current.mapTo(HashSet()) { it.wallpaperUri }
            com.lekhani.android.data.settings.WallpaperImageHelper.deleteThemeWallpaperIfUnreferenced(
                appContext,
                removed.wallpaperUri,
                remainingUris,
            )
        }
    }

    fun duplicateTheme(sourceTheme: KeyboardTheme, newName: String): KeyboardTheme {
        val current = getAllCustomThemes()
        val existingIds = HashSet<String>().apply {
            ThemeRegistry.PRESET_THEMES.forEach { add(it.id) }
            current.forEach { add(it.id) }
        }
        val trimmedName = newName.trim().ifBlank { sourceTheme.nameEnglish }
        val duplicated = ThemeSchema.mintImportedTheme(
            sourceTheme.copy(
                nameBengali = trimmedName,
                nameEnglish = trimmedName,
                isCustom = true,
            ),
            existingIds = existingIds,
        )
        return saveCustomTheme(duplicated)
    }

    /**
     * Reads text from a SAF content URI with bounded size protection.
     */
    fun readThemePayloadFromUri(uri: Uri): String? {
        return try {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(8192)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > ThemeSchema.MAX_INPUT_CHARS) return null
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Builds an Android Share Intent attaching a `.lekhani-theme.json` or
     * `.lekhani-theme-pack.json` file via FileProvider (100% offline).
     */
    fun createThemeFileShareIntent(
        payloadJson: String,
        baseName: String,
        isPack: Boolean,
        chooserTitle: String,
    ): Intent {
        val safeBase = sanitizeFilename(baseName).ifBlank { if (isPack) "lekhani_pack" else "lekhani_theme" }
        val ext = if (isPack) ThemeSchema.FILE_EXT_PACK else ThemeSchema.FILE_EXT_SINGLE
        val dir = File(appContext.cacheDir, "themes").apply { mkdirs() }
        val file = File(dir, "$safeBase$ext")
        file.writeText(payloadJson, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$safeBase$ext")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    /**
     * Exports a single custom theme (plus optional capped WebP background artwork) into
     * a portable `.lekhanitheme` ZIP archive and returns a share Intent via FileProvider.
     */
    fun createThemePackShareIntent(
        theme: KeyboardTheme,
        baseName: String,
        chooserTitle: String,
        artworkBytes: ByteArray? = null,
    ): Intent {
        val safeBase = sanitizeFilename(baseName).ifBlank { "lekhani_theme" }
        val dir = File(appContext.cacheDir, "themes").apply { mkdirs() }
        val file = File(dir, "$safeBase$EXT_THEME_PACK")
        val themeJsonBytes = ThemeSchema.encodeThemeObject(theme).toString().toByteArray(Charsets.UTF_8)
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_THEME_JSON))
            zip.write(themeJsonBytes)
            zip.closeEntry()
            if (artworkBytes != null && artworkBytes.size in 1..MAX_PACK_ARTWORK_BYTES) {
                zip.putNextEntry(ZipEntry(ENTRY_BACKGROUND_WEBP))
                zip.write(artworkBytes)
                zip.closeEntry()
            }
        }
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_THEME_PACK
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$safeBase$EXT_THEME_PACK")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    /**
     * Safely parses a `.lekhanitheme` ZIP package from a content URI.
     * Enforces strict entry allowlist, max entry count, and uncompressed size caps.
     */
    fun readThemePackFromUri(uri: Uri): Pair<KeyboardTheme, ByteArray?>? {
        return try {
            appContext.contentResolver.openInputStream(uri)?.use { raw ->
                var themeJson: String? = null
                var artwork: ByteArray? = null
                var entryCount = 0
                ZipInputStream(raw.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entryCount++
                        if (entryCount > MAX_PACK_ENTRIES) return null
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }
                        val name = entry.name
                        if (name.contains("..") || name.contains('/') || name.contains('\\')) {
                            return null
                        }
                        when (name) {
                            ENTRY_THEME_JSON -> {
                                val bytes = readCappedBytes(zip, MAX_PACK_JSON_BYTES) ?: return null
                                themeJson = bytes.toString(Charsets.UTF_8)
                            }
                            ENTRY_BACKGROUND_WEBP -> {
                                artwork = readCappedBytes(zip, MAX_PACK_ARTWORK_BYTES) ?: return null
                            }
                        }
                        zip.closeEntry()
                    }
                }
                val json = themeJson ?: return null
                val parsed = ThemeSchema.parseThemeObject(org.json.JSONObject(json)).theme
                parsed to artwork
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readCappedBytes(stream: java.io.InputStream, maxBytes: Int): ByteArray? {
        val buf = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    /**
     * Builds an Android Share Intent sharing a compact offline `lekhani://` text link.
     */
    fun createShareCodeIntent(shareCode: String, title: String, chooserTitle: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, shareCode)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    private fun sanitizeFilename(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]+"), "_")
            .trim('_')
            .take(40)
    }

    private val ioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "LekhaniThemeIO").apply { isDaemon = true }
    }

    private fun persistThemes(themes: List<KeyboardTheme>) {
        val snapshot = ArrayList(themes)
        cachedThemes = snapshot
        // Write synchronously to atomic temp file + rename so cross-process reads in IME see it immediately
        val jsonArray = JSONArray()
        for (theme in snapshot) {
            jsonArray.put(ThemeSchema.encodeThemeObject(theme))
        }
        val payload = jsonArray.toString()
        ioExecutor.execute {
            try {
                storageFile.parentFile?.mkdirs()
                val tmp = File(storageFile.parentFile, "custom_themes.json.tmp")
                tmp.writeText(payload, Charsets.UTF_8)
                if (!tmp.renameTo(storageFile)) {
                    storageFile.writeText(payload, Charsets.UTF_8)
                    tmp.delete()
                }
                cachedLastModified = storageFile.lastModified()
            } catch (_: Exception) {}
            prefs.edit { putString(KEY_CUSTOM_THEMES_JSON, payload) }
        }
    }

    companion object {
        const val EXT_THEME_PACK = ".lekhanitheme"
        const val MIME_THEME_PACK = "application/x-lekhanitheme"
        private const val ENTRY_THEME_JSON = "theme.json"
        private const val ENTRY_BACKGROUND_WEBP = "bg.webp"
        private const val MAX_PACK_ENTRIES = 4
        private const val MAX_PACK_JSON_BYTES = 256 * 1024
        private const val MAX_PACK_ARTWORK_BYTES = 2 * 1024 * 1024

        private const val PREFS_NAME = "lekhani_custom_themes"
        private const val KEY_CUSTOM_THEMES_JSON = "custom_themes_json"

        @Volatile
        private var instance: CustomThemeManager? = null

        fun get(context: Context): CustomThemeManager {
            return instance ?: synchronized(this) {
                instance ?: CustomThemeManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
