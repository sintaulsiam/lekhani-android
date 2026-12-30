package com.lekhani.voice

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class VoicePackSpec(
    val languageTag: String,
    val packId: String,
    val displayName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val expectedSha256: String,
    val mirrorUrls: List<String> = emptyList(),
)

/**
 * Manages optional on-device Sherpa-ONNX packs for Lekhani Voice in Device Protected Storage (DPS).
 *
 * Security & privacy:
 * - Zero telemetry: downloads only static model archives over HTTPS.
 * - Direct release asset CDN URLs avoid `api.github.com` rate limits, with mirror fallback and
 *   bounded `HTTP 429`/`5xx` retry respecting `Retry-After`.
 * - Verifies pinned SHA-256 checksums for primary release archives before replacing installed files.
 */
object VoicePackManager {

    private const val MODEL_DIR_NAME = "asr_models/sherpa_onnx"
    private const val MAX_REDIRECTS = 5
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_ARCHIVE_BYTES = 350L * 1024L * 1024L
    private const val MAX_RETRY_PER_URL = 2

    val BENGALI_PACK = VoicePackSpec(
        languageTag = "bn-BD",
        packId = "sherpa-bn-zipformer-vosk-2026-02-09",
        displayName = "Bengali",
        downloadUrl = "https://github.com/sintaulsiam/lekhani-android/releases/download/voice-models-v1/sherpa-bn-zipformer-int8.tar.bz2",
        approxSizeMb = 24,
        expectedSha256 = "9f75157c9dddf4375c111fcbbfbb2bb10083bd929719e1308c609ee7428e7379",
        mirrorUrls = listOf(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09.tar.bz2",
        ),
    )

    val ENGLISH_PACK = VoicePackSpec(
        languageTag = "en-US",
        packId = "sherpa-en-zipformer-gigaspeech-2023-06-26",
        displayName = "English",
        downloadUrl = "https://github.com/sintaulsiam/lekhani-android/releases/download/voice-models-v1/sherpa-en-zipformer-gigaspeech-int8.tar.bz2",
        approxSizeMb = 57,
        expectedSha256 = "0cbb2339dbbd850581c5f66ae0a36b73250f8fb81907e51622d797af1decfaf4",
        mirrorUrls = listOf(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-en-2023-06-26.tar.bz2",
        ),
    )

    val ALL_PACKS = listOf(BENGALI_PACK, ENGLISH_PACK)

    fun specForLanguage(languageTag: String): VoicePackSpec =
        if (languageTag.startsWith("en", ignoreCase = true)) ENGLISH_PACK else BENGALI_PACK

    private fun storageFilesDir(context: Context): File {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.createDeviceProtectedStorageContext()
        } else {
            context
        }
        return base.filesDir
    }

    fun getPackDir(context: Context, languageTag: String): File {
        val spec = specForLanguage(languageTag)
        return File(storageFilesDir(context), "$MODEL_DIR_NAME/${spec.packId}")
    }

    fun isPackInstalled(context: Context, languageTag: String): Boolean {
        val dir = getPackDir(context, languageTag)
        if (!dir.isDirectory) return false
        val files = dir.listFiles().orEmpty()
        val hasTokens = File(dir, "tokens.txt").let { it.isFile && it.length() > 0L }
        val hasEnc = files.any { it.isFile && it.length() > 0L && it.name.startsWith("encoder") && it.name.endsWith(".onnx") }
        val hasDec = files.any { it.isFile && it.length() > 0L && it.name.startsWith("decoder") && it.name.endsWith(".onnx") }
        val hasJoin = files.any { it.isFile && it.length() > 0L && it.name.startsWith("joiner") && it.name.endsWith(".onnx") }
        return hasTokens && hasEnc && hasDec && hasJoin
    }

    fun deletePack(context: Context, languageTag: String): Boolean {
        val dir = getPackDir(context, languageTag)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    suspend fun downloadAndInstallPack(
        context: Context,
        languageTag: String,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        val spec = specForLanguage(languageTag)
        val targetDir = getPackDir(context, languageTag)
        val parentDir = targetDir.parentFile
            ?: return@withContext Result.failure(IllegalStateException("Invalid pack directory"))
        parentDir.mkdirs()

        val archiveTmp = File(parentDir, "${spec.packId}.tar.bz2.tmp")
        val stagingDir = File(parentDir, "${spec.packId}.staging")
        try {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            val urls = listOf(spec.downloadUrl) + spec.mirrorUrls
            var fromPrimary = false
            var lastError: Exception? = null
            for ((idx, url) in urls.withIndex()) {
                try {
                    if (archiveTmp.exists()) archiveTmp.delete()
                    downloadWithRetry(url, archiveTmp) { frac ->
                        onProgress((frac * 0.80f).coerceIn(0f, 0.80f))
                    }
                    fromPrimary = (idx == 0)
                    lastError = null
                    break
                } catch (e: Exception) {
                    lastError = e
                    if (e is SecurityException) throw e
                }
            }
            if (lastError != null) throw lastError

            if (fromPrimary) {
                val actual = computeSha256Hex(archiveTmp)
                if (!actual.equals(spec.expectedSha256, ignoreCase = true)) {
                    return@withContext Result.failure(
                        SecurityException("Checksum mismatch for ${spec.displayName} pack")
                    )
                }
            }

            extractNeededFiles(archiveTmp, stagingDir)
            onProgress(0.95f)

            if (targetDir.exists()) targetDir.deleteRecursively()
            if (!stagingDir.renameTo(targetDir)) {
                stagingDir.copyRecursively(targetDir, overwrite = true)
                stagingDir.deleteRecursively()
            }
            if (!isPackInstalled(context, languageTag)) {
                return@withContext Result.failure(IllegalStateException("Downloaded pack is incomplete"))
            }
            onProgress(1f)
            Result.success(targetDir)
        } catch (e: Exception) {
            stagingDir.deleteRecursively()
            Result.failure(e)
        } finally {
            archiveTmp.delete()
        }
    }

    private class HttpRetryableException(message: String, val retryAfterMs: Long? = null) :
        IllegalStateException(message)

    private fun downloadWithRetry(
        startUrl: String,
        dest: File,
        onProgress: (Float) -> Unit,
    ) {
        var attempt = 0
        while (true) {
            try {
                downloadHttps(startUrl, dest, onProgress)
                return
            } catch (e: HttpRetryableException) {
                if (attempt >= MAX_RETRY_PER_URL) throw e
                attempt++
                val sleepMs = (e.retryAfterMs ?: (1500L * attempt)).coerceIn(500L, 10_000L)
                Thread.sleep(sleepMs)
            }
        }
    }

    private fun downloadHttps(
        startUrl: String,
        dest: File,
        onProgress: (Float) -> Unit,
    ) {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!currentUrl.startsWith("https://", ignoreCase = true)) {
                throw SecurityException("Refusing non-HTTPS download URL")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect missing Location header")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    return@repeat
                }
                if (code == 429 || code in 500..599) {
                    val retrySec = conn.getHeaderField("Retry-After")?.trim()?.toLongOrNull()
                    val msg = if (code == 429) "Server busy (HTTP 429). Try again shortly." else "HTTP $code downloading pack"
                    throw HttpRetryableException(msg, retrySec?.times(1000L))
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code downloading pack")
                }
                val contentLength = conn.contentLengthLong
                if (contentLength > MAX_ARCHIVE_BYTES) {
                    throw IllegalStateException("Archive exceeds max size")
                }
                var totalRead = 0L
                conn.inputStream.buffered(16384).use { input ->
                    FileOutputStream(dest).buffered(16384).use { output ->
                        val buf = ByteArray(16384)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            totalRead += read
                            if (totalRead > MAX_ARCHIVE_BYTES) {
                                throw IllegalStateException("Stream exceeded max size")
                            }
                            output.write(buf, 0, read)
                            if (contentLength > 0L) {
                                onProgress((totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IllegalStateException("Too many redirects")
    }

    private fun extractNeededFiles(archive: File, destDir: File) {
        val extracted = mutableListOf<File>()
        archive.inputStream().buffered(16384).use { raw ->
            BZip2CompressorInputStream(raw).use { bz2 ->
                TarArchiveInputStream(bz2).use { tar ->
                    while (true) {
                        val entry = tar.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val baseName = entry.name.substringAfterLast('/')
                        if (baseName.isBlank() || baseName == "manifest.json" || baseName.contains('/') || baseName.contains('\\') || baseName.contains("..")) {
                            continue
                        }
                        val needed = baseName == "tokens.txt" ||
                            (baseName.startsWith("encoder") && baseName.endsWith(".onnx")) ||
                            (baseName.startsWith("decoder") && baseName.endsWith(".onnx")) ||
                            (baseName.startsWith("joiner") && baseName.endsWith(".onnx"))
                        if (!needed) continue
                        val outFile = File(destDir, baseName)
                        FileOutputStream(outFile).buffered(16384).use { out ->
                            tar.copyTo(out)
                        }
                        extracted.add(outFile)
                    }
                }
            }
        }
        for (prefix in listOf("encoder", "decoder", "joiner")) {
            val int8Files = extracted.filter { it.name.startsWith(prefix) && it.name.contains("int8") && it.name.endsWith(".onnx") }
            if (int8Files.isNotEmpty()) {
                extracted.filter { it.name.startsWith(prefix) && !it.name.contains("int8") && it.name.endsWith(".onnx") }
                    .forEach { it.delete() }
            }
        }
    }

    private fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered(8192).use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
