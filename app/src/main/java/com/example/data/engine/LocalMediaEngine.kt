package com.example.data.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import com.example.core.EngineType
import com.example.core.InputClassification
import com.example.core.InspectedMedia
import com.example.core.MediaFormatOption
import com.example.core.UrlAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class LocalMediaCapabilities(
    val supportedRemuxVideoFormats: List<String> = listOf("mp4", "mov"),
    val supportedAudioExtractFormats: List<String> = listOf("m4a", "wav"),
    val nativeFfmpegBundled: Boolean = false,
    val ytdlpEmbedded: Boolean = false,
    val codecSummary: String = "Android MediaExtractor + MediaMuxer + MediaCodec (API ${Build.VERSION.SDK_INT})",
)

data class LocalDownloadResult(
    val file: File,
    val totalBytes: Long,
    val mimeType: String,
    val sha256: String,
)

class LocalMediaEngine(
    private val context: Context,
) {
    val capabilities = LocalMediaCapabilities(
        supportedRemuxVideoFormats = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            listOf("mp4", "mov", "webm")
        } else {
            listOf("mp4", "mov")
        },
        supportedAudioExtractFormats = listOf("m4a", "aac", "wav"),
        nativeFfmpegBundled = false,
        ytdlpEmbedded = false,
    )

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun getOutputDir(subdir: String): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, subdir).apply { if (!exists()) mkdirs() }
    }

    fun getDownloadsDir(): File = getOutputDir("Downloads")
    fun getConvertedDir(): File = getOutputDir("Converted")
    fun getSubtitlesDir(): File = getOutputDir("Subtitles")

    fun supportsLocalConversion(outputExt: String): Boolean {
        val ext = outputExt.lowercase(Locale.ROOT)
        return ext in capabilities.supportedRemuxVideoFormats || ext in capabilities.supportedAudioExtractFormats
    }

    /**
     * Probes a direct media URL using an HTTP HEAD request (falling back to Range GET)
     * to read real Content-Type and Content-Length without fabricating metadata.
     */
    suspend fun inspectDirectUrl(classified: InputClassification.ValidUrl): InspectedMedia =
        withContext(Dispatchers.IO) {
            val headReq = Request.Builder()
                .url(classified.normalizedUrl)
                .head()
                .header("User-Agent", "VYBE-Downloader/1.0 (Android)")
                .build()

            var contentLength = -1L
            var contentType = ""

            runCatching {
                httpClient.newCall(headReq).execute().use { resp ->
                    contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    contentType = resp.header("Content-Type").orEmpty()
                }
            }

            if (contentLength <= 0L) {
                val rangeReq = Request.Builder()
                    .url(classified.normalizedUrl)
                    .header("Range", "bytes=0-0")
                    .header("User-Agent", "VYBE-Downloader/1.0 (Android)")
                    .build()
                runCatching {
                    httpClient.newCall(rangeReq).execute().use { resp ->
                        val cr = resp.header("Content-Range")
                        contentLength = cr?.substringAfterLast('/')?.toLongOrNull()
                            ?: resp.header("Content-Length")?.toLongOrNull()
                            ?: -1L
                        if (contentType.isBlank()) {
                            contentType = resp.header("Content-Type").orEmpty()
                        }
                    }
                }
            }

            val ext = classified.fileExtension ?: when {
                contentType.contains("audio/mpeg") -> "mp3"
                contentType.contains("audio/mp4") || contentType.contains("m4a") -> "m4a"
                contentType.contains("audio/wav") -> "wav"
                contentType.contains("audio/ogg") -> "ogg"
                contentType.contains("video/webm") -> "webm"
                contentType.contains("text/vtt") -> "vtt"
                else -> "mp4"
            }

            val kind = when {
                ext in setOf("mp3", "m4a", "aac", "wav", "flac", "opus", "ogg") -> "audio"
                ext in setOf("srt", "vtt", "ass", "ssa") -> "subtitle"
                else -> "video"
            }

            val rawName = UrlAnalyzer.suggestFilenameFromUrl(classified.normalizedUrl, ext)
            val title = rawName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
                .ifBlank { "Direct Media" }

            InspectedMedia(
                id = UUID.randomUUID().toString(),
                sourceUrl = classified.normalizedUrl,
                title = title,
                creator = classified.host,
                platform = classified.platform,
                durationSec = 0L,
                thumbnailUrl = null,
                description = buildString {
                    append("Direct HTTP media resource")
                    if (contentType.isNotBlank()) append(" • $contentType")
                    if (contentLength > 0) append(" • Resumable byte stream")
                },
                isPlaylist = false,
                engineUsed = EngineType.LOCAL_DIRECT,
                formats = listOf(
                    MediaFormatOption(
                        formatId = "direct-original",
                        label = "Original (${ext.uppercase(Locale.ROOT)})",
                        ext = ext,
                        kind = kind,
                        fileSizeBytes = contentLength.takeIf { it > 0L },
                        directUrl = classified.normalizedUrl,
                    ),
                ),
            )
        }

    /**
     * Streams a real file over HTTP/HTTPS with true byte-level progress, speed metering,
     * cancellation awareness, and HTTP Range resume support.
     */
    suspend fun downloadDirect(
        url: String,
        targetDir: File,
        filename: String,
        authToken: String? = null,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long, speedBps: Long, progress: Float) -> Unit,
    ): LocalDownloadResult = withContext(Dispatchers.IO) {
        if (!targetDir.exists()) targetDir.mkdirs()
        val safeName = UrlAnalyzer.sanitizeFilename(filename)
        val finalFile = File(targetDir, safeName)
        val partFile = File(targetDir, "$safeName.part")

        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", "VYBE-Downloader/1.0 (Android)")
        if (!authToken.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $authToken")
        }
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        val call = httpClient.newCall(reqBuilder.build())
        call.execute().use { response ->
            if (!response.isSuccessful && response.code != 206) {
                throw IllegalStateException("HTTP ${response.code}: ${response.message}")
            }

            val isResumed = response.code == 206 && existingBytes > 0L
            if (!isResumed) {
                existingBytes = 0L
            }

            val body = response.body ?: throw IllegalStateException("Empty HTTP response body")
            val contentLength = body.contentLength()
            val totalBytes = if (contentLength > 0L) existingBytes + contentLength else -1L
            val mimeType = body.contentType()?.toString() ?: "application/octet-stream"

            val raf = RandomAccessFile(partFile, "rw")
            raf.use { output ->
                if (isResumed) {
                    output.seek(existingBytes)
                } else {
                    output.setLength(0L)
                }

                val buffer = ByteArray(16 * 1024)
                var downloaded = existingBytes
                var bytesSinceTick = 0L
                var lastTickMs = System.currentTimeMillis()
                var smoothedSpeed = 0L

                body.byteStream().use { input ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        bytesSinceTick += read

                        val now = System.currentTimeMillis()
                        val elapsed = now - lastTickMs
                        if (elapsed >= 250L) {
                            val instant = (bytesSinceTick * 1000L) / elapsed.coerceAtLeast(1L)
                            smoothedSpeed = if (smoothedSpeed == 0L) instant else ((smoothedSpeed * 7 + instant * 3) / 10)
                            val pct = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                            onProgress(downloaded, totalBytes, smoothedSpeed, pct)
                            bytesSinceTick = 0L
                            lastTickMs = now
                        }
                    }
                }

                val finalTotal = if (totalBytes > 0L) totalBytes else downloaded
                onProgress(downloaded, finalTotal, smoothedSpeed, 1f)
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            val hash = computeSha256(finalFile)
            LocalDownloadResult(
                file = finalFile,
                totalBytes = finalFile.length(),
                mimeType = mimeType,
                sha256 = hash,
            )
        }
    }

    /**
     * Real on-device conversion / audio extraction using Android MediaExtractor + MediaMuxer
     * and MediaCodec (for PCM WAV). Never fakes conversion by renaming extensions.
     */
    suspend fun convertLocalMedia(
        inputUri: Uri,
        outputFilename: String,
        outputFormat: String,
        onProgress: suspend (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val ext = outputFormat.lowercase(Locale.ROOT)
        val safeBase = UrlAnalyzer.sanitizeFilename(outputFilename.substringBeforeLast('.'))
        val outFile = File(getConvertedDir(), "$safeBase.$ext")

        when (ext) {
            "m4a", "aac" -> extractAudioTrackToM4a(inputUri, outFile, onProgress)
            "mp4", "mov" -> remuxVideoContainer(inputUri, outFile, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4, onProgress)
            "webm" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    remuxVideoContainer(inputUri, outFile, MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM, onProgress)
                } else {
                    throw UnsupportedOperationException("WEBM muxing requires Android 8.0+ or Cloud FFmpeg.")
                }
            }
            "wav" -> decodeAudioToWav(inputUri, outFile, onProgress)
            else -> throw UnsupportedOperationException(
                "Encoding to ${ext.uppercase(Locale.ROOT)} requires the Cloud FFmpeg engine."
            )
        }

        outFile
    }

    private suspend fun extractAudioTrackToM4a(
        inputUri: Uri,
        outputFile: File,
        onProgress: suspend (Float) -> Unit,
    ) {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, inputUri, null)
        try {
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) {
                throw IllegalStateException("No audio track found in source file.")
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            if (!mime.contains("mp4a") && !mime.contains("aac")) {
                throw UnsupportedOperationException(
                    "Source audio codec ($mime) cannot be losslessly muxed to M4A locally. Choose WAV or use Cloud FFmpeg."
                )
            }

            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }

            extractor.selectTrack(audioTrackIndex)
            val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            try {
                val muxerTrack = muxer.addTrack(audioFormat)
                muxer.start()

                val maxInputSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
                } else {
                    512 * 1024
                }
                val buffer = ByteBuffer.allocate(maxInputSize)
                val info = MediaCodec.BufferInfo()
                var lastProgress = -1f

                while (true) {
                    currentCoroutineContext().ensureActive()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    muxer.writeSampleData(muxerTrack, buffer, info)
                    if (durationUs > 0L) {
                        val pct = (info.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 0.99f)
                        if (pct - lastProgress >= 0.02f) {
                            onProgress(pct)
                            lastProgress = pct
                        }
                    }
                    extractor.advance()
                }
                muxer.stop()
                onProgress(1f)
            } finally {
                muxer.release()
            }
        } finally {
            extractor.release()
        }
    }

    private suspend fun remuxVideoContainer(
        inputUri: Uri,
        outputFile: File,
        muxerFormat: Int,
        onProgress: suspend (Float) -> Unit,
    ) {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, inputUri, null)
        val muxer = MediaMuxer(outputFile.absolutePath, muxerFormat)
        try {
            val trackMap = mutableMapOf<Int, Int>()
            var maxDurationUs = 0L
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    trackMap[i] = muxer.addTrack(fmt)
                    if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        maxDurationUs = maxOf(maxDurationUs, fmt.getLong(MediaFormat.KEY_DURATION))
                    }
                }
            }
            if (trackMap.isEmpty()) {
                throw IllegalStateException("Source contains no compatible video or audio tracks.")
            }
            muxer.start()
            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()
            var lastProgress = -1f

            while (true) {
                currentCoroutineContext().ensureActive()
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                val dstTrack = trackMap[trackIndex]
                if (dstTrack != null) {
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    muxer.writeSampleData(dstTrack, buffer, info)
                    if (maxDurationUs > 0L) {
                        val pct = (info.presentationTimeUs.toFloat() / maxDurationUs.toFloat()).coerceIn(0f, 0.99f)
                        if (pct - lastProgress >= 0.02f) {
                            onProgress(pct)
                            lastProgress = pct
                        }
                    }
                }
                extractor.advance()
            }
            muxer.stop()
            onProgress(1f)
        } finally {
            runCatching { muxer.release() }
            extractor.release()
        }
    }

    private suspend fun decodeAudioToWav(
        inputUri: Uri,
        outputFile: File,
        onProgress: suspend (Float) -> Unit,
    ) {
        val extractor = MediaExtractor()
        extractor.setDataSource(context, inputUri, null)
        var codec: MediaCodec? = null
        try {
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || format == null) {
                throw IllegalStateException("No audio track found in source file.")
            }

            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var isInputEos = false
            var isOutputEos = false
            var totalPcmBytes = 0L
            var lastProgress = -1f

            FileOutputStream(outputFile).use { fos ->
                // Reserve 44 bytes for RIFF WAVE header
                fos.write(ByteArray(44))

                while (!isOutputEos) {
                    currentCoroutineContext().ensureActive()
                    if (!isInputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx) ?: continue
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                isInputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                val chunk = ByteArray(info.size)
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                outBuf.get(chunk)
                                fos.write(chunk)
                                totalPcmBytes += chunk.size
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if (durationUs > 0L) {
                                val pct = (info.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 0.99f)
                                if (pct - lastProgress >= 0.03f) {
                                    onProgress(pct)
                                    lastProgress = pct
                                }
                            }
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                isOutputEos = true
                            }
                        }
                    }
                }
            }

            writeWavHeader(outputFile, totalPcmBytes, sampleRate, channels, 16)
            onProgress(1f)
        } finally {
            runCatching {
                codec?.stop()
                codec?.release()
            }
            extractor.release()
        }
    }

    private fun writeWavHeader(
        file: File,
        totalAudioLen: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(totalDataLen.toInt())
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16) // PCM chunk size
        header.putShort(1) // AudioFormat PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * bitsPerSample / 8).toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray())
        header.putInt(totalAudioLen.toInt())

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(header.array())
        }
    }

    fun inspectLocalFileMetadata(uri: Uri): Pair<Long, String> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            durationMs to mime
        } catch (_: Exception) {
            0L to ""
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun computeSha256(file: File): String {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(8192)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    digest.update(buf, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    fun calculateFolderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
