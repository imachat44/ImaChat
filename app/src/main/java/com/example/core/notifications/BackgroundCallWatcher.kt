package com.example.core.notifications

import android.content.Context
import com.example.core.firebase.FirestoreProvider
import com.example.core.model.BlockedUser
import com.example.core.model.CallMediaType
import com.example.core.model.CallStatus
import com.example.core.model.GroupCallStatus
import com.example.core.model.GroupVoiceCall
import com.example.core.model.UserSettings
import com.example.core.model.VoiceCall
import com.example.core.util.ImaChatNotificationHelper
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration

/**
 * Process-scoped real-time listener for incoming 1-on-1 and group voice/video calls.
 * Keeps listening while the user is signed in — even when the app UI is paused,
 * stopped, or minimized — so incoming calls pop immediately as high-priority
 * notifications unless the user disables call notifications in Settings.
 */
object BackgroundCallWatcher {

    private var activeUid: String? = null
    private var callsListener: ListenerRegistration? = null
    private var groupCallsListener: ListenerRegistration? = null
    private var settingsListener: ListenerRegistration? = null
    private var blockedListener: ListenerRegistration? = null

    @Volatile
    private var callNotificationsEnabled: Boolean = true

    @Volatile
    private var soundEnabled: Boolean = true

    @Volatile
    private var vibrateEnabled: Boolean = true

    @Volatile
    private var blockedUids: Set<String> = emptySet()

    @Synchronized
    fun ensureStarted(context: Context, uid: String) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) {
            stop()
            return
        }
        val appContext = context.applicationContext
        if (activeUid == cleanUid && callsListener != null && groupCallsListener != null) {
            return
        }
        stop()
        activeUid = cleanUid

        // Seed preferences immediately from local cache so offline/slow reads never block ringing.
        callNotificationsEnabled = ImaChatNotificationHelper.isCallNotificationsEnabledCached(appContext)
        soundEnabled = ImaChatNotificationHelper.isCallSoundEnabledCached(appContext)
        vibrateEnabled = ImaChatNotificationHelper.isCallVibrateEnabledCached(appContext)

        val db = runCatching { FirestoreProvider.get(appContext) }.getOrNull() ?: return

        settingsListener = runCatching {
            db.collection("users").document(cleanUid)
                .collection("settings").document("preferences")
                .addSnapshotListener { snapshot, _ ->
                    val settings = snapshot?.toObject(
                        UserSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@addSnapshotListener
                    callNotificationsEnabled = settings.callNotifications
                    soundEnabled = settings.soundEnabled
                    vibrateEnabled = settings.callVibrate && settings.vibrateEnabled
                    ImaChatNotificationHelper.setCallNotificationPrefs(
                        context = appContext,
                        enabled = settings.callNotifications,
                        soundEnabled = settings.soundEnabled,
                        vibrateEnabled = settings.callVibrate && settings.vibrateEnabled
                    )
                }
        }.getOrNull()

        blockedListener = runCatching {
            db.collection("users").document(cleanUid)
                .collection("blocked_users")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot == null) return@addSnapshotListener
                    blockedUids = snapshot.toObjects(BlockedUser::class.java)
                        .map { it.blockedUid }
                        .filter { it.isNotBlank() }
                        .toSet()
                }
        }.getOrNull()

        callsListener = runCatching {
            db.collection("calls")
                .whereArrayContains("participantUids", cleanUid)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot == null) return@addSnapshotListener
                    val nowMs = System.currentTimeMillis()
                    val calls = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            VoiceCall::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }
                    calls.forEach { call ->
                        if (call.id.isBlank() || call.calleeUid != cleanUid) return@forEach
                        if (call.status != CallStatus.RINGING.name) {
                            ImaChatNotificationHelper.cancelCallNotification(appContext, call.id)
                            return@forEach
                        }
                        if (!callNotificationsEnabled || call.callerUid in blockedUids) {
                            return@forEach
                        }
                        val createdMs = call.createdAt?.toDate()?.time ?: nowMs
                        if ((nowMs - createdMs) !in -60_000L..120_000L) {
                            return@forEach
                        }
                        val sorted = listOf(call.callerUid, call.calleeUid).sorted()
                        val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                        ImaChatNotificationHelper.showIncomingCallNotification(
                            context = appContext,
                            callId = call.id,
                            callerName = call.callerDisplayName,
                            callerUsername = call.callerUsername,
                            soundEnabled = soundEnabled,
                            vibrateEnabled = vibrateEnabled,
                            chatId = "dm_${sorted[0]}_${sorted[1]}",
                            deduplicate = true,
                            isVideo = isVideo,
                            isGroup = false
                        )
                    }
                }
        }.getOrNull()

        groupCallsListener = runCatching {
            db.collection("group_calls")
                .whereArrayContains("participantUids", cleanUid)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot == null) return@addSnapshotListener
                    val nowMs = System.currentTimeMillis()
                    val groupCalls = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            GroupVoiceCall::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }
                    groupCalls.forEach { gcall ->
                        if (gcall.id.isBlank() || gcall.starterUid == cleanUid) return@forEach
                        val notifKey = "grp_${gcall.id}"
                        if (gcall.status == GroupCallStatus.ENDED.name ||
                            cleanUid in gcall.joinedUids ||
                            cleanUid in gcall.declinedUids
                        ) {
                            ImaChatNotificationHelper.cancelCallNotification(appContext, notifKey)
                            return@forEach
                        }
                        if (!callNotificationsEnabled || gcall.starterUid in blockedUids) {
                            return@forEach
                        }
                        val updatedMs = gcall.updatedAt?.toDate()?.time
                            ?: gcall.createdAt?.toDate()?.time
                            ?: nowMs
                        if ((nowMs - updatedMs) !in -60_000L..180_000L) {
                            return@forEach
                        }
                        val isVideo = gcall.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                        ImaChatNotificationHelper.showIncomingCallNotification(
                            context = appContext,
                            callId = notifKey,
                            callerName = gcall.groupName.ifBlank { gcall.starterDisplayName },
                            callerUsername = gcall.starterUsername,
                            soundEnabled = soundEnabled,
                            vibrateEnabled = vibrateEnabled,
                            chatId = gcall.chatId.takeUnless { it.startsWith("adhoc_") },
                            deduplicate = true,
                            isVideo = isVideo,
                            isGroup = true
                        )
                    }
                }
        }.getOrNull()
    }

    @Synchronized
    fun stop() {
        runCatching { callsListener?.remove() }
        runCatching { groupCallsListener?.remove() }
        runCatching { settingsListener?.remove() }
        runCatching { blockedListener?.remove() }
        callsListener = null
        groupCallsListener = null
        settingsListener = null
        blockedListener = null
        activeUid = null
        blockedUids = emptySet()
    }
}
