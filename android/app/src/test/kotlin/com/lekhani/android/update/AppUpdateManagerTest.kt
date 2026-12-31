package com.lekhani.android.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun parseSha256Digest_acceptsValidPrefixedDigest() {
        val hex = "9130069E9D8069B11E9D32D57205EFC86FB8DE590583B46B9C1BDAD5FE41722B"
        assertEquals(hex.lowercase(), AppUpdateManager.parseSha256Digest("sha256:$hex"))
        assertEquals(hex.lowercase(), AppUpdateManager.parseSha256Digest("  SHA256:$hex  "))
    }

    @Test
    fun parseSha256Digest_rejectsInvalidOrUnsupported() {
        assertNull(AppUpdateManager.parseSha256Digest(null))
        assertNull(AppUpdateManager.parseSha256Digest(""))
        assertNull(AppUpdateManager.parseSha256Digest("md5:d41d8cd98f00b204e9800998ecf8427e"))
        assertNull(AppUpdateManager.parseSha256Digest("sha256:tooshort"))
        assertNull(
            AppUpdateManager.parseSha256Digest(
                "sha256:zzzz069e9d8069b11e9d32d57205efc86fb8de590583b46b9c1bdad5fe41722b"
            )
        )
    }

    @Test
    fun flavorFiltering_distinguishesStandardAndOfflineVoiceApks() {
        assertFalse(AppUpdateManager.isOfflineVoiceApkName("lekhani-v0.4.0-arm64-v8a.apk"))
        assertFalse(AppUpdateManager.isOfflineVoiceApkName("lekhani-v0.4.0-universal.apk"))
        assertTrue(AppUpdateManager.isOfflineVoiceApkName("lekhani-v0.4.0-offline-arm64-v8a.apk"))
        assertTrue(AppUpdateManager.isOfflineVoiceApkName("lekhani-v0.4.0-offline-universal.apk"))
        assertTrue(AppUpdateManager.isOfflineVoiceApkName("lekhani-v0.4.0-offline.apk"))

        assertEquals(
            "lekhani-v0.4.0-arm64-v8a.apk",
            AppUpdateManager.fallbackApkFileName("v0.4.0", "arm64-v8a", isOfflineVoice = false),
        )
        assertEquals(
            "lekhani-v0.4.0-offline-arm64-v8a.apk",
            AppUpdateManager.fallbackApkFileName("v0.4.0", "arm64-v8a", isOfflineVoice = true),
        )
        assertFalse(AppUpdateManager.isVersionNewer("0.4.0", "0.4.0-offline"))
        assertTrue(AppUpdateManager.isVersionNewer("0.4.1", "0.4.0-offline"))
    }

    @Test
    fun voiceCompanionFiltering_distinguishesAndParsesVersion() {
        assertTrue(AppUpdateManager.isVoiceCompanionApkName("lekhani-voice-v0.1.0-arm64-v8a.apk"))
        assertTrue(AppUpdateManager.isVoiceCompanionApkName("lekhani-voice-v0.1.0-universal.apk"))
        assertFalse(AppUpdateManager.isVoiceCompanionApkName("lekhani-v0.4.0-arm64-v8a.apk"))
        assertFalse(AppUpdateManager.isVoiceCompanionApkName("lekhani-v0.4.0-offline-arm64-v8a.apk"))

        assertEquals(
            "0.1.0",
            AppUpdateManager.parseVoiceVersionFromAssetName("lekhani-voice-v0.1.0-arm64-v8a.apk"),
        )
        assertEquals(
            "1.2.3",
            AppUpdateManager.parseVoiceVersionFromAssetName("lekhani-voice-v1.2.3-universal.apk"),
        )
        assertNull(AppUpdateManager.parseVoiceVersionFromAssetName("lekhani-v0.4.0-arm64-v8a.apk"))
        assertTrue(AppUpdateManager.isVersionNewer("0.1.1", "0.1.0"))
        assertFalse(AppUpdateManager.isVersionNewer("0.1.0", "0.1.0"))
    }
}
