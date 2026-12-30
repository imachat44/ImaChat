package com.example.core.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent device-local store for unsent chat message drafts.
 * Keys are scoped by "${uid}__${chatId}" so multi-account switching never leaks drafts.
 */
object ChatDraftStore {
    private const val PREFS_NAME = "imachat_chat_drafts"
    private const val MAX_DRAFT_LENGTH = 4000

    private var prefs: SharedPreferences? = null
    private val _draftsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val draftsFlow: StateFlow<Map<String, String>> = _draftsFlow.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val appPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = appPrefs
        val loaded = buildMap {
            appPrefs.all.forEach { (key, value) ->
                val text = value as? String
                if (!text.isNullOrBlank()) {
                    put(key, text)
                }
            }
        }
        _draftsFlow.value = loaded
    }

    private fun draftKey(uid: String, chatId: String): String = "${uid}__${chatId}"

    fun getDraft(uid: String, chatId: String): String {
        if (uid.isBlank() || chatId.isBlank()) return ""
        return _draftsFlow.value[draftKey(uid, chatId)].orEmpty()
    }

    fun getDraftFromMap(map: Map<String, String>, uid: String, chatId: String): String {
        if (uid.isBlank() || chatId.isBlank()) return ""
        return map[draftKey(uid, chatId)].orEmpty()
    }

    fun saveDraft(uid: String, chatId: String, text: String) {
        if (uid.isBlank() || chatId.isBlank()) return
        val key = draftKey(uid, chatId)
        val trimmed = text.take(MAX_DRAFT_LENGTH)
        val current = _draftsFlow.value
        if (trimmed.isBlank()) {
            if (key in current) {
                val updated = current.toMutableMap().apply { remove(key) }
                _draftsFlow.value = updated
                prefs?.edit()?.remove(key)?.apply()
            }
            return
        }
        if (current[key] == trimmed) return
        val updated = current.toMutableMap().apply { put(key, trimmed) }
        _draftsFlow.value = updated
        prefs?.edit()?.putString(key, trimmed)?.apply()
    }

    fun clearDraft(uid: String, chatId: String) {
        if (uid.isBlank() || chatId.isBlank()) return
        val key = draftKey(uid, chatId)
        val current = _draftsFlow.value
        if (key in current) {
            val updated = current.toMutableMap().apply { remove(key) }
            _draftsFlow.value = updated
        }
        prefs?.edit()?.remove(key)?.apply()
    }
}
