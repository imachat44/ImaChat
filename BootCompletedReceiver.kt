package com.example.core.notifications

import com.example.core.util.ScheduledMessageHelper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.util.AppIconManager
import com.example.core.util.ThemePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val appContext = context.applicationContext
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (!uid.isNullOrBlank()) {
                BackgroundCallWatcher.ensureStarted(appContext, uid)
                ImaChatNotificationSyncJobService.schedulePeriodic(appContext)
                ImaChatNotificationSyncJobService.scheduleImmediateCheck(appContext)
                ScheduledMessageHelper.rescheduleAll(appContext)
            }
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = ThemePreferences(appContext).appearanceFlow.first()
                    AppIconManager.syncActiveIcon(appContext, prefs.appIconOption)
                } catch (_: Throwable) {
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
