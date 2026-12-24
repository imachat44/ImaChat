package com.example.core.util

import com.example.core.model.ProfilePost
import kotlin.math.ceil
import kotlin.random.Random

/**
 * Pure helper utilities for the public posts feed ("Gönderiler"):
 * - Enforces a minimum refresh cooldown so the feed does not churn continuously.
 * - Shuffles posts on refresh while prioritizing posts the user has not seen yet.
 */
object PublicPostsFeedUtils {
    const val REFRESH_COOLDOWN_MS = 3_000L

    fun canRefresh(
        nowMs: Long,
        lastRefreshMs: Long,
        cooldownMs: Long = REFRESH_COOLDOWN_MS
    ): Boolean {
        if (lastRefreshMs <= 0L) return true
        return (nowMs - lastRefreshMs) >= cooldownMs
    }

    fun remainingCooldownSeconds(
        nowMs: Long,
        lastRefreshMs: Long,
        cooldownMs: Long = REFRESH_COOLDOWN_MS
    ): Int {
        if (canRefresh(nowMs, lastRefreshMs, cooldownMs)) return 0
        val remainingMs = (cooldownMs - (nowMs - lastRefreshMs)).coerceAtLeast(0L)
        return ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
    }

    /**
     * Orders posts randomly after a refresh, putting posts NOT in [seenPostIds]
     * first so the user discovers fresh content first. When all posts have been
     * seen, all posts are reshuffled cleanly so the feed never appears empty.
     */
    fun orderIdsForRefresh(
        posts: List<ProfilePost>,
        seenPostIds: Set<String>,
        random: Random = Random.Default
    ): Pair<List<String>, Boolean> {
        if (posts.isEmpty()) return emptyList<String>() to false
        val unseen = posts.filter { it.id !in seenPostIds }
        val seen = posts.filter { it.id in seenPostIds }
        return if (unseen.isNotEmpty()) {
            (unseen.shuffled(random) + seen.shuffled(random)).map { it.id } to false
        } else {
            // Every post was seen; reshuffle all and signal caller to reset seen set.
            posts.shuffled(random).map { it.id } to true
        }
    }

    /**
     * Applies a refreshed ID order to the live [posts] list while keeping any
     * newly published posts (not yet in [orderedIds]) at the very top.
     */
    fun applyOrder(
        posts: List<ProfilePost>,
        orderedIds: List<String>
    ): List<ProfilePost> {
        if (orderedIds.isEmpty() || posts.isEmpty()) return posts
        val rank = HashMap<String, Int>(orderedIds.size)
        orderedIds.forEachIndexed { index, id -> rank[id] = index }
        val newlyAdded = posts.filter { it.id !in rank }
        val ranked = posts.filter { it.id in rank }.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        return newlyAdded + ranked
    }
}
