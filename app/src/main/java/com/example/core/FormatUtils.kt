package com.example.core

import java.util.Locale

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        return if (index == 0) "${bytes} B"
        else if (value >= 100.0 && index >= 2) String.format(Locale.US, "%.0f %s", value, units[index])
        else String.format(Locale.US, "%.1f %s", value, units[index])
    }

    /** Estimate media file size in bytes from duration and total bitrate (kbps). */
    fun estimateSizeBytes(durationSec: Long, bitrateKbps: Int): Long? {
        if (durationSec <= 0L || bitrateKbps <= 0) return null
        return (durationSec * bitrateKbps.toLong() * 1000L) / 8L
    }

    /** Estimate video+audio file size based on resolution height when source omits size. */
    fun estimateVideoSizeBytes(durationSec: Long, height: Int?): Long? {
        if (durationSec <= 0L || height == null || height <= 0) return null
        val totalKbps = when {
            height >= 2160 -> 14_000
            height >= 1440 -> 8_500
            height >= 1080 -> 4_500
            height >= 720 -> 2_200
            height >= 480 -> 1_100
            height >= 360 -> 650
            else -> 380
        }
        return estimateSizeBytes(durationSec, totalKbps)
    }

    /** Format exact vs estimated size clearly (e.g., "245 MB" vs "~12 MB est."). */
    fun formatSizeBadge(bytes: Long?, isEstimated: Boolean): String {
        if (bytes == null || bytes <= 0L) return "Size TBD"
        val formatted = formatBytes(bytes)
        return if (isEstimated) "~$formatted est." else formatted
    }

    fun formatCompactCount(count: Long?): String {
        if (count == null || count <= 0L) return ""
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        if (bytesPerSecond <= 0L) return ""
        return "${formatBytes(bytesPerSecond)}/s"
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatDurationSeconds(seconds: Long): String = formatDuration(seconds * 1000L)

    fun formatRelativeTime(timestampMs: Long): String {
        val diff = System.currentTimeMillis() - timestampMs
        val seconds = diff / 1000L
        val minutes = seconds / 60L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            seconds < 60 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> {
                val cal = java.text.SimpleDateFormat("MMM d", Locale.US)
                cal.format(java.util.Date(timestampMs))
            }
        }
    }

    fun formatEta(remainingBytes: Long, speedBytesPerSec: Long): String {
        if (remainingBytes <= 0L || speedBytesPerSec <= 0L) return ""
        val seconds = remainingBytes / speedBytesPerSec
        return when {
            seconds < 60 -> "${seconds}s left"
            seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s left"
            else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m left"
        }
    }
}
