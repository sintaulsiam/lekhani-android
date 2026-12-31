package com.lekhani.android.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.lekhani.android.BuildConfig
import com.lekhani.android.net.SafeHttpsClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/**
 * Metadata for a GitHub Release APK.
 */
data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val publishedAt: String,
    val downloadUrl: String,
    val fileName: String,
    val fileSize: Long,
    val htmlUrl: String,
    val expectedSha256: String? = null,
)

/**
 * Observable UI state for the in-app updater.
 */
sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    data class Available(val info: ReleaseInfo, val isNewer: Boolean) : UpdateState()
    data class Downloading(
        val info: ReleaseInfo,
        val progressPercent: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : UpdateState()
    data class ReadyToInstall(val info: ReleaseInfo, val apkFile: File) : UpdateState()
    data class Error(val message: String, val isNetworkError: Boolean = true) : UpdateState()
}

/**
 * AppUpdateManager
 *
 * Provides 100% on-demand, user-initiated update checks and downloads
 * directly from GitHub Releases (sintaulsiam/lekhani-android).
 *
 * Inviolable Privacy Policy:
 * - NEVER sends telemetry, device IDs, typing frequencies, or personal data.
 * - Network access is strictly user-initiated when tapping "Check for Updates" or "Download".
 */
object AppUpdateManager {

    private const val GITHUB_REPO_API = "https://api.github.com/repos/sintaulsiam/lekhani-android/releases/latest"
    private const val GITHUB_LATEST_WEB_URL = "https://github.com/sintaulsiam/lekhani-android/releases/latest"
    private const val GITHUB_DOWNLOAD_BASE = "https://github.com/sintaulsiam/lekhani-android/releases/download"
    private const val USER_AGENT = "Lekhani-Android-Updater"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_API_RESPONSE_BYTES = 1024 * 1024
    private const val MAX_REDIRECTS = 5
    private val GITHUB_ALLOWED_HOSTS = setOf(
        "github.com",
        "api.github.com",
        ".githubusercontent.com",
    )
    const val VOICE_COMPANION_PACKAGE = "com.lekhani.voice"
    private val VOICE_APK_VERSION_REGEX = Regex(
        """lekhani-voice-v([0-9]+\.[0-9]+\.[0-9]+)""",
        RegexOption.IGNORE_CASE,
    )
    private val VOICE_APK_ASSET_REGEX = Regex(
        """lekhani-voice-v[0-9]+\.[0-9]+\.[0-9]+-[a-zA-Z0-9_-]+\.apk""",
        RegexOption.IGNORE_CASE,
    )
    private const val GITHUB_EXPANDED_ASSETS_BASE =
        "https://github.com/sintaulsiam/lekhani-android/releases/expanded_assets"

    @Volatile
    private var cachedEtag: String? = null
    @Volatile
    private var cachedReleaseInfo: ReleaseInfo? = null
    @Volatile
    private var cachedVoiceReleaseInfo: ReleaseInfo? = null
    @Volatile
    private var cachedReleaseJson: String? = null

    private data class CandidateAsset(
        val name: String,
        val url: String,
        val size: Long,
        val sha256: String?,
    )

    private fun selectBestAbiAsset(
        candidatePool: List<CandidateAsset>,
        supportedAbis: Array<String>,
    ): CandidateAsset {
        for (abi in supportedAbis) {
            val match = candidatePool.firstOrNull { it.name.contains(abi, ignoreCase = true) }
            if (match != null) return match
        }
        val universalMatch = candidatePool.firstOrNull {
            it.name.contains("universal", ignoreCase = true) ||
                it.name.contains("latest", ignoreCase = true)
        }
        return universalMatch ?: candidatePool.first()
    }

    private fun fetchLatestReleaseJson(): Result<Pair<JSONObject, Boolean>> {
        var connection: HttpURLConnection? = null
        return try {
            val headers = mutableMapOf(
                "User-Agent" to USER_AGENT,
                "Accept" to "application/vnd.github.v3+json",
            )
            val etag = cachedEtag
            val prevJson = cachedReleaseJson
            if (!etag.isNullOrBlank() && !prevJson.isNullOrBlank()) {
                headers["If-None-Match"] = etag
            }

            connection = SafeHttpsClient.openFollowingRedirects(
                initialUrl = GITHUB_REPO_API,
                method = "GET",
                connectTimeoutMs = CONNECT_TIMEOUT_MS,
                readTimeoutMs = READ_TIMEOUT_MS,
                headers = headers,
                allowedHosts = GITHUB_ALLOWED_HOSTS,
                maxRedirects = MAX_REDIRECTS,
            )

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED && !prevJson.isNullOrBlank()) {
                return Result.success(JSONObject(prevJson) to true)
            }

            val rateRemaining = connection.getHeaderField("X-RateLimit-Remaining")?.trim()
            val isRateLimited = responseCode == 429 ||
                (responseCode == HttpURLConnection.HTTP_FORBIDDEN &&
                    (rateRemaining == "0" || rateRemaining == null))
            if (isRateLimited) {
                return Result.failure(RateLimitedException())
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return Result.failure(
                    IllegalStateException("GitHub API returned HTTP $responseCode")
                )
            }

            val responseBody = connection.inputStream.use {
                SafeHttpsClient.readTextBounded(it, MAX_API_RESPONSE_BYTES)
            }
            val newEtag = connection.getHeaderField("ETag")?.trim()
            val json = JSONObject(responseBody)
            if (!newEtag.isNullOrBlank()) {
                cachedEtag = newEtag
                cachedReleaseJson = responseBody
            }
            Result.success(json to false)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private class RateLimitedException : IllegalStateException(
        "GitHub API rate limit reached (HTTP 403). Try again later or open Releases in browser."
    )

    private fun extractApkAssets(json: JSONObject): List<CandidateAsset> {
        val assetsArray = json.optJSONArray("assets") ?: return emptyList()
        val apkAssets = mutableListOf<CandidateAsset>()
        for (i in 0 until assetsArray.length()) {
            val assetObj = assetsArray.getJSONObject(i)
            val name = assetObj.optString("name", "")
            val url = assetObj.optString("browser_download_url", "")
            val size = assetObj.optLong("size", 0L)
            val sha256 = parseSha256Digest(assetObj.optString("digest", ""))
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                apkAssets.add(CandidateAsset(name, url, size, sha256))
            }
        }
        return apkAssets
    }

    /**
     * Checks GitHub API for the latest release on Dispatchers.IO.
     * Uses ETag conditional requests (304 Not Modified burns zero quota) and
     * automatically falls back to the non-API `releases/latest` redirect when
     * the unauthenticated GitHub REST API is rate-limited (HTTP 403/429).
     */
    suspend fun fetchLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        val apiResult = fetchLatestReleaseJson()
        val (json, fromCache) = apiResult.getOrElse { error ->
            if (error is RateLimitedException) {
                return@withContext fetchLatestViaWebRedirect()
            }
            return@withContext Result.failure(error)
        }
        if (fromCache) {
            cachedReleaseInfo?.let { return@withContext Result.success(it) }
        }

        try {
            val tagName = json.optString("tag_name", "").trim()
            val versionName = tagName.removePrefix("v").removePrefix("V").trim()
            val title = json.optString("name", tagName)
            val notes = json.optString("body", "")
            val publishedAt = json.optString("published_at", "")
            val htmlUrl = json.optString("html_url", "https://github.com/sintaulsiam/lekhani-android/releases")

            val apkAssets = extractApkAssets(json).filterNot { isVoiceCompanionApkName(it.name) }
            if (apkAssets.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No downloadable APK assets found in release $tagName")
                )
            }

            val isOfflineVoice = isOfflineVoiceBuild()
            val flavorFiltered = apkAssets.filter { isOfflineVoiceApkName(it.name) == isOfflineVoice }
            val candidatePool = if (flavorFiltered.isNotEmpty()) {
                flavorFiltered
            } else {
                // Only fall back to unmatched APKs for Standard builds; never silently downgrade Offline Voice.
                if (isOfflineVoice) {
                    return@withContext Result.failure(
                        IllegalStateException("No Offline Voice APK found in release $tagName assets")
                    )
                }
                apkAssets
            }

            val chosen = selectBestAbiAsset(candidatePool, Build.SUPPORTED_ABIS ?: emptyArray())
            val info = ReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                title = title,
                notes = notes,
                publishedAt = publishedAt,
                downloadUrl = chosen.url,
                fileName = chosen.name,
                fileSize = chosen.size,
                htmlUrl = htmlUrl,
                expectedSha256 = chosen.sha256,
            )
            cachedReleaseInfo = info
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks GitHub Releases for the latest Lekhani Voice companion APK matching
     * the device ABI. Reuses the same ETag cache as [fetchLatestRelease].
     */
    suspend fun fetchLatestVoiceRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        val apiResult = fetchLatestReleaseJson()
        val (json, fromCache) = apiResult.getOrElse { error ->
            if (error is RateLimitedException) {
                return@withContext fetchLatestVoiceViaWebFallback()
            }
            return@withContext Result.failure(error)
        }
        if (fromCache) {
            cachedVoiceReleaseInfo?.let { return@withContext Result.success(it) }
        }

        try {
            val tagName = json.optString("tag_name", "").trim()
            val title = json.optString("name", tagName)
            val notes = json.optString("body", "")
            val publishedAt = json.optString("published_at", "")
            val htmlUrl = json.optString("html_url", "https://github.com/sintaulsiam/lekhani-android/releases")

            val voiceAssets = extractApkAssets(json).filter { isVoiceCompanionApkName(it.name) }
            if (voiceAssets.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No Lekhani Voice APK found in release $tagName")
                )
            }

            val chosen = selectBestAbiAsset(voiceAssets, Build.SUPPORTED_ABIS ?: emptyArray())
            val voiceVersion = parseVoiceVersionFromAssetName(chosen.name)
                ?: tagName.removePrefix("v").removePrefix("V").trim()

            val info = ReleaseInfo(
                tagName = "v$voiceVersion",
                versionName = voiceVersion,
                title = "Lekhani Voice v$voiceVersion",
                notes = notes,
                publishedAt = publishedAt,
                downloadUrl = chosen.url,
                fileName = chosen.name,
                fileSize = chosen.size,
                htmlUrl = htmlUrl,
                expectedSha256 = chosen.sha256,
            )
            cachedVoiceReleaseInfo = info
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveLatestTagViaRedirect(): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = SafeHttpsClient.openFollowingRedirects(
                initialUrl = GITHUB_LATEST_WEB_URL,
                method = "HEAD",
                connectTimeoutMs = CONNECT_TIMEOUT_MS,
                readTimeoutMs = READ_TIMEOUT_MS,
                headers = mapOf("User-Agent" to USER_AGENT),
                allowedHosts = GITHUB_ALLOWED_HOSTS,
                maxRedirects = MAX_REDIRECTS,
            )
            val resolvedUrl = conn.url?.toString().orEmpty()
            val marker = "/releases/tag/"
            if (resolvedUrl.contains(marker)) {
                resolvedUrl.substringAfter(marker).substringBefore('?').substringBefore('#').trim()
                    .takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Zero-quota fallback for Lekhani Voice when `api.github.com` is rate-limited:
     * resolves the latest release tag via redirect, scrapes the compact
     * `releases/expanded_assets/<tag>` fragment for exact `lekhani-voice-v*.apk`
     * asset names, and best-effort fetches `SHA256SUMS.txt` for digest verification.
     */
    private fun fetchLatestVoiceViaWebFallback(): Result<ReleaseInfo> {
        val tagName = resolveLatestTagViaRedirect()
            ?: return Result.failure(RateLimitedException())
        var htmlConn: HttpURLConnection? = null
        return try {
            htmlConn = SafeHttpsClient.openFollowingRedirects(
                initialUrl = "$GITHUB_EXPANDED_ASSETS_BASE/$tagName",
                method = "GET",
                connectTimeoutMs = CONNECT_TIMEOUT_MS,
                readTimeoutMs = READ_TIMEOUT_MS,
                headers = mapOf("User-Agent" to USER_AGENT),
                allowedHosts = GITHUB_ALLOWED_HOSTS,
                maxRedirects = MAX_REDIRECTS,
            )
            if (htmlConn.responseCode != HttpURLConnection.HTTP_OK) {
                return Result.failure(
                    IllegalStateException("Could not load release assets (HTTP ${htmlConn.responseCode})")
                )
            }
            val html = htmlConn.inputStream.use {
                SafeHttpsClient.readTextBounded(it, MAX_API_RESPONSE_BYTES)
            }
            val voiceNames = parseVoiceApkNamesFromHtml(html)
            if (voiceNames.isEmpty()) {
                return Result.failure(
                    IllegalStateException("No Lekhani Voice APK found in release $tagName")
                )
            }
            val pool = voiceNames.map { name ->
                CandidateAsset(
                    name = name,
                    url = "$GITHUB_DOWNLOAD_BASE/$tagName/$name",
                    size = 0L,
                    sha256 = null,
                )
            }
            val chosen = selectBestAbiAsset(pool, Build.SUPPORTED_ABIS ?: emptyArray())
            val voiceVersion = parseVoiceVersionFromAssetName(chosen.name)
                ?: tagName.removePrefix("v").removePrefix("V").trim()
            val expectedSha256 = fetchSha256FromSums(tagName, chosen.name)

            val info = ReleaseInfo(
                tagName = "v$voiceVersion",
                versionName = voiceVersion,
                title = "Lekhani Voice v$voiceVersion",
                notes = "",
                publishedAt = "",
                downloadUrl = chosen.url,
                fileName = chosen.name,
                fileSize = 0L,
                htmlUrl = "https://github.com/sintaulsiam/lekhani-android/releases/tag/$tagName",
                expectedSha256 = expectedSha256,
            )
            cachedVoiceReleaseInfo = info
            Result.success(info)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            htmlConn?.disconnect()
        }
    }

    private fun fetchSha256FromSums(tagName: String, fileName: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = SafeHttpsClient.openFollowingRedirects(
                initialUrl = "$GITHUB_DOWNLOAD_BASE/$tagName/SHA256SUMS.txt",
                method = "GET",
                connectTimeoutMs = CONNECT_TIMEOUT_MS,
                readTimeoutMs = READ_TIMEOUT_MS,
                headers = mapOf("User-Agent" to USER_AGENT),
                allowedHosts = GITHUB_ALLOWED_HOSTS,
                maxRedirects = MAX_REDIRECTS,
            )
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val text = conn.inputStream.use { SafeHttpsClient.readTextBounded(it, 64 * 1024) }
            parseSha256ForAsset(text, fileName)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseVoiceApkNamesFromHtml(html: String): List<String> =
        VOICE_APK_ASSET_REGEX.findAll(html).map { it.value }.distinct().toList()

    internal fun parseSha256ForAsset(sumsText: String, fileName: String): String? {
        for (line in sumsText.lineSequence()) {
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size >= 2 && parts[1].removePrefix("*").equals(fileName, ignoreCase = true)) {
                val hex = parts[0]
                if (hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                    return hex.lowercase()
                }
            }
        }
        return null
    }

    /**
     * Fallback update check using `github.com/.../releases/latest`, which redirects
     * to `.../releases/tag/<tag>` without consuming the 60/hr GitHub REST API quota.
     */
    private fun fetchLatestViaWebRedirect(): Result<ReleaseInfo> {
        val tagName = resolveLatestTagViaRedirect()
            ?: return Result.failure(RateLimitedException())
        val versionName = tagName.removePrefix("v").removePrefix("V").trim()
        val primaryAbi = (Build.SUPPORTED_ABIS ?: emptyArray())
            .firstOrNull { it in setOf("arm64-v8a", "armeabi-v7a", "x86_64") }
            ?: "universal"
        val fileName = fallbackApkFileName(tagName, primaryAbi, isOfflineVoiceBuild())
        val downloadUrl = "$GITHUB_DOWNLOAD_BASE/$tagName/$fileName"
        return Result.success(
            ReleaseInfo(
                tagName = tagName,
                versionName = versionName,
                title = "Lekhani Android $tagName",
                notes = "",
                publishedAt = "",
                downloadUrl = downloadUrl,
                fileName = fileName,
                fileSize = 0L,
                htmlUrl = "https://github.com/sintaulsiam/lekhani-android/releases/tag/$tagName",
                expectedSha256 = null,
            )
        )
    }

    internal fun isOfflineVoiceBuild(): Boolean =
        BuildConfig.FLAVOR.equals("offlineVoice", ignoreCase = true) ||
            BuildConfig.VERSION_NAME.contains("-offline", ignoreCase = true)

    internal fun isOfflineVoiceApkName(fileName: String): Boolean =
        fileName.contains("-offline-", ignoreCase = true) ||
            fileName.contains("-offline.", ignoreCase = true)

    internal fun isVoiceCompanionApkName(fileName: String): Boolean =
        fileName.startsWith("lekhani-voice-", ignoreCase = true) &&
            fileName.endsWith(".apk", ignoreCase = true)

    internal fun parseVoiceVersionFromAssetName(fileName: String): String? =
        VOICE_APK_VERSION_REGEX.find(fileName)?.groupValues?.getOrNull(1)

    fun getInstalledPackageVersion(context: Context, packageName: String): String? = runCatching {
        context.packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull()

    internal fun fallbackApkFileName(
        tagName: String,
        primaryAbi: String,
        isOfflineVoice: Boolean,
    ): String = if (isOfflineVoice) {
        "lekhani-$tagName-offline-$primaryAbi.apk"
    } else {
        "lekhani-$tagName-$primaryAbi.apk"
    }

    /**
     * Determines whether [remoteVersion] is newer than [currentVersion].
     * Parses numeric semver segments (e.g. "0.3.1" > "0.3.0").
     */
    fun isVersionNewer(
        remoteVersion: String,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val currentParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(versionStr: String): List<Int> {
        val cleaned = versionStr.trim()
            .removePrefix("v").removePrefix("V")
            .substringBefore("-").substringBefore("+")
        return cleaned.split(".").mapNotNull { it.toIntOrNull() }
    }

    /**
     * Streams APK download to cacheDir/updates/ atomically, reporting progress.
     */
    suspend fun downloadApk(
        context: Context,
        info: ReleaseInfo,
        expectedPackageName: String = context.packageName,
        onProgress: (progressPercent: Int, bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updateDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val filePrefix = if (expectedPackageName == VOICE_COMPANION_PACKAGE) "LekhaniVoice" else "Lekhani"
        val tempFile = File(updateDir, "${filePrefix}_download.tmp")
        val targetFile = File(updateDir, "${filePrefix}-${info.versionName}.apk")

        if (tempFile.exists()) {
            tempFile.delete()
        }

        var connection: HttpURLConnection? = null
        var inputStream: InputStream? = null
        var outputStream: FileOutputStream? = null

        try {
            val currentJob = coroutineContext[Job]
            val finalConn = SafeHttpsClient.openFollowingRedirects(
                initialUrl = info.downloadUrl,
                method = "GET",
                connectTimeoutMs = CONNECT_TIMEOUT_MS,
                readTimeoutMs = READ_TIMEOUT_MS,
                headers = mapOf("User-Agent" to USER_AGENT),
                allowedHosts = GITHUB_ALLOWED_HOSTS,
                maxRedirects = MAX_REDIRECTS,
                checkActive = { currentJob?.ensureActive() },
            )
            connection = finalConn
            val downloadStatus = finalConn.responseCode
            if (downloadStatus != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(
                    IllegalStateException("Download failed with HTTP $downloadStatus")
                )
            }

            val contentLength = finalConn.contentLengthLong.takeIf { it > 0 } ?: info.fileSize
            inputStream = finalConn.inputStream
            outputStream = FileOutputStream(tempFile)

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(32 * 1024)
            var totalRead = 0L
            var lastProgressTime = 0L

            while (true) {
                coroutineContext.ensureActive()
                val read = inputStream.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
                outputStream.write(buffer, 0, read)
                totalRead += read

                val now = System.currentTimeMillis()
                if (now - lastProgressTime >= 100 || totalRead == contentLength) {
                    lastProgressTime = now
                    val percent = if (contentLength > 0) {
                        ((totalRead * 100) / contentLength).toInt().coerceIn(0, 100)
                    } else 0
                    onProgress(percent, totalRead, contentLength)
                }
            }

            outputStream.flush()
            outputStream.close()
            outputStream = null

            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
            val expectedSha256 = info.expectedSha256
            if (!expectedSha256.isNullOrEmpty() && !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                tempFile.delete()
                return@withContext Result.failure(
                    SecurityException("Security verification failed: APK SHA-256 mismatch.")
                )
            }

            // Atomically move temp file to target file
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            // Verify downloaded APK integrity and signing certificate match
            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val sigFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val archiveInfo = pm.getPackageArchiveInfo(targetFile.absolutePath, sigFlags)
            if (archiveInfo == null) {
                targetFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Downloaded APK file is corrupt or invalid.")
                )
            }

            if (archiveInfo.packageName != expectedPackageName) {
                targetFile.delete()
                val msg = if (expectedPackageName == context.packageName &&
                    context.packageName.endsWith(".debug") &&
                    archiveInfo.packageName == "com.lekhani.android"
                ) {
                    "Cannot install release APK over a debug build (${context.packageName}). Install the release APK manually."
                } else {
                    "Security verification failed: package name ${archiveInfo.packageName} does not match $expectedPackageName"
                }
                return@withContext Result.failure(SecurityException(msg))
            }

            val installedInfo = runCatching {
                pm.getPackageInfo(expectedPackageName, sigFlags)
            }.getOrNull()
            if (installedInfo != null) {
                val installedSigs = extractSigningCertSha256s(installedInfo)
                val archiveSigs = extractSigningCertSha256s(archiveInfo)
                if (installedSigs.isNotEmpty() && (archiveSigs.isEmpty() || installedSigs.intersect(archiveSigs).isEmpty())) {
                    targetFile.delete()
                    return@withContext Result.failure(
                        SecurityException("Security verification failed: APK signing certificate does not match installed app.")
                    )
                }
            }

            Result.success(targetFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        } finally {
            try { inputStream?.close() } catch (_: Exception) {}
            try { outputStream?.close() } catch (_: Exception) {}
            connection?.disconnect()
        }
    }

    /**
     * Checks if the app currently has permission to install unknown APKs.
     */
    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    /**
     * Launches the system settings screen for "Install Unknown Apps".
     */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    internal fun parseSha256Digest(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val hex = if (trimmed.startsWith("sha256:", ignoreCase = true)) {
            trimmed.substringAfter(':')
        } else {
            return null
        }
        if (hex.length != 64 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return null
        }
        return hex.lowercase()
    }

    @Suppress("DEPRECATION")
    private fun extractSigningCertSha256s(pkgInfo: android.content.pm.PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.let { info ->
                if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
            }
        } else {
            pkgInfo.signatures
        } ?: return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return signatures.mapTo(mutableSetOf()) { sig ->
            md.reset()
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }

    /**
     * Triggers the Android PackageInstaller to update Lekhani.
     */
    fun triggerInstall(context: Context, apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.exists()) {
                return Result.failure(IllegalStateException("APK file not found at ${apkFile.absolutePath}"))
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !canInstallPackages(context)) {
                openInstallPermissionSettings(context)
                return Result.failure(
                    SecurityException("Permission to install unknown packages is required. Please grant it in Settings.")
                )
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(installIntent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
