package com.lekhani.android.data.dictionary

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Metadata schema for the optional, zero-telemetry downloadable Pro Language Pack.
 */
data class ProPackManifest(
    val schemaVersion: Int,
    val packId: String,
    val version: String,
    val arch: String,
    val minEngineAbi: Int,
    val minRamGb: Double,
    val modelFile: String,
    val sizeBytes: Long,
    val sha256: String,
    val url: String,
    val releaseNotes: String,
)

sealed interface ProPackState {
    data object NotInstalled : ProPackState
    data object LowRamUnsupported : ProPackState
    data object Checking : ProPackState
    data class Downloading(val progress: Float, val bytesRead: Long, val totalBytes: Long) : ProPackState
    data class Installed(val version: String, val sizeBytes: Long, val arch: String) : ProPackState
    data class Error(val message: String) : ProPackState
}

/**
 * Manages the optional downloadable Pro Bengali Language Pack (`transformer_int8`).
 *
 * Strictly zero-telemetry:
 * - Never performs network requests automatically.
 * - Downloads only static manifest/model files on explicit user tap.
 * - Stores verified files inside Device Protected Storage (`pro_pack/`).
 * - Verifies exact byte length and SHA-256 checksum before atomic swap.
 */
object ProPackManager {
    private const val DIR_NAME = "pro_pack"
    private const val MANIFEST_FILE = "manifest.json"
    private const val DEFAULT_MODEL_FILE = "transformer_pro_int8.bin"
    private const val TMP_FILE = "pending.tmp"
    private const val EXPECTED_ARCH = "transformer_int8"
    private const val DEFAULT_MIN_RAM_GB = 4.8

    // GitHub Releases endpoint for static Pro Pack manifest (no tracking/cookies).
    const val DEFAULT_MANIFEST_URL =
        "https://github.com/sintaulsiam/lekhani-android/releases/download/pro-pack-v1/manifest.json"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_MANIFEST_BYTES = 64 * 1024
    private const val MAX_MODEL_BYTES = 48L * 1024L * 1024L

    private val _state = MutableStateFlow<ProPackState>(ProPackState.NotInstalled)
    val state: StateFlow<ProPackState> = _state.asStateFlow()

    private fun packDir(context: Context): File {
        val dps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.createDeviceProtectedStorageContext()
        } else {
            context
        }
        return File(dps.filesDir, DIR_NAME)
    }

    fun getInstalledModelPath(context: Context): File? {
        if (!isDeviceEligible(context, DEFAULT_MIN_RAM_GB)) return null
        val dir = packDir(context)
        val manifestFile = File(dir, MANIFEST_FILE)
        val manifest = runCatching { parseManifest(manifestFile.readText(Charsets.UTF_8)) }.getOrNull()
        val modelName = manifest?.modelFile ?: DEFAULT_MODEL_FILE
        val modelFile = File(dir, modelName)
        return if (modelFile.isFile && modelFile.length() > 0L) modelFile else null
    }

    fun getDeviceRamGb(context: Context): Double {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0.0
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
    }

    fun isDeviceEligible(context: Context, minRamGb: Double = DEFAULT_MIN_RAM_GB): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        if (am.isLowRamDevice) return false
        return getDeviceRamGb(context) >= minRamGb
    }

    fun refreshState(context: Context) {
        if (!isDeviceEligible(context, DEFAULT_MIN_RAM_GB)) {
            _state.value = ProPackState.LowRamUnsupported
            return
        }
        val dir = packDir(context)
        val manifestFile = File(dir, MANIFEST_FILE)
        if (!manifestFile.isFile) {
            _state.value = ProPackState.NotInstalled
            return
        }
        val manifest = runCatching { parseManifest(manifestFile.readText(Charsets.UTF_8)) }.getOrNull()
        val modelFile = manifest?.let { File(dir, it.modelFile) }
        if (manifest != null && modelFile != null && modelFile.isFile && modelFile.length() == manifest.sizeBytes) {
            _state.value = ProPackState.Installed(
                version = manifest.version,
                sizeBytes = manifest.sizeBytes,
                arch = manifest.arch,
            )
        } else {
            _state.value = ProPackState.NotInstalled
        }
    }

    /**
     * Fetches the static manifest, downloads the model into `pending.tmp`, verifies
     * exact byte size and SHA-256 hash, then atomically swaps it into `pro_pack/`.
     */
    suspend fun downloadAndInstall(
        context: Context,
        manifestUrl: String = DEFAULT_MANIFEST_URL,
        onInstalled: (File) -> Boolean = { true },
    ) {
        if (!isDeviceEligible(context, DEFAULT_MIN_RAM_GB)) {
            _state.value = ProPackState.LowRamUnsupported
            return
        }
        _state.value = ProPackState.Checking
        withContext(Dispatchers.IO) {
            try {
                val manifestJson = fetchText(manifestUrl, MAX_MANIFEST_BYTES)
                val manifest = parseManifest(manifestJson)
                    ?: throw IllegalStateException("Invalid Pro Pack manifest.")
                if (manifest.schemaVersion != 1 || manifest.arch != EXPECTED_ARCH) {
                    throw IllegalStateException("Incompatible Pro Pack format (${manifest.arch}).")
                }
                if (!isDeviceEligible(context, manifest.minRamGb)) {
                    _state.value = ProPackState.LowRamUnsupported
                    return@withContext
                }
                if (manifest.sizeBytes <= 0L || manifest.sizeBytes > MAX_MODEL_BYTES) {
                    throw IllegalStateException("Unexpected Pro Pack file size.")
                }
                if (manifest.modelFile.isBlank() ||
                    manifest.modelFile == MANIFEST_FILE ||
                    manifest.modelFile.contains('/') ||
                    manifest.modelFile.contains('\\') ||
                    manifest.modelFile.contains("..")
                ) {
                    throw IllegalStateException("Unsafe model filename in manifest.")
                }
                if (!manifest.url.startsWith("https://", ignoreCase = true)) {
                    throw SecurityException("Refusing non-HTTPS Pro Pack download URL.")
                }

                val dir = packDir(context)
                if (!dir.exists() && !dir.mkdirs()) {
                    throw IllegalStateException("Could not create Pro Pack storage folder.")
                }
                val tmpFile = File(dir, TMP_FILE)
                val targetFile = File(dir, manifest.modelFile)
                val digest = MessageDigest.getInstance("SHA-256")
                var bytesRead = 0L

                val conn = (URL(manifest.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("Download failed (HTTP $code).")
                    }
                    conn.inputStream.use { input ->
                        tmpFile.outputStream().use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                bytesRead += read
                                if (bytesRead > manifest.sizeBytes) {
                                    throw IllegalStateException("Download exceeded expected size.")
                                }
                                digest.update(buf, 0, read)
                                output.write(buf, 0, read)
                                _state.value = ProPackState.Downloading(
                                    progress = (bytesRead.toFloat() / manifest.sizeBytes.toFloat()).coerceIn(0f, 1f),
                                    bytesRead = bytesRead,
                                    totalBytes = manifest.sizeBytes,
                                )
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }

                if (bytesRead != manifest.sizeBytes) {
                    tmpFile.delete()
                    throw IllegalStateException("Incomplete download ($bytesRead / ${manifest.sizeBytes} bytes).")
                }
                val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualSha.equals(manifest.sha256, ignoreCase = true)) {
                    tmpFile.delete()
                    throw IllegalStateException("Integrity check failed (SHA-256 mismatch).")
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.delete()
                    throw IllegalStateException("Failed to activate downloaded Pro Pack.")
                }
                File(dir, MANIFEST_FILE).writeText(manifestJson, Charsets.UTF_8)

                val activated = onInstalled(targetFile)
                if (!activated) {
                    targetFile.delete()
                    File(dir, MANIFEST_FILE).delete()
                    throw IllegalStateException("Engine rejected the downloaded model.")
                }
                _state.value = ProPackState.Installed(
                    version = manifest.version,
                    sizeBytes = manifest.sizeBytes,
                    arch = manifest.arch,
                )
            } catch (e: Exception) {
                runCatching { File(packDir(context), TMP_FILE).delete() }
                _state.value = ProPackState.Error(e.message ?: "Download failed.")
            }
        }
    }

    suspend fun remove(context: Context, onRemoved: () -> Unit = {}) {
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = packDir(context)
                if (dir.exists()) dir.deleteRecursively()
            }
            onRemoved()
            refreshState(context)
        }
    }

    private fun fetchText(url: String, maxBytes: Int): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Manifest unavailable (HTTP $code).")
            }
            conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > maxBytes) {
                        throw IllegalStateException("Manifest exceeded size limit.")
                    }
                    out.write(buf, 0, n)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseManifest(raw: String): ProPackManifest? = runCatching {
        val obj = JSONObject(raw)
        ProPackManifest(
            schemaVersion = obj.getInt("schemaVersion"),
            packId = obj.getString("packId"),
            version = obj.getString("version"),
            arch = obj.getString("arch"),
            minEngineAbi = obj.optInt("minEngineAbi", 1),
            minRamGb = obj.optDouble("minRamGb", DEFAULT_MIN_RAM_GB),
            modelFile = obj.getString("modelFile"),
            sizeBytes = obj.getLong("sizeBytes"),
            sha256 = obj.getString("sha256"),
            url = obj.getString("url"),
            releaseNotes = obj.optString("releaseNotes", ""),
        )
    }.getOrNull()
}
