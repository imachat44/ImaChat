package com.example.core.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Device-local preference store for independently toggling visibility of
 * the Kanallar and Gönderiler sections.
 */
object SectionVisibilityPrefs {
    private const val PREFS_NAME = "imachat_section_visibility_prefs"
    private const val KEY_SHOW_CHANNELS = "show_channels_section"
    private const val KEY_SHOW_POSTS = "show_posts_section"
    private const val KEY_EXPLICIT_CONFIG = "has_explicit_section_config"

    private var prefs: SharedPreferences? = null

    private val _showChannelsFlow = MutableStateFlow(true)
    val showChannelsFlow: StateFlow<Boolean> = _showChannelsFlow.asStateFlow()

    private val _showPostsFlow = MutableStateFlow(true)
    val showPostsFlow: StateFlow<Boolean> = _showPostsFlow.asStateFlow()

    private val _hasExplicitPrefsFlow = MutableStateFlow(false)
    val hasExplicitPrefsFlow: StateFlow<Boolean> = _hasExplicitPrefsFlow.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val appPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = appPrefs
        val explicit = appPrefs.getBoolean(KEY_EXPLICIT_CONFIG, false)
        _hasExplicitPrefsFlow.value = explicit
        _showChannelsFlow.value = appPrefs.getBoolean(KEY_SHOW_CHANNELS, true)
        _showPostsFlow.value = appPrefs.getBoolean(KEY_SHOW_POSTS, true)
    }

    fun setShowChannels(show: Boolean, fallbackShowPosts: Boolean = _showPostsFlow.value) {
        if (!_hasExplicitPrefsFlow.value) {
            _showPostsFlow.value = fallbackShowPosts
        }
        _hasExplicitPrefsFlow.value = true
        _showChannelsFlow.value = show
        prefs?.edit()?.apply {
            putBoolean(KEY_EXPLICIT_CONFIG, true)
            putBoolean(KEY_SHOW_CHANNELS, show)
            putBoolean(KEY_SHOW_POSTS, _showPostsFlow.value)
            apply()
        }
    }

    fun setShowPosts(show: Boolean, fallbackShowChannels: Boolean = _showChannelsFlow.value) {
        if (!_hasExplicitPrefsFlow.value) {
            _showChannelsFlow.value = fallbackShowChannels
        }
        _hasExplicitPrefsFlow.value = true
        _showPostsFlow.value = show
        prefs?.edit()?.apply {
            putBoolean(KEY_EXPLICIT_CONFIG, true)
            putBoolean(KEY_SHOW_POSTS, show)
            putBoolean(KEY_SHOW_CHANNELS, _showChannelsFlow.value)
            apply()
        }
    }
}
