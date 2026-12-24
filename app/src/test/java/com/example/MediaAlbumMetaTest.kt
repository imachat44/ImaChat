package com.example

import com.example.core.util.MediaAlbumMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAlbumMetaTest {

    private data class FakeMsg(
        val id: String,
        val senderId: String,
        val mediaName: String,
        val caption: String = "",
        val timestamp: Long = 0L,
        val isImage: Boolean = true
    )

    @Test
    fun encodeAndParseRoundTrip() {
        val encoded = MediaAlbumMeta.encode("abc123def456", 2, 1080, 1440)
        assertTrue(MediaAlbumMeta.isAlbum(encoded))
        val parsed = MediaAlbumMeta.parse(encoded)
        assertNotNull(parsed)
        assertEquals("abc123def456", parsed?.albumId)
        assertEquals(2, parsed?.index)
        assertEquals(1080, parsed?.width)
        assertEquals(1440, parsed?.height)
        assertEquals(0.75f, parsed?.aspectRatio ?: 0f, 0.001f)
    }

    @Test
    fun parseRejectsNonAlbumNames() {
        assertFalse(MediaAlbumMeta.isAlbum(null))
        assertFalse(MediaAlbumMeta.isAlbum(""))
        assertFalse(MediaAlbumMeta.isAlbum("Fotoğraf"))
        assertFalse(MediaAlbumMeta.isAlbum("tatil_foto.jpg"))
        assertNull(MediaAlbumMeta.parse("alb|onlyid"))
        assertNull(MediaAlbumMeta.parse("alb||0|100x100"))
        assertNull(MediaAlbumMeta.parse("alb|id|notanint|100x100"))
    }

    @Test
    fun aspectRatioClampsExtremeDimensions() {
        val ultraTall = MediaAlbumMeta.AlbumInfo("a1", 0, width = 200, height = 2000)
        val ultraWide = MediaAlbumMeta.AlbumInfo("a1", 0, width = 2000, height = 200)
        val unknown = MediaAlbumMeta.AlbumInfo("a1", 0, width = 0, height = 0)
        assertEquals(0.65f, ultraTall.aspectRatio, 0.001f)
        assertEquals(1.85f, ultraWide.aspectRatio, 0.001f)
        assertEquals(1.0f, unknown.aspectRatio, 0.001f)
    }

    @Test
    fun displayLabelHidesRawAlbumTag() {
        val encoded = MediaAlbumMeta.encode("xyz789", 0, 800, 600)
        assertEquals("Fotoğraf", MediaAlbumMeta.displayLabel(encoded))
        assertEquals("", MediaAlbumMeta.displayLabel(encoded, ""))
        assertEquals("rapor.pdf", MediaAlbumMeta.displayLabel("rapor.pdf"))
        assertEquals("Fotoğraf", MediaAlbumMeta.displayLabel(null))
    }

    @Test
    fun overflowCountAndPreviewLabel() {
        assertEquals(0, MediaAlbumMeta.overflowCount(1))
        assertEquals(0, MediaAlbumMeta.overflowCount(4))
        assertEquals(1, MediaAlbumMeta.overflowCount(5))
        assertEquals(6, MediaAlbumMeta.overflowCount(10))

        assertEquals("📷 Fotoğraf", MediaAlbumMeta.albumPreviewLabel(1))
        assertEquals("📷 4 Fotoğraf", MediaAlbumMeta.albumPreviewLabel(4))
        assertEquals("📷 10 Fotoğraf", MediaAlbumMeta.albumPreviewLabel(10))
    }

    @Test
    fun groupItemsBundlesSameAlbumAndSortsByIndex() {
        val albumA = "albumA1"
        val messages = listOf(
            FakeMsg("m0", "u1", "Fotoğraf", caption = "Selam", timestamp = 1L, isImage = false),
            FakeMsg("m2", "u1", MediaAlbumMeta.encode(albumA, 2, 1080, 1080), timestamp = 3L),
            FakeMsg("m1", "u1", MediaAlbumMeta.encode(albumA, 0, 1080, 1350), caption = "Gezi", timestamp = 2L),
            FakeMsg("m3", "u1", MediaAlbumMeta.encode(albumA, 1, 1080, 1080), timestamp = 4L),
            FakeMsg("m4", "u2", MediaAlbumMeta.encode(albumA, 3, 1080, 1080), timestamp = 5L),
            FakeMsg("m5", "u1", "Fotoğraf", caption = "Tekli", timestamp = 6L)
        )

        val grouped = MediaAlbumMeta.groupItems(
            items = messages,
            idProvider = { it.id },
            mediaNameProvider = { it.mediaName },
            isEligibleForAlbum = { it.isImage && MediaAlbumMeta.isAlbum(it.mediaName) },
            groupOwnerProvider = { it.senderId },
            captionProvider = { it.caption },
            timestampProvider = { it.timestamp }
        )

        assertEquals(4, grouped.size)
        assertTrue(grouped[0] is MediaAlbumMeta.GroupedMediaItem.Single)
        assertTrue(grouped[1] is MediaAlbumMeta.GroupedMediaItem.Album)
        assertTrue(grouped[2] is MediaAlbumMeta.GroupedMediaItem.Album)
        assertTrue(grouped[3] is MediaAlbumMeta.GroupedMediaItem.Single)

        val albumGroup = grouped[1] as MediaAlbumMeta.GroupedMediaItem.Album
        assertEquals(albumA, albumGroup.albumId)
        assertEquals(listOf("m1", "m3", "m2"), albumGroup.items.map { it.id })
        assertEquals("Gezi", albumGroup.caption)
    }

    @Test
    fun groupItemsKeepsCaptionWhenFirstPhotoDeleted() {
        val albumB = "albumB2"
        val remaining = listOf(
            FakeMsg("p1", "u1", MediaAlbumMeta.encode(albumB, 1, 800, 600), caption = "Taşınan açıklama", timestamp = 2L),
            FakeMsg("p2", "u1", MediaAlbumMeta.encode(albumB, 2, 800, 600), caption = "", timestamp = 3L)
        )

        val grouped = MediaAlbumMeta.groupItems(
            items = remaining,
            idProvider = { it.id },
            mediaNameProvider = { it.mediaName },
            isEligibleForAlbum = { it.isImage && MediaAlbumMeta.isAlbum(it.mediaName) },
            groupOwnerProvider = { it.senderId },
            captionProvider = { it.caption },
            timestampProvider = { it.timestamp }
        )

        assertEquals(1, grouped.size)
        val album = grouped[0] as MediaAlbumMeta.GroupedMediaItem.Album
        assertEquals(listOf("p1", "p2"), album.items.map { it.id })
        assertEquals("Taşınan açıklama", album.caption)
    }
}
