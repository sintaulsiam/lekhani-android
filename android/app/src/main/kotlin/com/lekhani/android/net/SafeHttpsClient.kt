package com.lekhani.android.net

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.util.Locale

/**
 * Shared HTTPS-only HTTP helper backed solely by [HttpURLConnection] (zero third-party deps).
 *
 * Enforces:
 * - Strict `https://` scheme on initial URL and every redirect target (no HTTPS->HTTP downgrade).
 * - Optional host allowlist (exact hostname or `.suffix` subdomain match).
 * - Manual bounded redirect loop with `instanceFollowRedirects = false`.
 * - Bounded stream reads to prevent unbounded memory allocation.
 */
object SafeHttpsClient {

    const val DEFAULT_MAX_REDIRECTS = 5
    const val DEFAULT_CONNECT_TIMEOUT_MS = 10_000
    const val DEFAULT_READ_TIMEOUT_MS = 30_000

    /**
     * Parses and validates that [rawUrl] uses `https://`, has a non-blank host,
     * and matches [allowedHosts] when provided.
     */
    fun validateHttpsUrl(rawUrl: String, allowedHosts: Set<String>? = null): URL {
        val url = URL(rawUrl)
        if (!url.protocol.equals("https", ignoreCase = true)) {
            throw SecurityException("Refusing non-HTTPS URL scheme: ${url.protocol}")
        }
        val host = url.host
        if (host.isNullOrBlank()) {
            throw SecurityException("Refusing URL with missing host")
        }
        if (!isHostAllowed(host, allowedHosts)) {
            throw SecurityException("Refusing disallowed host: $host")
        }
        return url
    }

    /**
     * Returns true if [allowedHosts] is null, or if [host] matches any entry
     * exactly or via a leading-dot subdomain suffix (e.g. `.githubusercontent.com`).
     */
    fun isHostAllowed(host: String, allowedHosts: Set<String>?): Boolean {
        if (allowedHosts == null) return true
        if (allowedHosts.isEmpty()) return false
        val normalizedHost = host.trim().lowercase(Locale.ROOT)
        if (normalizedHost.isEmpty()) return false
        return allowedHosts.any { rawRule ->
            val rule = rawRule.trim().lowercase(Locale.ROOT)
            if (rule.isEmpty()) {
                false
            } else if (rule.startsWith(".")) {
                normalizedHost.endsWith(rule) && normalizedHost.length > rule.length
            } else {
                normalizedHost == rule
            }
        }
    }

    /**
     * Resolves a redirect `Location` header relative to [baseUrl] and validates
     * HTTPS scheme and [allowedHosts].
     */
    fun resolveRedirectUrl(
        baseUrl: URL,
        locationHeader: String,
        allowedHosts: Set<String>? = null,
    ): URL {
        val trimmed = locationHeader.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("Redirect missing Location header")
        }
        val resolved = URL(baseUrl, trimmed)
        return validateHttpsUrl(resolved.toString(), allowedHosts)
    }

    fun isRedirectStatus(statusCode: Int): Boolean =
        statusCode == HttpURLConnection.HTTP_MOVED_PERM ||
            statusCode == HttpURLConnection.HTTP_MOVED_TEMP ||
            statusCode == HttpURLConnection.HTTP_SEE_OTHER ||
            statusCode == 307 ||
            statusCode == 308

    /**
     * Opens an HTTPS [HttpURLConnection], manually following up to [maxRedirects]
     * redirects while strictly forbidding non-HTTPS targets and disallowed hosts.
     *
     * Throws [IllegalStateException] if the redirect count exceeds [maxRedirects].
     * The caller is responsible for disconnecting the returned connection.
     */
    fun openFollowingRedirects(
        initialUrl: String,
        method: String = "GET",
        connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS,
        headers: Map<String, String> = emptyMap(),
        allowedHosts: Set<String>? = null,
        maxRedirects: Int = DEFAULT_MAX_REDIRECTS,
        checkActive: (() -> Unit)? = null,
    ): HttpURLConnection {
        require(maxRedirects >= 0) { "maxRedirects must be non-negative" }

        var currentUrl = validateHttpsUrl(initialUrl, allowedHosts)
        var redirects = 0

        while (true) {
            checkActive?.invoke()
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }

            try {
                val status = conn.responseCode
                if (!isRedirectStatus(status)) {
                    return conn
                }

                val location = conn.getHeaderField("Location")
                conn.disconnect()

                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect response (HTTP $status) missing Location header")
                }
                if (redirects >= maxRedirects) {
                    throw IllegalStateException("Too many redirects (exceeded limit of $maxRedirects)")
                }

                currentUrl = resolveRedirectUrl(currentUrl, location, allowedHosts)
                redirects++
            } catch (t: Throwable) {
                runCatching { conn.disconnect() }
                throw t
            }
        }
    }

    /**
     * Reads at most [maxBytes] from [input], throwing [IllegalStateException] if the
     * stream produces more than [maxBytes] bytes.
     */
    fun readBytesBounded(input: InputStream, maxBytes: Int): ByteArray {
        require(maxBytes >= 0) { "maxBytes must be non-negative" }
        val out = ByteArrayOutputStream(minOf(4096, maxBytes.coerceAtLeast(16)))
        val buffer = ByteArray(4096)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Response exceeded size limit of $maxBytes bytes")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /**
     * Reads at most [maxBytes] from [input] and decodes the result using [charset].
     */
    fun readTextBounded(
        input: InputStream,
        maxBytes: Int,
        charset: Charset = Charsets.UTF_8,
    ): String = readBytesBounded(input, maxBytes).toString(charset)
}
