package com.example.core.util

import java.util.Locale

/**
 * Helpers for identifying and formatting video items stored inside ProfilePost.imageUrls
 * so posts stay 100% compatible with existing Firestore security rules without adding schema fields.
 */
object PostVideoUtils {
    private val VIDEO_EXTENSIONS = listOf(".mp4", ".mov", ".webm", ".mkv", ".m4v", ".3gp")

    fun isVideoMediaUrl(url: String?): Boolean {
        val clean = url?.trim().orEmpty()
        if (clean.isEmpty()) return false
        val lower = clean.lowercase(Locale.ROOT)
        if (lower.startsWith("data:video/")) return true
        val stripped = lower.substringBefore('?').substringBefore('#')
        if (VIDEO_EXTENSIONS.any { stripped.endsWith(it) }) return true
        if (lower.contains("/video/") || lower.contains("mime=video")) return true
        return false
    }

    fun hasVideoMedia(mediaUrls: List<String>): Boolean = mediaUrls.any { isVideoMediaUrl(it) }

    fun clampVideoAspectRatio(width: Int, height: Int): Float {
        if (width <= 0 || height <= 0) return 16f / 9f
        val raw = width.toFloat() / height.toFloat()
        return raw.coerceIn(0.6f, 1.9f)
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
        }
    }
}
