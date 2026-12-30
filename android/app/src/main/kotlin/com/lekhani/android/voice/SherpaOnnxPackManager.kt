package com.lekhani.android.voice

import android.content.Context
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Metadata describing an optional downloadable Sherpa-ONNX streaming ASR pack.
 */
data class SherpaOnnxPackSpec(
    val languageTag: String,
    val packId: String,
    val displayNameEn: String,
    val displayNameBn: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    /** Optional pinned lowercase hex SHA-256 checksum verified before replacing installed files. */
    val expectedSha256: String? = null,
    /** Optional fallback HTTPS mirrors (e.g. Cloudflare R2 / upstream release) tried on 429/5xx. */
    val mirrorUrls: List<String> = emptyList(),
)

/**
 * Manages optional on-device Sherpa-ONNX voice model packs in Device Protected Storage (DPS).
 *
 * Security & Privacy Guardrails (AGENTS.md):
 * - Zero telemetry: models run 100% locally once installed.
 * - HTTPS-only downloads with manual bounded redirect loop (no HTTPS -> HTTP downgrade).
 * - Strict filename validation: rejects blanks, slashes, backslashes, and parent traversal (`..`).
 * - Extracts only needed ONNX model weights (`encoder`, `decoder`, `joiner`, `tokens.txt`).
 * - Stores packs in DPS so IME access remains consistent across Direct Boot & processes.
 */
object SherpaOnnxPackManager {

    const val MODEL_DIR_NAME = "asr_models/sherpa_onnx"
    private const val MAX_REDIRECTS = 5
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_ARCHIVE_BYTES = 350L * 1024L * 1024L
    private const val MAX_RETRY_PER_URL = 2

    val BENGALI_PACK = SherpaOnnxPackSpec(
        languageTag = "bn-BD",
        packId = "sherpa-bn-zipformer-vosk-2026-02-09",
        displayNameEn = "Bengali Streaming (INT8)",
        displayNameBn = "বাংলা স্ট্রিমিং (INT8)",
        // Direct release asset CDN URL (bypasses api.github.com 60 req/hr rate limit).
        downloadUrl = "https://github.com/sintaulsiam/lekhani-android/releases/download/voice-models-v1/sherpa-bn-zipformer-int8.tar.bz2",
        approxSizeMb = 24,
        expectedSha256 = "9f75157c9dddf4375c111fcbbfbb2bb10083bd929719e1308c609ee7428e7379",
        mirrorUrls = listOf(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-bn-vosk-2026-02-09.tar.bz2",
        ),
    )

    val ENGLISH_PACK = SherpaOnnxPackSpec(
        languageTag = "en-US",
        packId = "sherpa-en-zipformer-gigaspeech-2023-06-26",
        displayNameEn = "English Streaming (GigaSpeech INT8)",
        displayNameBn = "ইংরেজি স্ট্রিমিং (GigaSpeech INT8)",
        // Direct release asset CDN URL (bypasses api.github.com 60 req/hr rate limit).
        downloadUrl = "https://github.com/sintaulsiam/lekhani-android/releases/download/voice-models-v1/sherpa-en-zipformer-gigaspeech-int8.tar.bz2",
        approxSizeMb = 57,
        expectedSha256 = "0cbb2339dbbd850581c5f66ae0a36b73250f8fb81907e51622d797af1decfaf4",
        mirrorUrls = listOf(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-en-2023-06-26.tar.bz2",
        ),
    )

    fun specForLanguage(languageTag: String): SherpaOnnxPackSpec =
        if (languageTag.startsWith("en", ignoreCase = true)) ENGLISH_PACK else BENGALI_PACK

    fun getPackDir(context: Context, languageTag: String): File {
        val spec = specForLanguage(languageTag)
        val root = LekhaniDictionaryManager.getStorageFilesDir(context)
        return File(root, "$MODEL_DIR_NAME/${spec.packId}")
    }

    /** Returns true when `tokens.txt` and encoder/decoder/joiner ONNX files (int8 or fp32) exist. */
    fun isPackInstalled(context: Context, languageTag: String): Boolean {
        val dir = getPackDir(context, languageTag)
        if (!dir.isDirectory) return false
        val hasTokens = File(dir, "tokens.txt").let { it.isFile && it.length() > 0L }
        val hasEncoder = dir.listFiles().orEmpty().any { it.isFile && it.length() > 0L && it.name.startsWith("encoder") && it.name.endsWith(".onnx") }
        val hasDecoder = dir.listFiles().orEmpty().any { it.isFile && it.length() > 0L && it.name.startsWith("decoder") && it.name.endsWith(".onnx") }
        val hasJoiner = dir.listFiles().orEmpty().any { it.isFile && it.length() > 0L && it.name.startsWith("joiner") && it.name.endsWith(".onnx") }
        return hasTokens && hasEncoder && hasDecoder && hasJoiner
    }

    /** Deletes an installed pack directory to reclaim device storage. */
    fun deletePack(context: Context, languageTag: String): Boolean {
        val dir = getPackDir(context, languageTag)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    /**
     * Downloads and extracts the requested `.tar.bz2` model pack into DPS using HTTPS only.
     * Prefers INT8 weights when present alongside FP32 files to keep on-device footprint small.
     */
    suspend fun downloadAndInstallPack(
        context: Context,
        languageTag: String,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        val spec = specForLanguage(languageTag)
        val targetDir = getPackDir(context, languageTag)
        val parentDir = targetDir.parentFile ?: return@withContext Result.failure(IllegalStateException("Invalid pack directory"))
        parentDir.mkdirs()

        val archiveTmp = File(parentDir, "${spec.packId}.tar.bz2.tmp")
        val stagingDir = File(parentDir, "${spec.packId}.staging")
        try {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            val candidateUrls = listOf(spec.downloadUrl) + spec.mirrorUrls
            var downloadedFromPrimary = false
            var lastError: Exception? = null
            for ((idx, url) in candidateUrls.withIndex()) {
                try {
                    if (archiveTmp.exists()) archiveTmp.delete()
                    downloadWithRateLimitRetry(url, archiveTmp) { frac ->
                        onProgress((frac * 0.80f).coerceIn(0f, 0.80f))
                    }
                    downloadedFromPrimary = (idx == 0)
                    lastError = null
                    break
                } catch (e: Exception) {
                    lastError = e
                    if (e is SecurityException) throw e
                }
            }
            if (lastError != null) {
                throw lastError
            }

            // Pin SHA-256 for primary repacked release asset; fallback upstream archives differ in packaging.
            if (downloadedFromPrimary) {
                spec.expectedSha256?.let { expected ->
                    val actual = computeSha256Hex(archiveTmp)
                    if (!actual.equals(expected, ignoreCase = true)) {
                        return@withContext Result.failure(
                            SecurityException("Voice pack checksum mismatch (expected $expected, got $actual)")
                        )
                    }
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
                return@withContext Result.failure(IllegalStateException("Extracted pack missing required ONNX files"))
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

    private fun downloadWithRateLimitRetry(
        startUrl: String,
        dest: File,
        onProgress: (Float) -> Unit,
    ) {
        var attempt = 0
        while (true) {
            try {
                downloadHttpsWithBoundedRedirects(startUrl, dest, onProgress)
                return
            } catch (e: HttpRetryableException) {
                if (attempt >= MAX_RETRY_PER_URL) throw e
                attempt++
                val sleepMs = (e.retryAfterMs ?: (1500L * attempt)).coerceIn(500L, 10_000L)
                Thread.sleep(sleepMs)
            }
        }
    }

    private class HttpRetryableException(message: String, val retryAfterMs: Long? = null) :
        IllegalStateException(message)

    private fun downloadHttpsWithBoundedRedirects(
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
                    val msg = if (code == 429) {
                        "Download server is temporarily rate-limiting (HTTP 429). Please retry in a moment."
                    } else {
                        "HTTP $code downloading voice pack"
                    }
                    throw HttpRetryableException(msg, retrySec?.times(1000L))
                }
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code downloading voice pack")
                }
                val contentLength = conn.contentLengthLong
                if (contentLength > MAX_ARCHIVE_BYTES) {
                    throw IllegalStateException("Voice pack exceeds max allowed size")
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
                                throw IllegalStateException("Voice pack stream exceeded max size")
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
        throw IllegalStateException("Too many redirects while downloading voice pack")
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
                        if (!isSafeModelFilename(baseName)) continue
                        val isNeeded = baseName == "tokens.txt" ||
                            baseName == "bpe.model" ||
                            (baseName.startsWith("encoder") && baseName.endsWith(".onnx")) ||
                            (baseName.startsWith("decoder") && baseName.endsWith(".onnx")) ||
                            (baseName.startsWith("joiner") && baseName.endsWith(".onnx"))
                        if (!isNeeded) continue
                        val outFile = File(destDir, baseName)
                        FileOutputStream(outFile).buffered(16384).use { out ->
                            tar.copyTo(out)
                        }
                        extracted.add(outFile)
                    }
                }
            }
        }
        // If INT8 weights are present for a component, drop the larger FP32 sibling to save storage.
        for (prefix in listOf("encoder", "decoder", "joiner")) {
            val int8Files = extracted.filter { it.name.startsWith(prefix) && it.name.contains("int8") && it.name.endsWith(".onnx") }
            if (int8Files.isNotEmpty()) {
                extracted.filter { it.name.startsWith(prefix) && !it.name.contains("int8") && it.name.endsWith(".onnx") }
                    .forEach { it.delete() }
            }
        }
    }

    /** Rejects blank names, path separators, traversal segments, and `manifest.json`. */
    fun isSafeModelFilename(name: String): Boolean {
        if (name.isBlank()) return false
        if (name == "manifest.json") return false
        if (name.contains('/') || name.contains('\\') || name.contains("..")) return false
        return true
    }

    /** Computes lowercase hex SHA-256 of a local file without loading the entire file into RAM. */
    fun computeSha256Hex(file: File): String {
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
