package com.example.core

import java.util.Locale

data class FormatRowDisplay(
    val option: MediaFormatOption,
    val title: String,
    val description: String,
    val badge: String? = null,
    val sizeText: String,
    val isEstimated: Boolean,
)

/**
 * Pure presentation helpers mapping ONLY real backend/source [MediaFormatOption]s
 * into the compact Quick Sheet (Image 3) and detailed More Formats screen (Image 4).
 * Never fabricates unavailable formats or fake file sizes.
 */
object FormatPresentation {

    private val heightRegex = Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE)

    fun extractHeight(option: MediaFormatOption): Int? {
        val res = option.resolution?.trim().orEmpty()
        if (res.contains('x', ignoreCase = true)) {
            val h = res.lowercase(Locale.ROOT).substringAfter('x').trimEnd('p').toIntOrNull()
            if (h != null && h > 0) return h
        } else if (res.isNotEmpty()) {
            val h = res.trimEnd('p', 'P').toIntOrNull()
            if (h != null && h > 0) return h
        }
        return heightRegex.find(option.label)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun isMp3(option: MediaFormatOption): Boolean =
        option.ext.equals("mp3", ignoreCase = true) || option.label.contains("mp3", ignoreCase = true)

    private fun isFastNativeAudio(option: MediaFormatOption): Boolean =
        option.kind == "audio" && !isMp3(option)

    fun toDisplay(option: MediaFormatOption): FormatRowDisplay {
        val sizeText = FormatUtils.formatSizeBadge(option.fileSizeBytes, option.isEstimatedSize)
        return if (option.kind == "audio") {
            toAudioDisplay(option, sizeText)
        } else {
            toVideoDisplay(option, sizeText)
        }
    }

    private fun toAudioDisplay(option: MediaFormatOption, sizeText: String): FormatRowDisplay {
        val kbps = option.abrKbps
        val extUpper = option.ext.uppercase(Locale.ROOT).ifBlank { "AUDIO" }
        return if (isMp3(option)) {
            when {
                kbps != null && kbps <= 96 -> FormatRowDisplay(
                    option = option,
                    title = "Classic MP3 (${kbps}K)",
                    description = "Supports Bluetooth speakers, phones, car stereos, smartwatches, etc.",
                    badge = "Low",
                    sizeText = sizeText,
                    isEstimated = option.isEstimatedSize,
                )
                kbps != null && kbps in 97..140 -> FormatRowDisplay(
                    option = option,
                    title = "Classic MP3 (${kbps}K)",
                    description = "Supports Bluetooth speakers, phones, car stereos, smartwatches, etc.",
                    badge = null,
                    sizeText = sizeText,
                    isEstimated = option.isEstimatedSize,
                )
                kbps != null && kbps in 141..224 -> FormatRowDisplay(
                    option = option,
                    title = "Classic MP3",
                    description = "MP3 (${kbps}K), supports Bluetooth speakers, mobile phones, cars, watches, etc.",
                    badge = null,
                    sizeText = sizeText,
                    isEstimated = option.isEstimatedSize,
                )
                kbps != null && kbps >= 225 -> FormatRowDisplay(
                    option = option,
                    title = "Classic MP3 (${kbps}K)",
                    description = "Supports Bluetooth speakers, phones, car stereos, smartwatches, etc.",
                    badge = "Slow",
                    sizeText = sizeText,
                    isEstimated = option.isEstimatedSize,
                )
                else -> FormatRowDisplay(
                    option = option,
                    title = "Classic MP3",
                    description = "MP3 audio, best compatibility across phones, speakers, and cars.",
                    badge = null,
                    sizeText = sizeText,
                    isEstimated = option.isEstimatedSize,
                )
            }
        } else {
            val kbpsLabel = if (kbps != null && kbps > 0) " (${kbps}K)" else ""
            FormatRowDisplay(
                option = option,
                title = "Fast",
                description = "$extUpper$kbpsLabel, best for mobile play",
                badge = null,
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
        }
    }

    private fun toVideoDisplay(option: MediaFormatOption, sizeText: String): FormatRowDisplay {
        val h = extractHeight(option)
        return when {
            h != null && h <= 144 -> FormatRowDisplay(
                option = option,
                title = "Fast (${h}p)",
                description = "Poor video quality",
                badge = "Low",
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
            h != null && h <= 240 -> FormatRowDisplay(
                option = option,
                title = "Fast (${h}p)",
                description = "Low quality for quick play",
                badge = null,
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
            h != null && h <= 480 -> FormatRowDisplay(
                option = option,
                title = "Fast (${h}p)",
                description = "Normal quality for quick play",
                badge = null,
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
            h != null && h <= 720 -> FormatRowDisplay(
                option = option,
                title = "High quality (${h}p)",
                description = "Clear view and quick play",
                badge = null,
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
            h != null && h <= 1080 -> FormatRowDisplay(
                option = option,
                title = "High quality (${h}p)",
                description = "High details for full screen play",
                badge = null,
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
            h != null -> FormatRowDisplay(
                option = option,
                title = "Ultra HD (${h}p)",
                description = "Ultra sharp quality for large screens",
                badge = "Slow",
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
            else -> FormatRowDisplay(
                option = option,
                title = option.label.ifBlank { "Video" },
                description = "${option.ext.uppercase(Locale.ROOT)} video",
                badge = null,
                sizeText = sizeText,
                isEstimated = option.isEstimatedSize,
            )
        }
    }

    /**
     * Quick bottom-sheet choices (Image 3): up to 2 Music rows (Fast + Classic MP3)
     * and up to 2 Video rows (Fast 360p/480p + High quality 720p/best).
     */
    fun buildQuickChoices(formats: List<MediaFormatOption>): Pair<List<FormatRowDisplay>, List<FormatRowDisplay>> {
        val audio = formats.filter { it.kind == "audio" }
        val video = formats.filter { it.kind == "video" }

        val quickAudio = mutableListOf<MediaFormatOption>()
        val fastAudio = audio.firstOrNull { isFastNativeAudio(it) }
        val mp3Options = audio.filter { isMp3(it) }.sortedBy { it.abrKbps ?: 192 }
        val classicMp3 = mp3Options.firstOrNull { (it.abrKbps ?: 0) in 141..224 }
            ?: mp3Options.lastOrNull()

        if (fastAudio != null) quickAudio.add(fastAudio)
        if (classicMp3 != null && classicMp3.formatId != fastAudio?.formatId) {
            quickAudio.add(classicMp3)
        }
        if (quickAudio.isEmpty()) {
            quickAudio.addAll(audio.take(2))
        } else if (quickAudio.size == 1 && audio.size > 1) {
            audio.firstOrNull { it.formatId != quickAudio[0].formatId }?.let(quickAudio::add)
        }

        val quickVideo = mutableListOf<MediaFormatOption>()
        val sortedVideo = video.sortedBy { extractHeight(it) ?: 0 }
        val fastVideo = sortedVideo.firstOrNull { extractHeight(it) == 360 }
            ?: sortedVideo.firstOrNull { (extractHeight(it) ?: 9999) in 240..480 }
            ?: sortedVideo.firstOrNull()
        val highVideo = sortedVideo.firstOrNull { extractHeight(it) == 720 }
            ?: sortedVideo.firstOrNull { (extractHeight(it) ?: 0) in 720..1080 }
            ?: sortedVideo.lastOrNull()

        if (fastVideo != null) quickVideo.add(fastVideo)
        if (highVideo != null && highVideo.formatId != fastVideo?.formatId) {
            quickVideo.add(highVideo)
        }

        return quickAudio.map(::toDisplay) to quickVideo.map(::toDisplay)
    }

    /**
     * Full More Formats choices (Image 4): Fast native audio first, then MP3 ascending by bitrate;
     * Video ascending from lowest resolution (144p) to highest available (1080p/2160p).
     */
    fun buildMoreChoices(formats: List<MediaFormatOption>): Pair<List<FormatRowDisplay>, List<FormatRowDisplay>> {
        val audio = formats.filter { it.kind == "audio" }
        val fastNative = audio.filter { isFastNativeAudio(it) }.sortedBy { it.abrKbps ?: 128 }
        val mp3s = audio.filter { isMp3(it) }.sortedBy { it.abrKbps ?: 192 }
        val orderedAudio = (fastNative + mp3s).distinctBy { it.formatId }

        val orderedVideo = formats
            .filter { it.kind == "video" }
            .sortedBy { extractHeight(it) ?: 0 }
            .distinctBy { it.formatId }

        return orderedAudio.map(::toDisplay) to orderedVideo.map(::toDisplay)
    }

    /** Default radio selection matching Images 3 & 4 (Classic MP3 preferred, else first audio/video). */
    fun defaultSelectedFormat(formats: List<MediaFormatOption>): MediaFormatOption? {
        val (quickAudio, quickVideo) = buildQuickChoices(formats)
        return quickAudio.firstOrNull { isMp3(it.option) }?.option
            ?: quickAudio.firstOrNull()?.option
            ?: quickVideo.lastOrNull()?.option
            ?: formats.firstOrNull()
    }
}
