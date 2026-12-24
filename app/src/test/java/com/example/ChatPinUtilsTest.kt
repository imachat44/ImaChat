package com.example

import com.example.core.model.ChatMessage
import com.example.core.util.ChatPinUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatPinUtilsTest {

    @Test
    fun pinReactionKey_isNotFirestoreReserved() {
        val reserved = Regex("^__.*__$")
        assertFalse(reserved.matches(ChatPinUtils.PIN_REACTION_KEY))
        assertTrue(ChatPinUtils.PIN_REACTION_KEY.isNotBlank())
    }

    @Test
    fun extractPinnedMessages_returnsMaxThreeSortedMostRecentlyPinnedFirst() {
        val m1 = ChatMessage(id = "m1", text = "Bir", reactions = mapOf(ChatPinUtils.PIN_REACTION_KEY to "1000"))
        val m2 = ChatMessage(id = "m2", text = "Iki", reactions = mapOf(ChatPinUtils.PIN_REACTION_KEY to "3000"))
        val m3 = ChatMessage(id = "m3", text = "Uc", reactions = mapOf(ChatPinUtils.PIN_REACTION_KEY to "2000"))
        val m4 = ChatMessage(id = "m4", text = "Dort", reactions = mapOf(ChatPinUtils.PIN_REACTION_KEY to "4000"))
        val mDeleted = ChatMessage(
            id = "m5",
            text = "Silindi",
            deletedForEveryone = true,
            reactions = mapOf(ChatPinUtils.PIN_REACTION_KEY to "5000")
        )
        val mNormal = ChatMessage(id = "m6", text = "Normal", reactions = mapOf("u1" to "👍"))

        val pinned = ChatPinUtils.extractPinnedMessages(listOf(m1, m2, m3, m4, mDeleted, mNormal))

        assertEquals(listOf("m4", "m2", "m3"), pinned.map { it.id })
    }

    @Test
    fun visibleReactions_hidesInternalPinKey() {
        val raw = mapOf(
            ChatPinUtils.PIN_REACTION_KEY to "1700000000000",
            "user_a" to "❤️",
            "user_b" to "👍,🔥"
        )

        assertTrue(ChatPinUtils.hasVisibleReactions(raw))
        val visible = ChatPinUtils.visibleReactions(raw)
        assertEquals(2, visible.size)
        assertFalse(visible.containsKey(ChatPinUtils.PIN_REACTION_KEY))
        assertEquals("❤️", visible["user_a"])
        assertEquals("👍,🔥", visible["user_b"])

        val pinOnly = mapOf(ChatPinUtils.PIN_REACTION_KEY to "1700000000000")
        assertFalse(ChatPinUtils.hasVisibleReactions(pinOnly))
        assertTrue(ChatPinUtils.visibleReactions(pinOnly).isEmpty())
    }

    @Test
    fun groupDescription_encodesParsesAndStripsOnlyAdminsCanPinFlag() {
        val encoded = ChatPinUtils.encodeGroupDescription("Sohbet grubumuz", onlyAdminsCanPin = true)
        assertTrue(ChatPinUtils.parseOnlyAdminsCanPin(encoded))
        assertEquals("Sohbet grubumuz", ChatPinUtils.cleanGroupDescription(encoded))
        assertTrue(encoded.length <= 300)

        val disabled = ChatPinUtils.encodeGroupDescription(encoded, onlyAdminsCanPin = false)
        assertFalse(ChatPinUtils.parseOnlyAdminsCanPin(disabled))
        assertEquals("Sohbet grubumuz", ChatPinUtils.cleanGroupDescription(disabled))

        val longVisible = "a".repeat(320)
        val encodedLong = ChatPinUtils.encodeGroupDescription(longVisible, onlyAdminsCanPin = true)
        assertTrue(encodedLong.length <= 300)
        assertTrue(ChatPinUtils.parseOnlyAdminsCanPin(encodedLong))
    }
}
