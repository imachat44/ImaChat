package com.example.features.calls

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.AudioRouteOption
import com.example.core.model.CallMediaType
import com.example.core.model.CallStatus
import com.example.core.model.PublicProfile
import com.example.core.model.UserSettings
import com.example.core.model.VoiceCall
import com.example.core.model.WhoCanCall
import com.example.core.model.safeEnum
import com.example.core.util.ImaChatNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection

enum class CallPhase {
    IDLE,
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTING,
    CONNECTED,
    ENDED
}

data class ActiveCallState(
    val call: VoiceCall? = null,
    val phase: CallPhase = CallPhase.IDLE,
    val isOutgoing: Boolean = false,
    val statusText: String = "",
    val peerUid: String = "",
    val peerUsername: String = "",
    val peerDisplayName: String = "",
    val peerPhotoUrl: String = "",
    val durationSec: Long = 0L,
    val isMuted: Boolean = false,
    val isVideo: Boolean = false,
    val isCameraOn: Boolean = true,
    val isScreenSharing: Boolean = false,
    val hasRemoteVideo: Boolean = false,
    val currentRoute: AudioRouteOption = AudioRouteOption.EARPIECE,
    val availableRoutes: List<AudioRouteOption> = listOf(AudioRouteOption.EARPIECE, AudioRouteOption.SPEAKER),
    val isMinimized: Boolean = false,
    val endReason: String? = null,
    val connectionQuality: CallConnectionQuality = CallConnectionQuality.UNKNOWN,
    val rttMs: Int? = null
)

class CallsViewModel(
    appContext: Context,
    private val repository: CallsRepository,
    val currentUserId: String
) : ViewModel() {

    @SuppressLint("StaticFieldLeak")
    private val context = appContext.applicationContext

    val callHistory: StateFlow<List<VoiceCall>> = repository.observeCallHistory(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeCall = MutableStateFlow(ActiveCallState())
    val activeCall: StateFlow<ActiveCallState> = _activeCall.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private var currentSettings: UserSettings = UserSettings(uid = currentUserId)
    private var blockedUids: Set<String> = emptySet()
    private var myFollowingUids: Set<String> = emptySet()
    private var myFollowerUids: Set<String> = emptySet()

    private var callDocJob: Job? = null
    private var candidatesJob: Job? = null
    private var timerJob: Job? = null
    private var ringTimeoutJob: Job? = null
    private var iceFailedGraceJob: Job? = null
    private var iceDisconnectJob: Job? = null
    private var iceRestartAttempts: Int = 0
    private var autoCloseJob: Job? = null
    private var statsJob: Job? = null

    private var lastAppliedAnswerSdp: String? = null
    private var lastAppliedOfferSdp: String? = null
    private var offerHandledForCallId: String? = null
    private val processedCandidateIds = mutableSetOf<String>()
    private val ignoredIncomingCallIds = mutableSetOf<String>()

    private val webRtcEngine = WebRtcAudioEngine(
        context = context,
        onLocalIceCandidate = { candidate ->
            val callId = _activeCall.value.call?.id ?: return@WebRtcAudioEngine
            viewModelScope.launch {
                repository.addIceCandidate(
                    callId = callId,
                    sdpMid = candidate.sdpMid,
                    sdpMLineIndex = candidate.sdpMLineIndex,
                    candidate = candidate.sdp
                )
            }
        },
        onConnectionStateChanged = { iceState ->
            handleIceConnectionState(iceState)
        },
        onAvailableRoutesChanged = { routes, selected ->
            _activeCall.update {
                it.copy(
                    availableRoutes = routes,
                    currentRoute = selected
                )
            }
        }
    )

    private val screenShareStopListener: () -> Unit = {
        if (_activeCall.value.isScreenSharing) {
            stopScreenShare()
        }
    }

    init {
        webRtcEngine.setRemoteVideoTrackListener { track ->
            _activeCall.update { it.copy(hasRemoteVideo = track != null) }
        }
        webRtcEngine.setCameraStartFailedListener { msg ->
            _activeCall.update { it.copy(isCameraOn = false) }
            _feedback.value = msg
        }
        webRtcEngine.setScreenShareStoppedListener {
            _activeCall.update { it.copy(isScreenSharing = false) }
            _feedback.value = "Ekran paylaşımı sonlandırıldı."
        }
        ScreenShareServiceController.addStopListener(screenShareStopListener)
        viewModelScope.launch {
            callHistory.collect { history ->
                inspectIncomingCalls(history)
            }
        }
    }

    fun syncUserContext(
        settings: UserSettings,
        blocked: Set<String>,
        following: Set<String>,
        followers: Set<String>
    ) {
        currentSettings = settings
        blockedUids = blocked
        myFollowingUids = following
        myFollowerUids = followers
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun canCallUser(target: PublicProfile): Boolean {
        if (target.uid == currentUserId || target.uid in blockedUids) return false
        return repository.canCallUser(
            target = target,
            isFollowingTarget = target.uid in myFollowingUids,
            isTargetFollowingMe = target.uid in myFollowerUids
        )
    }

    fun callBlockedReason(target: PublicProfile): String? {
        if (target.uid == currentUserId) return "Kendinizi arayamazsınız."
        if (target.uid in blockedUids) return "Engellenen kullanıcılar aranamaz."
        if (target.accountFrozen) return "Bu hesap şu anda kullanılamıyor."
        return when (safeEnum(target.whoCanCall, WhoCanCall.EVERYONE)) {
            WhoCanCall.EVERYONE -> null
            WhoCanCall.FOLLOWERS -> if (target.uid in myFollowingUids || target.uid in myFollowerUids) {
                null
            } else {
                "@${target.username} yalnızca takipçilerinden gelen aramaları kabul ediyor."
            }
            WhoCanCall.NOBODY -> "@${target.username} sesli aramaları kapattı."
        }
    }

    private fun inspectIncomingCalls(history: List<VoiceCall>) {
        val nowMs = System.currentTimeMillis()
        val incoming = history.firstOrNull { call ->
            if (call.id.isBlank() || call.id in ignoredIncomingCallIds) return@firstOrNull false
            if (call.calleeUid != currentUserId || call.status != CallStatus.RINGING.name) return@firstOrNull false
            val createdMs = call.createdAt?.toDate()?.time ?: nowMs
            (nowMs - createdMs) in -120_000L..120_000L
        } ?: return

        val cur = _activeCall.value
        if (cur.phase != CallPhase.IDLE && cur.phase != CallPhase.ENDED) {
            if (cur.call?.id != incoming.id) {
                ignoredIncomingCallIds.add(incoming.id)
                viewModelScope.launch {
                    repository.updateCallStatus(
                        callId = incoming.id,
                        status = CallStatus.BUSY,
                        callerUid = incoming.callerUid,
                        calleeUid = incoming.calleeUid
                    )
                }
            }
            return
        }

        // Enforce callee's own call privacy rules
        val blocked = incoming.callerUid in blockedUids
        val allowedByPrivacy = when (safeEnum(currentSettings.whoCanCall, WhoCanCall.EVERYONE)) {
            WhoCanCall.EVERYONE -> true
            WhoCanCall.FOLLOWERS -> incoming.callerUid in myFollowerUids || incoming.callerUid in myFollowingUids
            WhoCanCall.NOBODY -> false
        }
        if (blocked || !allowedByPrivacy || !currentSettings.callNotifications) {
            ignoredIncomingCallIds.add(incoming.id)
            viewModelScope.launch {
                repository.updateCallStatus(
                    callId = incoming.id,
                    status = CallStatus.REJECTED,
                    callerUid = incoming.callerUid,
                    calleeUid = incoming.calleeUid
                )
            }
            return
        }

        autoCloseJob?.cancel()
        ignoredIncomingCallIds.add(incoming.id)
        lastAppliedAnswerSdp = null
        lastAppliedOfferSdp = null
        offerHandledForCallId = null
        processedCandidateIds.clear()

        val isVideo = incoming.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
        _activeCall.value = ActiveCallState(
            call = incoming,
            phase = CallPhase.INCOMING_RINGING,
            isOutgoing = false,
            statusText = if (isVideo) "Gelen görüntülü arama..." else "Gelen sesli arama...",
            peerUid = incoming.callerUid,
            peerUsername = incoming.callerUsername,
            peerDisplayName = incoming.callerDisplayName.ifBlank { incoming.callerUsername },
            peerPhotoUrl = incoming.callerPhotoUrl,
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = webRtcEngine.queryAvailableAudioRoutes(),
            currentRoute = if (isVideo || currentSettings.callSpeakerDefault) AudioRouteOption.SPEAKER else AudioRouteOption.EARPIECE,
            isMinimized = false
        )

        webRtcEngine.startIncomingRingFeedback(
            playSound = currentSettings.soundEnabled,
            vibrate = currentSettings.callVibrate && currentSettings.vibrateEnabled
        )
        val sortedPair = listOf(incoming.callerUid, incoming.calleeUid).sorted()
        ImaChatNotificationHelper.showIncomingCallNotification(
            context = context,
            callId = incoming.id,
            callerName = incoming.callerDisplayName,
            callerUsername = incoming.callerUsername,
            soundEnabled = currentSettings.soundEnabled,
            vibrateEnabled = currentSettings.callVibrate && currentSettings.vibrateEnabled,
            chatId = "dm_${sortedPair[0]}_${sortedPair[1]}",
            deduplicate = true,
            isVideo = isVideo
        )
        observeActiveCall(incoming.id)
        startRingTimeout(incoming.id, isCaller = false)
    }

    fun startVoiceCall(me: PublicProfile, target: PublicProfile) {
        startCall(me, target, CallMediaType.AUDIO)
    }

    fun startVideoCall(me: PublicProfile, target: PublicProfile) {
        startCall(me, target, CallMediaType.VIDEO)
    }

    private fun startCall(me: PublicProfile, target: PublicProfile, mediaType: CallMediaType) {
        val reason = callBlockedReason(target)
        if (reason != null) {
            _feedback.value = reason
            return
        }
        if (_activeCall.value.phase != CallPhase.IDLE && _activeCall.value.phase != CallPhase.ENDED) {
            _feedback.value = "Zaten devam eden bir aramanız var."
            return
        }

        autoCloseJob?.cancel()
        lastAppliedAnswerSdp = null
        lastAppliedOfferSdp = null
        offerHandledForCallId = null
        processedCandidateIds.clear()

        val isVideo = mediaType == CallMediaType.VIDEO
        // Video calls default to speaker so the user can hear while looking at the screen
        val defaultSpeaker = isVideo || currentSettings.callSpeakerDefault

        _activeCall.value = ActiveCallState(
            call = null,
            phase = CallPhase.OUTGOING_RINGING,
            isOutgoing = true,
            statusText = if (isVideo) "Görüntülü arama..." else "Aranıyor...",
            peerUid = target.uid,
            peerUsername = target.username,
            peerDisplayName = target.displayName.ifBlank { target.username },
            peerPhotoUrl = target.photoUrl,
            isMuted = false,
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = webRtcEngine.queryAvailableAudioRoutes(),
            currentRoute = if (defaultSpeaker) AudioRouteOption.SPEAKER else AudioRouteOption.EARPIECE,
            isMinimized = false
        )

        viewModelScope.launch {
            val created = repository.createCall(caller = me, callee = target, mediaType = mediaType)
            created.onSuccess { callId ->
                val placeholder = VoiceCall(
                    id = callId,
                    callerUid = me.uid,
                    calleeUid = target.uid,
                    participantUids = listOf(me.uid, target.uid),
                    callerUsername = me.username,
                    callerDisplayName = me.displayName,
                    callerPhotoUrl = me.photoUrl,
                    calleeUsername = target.username,
                    calleeDisplayName = target.displayName,
                    calleePhotoUrl = target.photoUrl,
                    mediaType = mediaType.name,
                    status = CallStatus.RINGING.name
                )
                _activeCall.update { it.copy(call = placeholder, statusText = if (isVideo) "Görüntülü çalıyor..." else "Çalıyor...") }
                try {
                    runCatching { webRtcEngine.prepareAudioSession(defaultSpeaker = defaultSpeaker) }
                    webRtcEngine.initializePeerConnection(
                        enableNoiseSuppression = currentSettings.callNoiseSuppression,
                        enableVideo = isVideo
                    )
                    webRtcEngine.startOutgoingRingbackTone(playSound = currentSettings.soundEnabled)
                    webRtcEngine.createOffer(
                        onOfferCreated = { offerSdp ->
                            viewModelScope.launch {
                                val first = repository.updateOfferSdp(callId, offerSdp)
                                if (first.isFailure) {
                                    delay(500L)
                                    val second = repository.updateOfferSdp(callId, offerSdp)
                                    if (second.isFailure) {
                                        Log.e("CallsViewModel", "updateOfferSdp failed after retry")
                                    }
                                }
                            }
                        },
                        onError = { err ->
                            Log.e("CallsViewModel", "Offer failed: $err")
                            endCurrentCall(CallStatus.ENDED, "Bağlantı kurulamadı")
                        }
                    )
                    observeActiveCall(callId)
                    startRingTimeout(callId, isCaller = true)
                } catch (e: Throwable) {
                    Log.e("CallsViewModel", "Start call failed: ${e.message}", e)
                    repository.updateCallStatus(
                        callId = callId,
                        status = CallStatus.ENDED,
                        callerUid = me.uid,
                        calleeUid = target.uid
                    )
                    finishUi(if (isVideo) "Görüntülü arama başlatılamadı" else "Ses motoru başlatılamadı")
                }
            }.onFailure { err ->
                finishUi(unwrapFirestoreMessage(err, "Arama başlatılamadı."))
            }
        }
    }

    fun acceptIncomingCall() {
        val state = _activeCall.value
        val call = state.call ?: return
        if (state.phase != CallPhase.INCOMING_RINGING) return

        webRtcEngine.stopRingFeedback()
        ImaChatNotificationHelper.cancelCallNotification(context, call.id)
        ringTimeoutJob?.cancel()
        val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
        val defaultSpeaker = isVideo || currentSettings.callSpeakerDefault
        _activeCall.update {
            it.copy(
                phase = CallPhase.CONNECTING,
                statusText = "Bağlanıyor...",
                isVideo = isVideo,
                isCameraOn = isVideo
            )
        }

        try {
            runCatching { webRtcEngine.prepareAudioSession(defaultSpeaker = defaultSpeaker) }
            webRtcEngine.initializePeerConnection(
                enableNoiseSuppression = currentSettings.callNoiseSuppression,
                enableVideo = isVideo
            )
            if (call.offerSdp.isNotBlank()) {
                respondToOffer(call.id, call.offerSdp)
            }
        } catch (e: Throwable) {
            Log.e("CallsViewModel", "Accept call failed: ${e.message}", e)
            endCurrentCall(CallStatus.ENDED, "Bağlantı kurulamadı")
        }
    }

    fun openOrAcceptIncomingCallById(callId: String, autoAccept: Boolean) {
        if (callId.isBlank()) return
        val cur = _activeCall.value
        if (cur.call?.id == callId) {
            if (autoAccept && cur.phase == CallPhase.INCOMING_RINGING) {
                acceptIncomingCall()
            }
            _activeCall.update { it.copy(isMinimized = false) }
            return
        }
        viewModelScope.launch {
            val match = callHistory.value.firstOrNull { it.id == callId && it.status == CallStatus.RINGING.name }
                ?: callHistory.value.firstOrNull { it.id == callId }
            if (match != null) {
                ignoredIncomingCallIds.remove(match.id)
                inspectIncomingCalls(listOf(match))
                if (autoAccept && _activeCall.value.call?.id == match.id && _activeCall.value.phase == CallPhase.INCOMING_RINGING) {
                    acceptIncomingCall()
                }
            }
        }
    }

    private fun respondToOffer(callId: String, offerSdp: String, isRenegotiation: Boolean = false) {
        if (!isRenegotiation && offerHandledForCallId == callId) return
        if (lastAppliedOfferSdp == offerSdp) return
        offerHandledForCallId = callId
        lastAppliedOfferSdp = offerSdp
        val active = _activeCall.value.call
        webRtcEngine.handleOfferAndCreateAnswer(
            offerSdp = offerSdp,
            onAnswerCreated = { answerSdp ->
                viewModelScope.launch {
                    val first = repository.acceptCallWithAnswer(
                        callId = callId,
                        answerSdp = answerSdp,
                        callerUid = if (isRenegotiation) "" else active?.callerUid.orEmpty(),
                        calleeUid = if (isRenegotiation) "" else active?.calleeUid.orEmpty()
                    )
                    if (first.isFailure) {
                        delay(500L)
                        repository.acceptCallWithAnswer(
                            callId = callId,
                            answerSdp = answerSdp,
                            callerUid = if (isRenegotiation) "" else active?.callerUid.orEmpty(),
                            calleeUid = if (isRenegotiation) "" else active?.calleeUid.orEmpty()
                        ).onFailure {
                            if (!isRenegotiation) {
                                endCurrentCall(CallStatus.ENDED, "Arama yanıtlanamadı")
                            }
                        }
                    }
                }
            },
            onError = { err ->
                Log.e("CallsViewModel", "Answer failed: $err")
                if (!isRenegotiation) {
                    offerHandledForCallId = null
                    lastAppliedOfferSdp = null
                    endCurrentCall(CallStatus.ENDED, "Bağlantı kurulamadı")
                }
            }
        )
    }

    fun rejectIncomingCall() {
        val call = _activeCall.value.call
        webRtcEngine.release()
        cancelCallJobs()
        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, call.id)
            viewModelScope.launch {
                repository.updateCallStatus(
                    callId = call.id,
                    status = CallStatus.REJECTED,
                    callerUid = call.callerUid,
                    calleeUid = call.calleeUid
                )
            }
        }
        finishUi("Arama reddedildi")
    }

    fun endCurrentCall(
        explicitStatus: CallStatus? = null,
        reasonText: String? = null
    ) {
        val state = _activeCall.value
        val call = state.call
        val elapsed = state.durationSec
        val targetStatus = explicitStatus ?: when {
            state.phase == CallPhase.OUTGOING_RINGING -> CallStatus.CANCELLED
            state.phase == CallPhase.INCOMING_RINGING -> CallStatus.REJECTED
            else -> CallStatus.ENDED
        }

        webRtcEngine.release()
        cancelCallJobs()

        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, call.id)
            viewModelScope.launch {
                repository.updateCallStatus(
                    callId = call.id,
                    status = targetStatus,
                    durationSec = elapsed,
                    callerUid = call.callerUid,
                    calleeUid = call.calleeUid
                )
            }
        }

        val label = reasonText ?: when (targetStatus) {
            CallStatus.CANCELLED -> "Arama iptal edildi"
            CallStatus.REJECTED -> "Arama reddedildi"
            CallStatus.MISSED -> "Cevap yok"
            CallStatus.BUSY -> "Kullanıcı meşgul"
            else -> if (elapsed > 0L) "Arama sonlandırıldı • ${formatCallDuration(elapsed)}" else "Arama sonlandırıldı"
        }
        finishUi(label)
    }

    /**
     * Releases the 1-to-1 WebRTC session cleanly so the user can seamlessly continue
     * inside a multi-party group call (audio or video) without camera/mic contention.
     */
    fun releaseForGroupUpgrade(): ActiveCallState {
        val snapshot = _activeCall.value
        val call = snapshot.call
        val elapsed = snapshot.durationSec
        webRtcEngine.release()
        cancelCallJobs()
        autoCloseJob?.cancel()
        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, call.id)
            viewModelScope.launch {
                repository.updateCallStatus(
                    callId = call.id,
                    status = CallStatus.ENDED,
                    durationSec = elapsed,
                    callerUid = call.callerUid,
                    calleeUid = call.calleeUid
                )
            }
        }
        _activeCall.value = ActiveCallState()
        return snapshot
    }

    fun toggleMute() {
        val next = !_activeCall.value.isMuted
        webRtcEngine.setMuted(next)
        _activeCall.update { it.copy(isMuted = next) }
    }

    fun toggleCamera() {
        if (!_activeCall.value.isVideo) return
        val next = !_activeCall.value.isCameraOn
        webRtcEngine.setCameraEnabled(next)
        _activeCall.update { it.copy(isCameraOn = next) }
    }

    fun switchCamera() {
        if (!_activeCall.value.isVideo || _activeCall.value.isScreenSharing) return
        webRtcEngine.switchCamera()
    }

    fun startScreenShare(permissionData: Intent) {
        if (!_activeCall.value.isVideo) {
            _feedback.value = "Ekran paylaşımı yalnızca görüntülü aramalarda kullanılabilir."
            return
        }
        viewModelScope.launch {
            val peerName = _activeCall.value.peerDisplayName.ifBlank { "@${_activeCall.value.peerUsername}" }
            ScreenShareServiceController.start(
                context = context,
                title = "Ekran paylaşılıyor",
                body = "$peerName ile görüntülü görüşmede ekranınız paylaşılıyor."
            )
            // Wait briefly for Android 14+ foreground service promotion before starting MediaProjection
            var waited = 0L
            while (!ScreenShareServiceController.isServiceRunning && waited < 1500L) {
                delay(50L)
                waited += 50L
            }
            webRtcEngine.startScreenShare(
                mediaProjectionData = permissionData,
                onStarted = {
                    _activeCall.update { it.copy(isScreenSharing = true) }
                    _feedback.value = "Ekran paylaşımı başladı. Göstermek istediğiniz uygulamayı açabilirsiniz."
                },
                onError = { msg ->
                    ScreenShareServiceController.stop(context)
                    _activeCall.update { it.copy(isScreenSharing = false) }
                    _feedback.value = msg
                }
            )
        }
    }

    fun stopScreenShare() {
        webRtcEngine.stopScreenShare(resumeCamera = true)
        _activeCall.update { it.copy(isScreenSharing = false) }
    }

    fun attachLocalVideoRenderer(renderer: org.webrtc.SurfaceViewRenderer, isPip: Boolean = true) {
        webRtcEngine.attachLocalRenderer(renderer, isPip)
    }

    fun attachRemoteVideoRenderer(renderer: org.webrtc.SurfaceViewRenderer, isPip: Boolean = false) {
        webRtcEngine.attachRemoteRenderer(renderer, isPip)
    }

    fun detachLocalVideoRenderer(renderer: org.webrtc.SurfaceViewRenderer) {
        webRtcEngine.detachLocalRenderer(renderer)
    }

    fun detachRemoteVideoRenderer(renderer: org.webrtc.SurfaceViewRenderer) {
        webRtcEngine.detachRemoteRenderer(renderer)
    }

    fun detachVideoRenderers() {
        webRtcEngine.detachRenderers()
    }

    fun toggleSpeakerQuick() {
        val cur = _activeCall.value
        val target = if (cur.currentRoute == AudioRouteOption.SPEAKER) {
            when {
                AudioRouteOption.BLUETOOTH in cur.availableRoutes -> AudioRouteOption.BLUETOOTH
                AudioRouteOption.WIRED_HEADSET in cur.availableRoutes -> AudioRouteOption.WIRED_HEADSET
                else -> AudioRouteOption.EARPIECE
            }
        } else {
            AudioRouteOption.SPEAKER
        }
        selectAudioRoute(target)
    }

    fun selectAudioRoute(route: AudioRouteOption) {
        webRtcEngine.selectAudioRoute(route)
        _activeCall.update { it.copy(currentRoute = route) }
    }

    fun setMinimized(minimized: Boolean) {
        _activeCall.update { it.copy(isMinimized = minimized) }
    }

    fun hideCallFromHistory(callId: String) {
        viewModelScope.launch {
            repository.hideCallFromHistory(callId)
                .onSuccess { _feedback.value = "Arama kaydı silindi." }
                .onFailure { _feedback.value = "Kayıt silinemedi." }
        }
    }

    fun hideCallsFromHistory(callIds: Collection<String>) {
        val distinctIds = callIds.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return
        viewModelScope.launch {
            repository.hideCallsFromHistory(distinctIds)
                .onSuccess {
                    _feedback.value = if (distinctIds.size == 1) {
                        "Arama kaydı silindi."
                    } else {
                        "${distinctIds.size} arama kaydı silindi."
                    }
                }
                .onFailure { _feedback.value = "Seçilen kayıtlar silinemedi." }
        }
    }

    private fun observeActiveCall(callId: String) {
        callDocJob?.cancel()
        candidatesJob?.cancel()

        callDocJob = viewModelScope.launch {
            repository.observeCallById(callId)
                .catch { emit(null) }
                .collect { updated ->
                    if (updated == null) return@collect
                    _activeCall.update { it.copy(call = updated) }
                    val cur = _activeCall.value

                    when (updated.status) {
                        CallStatus.ACCEPTED.name -> {
                            ringTimeoutJob?.cancel()
                            webRtcEngine.stopRingFeedback()
                            if (cur.isOutgoing && updated.answerSdp.isNotBlank() && updated.answerSdp != lastAppliedAnswerSdp) {
                                lastAppliedAnswerSdp = updated.answerSdp
                                if (cur.phase != CallPhase.CONNECTED) {
                                    _activeCall.update { it.copy(phase = CallPhase.CONNECTING, statusText = "Bağlanıyor...") }
                                }
                                webRtcEngine.setRemoteAnswer(
                                    answerSdp = updated.answerSdp,
                                    onError = { err ->
                                        Log.e("CallsViewModel", "Remote answer error: $err")
                                    }
                                )
                            } else if (!cur.isOutgoing && updated.offerSdp.isNotBlank() &&
                                lastAppliedOfferSdp != null &&
                                updated.offerSdp != lastAppliedOfferSdp &&
                                (cur.phase == CallPhase.CONNECTED || cur.phase == CallPhase.CONNECTING)
                            ) {
                                // Peer initiated an ICE restart renegotiation
                                respondToOffer(updated.id, updated.offerSdp, isRenegotiation = true)
                            } else if (!cur.isOutgoing && cur.phase == CallPhase.CONNECTING) {
                                startCallTimerIfNeeded()
                            }
                        }
                        CallStatus.REJECTED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, updated.id)
                            webRtcEngine.release()
                            cancelCallJobs()
                            finishUi("Arama reddedildi")
                        }
                        CallStatus.BUSY.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, updated.id)
                            webRtcEngine.release()
                            cancelCallJobs()
                            finishUi("Kullanıcı başka bir görüşmede")
                        }
                        CallStatus.CANCELLED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, updated.id)
                            webRtcEngine.release()
                            cancelCallJobs()
                            finishUi("Arama iptal edildi")
                        }
                        CallStatus.MISSED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, updated.id)
                            webRtcEngine.release()
                            cancelCallJobs()
                            finishUi("Cevap yok")
                        }
                        CallStatus.ENDED.name -> {
                            ImaChatNotificationHelper.cancelCallNotification(context, updated.id)
                            val elapsed = maxOf(cur.durationSec, updated.durationSec)
                            webRtcEngine.release()
                            cancelCallJobs()
                            finishUi(
                                if (elapsed > 0L) "Arama sonlandırıldı • ${formatCallDuration(elapsed)}"
                                else "Arama sonlandırıldı"
                            )
                        }
                        CallStatus.RINGING.name -> {
                            if (!cur.isOutgoing && cur.phase == CallPhase.CONNECTING && updated.offerSdp.isNotBlank()) {
                                respondToOffer(updated.id, updated.offerSdp)
                            }
                        }
                    }
                }
        }

        candidatesJob = viewModelScope.launch {
            repository.observeIceCandidates(callId)
                .catch { emit(emptyList()) }
                .collect { candidates ->
                    candidates.forEach { cand ->
                        if (cand.senderUid == currentUserId) return@forEach
                        val dedupKey = cand.id.ifBlank { "${cand.sdpMid}_${cand.sdpMLineIndex}_${cand.candidate}" }
                        if (processedCandidateIds.add(dedupKey)) {
                            webRtcEngine.addRemoteIceCandidate(
                                IceCandidate(cand.sdpMid, cand.sdpMLineIndex, cand.candidate)
                            )
                        }
                    }
                }
        }
    }

    private fun handleIceConnectionState(iceState: PeerConnection.IceConnectionState) {
        when (iceState) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> {
                iceFailedGraceJob?.cancel()
                iceFailedGraceJob = null
                iceDisconnectJob?.cancel()
                iceDisconnectJob = null
                iceRestartAttempts = 0
                webRtcEngine.setVideoQualityConstrained(false)
                webRtcEngine.stopRingFeedback()
                ringTimeoutJob?.cancel()
                _activeCall.update {
                    it.copy(
                        phase = CallPhase.CONNECTED,
                        statusText = "Bağlandı",
                        connectionQuality = if (it.connectionQuality == CallConnectionQuality.RECONNECTING ||
                            it.connectionQuality == CallConnectionQuality.UNKNOWN
                        ) {
                            CallConnectionQuality.GOOD
                        } else {
                            it.connectionQuality
                        }
                    )
                }
                startCallTimerIfNeeded()
                startStatsPollingIfNeeded()
            }
            PeerConnection.IceConnectionState.CHECKING -> {
                iceFailedGraceJob?.cancel()
                iceFailedGraceJob = null
            }
            PeerConnection.IceConnectionState.DISCONNECTED -> {
                if (_activeCall.value.phase == CallPhase.CONNECTED) {
                    _activeCall.update {
                        it.copy(
                            statusText = "Yeniden bağlanıyor...",
                            connectionQuality = CallConnectionQuality.RECONNECTING
                        )
                    }
                    webRtcEngine.setVideoQualityConstrained(true)
                    if (iceDisconnectJob?.isActive != true) {
                        val disconnectedCallId = _activeCall.value.call?.id
                        iceDisconnectJob = viewModelScope.launch {
                            delay(2_500L)
                            val cur = _activeCall.value
                            if (cur.call?.id == disconnectedCallId && cur.phase == CallPhase.CONNECTED) {
                                performIceRestart(disconnectedCallId, cur.isOutgoing)
                            }
                        }
                    }
                }
            }
            PeerConnection.IceConnectionState.FAILED -> {
                if (iceFailedGraceJob?.isActive == true) return
                val failedCallId = _activeCall.value.call?.id
                val outgoing = _activeCall.value.isOutgoing
                _activeCall.update {
                    if (it.phase == CallPhase.CONNECTED || it.phase == CallPhase.CONNECTING) {
                        it.copy(
                            statusText = "Yeniden bağlanıyor...",
                            connectionQuality = CallConnectionQuality.RECONNECTING
                        )
                    } else it
                }
                webRtcEngine.setVideoQualityConstrained(true)
                performIceRestart(failedCallId, outgoing)
                iceFailedGraceJob = viewModelScope.launch {
                    if (iceRestartAttempts < 2) {
                        delay(5_000L)
                        val mid = _activeCall.value
                        if (mid.call?.id == failedCallId &&
                            (mid.phase == CallPhase.CONNECTED || mid.phase == CallPhase.CONNECTING)
                        ) {
                            performIceRestart(failedCallId, mid.isOutgoing)
                        }
                        delay(11_000L)
                    } else {
                        delay(16_000L)
                    }
                    val cur = _activeCall.value
                    if (cur.call?.id == failedCallId &&
                        (cur.phase == CallPhase.CONNECTED || cur.phase == CallPhase.CONNECTING)
                    ) {
                        endCurrentCall(CallStatus.ENDED, "Bağlantı koptu")
                    }
                }
            }
            else -> {}
        }
    }

    private fun performIceRestart(callId: String?, isOutgoing: Boolean) {
        iceRestartAttempts++
        if (isOutgoing && !callId.isNullOrBlank()) {
            webRtcEngine.createIceRestartOffer(
                onOfferCreated = { newOfferSdp ->
                    viewModelScope.launch {
                        repository.updateOfferSdp(callId, newOfferSdp)
                    }
                },
                onError = { err ->
                    Log.w("CallsViewModel", "ICE restart offer failed: $err")
                    webRtcEngine.restartIce()
                }
            )
        } else {
            webRtcEngine.restartIce()
        }
    }

    private fun startStatsPollingIfNeeded() {
        if (statsJob?.isActive == true) return
        statsJob = viewModelScope.launch {
            while (true) {
                delay(3_000L)
                val st = _activeCall.value
                if (st.phase == CallPhase.CONNECTED) {
                    webRtcEngine.pollConnectionStats { quality, rttMs ->
                        _activeCall.update { cur ->
                            if (cur.phase == CallPhase.CONNECTED && cur.connectionQuality != CallConnectionQuality.RECONNECTING) {
                                cur.copy(connectionQuality = quality, rttMs = rttMs)
                            } else cur
                        }
                    }
                }
            }
        }
    }

    private fun startRingTimeout(callId: String, isCaller: Boolean) {
        ringTimeoutJob?.cancel()
        ringTimeoutJob = viewModelScope.launch {
            delay(60_000L)
            val phase = _activeCall.value.phase
            if (phase == CallPhase.OUTGOING_RINGING || phase == CallPhase.INCOMING_RINGING) {
                val curCall = _activeCall.value.call
                ImaChatNotificationHelper.cancelCallNotification(context, callId)
                webRtcEngine.release()
                cancelCallJobs()
                if (isCaller) {
                    repository.updateCallStatus(
                        callId = callId,
                        status = CallStatus.MISSED,
                        callerUid = curCall?.callerUid.orEmpty(),
                        calleeUid = curCall?.calleeUid.orEmpty()
                    )
                }
                finishUi(if (isCaller) "Cevap yok" else "Cevapsız arama")
            }
        }
    }

    private fun startCallTimerIfNeeded() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _activeCall.update { st ->
                    if (st.phase == CallPhase.CONNECTED || st.phase == CallPhase.CONNECTING) {
                        st.copy(durationSec = st.durationSec + 1L)
                    } else st
                }
            }
        }
    }

    private fun finishUi(message: String) {
        _activeCall.update {
            it.copy(
                phase = CallPhase.ENDED,
                statusText = message,
                endReason = message,
                isScreenSharing = false,
                hasRemoteVideo = false,
                isMinimized = false
            )
        }
        autoCloseJob?.cancel()
        autoCloseJob = viewModelScope.launch {
            delay(1800L)
            if (_activeCall.value.phase == CallPhase.ENDED) {
                _activeCall.value = ActiveCallState()
            }
        }
    }

    private fun cancelCallJobs() {
        callDocJob?.cancel()
        candidatesJob?.cancel()
        timerJob?.cancel()
        ringTimeoutJob?.cancel()
        iceFailedGraceJob?.cancel()
        iceDisconnectJob?.cancel()
        statsJob?.cancel()
        iceRestartAttempts = 0
        callDocJob = null
        candidatesJob = null
        timerJob = null
        ringTimeoutJob = null
        iceFailedGraceJob = null
        iceDisconnectJob = null
        statsJob = null
    }

    override fun onCleared() {
        ScreenShareServiceController.removeStopListener(screenShareStopListener)
        cancelCallJobs()
        autoCloseJob?.cancel()
        webRtcEngine.destroy()
        super.onCleared()
    }
}

fun formatCallDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
