package com.example.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.firebase.FirestoreProvider
import com.example.core.model.CallStatus
import com.example.core.util.ImaChatNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Handles quick-action buttons on incoming voice/video call notifications (such as Decline).
 */
class CallNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_DECLINE_CALL) return
        val rawCallId = intent.getStringExtra(EXTRA_CALL_ID).orEmpty().trim()
        val isGroup = intent.getBooleanExtra(EXTRA_IS_GROUP_CALL, false)
        val notifCallId = intent.getStringExtra(EXTRA_NOTIFICATION_CALL_ID).orEmpty().ifBlank {
            if (isGroup) "grp_$rawCallId" else rawCallId
        }
        ImaChatNotificationHelper.cancelCallNotification(context, notifCallId)
        if (rawCallId.isBlank()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!uid.isNullOrBlank()) {
                    val db = FirestoreProvider.get(appContext)
                    if (isGroup) {
                        runCatching {
                            db.collection("group_calls")
                                .document(rawCallId)
                                .update(
                                    mapOf(
                                        "declinedUids" to FieldValue.arrayUnion(uid),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                .await()
                        }
                    } else {
                        runCatching {
                            db.collection("calls")
                                .document(rawCallId)
                                .update(
                                    mapOf(
                                        "status" to CallStatus.REJECTED.name,
                                        "endedAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                .await()
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DECLINE_CALL = "com.example.imachat.ACTION_DECLINE_CALL"
        const val EXTRA_CALL_ID = "extra_call_id"
        const val EXTRA_NOTIFICATION_CALL_ID = "extra_notification_call_id"
        const val EXTRA_IS_GROUP_CALL = "extra_is_group_call"
    }
}
