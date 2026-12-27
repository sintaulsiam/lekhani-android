package com.lekhani.android.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
