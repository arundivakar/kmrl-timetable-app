package com.example.kmrltimetable.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {
    @Test
    fun releaseNotes_areShownWithoutMarkdown() {
        val notes = "### 📲 Added\n- **In-App Updates**: See [docs](https://example.com)\n\n---\n**Full Changelog**: https://example.com/compare"
        assertEquals("📲 Added\n• In-App Updates: See docs", AppUpdateManager.plainReleaseNotes(notes))
        assertEquals("", AppUpdateManager.plainReleaseNotes("null"))
    }

    @Test
    fun publishedAndTestVersions_areOfferedThisRelease() {
        assertTrue(AppUpdateManager.isVersionNewer("5.5.0", "5.4.1"))
        assertTrue(AppUpdateManager.isVersionNewer("5.5.0", "5.4.2"))
        assertFalse(AppUpdateManager.isVersionNewer("5.5.0", "5.5.0"))
    }

    @Test
    fun onlyHttpsApkLinks_areDownloadedInTheApp() {
        assertTrue(ApkUpdater.canDownload("https://github.com/x/releases/download/v5.5.0/app.apk"))
        assertFalse(ApkUpdater.canDownload("https://github.com/x/releases/tag/v5.5.0"))
        assertFalse(ApkUpdater.canDownload("http://github.com/x/app.apk"))
    }
}
