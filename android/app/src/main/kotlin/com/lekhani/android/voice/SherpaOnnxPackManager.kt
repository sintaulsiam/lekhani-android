package com.lekhani.android.voice

import android.content.Context
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import java.io.File
import java.security.MessageDigest

/**
 * Metadata describing an optional downloadable Sherpa-ONNX streaming ASR pack.
 */
data class SherpaOnnxPackSpec(
    val languageTag: String,
    val packId: String,
    val displayNameEn: String,
    val displayNameBn: String,
    val requiredFiles: List<String>,
    val approxSizeMb: Int,
)

/**
 * Manages optional on-device Sherpa-ONNX voice model packs in Device Protected Storage (DPS).
 *
 * Security & Privacy Guardrails:
 * - Zero telemetry: models run 100% locally once installed.
 * - Strict filename validation: rejects blanks, slashes, backslashes, and parent traversal (`..`).
 * - SHA-256 verification helper for verified pack installation.
 * - Uses DPS storage so IME access remains consistent across Direct Boot & processes.
 */
object SherpaOnnxPackManager {

    const val MODEL_DIR_NAME = "asr_models/sherpa_onnx"

    val BENGALI_PACK = SherpaOnnxPackSpec(
        languageTag = "bn-BD",
        packId = "sherpa-bn-zipformer-int8",
        displayNameEn = "Bengali Offline Voice (Sherpa-ONNX)",
        displayNameBn = "বাংলা অফলাইন ভয়েস (Sherpa-ONNX)",
        requiredFiles = listOf("encoder.int8.onnx", "decoder.int8.onnx", "joiner.int8.onnx", "tokens.txt"),
        approxSizeMb = 45,
    )

    val ENGLISH_PACK = SherpaOnnxPackSpec(
        languageTag = "en-US",
        packId = "sherpa-en-zipformer-int8",
        displayNameEn = "English Offline Voice (Sherpa-ONNX)",
        displayNameBn = "ইংরেজি অফলাইন ভয়েস (Sherpa-ONNX)",
        requiredFiles = listOf("encoder.int8.onnx", "decoder.int8.onnx", "joiner.int8.onnx", "tokens.txt"),
        approxSizeMb = 42,
    )

    fun specForLanguage(languageTag: String): SherpaOnnxPackSpec =
        if (languageTag.startsWith("en", ignoreCase = true)) ENGLISH_PACK else BENGALI_PACK

    fun getPackDir(context: Context, languageTag: String): File {
        val spec = specForLanguage(languageTag)
        val root = LekhaniDictionaryManager.getStorageFilesDir(context)
        return File(root, "$MODEL_DIR_NAME/${spec.packId}")
    }

    /** Returns true only when every required ONNX file and `tokens.txt` exist and are non-empty. */
    fun isPackInstalled(context: Context, languageTag: String): Boolean {
        val spec = specForLanguage(languageTag)
        val dir = getPackDir(context, languageTag)
        if (!dir.isDirectory) return false
        return spec.requiredFiles.all { fileName ->
            isSafeModelFilename(fileName) && File(dir, fileName).let { it.isFile && it.length() > 0L }
        }
    }

    /** Deletes an installed pack directory to reclaim device storage. */
    fun deletePack(context: Context, languageTag: String): Boolean {
        val dir = getPackDir(context, languageTag)
        return if (dir.exists()) dir.deleteRecursively() else true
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
