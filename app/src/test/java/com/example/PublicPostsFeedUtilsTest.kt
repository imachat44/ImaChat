package com.example

import com.example.core.model.ProfilePost
import com.example.core.util.PublicPostsFeedUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PublicPostsFeedUtilsTest {

    @Test
    fun canRefresh_enforcesCooldownWindow() {
        assertTrue(PublicPostsFeedUtils.canRefresh(nowMs = 10_000L, lastRefreshMs = 0L))
        assertFalse(PublicPostsFeedUtils.canRefresh(nowMs = 11_500L, lastRefreshMs = 10_000L))
        assertEquals(2, PublicPostsFeedUtils.remainingCooldownSeconds(nowMs = 11_500L, lastRefreshMs = 10_000L))
        assertTrue(PublicPostsFeedUtils.canRefresh(nowMs = 13_000L, lastRefreshMs = 10_000L))
        assertEquals(0, PublicPostsFeedUtils.remainingCooldownSeconds(nowMs = 13_000L, lastRefreshMs = 10_000L))
    }

    @Test
    fun orderIdsForRefresh_prioritizesUnseenPostsFirst() {
        val posts = listOf(
            ProfilePost(id = "p1"),
            ProfilePost(id = "p2"),
            ProfilePost(id = "p3"),
            ProfilePost(id = "p4")
        )
        val seen = setOf("p1", "p2")

        val (orderedIds, shouldResetSeen) = PublicPostsFeedUtils.orderIdsForRefresh(
            posts = posts,
            seenPostIds = seen,
            random = Random(42)
        )

        assertFalse(shouldResetSeen)
        assertEquals(4, orderedIds.size)
        assertEquals(setOf("p3", "p4"), orderedIds.take(2).toSet())
        assertEquals(setOf("p1", "p2"), orderedIds.drop(2).toSet())
    }

    @Test
    fun orderIdsForRefresh_signalsResetWhenAllPostsWereSeen() {
        val posts = listOf(
            ProfilePost(id = "p1"),
            ProfilePost(id = "p2"),
            ProfilePost(id = "p3")
        )
        val (orderedIds, shouldResetSeen) = PublicPostsFeedUtils.orderIdsForRefresh(
            posts = posts,
            seenPostIds = setOf("p1", "p2", "p3"),
            random = Random(7)
        )

        assertTrue(shouldResetSeen)
        assertEquals(setOf("p1", "p2", "p3"), orderedIds.toSet())
    }

    @Test
    fun applyOrder_keepsNewlyPublishedPostsAtTop() {
        val posts = listOf(
            ProfilePost(id = "new1"),
            ProfilePost(id = "p2"),
            ProfilePost(id = "p1")
        )
        val ordered = PublicPostsFeedUtils.applyOrder(posts, listOf("p1", "p2"))
        assertEquals(listOf("new1", "p1", "p2"), ordered.map { it.id })
    }
}
