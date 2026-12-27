package com.lekhani.android.net

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.URL

class SafeHttpsClientTest {

    private val githubHosts = setOf("github.com", "api.github.com", ".githubusercontent.com")

    @Test
    fun `validateHttpsUrl accepts valid https url and matching allowlist`() {
        val exact = SafeHttpsClient.validateHttpsUrl(
            "https://api.github.com/repos/sintaulsiam/lekhani-android/releases/latest",
            githubHosts,
        )
        assertEquals("api.github.com", exact.host)

        val subdomain = SafeHttpsClient.validateHttpsUrl(
            "https://objects.githubusercontent.com/releases/app.apk",
            githubHosts,
        )
        assertEquals("objects.githubusercontent.com", subdomain.host)
    }

    @Test(expected = SecurityException::class)
    fun `validateHttpsUrl rejects http scheme`() {
        SafeHttpsClient.validateHttpsUrl("http://api.github.com/repos", githubHosts)
    }

    @Test(expected = SecurityException::class)
    fun `validateHttpsUrl rejects non-http scheme`() {
        SafeHttpsClient.validateHttpsUrl("ftp://github.com/file")
    }

    @Test(expected = SecurityException::class)
    fun `validateHttpsUrl rejects disallowed host`() {
        SafeHttpsClient.validateHttpsUrl("https://evil.example.com/app.apk", githubHosts)
    }

    @Test
    fun `isHostAllowed checks exact and suffix rules strictly`() {
        assertTrue(SafeHttpsClient.isHostAllowed("github.com", null))
        assertTrue(SafeHttpsClient.isHostAllowed("GITHUB.COM", githubHosts))
        assertTrue(SafeHttpsClient.isHostAllowed("raw.githubusercontent.com", githubHosts))
        assertFalse(SafeHttpsClient.isHostAllowed(".githubusercontent.com", githubHosts))
        assertFalse(SafeHttpsClient.isHostAllowed("githubusercontent.com", githubHosts))
        assertFalse(SafeHttpsClient.isHostAllowed("evilgithub.com", githubHosts))
        assertFalse(SafeHttpsClient.isHostAllowed("github.com", emptySet()))
    }

    @Test
    fun `resolveRedirectUrl resolves relative and allowed absolute redirects`() {
        val base = URL("https://github.com/sintaulsiam/lekhani-android/releases/download/v1/app.apk")

        val relative = SafeHttpsClient.resolveRedirectUrl(base, "/other/path.apk", githubHosts)
        assertEquals("https://github.com/other/path.apk", relative.toString())

        val absolute = SafeHttpsClient.resolveRedirectUrl(
            base,
            "https://objects.githubusercontent.com/bucket/app.apk",
            githubHosts,
        )
        assertEquals("objects.githubusercontent.com", absolute.host)
    }

    @Test(expected = SecurityException::class)
    fun `resolveRedirectUrl rejects https to http downgrade`() {
        val base = URL("https://github.com/release")
        SafeHttpsClient.resolveRedirectUrl(base, "http://objects.githubusercontent.com/app.apk", githubHosts)
    }

    @Test(expected = SecurityException::class)
    fun `resolveRedirectUrl rejects redirect to disallowed host`() {
        val base = URL("https://github.com/release")
        SafeHttpsClient.resolveRedirectUrl(base, "https://attacker.example/app.apk", githubHosts)
    }

    @Test(expected = IllegalStateException::class)
    fun `resolveRedirectUrl rejects blank location`() {
        val base = URL("https://github.com/release")
        SafeHttpsClient.resolveRedirectUrl(base, "   ", githubHosts)
    }

    @Test
    fun `isRedirectStatus matches standard redirect codes only`() {
        listOf(301, 302, 303, 307, 308).forEach { code ->
            assertTrue("Expected $code to be redirect", SafeHttpsClient.isRedirectStatus(code))
        }
        listOf(200, 204, 400, 403, 404, 500).forEach { code ->
            assertFalse("Expected $code not to be redirect", SafeHttpsClient.isRedirectStatus(code))
        }
    }

    @Test
    fun `readBytesBounded succeeds at exact limit`() {
        val data = "hello".toByteArray(Charsets.UTF_8)
        val result = SafeHttpsClient.readBytesBounded(ByteArrayInputStream(data), data.size)
        assertArrayEquals(data, result)
    }

    @Test(expected = IllegalStateException::class)
    fun `readBytesBounded throws when stream exceeds limit`() {
        val data = "hello!".toByteArray(Charsets.UTF_8)
        SafeHttpsClient.readBytesBounded(ByteArrayInputStream(data), 5)
    }

    @Test
    fun `readTextBounded decodes utf8 within limit`() {
        val text = "লেখনী"
        val result = SafeHttpsClient.readTextBounded(
            ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)),
            maxBytes = 64,
        )
        assertEquals(text, result)
    }
}
