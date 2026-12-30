package com.lekhani.android.data.dictionary

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * LekhaniAssetInstaller
 *
 * Automatically unpacks bundled offline dictionaries, language models, and
 * layouts from APK assets into internal application storage on first launch.
 *
 * Adheres strictly to offline-first principles (100% on-device offline storage, zero network).
 */
object LekhaniAssetInstaller {
    private const val TAG = "LekhaniAssetInstaller"

    private val BUNDLED_DICTIONARIES = listOf(
        // ── Core Bengali dictionary (binary primary) ─────────────────────────
        "dictionary.bin",       // 5.0 MB  – PrefixTrie; primary path, always used
        "skeleton_index.bin",   // 2.0 MB  – Zero-copy mmap consonant skeleton index (LKSK v2)
        // ── Language models ──────────────────────────────────────────────────
        "bengali_lm.bin",       // 5.1 MB  – N-gram LM; required for scoring
        "english_lm.bin",       //  40 KB  – English N-gram LM
        // ── Neural GRU predictor (v2 binary pair, preferred) ─────────────────
        "bengali_gru_v2.bin",   // 592 KB  – MicroGruModel weights v2
        "bengali_vocab_v2.json", //  68 KB  – BPE vocabulary paired with gru_v2
        "seq2seq_transliterator_int8.bin", // 194 KB – INT8 Seq2Seq neural transliterator (fallback)
        "transformer_pro_int8.bin",        // 847 KB – INT8 char-level Transformer transliterator (primary)
        "pragyan_unit_lm.bin",             // 1.4 MB – Order-4 Joint Unit LM (Pragyan decoder)
        // NOTE: v1 pair (bengali_gru.bin + bengali_vocab.bin) and dev JSON pair
        //       (neural_weights.json + neural_vocab.json) are intentionally omitted.
        //       The engine selects v2 first; v1/JSON are never reached when v2 is present.
        // ── Phonetic overrides (binary only) ─────────────────────────────────
        "phonetic_overrides.bin", // 916 KB – Supervised overrides; binary always present
        // NOTE: phonetic_overrides.json (1.8 MB) is omitted — it is only a fallback
        //       when the .bin is absent, which never happens in production.
        "bengali_spellfix.bin",   // 132 KB – Zero-copy LKSF v1 Bengali spelling suggestions
        // ── Lightweight data files ────────────────────────────────────────────
        "autocorrect.json",     //  72 KB  – Autocorrect rules (also embedded via include_bytes!)
        "suffix.json",          //  24 KB  – Morphological suffixes (also embedded via include_bytes!)
        "rank_weights_v2.json", //   4 KB  – Perceptron rank weights
        // ── English dictionary ────────────────────────────────────────────────
        "english_dict.bin"      // 996 KB  – English PrefixTrie for QWERTY mode
    )

    private val BUNDLED_LAYOUTS = listOf(
        "avrophonetic.json",
        "National_Jatiya.json",
        "Probhat.json"
    )

    /**
     * Synchronously installs dictionaries and layouts to context.filesDir (and DPS) if not already present.
     */
    fun installAssetsIfNeeded(context: Context) {
        // Fast-path stamp check: skip opening 22 APK asset streams on every cold boot
        // when the app binary hasn't changed since the last verified unpack.
        val currentStamp = computeInstallStamp(context)
        val markerFile = File(context.filesDir, "dictionaries/dictionary.bin")
        val stampPrefs = try {
            val dpsContext = context.createDeviceProtectedStorageContext()
            dpsContext.getSharedPreferences("lekhani_asset_stamp", Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
        if (currentStamp.isNotEmpty() &&
            stampPrefs?.getString("stamp", "") == currentStamp &&
            markerFile.exists() &&
            markerFile.length() > 0L
        ) {
            return
        }

        val targetRoots = mutableListOf<File>()
        targetRoots.add(context.filesDir)
        try {
            val dps = context.createDeviceProtectedStorageContext()
            if (dps.filesDir != null && dps.filesDir.absolutePath != context.filesDir.absolutePath) {
                targetRoots.add(dps.filesDir)
            }
        } catch (_: Exception) {}

        val regularManifest = mapOf(
            "dictionaries" to BUNDLED_DICTIONARIES,
            "layouts" to BUNDLED_LAYOUTS
        )
        val dpsManifest = mapOf(
            // Lean Direct Boot profile: lock screen only needs English & layouts for PIN/password entry.
            "dictionaries" to listOf("english_dict.bin", "english_lm.bin"),
            "layouts" to BUNDLED_LAYOUTS
        )

        for (rootDir in targetRoots) {
            val isDps = rootDir.absolutePath.contains("user_de")
            val currentManifest = if (isDps) dpsManifest else regularManifest

            for ((subDir, defaultFiles) in currentManifest) {
                val targetDir = File(rootDir, subDir)
                if (!targetDir.exists()) {
                    targetDir.mkdirs()
                }

                // Strict whitelist: only install explicitly declared files
                val filesToUnpack = defaultFiles

                for (assetName in filesToUnpack) {
                    val targetFile = File(targetDir, assetName)
                    val assetLength = try {
                        context.assets.openFd("$subDir/$assetName").use { it.length }
                    } catch (_: Exception) {
                        try {
                            context.assets.open("$subDir/$assetName").use { it.available().toLong() }
                        } catch (_: Exception) {
                            -1L
                        }
                    }
                    val needsUnpack = !targetFile.exists() || targetFile.length() == 0L || (assetLength > 0L && targetFile.length() != assetLength)
                    if (needsUnpack) {
                        val tmpFile = File(targetDir, "$assetName.tmp.${System.currentTimeMillis()}")
                        try {
                            context.assets.open("$subDir/$assetName").use { input ->
                                FileOutputStream(tmpFile).use { output ->
                                    input.copyTo(output)
                                }
                            }
                            if (!tmpFile.renameTo(targetFile)) {
                                tmpFile.copyTo(targetFile, overwrite = true)
                                tmpFile.delete()
                            }
                            Log.d(TAG, "Unpacked asset: $subDir/$assetName (${targetFile.length()} bytes) to ${targetFile.absolutePath}")
                        } catch (e: IOException) {
                            tmpFile.delete()
                            Log.w(TAG, "Could not open asset $subDir/$assetName: ${e.message}")
                        }
                    }
                }
            }
        }
        if (currentStamp.isNotEmpty() && markerFile.exists() && markerFile.length() > 0L) {
            stampPrefs?.edit()?.putString("stamp", currentStamp)?.apply()
        }
    }

    private fun computeInstallStamp(context: Context): String = try {
        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        "${pkgInfo.lastUpdateTime}:${pkgInfo.versionName}:${BUNDLED_DICTIONARIES.size}"
    } catch (_: Exception) {
        ""
    }

    /**
     * Asynchronously install assets in the background to keep UI startup snappy.
     */
    suspend fun installAssetsAsync(context: Context) = withContext(Dispatchers.IO) {
        installAssetsIfNeeded(context)
    }
}
