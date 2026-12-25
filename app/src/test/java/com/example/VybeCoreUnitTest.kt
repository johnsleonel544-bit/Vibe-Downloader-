package com.example

import com.example.core.EngineType
import com.example.core.FormatPresentation
import com.example.core.FormatUtils
import com.example.core.InputClassification
import com.example.core.InspectedMedia
import com.example.core.MediaFormatOption
import com.example.core.MediaPlatform
import com.example.core.UrlAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun extractYouTubeIdsFromWatchShortsAndMix() {
        val (watchVid, watchPl) = UrlAnalyzer.extractYouTubeIds("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDdQw4w9WgXcQ")
        assertEquals("dQw4w9WgXcQ", watchVid)
        assertEquals("RDdQw4w9WgXcQ", watchPl)

        val (shortVid, shortPl) = UrlAnalyzer.extractYouTubeIds("https://youtube.com/shorts/abc123XYZ")
        assertEquals("abc123XYZ", shortVid)
        assertNull(shortPl)

        val (youtuBeVid, _) = UrlAnalyzer.extractYouTubeIds("https://youtu.be/xyz789?t=30")
        assertEquals("xyz789", youtuBeVid)

        val (pureVid, purePl) = UrlAnalyzer.extractYouTubeIds("https://www.youtube.com/playlist?list=PLabc")
        assertNull(pureVid)
        assertEquals("PLabc", purePl)
    }

    @Test
    fun estimateAndFormatFileSizesClearly() {
        // 300s @ 320 kbps = 12,000,000 bytes (~11.4 MB)
        val estAudio = FormatUtils.estimateSizeBytes(300L, 320)
        assertEquals(12_000_000L, estAudio)
        assertEquals("~11.4 MB est.", FormatUtils.formatSizeBadge(estAudio, isEstimated = true))
        assertEquals("11.4 MB", FormatUtils.formatSizeBadge(estAudio, isEstimated = false))
        assertEquals("Size TBD", FormatUtils.formatSizeBadge(null, isEstimated = true))
        assertEquals("1.2B", FormatUtils.formatCompactCount(1_200_000_000L))
        assertEquals("8.6M", FormatUtils.formatCompactCount(8_600_000L))
    }

    @Test
    fun validateGitHubRepoUrls() {
        assertTrue(UrlAnalyzer.isValidGitHubRepoUrl("https://github.com/octocat/vybe-downloader"))
        assertFalse(UrlAnalyzer.isValidGitHubRepoUrl("http://github.com/octocat/vybe-downloader"))
        assertFalse(UrlAnalyzer.isValidGitHubRepoUrl("https://github.com/octocat"))
        assertFalse(UrlAnalyzer.isValidGitHubRepoUrl("https://evil.example.com/octocat/repo"))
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

    @Test
    fun detectVerticalAndShortsMedia() {
        val base = InspectedMedia(
            id = "1",
            sourceUrl = "https://www.youtube.com/watch?v=abc",
            title = "Normal video",
            creator = "Creator",
            platform = MediaPlatform.YOUTUBE,
            durationSec = 120L,
            thumbnailUrl = null,
            description = "",
            engineUsed = EngineType.CLOUD_YTDLP,
            formats = listOf(
                MediaFormatOption("v720", "MP4 · 720p", "mp4", "video", resolution = "1280x720"),
            ),
        )
        assertFalse(base.isVerticalVideo())
        assertTrue(base.copy(sourceUrl = "https://www.youtube.com/shorts/xyz").isVerticalVideo())
        assertTrue(base.copy(sourceUrl = "https://www.instagram.com/reel/abc/", platform = MediaPlatform.INSTAGRAM).isVerticalVideo())
        assertTrue(base.copy(platform = MediaPlatform.TIKTOK).isVerticalVideo())
        assertTrue(base.copy(isVerticalHint = true).isVerticalVideo())
        assertTrue(
            base.copy(
                formats = listOf(
                    MediaFormatOption("vs", "MP4 · 1280p", "mp4", "video", resolution = "720x1280"),
                ),
            ).isVerticalVideo(),
        )
    }

    @Test
    fun formatPresentationBuildsQuickAndMoreChoicesWithoutFabrication() {
        val sampleFormats = listOf(
            MediaFormatOption("v1080", "MP4 · 1080p", "mp4", "video", resolution = "1920x1080", fileSizeBytes = 100_000_000L),
            MediaFormatOption("v720", "MP4 · 720p", "mp4", "video", resolution = "1280x720", fileSizeBytes = 60_000_000L),
            MediaFormatOption("v360", "MP4 · 360p", "mp4", "video", resolution = "640x360", fileSizeBytes = 10_000_000L),
            MediaFormatOption("v144", "MP4 · 144p", "mp4", "video", resolution = "256x144", fileSizeBytes = 3_900_000L),
            MediaFormatOption("a_m4a", "M4A · Best", "m4a", "audio", abrKbps = 128, fileSizeBytes = 2_200_000L),
            MediaFormatOption("a_mp3_70", "MP3 · 70 kbps", "mp3", "audio", abrKbps = 70, fileSizeBytes = 1_000_000L, isEstimatedSize = true),
            MediaFormatOption("a_mp3_160", "MP3 · 160 kbps", "mp3", "audio", abrKbps = 160, fileSizeBytes = 2_400_000L, isEstimatedSize = true),
            MediaFormatOption("a_mp3_320", "MP3 · 320 kbps", "mp3", "audio", abrKbps = 320, fileSizeBytes = 4_800_000L, isEstimatedSize = true),
        )

        val (quickMusic, quickVideo) = FormatPresentation.buildQuickChoices(sampleFormats)
        assertEquals(2, quickMusic.size)
        assertEquals("Fast", quickMusic[0].title)
        assertEquals("Classic MP3", quickMusic[1].title)
        assertEquals(2, quickVideo.size)
        assertEquals("Fast (360p)", quickVideo[0].title)
        assertEquals("High quality (720p)", quickVideo[1].title)

        val (moreMusic, moreVideo) = FormatPresentation.buildMoreChoices(sampleFormats)
        assertEquals(4, moreMusic.size)
        assertEquals("Fast", moreMusic[0].title)
        assertEquals("Low", moreMusic[1].badge)
        assertEquals("Slow", moreMusic[3].badge)
        assertEquals(4, moreVideo.size)
        assertEquals("Fast (144p)", moreVideo[0].title)
        assertEquals("Low", moreVideo[0].badge)
        assertEquals("High quality (1080p)", moreVideo[3].title)

        assertEquals("a_mp3_160", FormatPresentation.defaultSelectedFormat(sampleFormats)?.formatId)
    }
}
