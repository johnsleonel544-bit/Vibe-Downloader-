package com.example

import com.example.core.FormatUtils
import com.example.core.InputClassification
import com.example.core.MediaPlatform
import com.example.core.UrlAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VybeCoreUnitTest {

    @Test
    fun classifyDirectVideoUrl() {
        val result = UrlAnalyzer.classify("https://example.org/media/sample_video.mp4")
        assertTrue(result is InputClassification.ValidUrl)
        val url = result as InputClassification.ValidUrl
        assertEquals(MediaPlatform.DIRECT_VIDEO, url.platform)
        assertTrue(url.isDirectMedia)
        assertEquals("mp4", url.fileExtension)
    }

    @Test
    fun classifyYouTubePlaylistUrl() {
        val result = UrlAnalyzer.classify("https://www.youtube.com/playlist?list=PL123456")
        assertTrue(result is InputClassification.ValidUrl)
        val url = result as InputClassification.ValidUrl
        assertEquals(MediaPlatform.YOUTUBE, url.platform)
        assertTrue(url.isPlaylist)
        assertFalse(url.isDirectMedia)
    }

    @Test
    fun classifySearchQuery() {
        val result = UrlAnalyzer.classify("lofi hip hop beats")
        assertTrue(result is InputClassification.SearchQuery)
    }

    @Test
    fun blockPrivateAndLoopbackUrls() {
        assertTrue(UrlAnalyzer.classify("http://127.0.0.1/secret") is InputClassification.InvalidOrBlockedUrl)
        assertTrue(UrlAnalyzer.classify("http://192.168.1.5/file.mp4") is InputClassification.InvalidOrBlockedUrl)
        assertTrue(UrlAnalyzer.classify("http://169.254.169.254/latest/meta-data") is InputClassification.InvalidOrBlockedUrl)
        assertTrue(UrlAnalyzer.classify("http://localhost:8080/test.mp4") is InputClassification.InvalidOrBlockedUrl)
    }

    @Test
    fun sanitizeFilenameStripsTraversalAndSpecialChars() {
        val cleaned = UrlAnalyzer.sanitizeFilename("../../etc/passwd:video*?.mp4")
        assertFalse(cleaned.contains("/"))
        assertFalse(cleaned.contains(".."))
        assertFalse(cleaned.contains("*"))
        assertFalse(cleaned.contains("?"))
    }

    @Test
    fun formatBytesAndDurations() {
        assertEquals("1.0 KB", FormatUtils.formatBytes(1024L))
        assertEquals("1:05", FormatUtils.formatDuration(65_000L))
        assertEquals("1:01:01", FormatUtils.formatDuration(3_661_000L))
    }

    @Test
    fun validateBackendUrlPolicy() {
        assertTrue(UrlAnalyzer.isValidBackendUrl("https://api.example.com"))
        assertTrue(UrlAnalyzer.isValidBackendUrl("http://10.0.2.2:8000"))
        assertFalse(UrlAnalyzer.isValidBackendUrl("http://remote-insecure.example.com"))
    }
}
