package com.example.core.util

import android.net.Uri
import java.util.UUID

/**
 * Compact album metadata stored inside Firestore's existing `mediaName` field
 * so each photo remains its own Firestore message document while belonging to a
 * single logical send group — requiring zero Firestore security rule changes.
 *
 * Format: `alb|<albumId>|<index>|<width>x<height>`
 * Example: `alb|k7m9p2x4q1|0|1080x1440`
 */
object MediaAlbumMeta {
    const val MAX_ALBUM_PHOTOS = 10
    private const val PREFIX = "alb"
    private const val SEPARATOR = "|"

    data class AlbumInfo(
        val albumId: String,
        val index: Int,
        val width: Int = 0,
        val height: Int = 0
    ) {
        val aspectRatio: Float
            get() = if (width > 0 && height > 0) {
                (width.toFloat() / height.toFloat()).coerceIn(0.65f, 1.85f)
            } else {
                1.0f
            }
    }

    fun newAlbumId(): String =
        UUID.randomUUID().toString().replace("-", "").take(12)

    fun encode(
        albumId: String,
        index: Int,
        width: Int = 0,
        height: Int = 0
    ): String {
        val safeId = albumId.filter { it.isLetterOrDigit() }.ifBlank { newAlbumId() }.take(16)
        val safeIndex = index.coerceAtLeast(0)
        val safeW = width.coerceAtLeast(0)
        val safeH = height.coerceAtLeast(0)
        return listOf(PREFIX, safeId, safeIndex.toString(), "${safeW}x${safeH}").joinToString(SEPARATOR)
    }

    fun parse(mediaName: String?): AlbumInfo? {
        if (mediaName.isNullOrBlank()) return null
        val trimmed = mediaName.trim()
        if (!trimmed.startsWith("$PREFIX$SEPARATOR")) return null
        val parts = trimmed.split(SEPARATOR)
        if (parts.size < 3) return null
        val albumId = parts[1].trim()
        if (albumId.isEmpty()) return null
        val index = parts[2].trim().toIntOrNull() ?: return null
        var width = 0
        var height = 0
        if (parts.size >= 4) {
            val dims = parts[3].trim().lowercase().split("x")
            if (dims.size == 2) {
                width = dims[0].toIntOrNull()?.coerceAtLeast(0) ?: 0
                height = dims[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
        }
        return AlbumInfo(
            albumId = albumId,
            index = index.coerceAtLeast(0),
            width = width,
            height = height
        )
    }

    fun isAlbum(mediaName: String?): Boolean = parse(mediaName) != null

    fun displayLabel(mediaName: String?, fallback: String = "Fotoğraf"): String {
        return when {
            isAlbum(mediaName) -> fallback
            mediaName.isNullOrBlank() -> fallback
            else -> mediaName
        }
    }

    fun overflowCount(totalCount: Int): Int = (totalCount - 4).coerceAtLeast(0)

    fun albumPreviewLabel(count: Int): String =
        if (count <= 1) "📷 Fotoğraf" else "📷 $count Fotoğraf"

    /**
     * Groups consecutive album items sharing the same non-null `albumId` (and same
     * `groupKey`, e.g., senderId) into a single [GroupedMediaItem.Album].
     * Non-album items remain [GroupedMediaItem.Single].
     */
    sealed class GroupedMediaItem<out T> {
        abstract val stableKey: String

        data class Single<T>(
            val item: T,
            override val stableKey: String
        ) : GroupedMediaItem<T>()

        data class Album<T>(
            val albumId: String,
            val items: List<T>,
            val caption: String,
            override val stableKey: String
        ) : GroupedMediaItem<T>()
    }

    fun <T> groupItems(
        items: List<T>,
        idProvider: (T) -> String,
        mediaNameProvider: (T) -> String?,
        isEligibleForAlbum: (T) -> Boolean,
        groupOwnerProvider: (T) -> String,
        captionProvider: (T) -> String,
        timestampProvider: (T) -> Long
    ): List<GroupedMediaItem<T>> {
        if (items.isEmpty()) return emptyList()
        val result = mutableListOf<GroupedMediaItem<T>>()
        var i = 0
        while (i < items.size) {
            val current = items[i]
            val currentInfo = if (isEligibleForAlbum(current)) parse(mediaNameProvider(current)) else null
            if (currentInfo == null) {
                result.add(GroupedMediaItem.Single(current, idProvider(current)))
                i++
                continue
            }

            val owner = groupOwnerProvider(current)
            val albumId = currentInfo.albumId
            val chunk = mutableListOf(current)
            var j = i + 1
            while (j < items.size) {
                val next = items[j]
                val nextInfo = if (isEligibleForAlbum(next)) parse(mediaNameProvider(next)) else null
                if (nextInfo != null && nextInfo.albumId == albumId && groupOwnerProvider(next) == owner) {
                    chunk.add(next)
                    j++
                } else {
                    break
                }
            }

            val sorted = chunk.sortedWith(
                compareBy<T>(
                    { parse(mediaNameProvider(it))?.index ?: Int.MAX_VALUE },
                    { timestampProvider(it) }
                )
            )
            val resolvedCaption = sorted.firstOrNull { captionProvider(it).isNotBlank() }
                ?.let(captionProvider)
                ?.trim()
                .orEmpty()

            result.add(
                GroupedMediaItem.Album(
                    albumId = albumId,
                    items = sorted,
                    caption = resolvedCaption,
                    stableKey = "album_${albumId}_${idProvider(sorted.first())}"
                )
            )
            i = j
        }
        return result
    }
}

enum class PendingPhotoUploadStatus {
    PENDING,
    UPLOADING,
    UPLOADED,
    FAILED
}

data class PendingAlbumPhoto(
    val localUri: Uri,
    val index: Int,
    val status: PendingPhotoUploadStatus = PendingPhotoUploadStatus.PENDING,
    val errorMessage: String? = null,
    val cachedDataUrl: String? = null,
    val width: Int = 0,
    val height: Int = 0
)

data class PendingPhotoAlbumUpload(
    val albumId: String,
    val targetId: String,
    val caption: String,
    val photos: List<PendingAlbumPhoto>,
    val isRetrying: Boolean = false
) {
    val totalCount: Int get() = photos.size
    val uploadedCount: Int get() = photos.count { it.status == PendingPhotoUploadStatus.UPLOADED }
    val failedCount: Int get() = photos.count { it.status == PendingPhotoUploadStatus.FAILED }
    val isUploading: Boolean get() = photos.any {
        it.status == PendingPhotoUploadStatus.PENDING || it.status == PendingPhotoUploadStatus.UPLOADING
    }
    val hasFailures: Boolean get() = failedCount > 0 && !isUploading
    val isComplete: Boolean get() = totalCount > 0 && uploadedCount == totalCount
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else (uploadedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}
