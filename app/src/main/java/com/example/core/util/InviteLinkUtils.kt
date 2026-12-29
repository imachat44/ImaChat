package com.example.core.util

import com.example.BuildConfig
import java.security.SecureRandom

object InviteLinkUtils {
    private val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray()
    private val CODE_REGEX = Regex("^[A-Za-z0-9_-]{8,32}$")
    private val SECURE_RANDOM = SecureRandom()

    private val CALL_URL_REGEX = Regex(
        pattern = """(?:https?://[^\s/]+(?:/[^\s/]+)*/call/|imachat://call/)([A-Za-z0-9_-]{8,32})(?:[/?#][^\s]*)?""",
        option = RegexOption.IGNORE_CASE
    )

    private val CHANNEL_URL_REGEX = Regex(
        pattern = """(?:https?://[^\s/]+(?:/[^\s/]+)*/channel/|imachat://channel/)([A-Za-z0-9_-]{8,32})(?:[/?#][^\s]*)?""",
        option = RegexOption.IGNORE_CASE
    )

    private fun shareBase(): String {
        val configured = BuildConfig.SHARE_WEB_BASE_URL.trim().trimEnd('/')
        if (configured.startsWith("https://") && !configured.contains("<")) return configured
        val manifest = BuildConfig.UPDATE_MANIFEST_URL.trim()
        val marker = "/updates/"
        val idx = manifest.indexOf(marker)
        if (manifest.startsWith("https://") && idx > 0 && !manifest.contains("<")) {
            return manifest.substring(0, idx).trimEnd('/')
        }
        return "https://imachat.app"
    }

    fun generateCode(length: Int = 12): String {
        val safeLen = length.coerceIn(8, 32)
        return buildString(safeLen) {
            repeat(safeLen) {
                append(CODE_ALPHABET[SECURE_RANDOM.nextInt(CODE_ALPHABET.size)])
            }
        }
    }

    fun buildCallUrl(inviteCode: String): String {
        val clean = inviteCode.trim()
        return if (clean.isEmpty()) "" else "${shareBase()}/call/$clean"
    }

    fun buildCallDeepLinkUrl(inviteCode: String): String {
        val clean = inviteCode.trim()
        return if (clean.isEmpty()) "" else "imachat://call/$clean"
    }

    fun buildChannelUrl(inviteCode: String): String {
        val clean = inviteCode.trim()
        return if (clean.isEmpty()) "" else "${shareBase()}/channel/$clean"
    }

    fun buildChannelDeepLinkUrl(inviteCode: String): String {
        val clean = inviteCode.trim()
        return if (clean.isEmpty()) "" else "imachat://channel/$clean"
    }

    fun extractCallInviteCode(rawInput: String?): String? {
        val trimmed = rawInput?.trim()?.trimEnd('.', ',', '!', '?', ';', ')').orEmpty()
        if (trimmed.isEmpty()) return null
        CALL_URL_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { matched ->
            if (CODE_REGEX.matches(matched)) return matched
        }
        val after = trimmed.substringBefore('?').substringBefore('#').trimEnd('/')
            .substringAfterLast("/call/", missingDelimiterValue = "")
            .substringBefore('/')
            .trim()
        return after.takeIf { it.isNotBlank() && CODE_REGEX.matches(it) }
    }

    fun extractChannelInviteCode(rawInput: String?): String? {
        val trimmed = rawInput?.trim()?.trimEnd('.', ',', '!', '?', ';', ')').orEmpty()
        if (trimmed.isEmpty()) return null
        CHANNEL_URL_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { matched ->
            if (CODE_REGEX.matches(matched)) return matched
        }
        val after = trimmed.substringBefore('?').substringBefore('#').trimEnd('/')
            .substringAfterLast("/channel/", missingDelimiterValue = "")
            .substringBefore('/')
            .trim()
        return after.takeIf { it.isNotBlank() && CODE_REGEX.matches(it) }
    }

    fun extractRawCodeOrFromUrl(rawInput: String?, kind: String): String? {
        val trimmed = rawInput?.trim()?.trimEnd('.', ',', '!', '?', ';', ')').orEmpty()
        if (trimmed.isEmpty()) return null
        val fromUrl = if (kind == "call") extractCallInviteCode(trimmed) else extractChannelInviteCode(trimmed)
        if (fromUrl != null) return fromUrl
        val bare = trimmed.substringBefore('?').substringBefore('#').trimEnd('/').substringAfterLast('/').trim()
        return bare.takeIf { CODE_REGEX.matches(it) }
    }
}
