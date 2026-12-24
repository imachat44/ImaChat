package com.example

import com.example.core.util.PostVideoUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostVideoUtilsTest {

    @Test
    fun detectsVideoMediaUrls() {
        assertTrue(PostVideoUtils.isVideoMediaUrl("data:video/mp4;base64,AAAA"))
        assertTrue(PostVideoUtils.isVideoMediaUrl("file:///data/user/0/app/files/clip.mp4"))
        assertTrue(PostVideoUtils.isVideoMediaUrl("https://cdn.example.com/movie.MOV?token=1"))
        assertTrue(PostVideoUtils.isVideoMediaUrl("https://cdn.example.com/video/stream"))
        assertFalse(PostVideoUtils.isVideoMediaUrl("data:image/jpeg;base64,/9j/4AAQ"))
        assertFalse(PostVideoUtils.isVideoMediaUrl("https://cdn.example.com/photo.jpg"))
        assertFalse(PostVideoUtils.isVideoMediaUrl(""))
        assertFalse(PostVideoUtils.isVideoMediaUrl(null))
    }

    @Test
    fun clampsVideoAspectRatioSafely() {
        assertEquals(16f / 9f, PostVideoUtils.clampVideoAspectRatio(0, 0), 0.01f)
        assertEquals(0.6f, PostVideoUtils.clampVideoAspectRatio(100, 500), 0.01f)
        assertEquals(1.9f, PostVideoUtils.clampVideoAspectRatio(500, 100), 0.01f)
        assertEquals(1.0f, PostVideoUtils.clampVideoAspectRatio(720, 720), 0.01f)
    }

    @Test
    fun formatsVideoDurations() {
        assertEquals("0:00", PostVideoUtils.formatDurationMs(0L))
        assertEquals("0:05", PostVideoUtils.formatDurationMs(5_200L))
        assertEquals("1:23", PostVideoUtils.formatDurationMs(83_000L))
        assertEquals("1:01:05", PostVideoUtils.formatDurationMs(3_665_000L))
    }
}
