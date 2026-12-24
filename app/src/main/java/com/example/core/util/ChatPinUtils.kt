package com.example.core.util

import com.example.core.model.ChatMessage

/**
 * Helper utilities for message pinning (up to 3 pinned messages per chat/group)
 * and encoding the group "only admins can pin" flag inside groupDescription so
 * it stays fully compatible with the deployed Firestore security rules whitelist.
 */
object ChatPinUtils {
    const val MAX_PINNED_MESSAGES = 3
    // Avoid Firestore-reserved __.*__ field names on map keys.
    const val PIN_REACTION_KEY = "imachat_pin_ts"

    private val CHAT_META_REGEX = Regex("""\[\[chatmeta:([^\]]*)]]""")

    fun isInternalPinKey(key: String): Boolean {
        return key == PIN_REACTION_KEY || key.startsWith("imachat_pin_") || key.startsWith("__pin__")
    }

    fun isMessagePinned(message: ChatMessage): Boolean {
        if (message.deletedForEveryone) return false
        return pinnedTimestampMs(message) != null
    }

    fun pinnedTimestampMs(message: ChatMessage): Long? {
        if (message.deletedForEveryone) return null
        val raw = message.reactions[PIN_REACTION_KEY]?.trim().orEmpty()
        return raw.toLongOrNull()?.takeIf { it > 0L }
    }

    /**
     * Returns up to [MAX_PINNED_MESSAGES] pinned messages sorted with the
     * most recently pinned message first.
     */
    fun extractPinnedMessages(messages: List<ChatMessage>): List<ChatMessage> {
        return messages
            .filter { isMessagePinned(it) }
            .sortedWith(
                compareByDescending<ChatMessage> { pinnedTimestampMs(it) ?: 0L }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                    .thenByDescending { it.id }
            )
            .take(MAX_PINNED_MESSAGES)
    }

    /**
     * Strips internal pin reservation keys so pinned state never renders
     * inside emoji reaction pills or counts.
     */
    fun visibleReactions(reactions: Map<String, String>): Map<String, String> {
        if (reactions.isEmpty()) return reactions
        return reactions.filterKeys { !isInternalPinKey(it) }
    }

    fun hasVisibleReactions(reactions: Map<String, String>): Boolean {
        return reactions.keys.any { !isInternalPinKey(it) }
    }

    /**
     * Parses `onlyAdminsCanPin` flag from raw `groupDescription`.
     */
    fun parseOnlyAdminsCanPin(rawGroupDescription: String): Boolean {
        val match = CHAT_META_REGEX.find(rawGroupDescription) ?: return false
        val body = match.groupValues.getOrNull(1).orEmpty()
        return body.split(";")
            .map { it.trim() }
            .any { it.equals("ap=1", ignoreCase = true) }
    }

    /**
     * Returns human-visible group description with any internal metadata tag stripped.
     */
    fun cleanGroupDescription(rawGroupDescription: String): String {
        return CHAT_META_REGEX.replace(rawGroupDescription, "").trim()
    }

    /**
     * Encodes the visible group description and `onlyAdminsCanPin` flag while
     * respecting Firestore's 300-character limit on `groupDescription`.
     */
    fun encodeGroupDescription(
        visibleDescription: String,
        onlyAdminsCanPin: Boolean
    ): String {
        val cleaned = cleanGroupDescription(visibleDescription)
        if (!onlyAdminsCanPin) {
            return cleaned.take(300)
        }
        val tag = "[[chatmeta:ap=1]]"
        val maxVisible = (300 - tag.length - 1).coerceAtLeast(0)
        val trimmed = cleaned.take(maxVisible)
        return if (trimmed.isEmpty()) tag else "$trimmed\n$tag"
    }
}
