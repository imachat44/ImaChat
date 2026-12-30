package com.example.core.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Device-local preference store for controlling visibility of special day banners:
 * - One-time dismiss for a specific calendar day key (YYYY-MM-DD)
 * - Permanent hide-all toggle (can be re-enabled from Appearance Settings)
 */
object SpecialDayPrefs {
    private const val PREFS_NAME = "imachat_special_day_prefs"
    private const val KEY_HIDE_ALL = "hide_all_special_days"
    private const val KEY_DISMISSED_DAY = "dismissed_special_day_key"

    private var prefs: SharedPreferences? = null

    private val _hideAllFlow = MutableStateFlow(false)
    val hideAllFlow: StateFlow<Boolean> = _hideAllFlow.asStateFlow()

    private val _dismissedDayKeyFlow = MutableStateFlow("")
    val dismissedDayKeyFlow: StateFlow<String> = _dismissedDayKeyFlow.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val appPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = appPrefs
        _hideAllFlow.value = appPrefs.getBoolean(KEY_HIDE_ALL, false)
        _dismissedDayKeyFlow.value = appPrefs.getString(KEY_DISMISSED_DAY, "").orEmpty()
    }

    fun dismissForDay(dayKey: String) {
        if (dayKey.isBlank()) return
        _dismissedDayKeyFlow.value = dayKey
        prefs?.edit()?.putString(KEY_DISMISSED_DAY, dayKey)?.apply()
    }

    fun setHideAll(hide: Boolean) {
        _hideAllFlow.value = hide
        prefs?.edit()?.apply {
            putBoolean(KEY_HIDE_ALL, hide)
            if (!hide) {
                remove(KEY_DISMISSED_DAY)
            }
            apply()
        }
        if (!hide) {
            _dismissedDayKeyFlow.value = ""
        }
    }

    fun shouldShowForDay(dayKey: String, hideAll: Boolean, dismissedDayKey: String): Boolean {
        if (hideAll) return false
        if (dismissedDayKey.isNotBlank() && dismissedDayKey == dayKey) return false
        return true
    }
}
