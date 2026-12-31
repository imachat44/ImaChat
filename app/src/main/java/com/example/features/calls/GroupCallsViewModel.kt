package com.example.features.calls

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.AudioRouteOption
import com.example.core.model.CallInvite
import com.example.core.model.CallMediaType
import com.example.core.model.ChatRoom
import com.example.core.model.GroupCallStatus
import com.example.core.model.GroupVoiceCall
import com.example.core.model.PublicProfile
import com.example.core.model.UserSettings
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
import org.webrtc.SurfaceViewRenderer

enum class GroupCallPhase {
    IDLE,
    INCOMING_RINGING,
    JOINING,
    CONNECTED,
    ENDED
}

data class ActiveGroupCallState(
    val call: GroupVoiceCall? = null,
    val phase: GroupCallPhase = GroupCallPhase.IDLE,
    val statusText: String = "",
    val durationSec: Long = 0L,
    val isMuted: Boolean = false,
    val isVideo: Boolean = false,
    val isCameraOn: Boolean = true,
    val isScreenSharing: Boolean = false,
    val remoteVideoActiveUids: Set<String> = emptySet(),
    val connectedPeerUids: Set<String> = emptySet(),
    val currentRoute: AudioRouteOption = AudioRouteOption.SPEAKER,
    val availableRoutes: List<AudioRouteOption> = listOf(AudioRouteOption.EARPIECE, AudioRouteOption.SPEAKER),
    val isMinimized: Boolean = false,
    val endReason: String? = null,
    val connectionQuality: CallConnectionQuality = CallConnectionQuality.UNKNOWN,
    val rttMs: Int? = null
)

data class PendingDirectInvite(
    val call: GroupVoiceCall,
    val existingPeer: PublicProfile,
    val invitedProfiles: List<PublicProfile>,
    val statusText: String
)

class GroupCallsViewModel(
    appContext: Context,
    private val repository: GroupCallsRepository,
    val currentUserId: String
) : ViewModel() {

    @SuppressLint("StaticFieldLeak")
    private val context = appContext.applicationContext

    val activeGroupCalls: StateFlow<List<GroupVoiceCall>> = repository.observeActiveGroupCallsForUser(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _state = MutableStateFlow(ActiveGroupCallState())
    val state: StateFlow<ActiveGroupCallState> = _state.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _pendingDirectInvite = MutableStateFlow<PendingDirectInvite?>(null)
    val pendingDirectInvite: StateFlow<PendingDirectInvite?> = _pendingDirectInvite.asStateFlow()

    private var pendingInviteJob: Job? = null
    private var pendingInviteTimeoutJob: Job? = null
    private var isTransitioningFromDirect = false

    private var currentSettings: UserSettings = UserSettings(uid = currentUserId)
    private var blockedUids: Set<String> = emptySet()

    private var callDocJob: Job? = null
    private var peerSignalsJob: Job? = null
    private var candidatesJob: Job? = null
    private var timerJob: Job? = null
    private var autoCloseJob: Job? = null
    private var statsJob: Job? = null

    private val offeredToUids = mutableSetOf<String>()
    private val answeredFromUids = mutableSetOf<String>()
    private val appliedAnswersFromUids = mutableSetOf<String>()
    private val processedCandidateIds = mutableSetOf<String>()
    private val ignoredIncomingCallIds = mutableSetOf<String>()
    private val peerReconnectJobs = mutableMapOf<String, Job>()

    private val engine: GroupWebRtcAudioEngine

    private val screenShareStopListener: () -> Unit = {
        if (_state.value.isScreenSharing) {
            stopScreenShare()
        }
    }

    init {
        engine = GroupWebRtcAudioEngine(
            context = context,
            onLocalIceCandidate = { remoteUid, candidate ->
                val callId = _state.value.call?.id ?: return@GroupWebRtcAudioEngine
                viewModelScope.launch {
                    repository.addIceCandidate(
                        callId = callId,
                        targetUid = remoteUid,
                        sdpMid = candidate.sdpMid,
                        sdpMLineIndex = candidate.sdpMLineIndex,
                        candidate = candidate.sdp
                    )
                }
            },
            onPeerConnectionStateChanged = { remoteUid, iceState ->
                handlePeerIceState(remoteUid, iceState)
            },
            onAvailableRoutesChanged = { routes, selected ->
                _state.update { it.copy(availableRoutes = routes, currentRoute = selected) }
            },
            onRemoteVideoTrackChanged = { remoteUid, hasTrack ->
                _state.update { st ->
                    val next = if (hasTrack) {
                        st.remoteVideoActiveUids + remoteUid
                    } else {
                        st.remoteVideoActiveUids - remoteUid
                    }
                    st.copy(remoteVideoActiveUids = next)
                }
            },
            onCameraStartFailed = { reason ->
                _state.update { it.copy(isCameraOn = false) }
                _feedback.value = reason
            }
        )

        engine.setScreenShareStoppedListener {
            _state.update { it.copy(isScreenSharing = false) }
            _feedback.value = "Ekran paylaşımı sonlandırıldı."
        }
        ScreenShareServiceController.addStopListener(screenShareStopListener)

        viewModelScope.launch {
            activeGroupCalls.collect { calls ->
                inspectIncomingGroupCalls(calls)
            }
        }
    }

    fun syncUserContext(settings: UserSettings, blocked: Set<String>) {
        currentSettings = settings
        blockedUids = blocked
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun handlePeerIceState(remoteUid: String, iceState: PeerConnection.IceConnectionState) {
        when (iceState) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> {
                peerReconnectJobs.remove(remoteUid)?.cancel()
                engine.setPeerVideoConstrained(remoteUid, false)
                engine.stopRingFeedback()
                _state.update { st ->
                    st.copy(
                        phase = GroupCallPhase.CONNECTED,
                        connectedPeerUids = st.connectedPeerUids + remoteUid,
                        statusText = "Bağlandı",
                        connectionQuality = if (st.connectionQuality == CallConnectionQuality.RECONNECTING ||
                            st.connectionQuality == CallConnectionQuality.UNKNOWN
                        ) {
                            CallConnectionQuality.GOOD
                        } else {
                            st.connectionQuality
                        }
                    )
                }
                startTimerIfNeeded()
                startStatsPollingIfNeeded()
            }
            PeerConnection.IceConnectionState.DISCONNECTED -> {
                engine.setPeerVideoConstrained(remoteUid, true)
                _state.update { st ->
                    st.copy(connectionQuality = CallConnectionQuality.RECONNECTING)
                }
                if (peerReconnectJobs[remoteUid]?.isActive != true) {
                    peerReconnectJobs[remoteUid] = viewModelScope.launch {
                        delay(2_500L)
                        if (engine.hasPeerConnection(remoteUid)) {
                            engine.restartIce(remoteUid)
                        }
                    }
                }
            }
            PeerConnection.IceConnectionState.FAILED -> {
                engine.setPeerVideoConstrained(remoteUid, true)
                engine.restartIce(remoteUid)
                _state.update { st ->
                    st.copy(
                        connectedPeerUids = st.connectedPeerUids - remoteUid,
                        connectionQuality = if (st.connectedPeerUids.size <= 1) CallConnectionQuality.RECONNECTING else st.connectionQuality
                    )
                }
            }
            PeerConnection.IceConnectionState.CLOSED -> {
                peerReconnectJobs.remove(remoteUid)?.cancel()
                _state.update { st ->
                    st.copy(connectedPeerUids = st.connectedPeerUids - remoteUid)
                }
            }
            else -> {}
        }
    }

    private fun startStatsPollingIfNeeded() {
        if (statsJob?.isActive == true) return
        statsJob = viewModelScope.launch {
            while (true) {
                delay(3_000L)
                val st = _state.value
                if (st.phase == GroupCallPhase.CONNECTED && st.connectedPeerUids.isNotEmpty()) {
                    engine.pollConnectionStats { quality, rtt ->
                        _state.update { cur ->
                            if (cur.phase == GroupCallPhase.CONNECTED && cur.connectedPeerUids.isNotEmpty()) {
                                cur.copy(connectionQuality = quality, rttMs = rtt)
                            } else cur
                        }
                    }
                }
            }
        }
    }

    private fun inspectIncomingGroupCalls(calls: List<GroupVoiceCall>) {
        val nowMs = System.currentTimeMillis()
        val incoming = calls.firstOrNull { call ->
            if (call.id.isBlank() || call.id in ignoredIncomingCallIds) return@firstOrNull false
            if (call.starterUid == currentUserId) return@firstOrNull false
            if (currentUserId in call.joinedUids || currentUserId in call.declinedUids) return@firstOrNull false
            if (call.starterUid in blockedUids) return@firstOrNull false
            val updatedMs = call.updatedAt?.toDate()?.time ?: call.createdAt?.toDate()?.time ?: nowMs
            (nowMs - updatedMs) in -120_000L..180_000L
        } ?: return

        val cur = _state.value
        if (cur.phase != GroupCallPhase.IDLE && cur.phase != GroupCallPhase.ENDED) return
        if (!currentSettings.callNotifications) return

        autoCloseJob?.cancel()
        ignoredIncomingCallIds.add(incoming.id)
        val isVideo = incoming.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)

        _state.value = ActiveGroupCallState(
            call = incoming,
            phase = GroupCallPhase.INCOMING_RINGING,
            statusText = if (isVideo) "Gelen görüntülü grup araması..." else "Gelen sesli grup araması...",
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        engine.startIncomingRingFeedback(
            playSound = currentSettings.soundEnabled,
            vibrate = currentSettings.callVibrate && currentSettings.vibrateEnabled
        )
        ImaChatNotificationHelper.showIncomingCallNotification(
            context = context,
            callId = "grp_${incoming.id}",
            callerName = incoming.groupName.ifBlank { incoming.starterDisplayName },
            callerUsername = incoming.starterUsername,
            soundEnabled = currentSettings.soundEnabled,
            vibrateEnabled = currentSettings.callVibrate && currentSettings.vibrateEnabled,
            chatId = incoming.chatId.takeUnless { it.startsWith("adhoc_") },
            deduplicate = true,
            isVideo = isVideo,
            isGroup = true
        )
        observeActiveCall(incoming.id)
    }

    fun startGroupCall(
        chatRoom: ChatRoom,
        starter: PublicProfile,
        directoryProfiles: List<PublicProfile>,
        mediaType: CallMediaType
    ) {
        if (chatRoom.onlyAdminsCanCall && currentUserId !in chatRoom.adminUids) {
            _feedback.value = "Bu grupta yalnızca yöneticiler arama başlatabilir."
            return
        }
        val existingActive = activeGroupCalls.value.firstOrNull {
            it.chatId == chatRoom.id && it.status != GroupCallStatus.ENDED.name
        }
        if (existingActive != null) {
            joinGroupCall(existingActive)
            return
        }
        if (_state.value.phase != GroupCallPhase.IDLE && _state.value.phase != GroupCallPhase.ENDED) {
            _feedback.value = "Zaten aktif bir grup aramasındasınız."
            return
        }

        val isVideo = mediaType == CallMediaType.VIDEO
        resetSignalingSets()
        autoCloseJob?.cancel()

        _state.value = ActiveGroupCallState(
            call = null,
            phase = GroupCallPhase.JOINING,
            statusText = if (isVideo) "Görüntülü grup araması başlatılıyor..." else "Grup araması başlatılıyor...",
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        viewModelScope.launch {
            repository.createGroupCall(
                chatRoom = chatRoom,
                starter = starter,
                directoryProfiles = directoryProfiles,
                mediaType = mediaType
            ).onSuccess { createdCall ->
                ignoredIncomingCallIds.add(createdCall.id)
                _state.update {
                    it.copy(
                        call = createdCall,
                        phase = GroupCallPhase.CONNECTED,
                        statusText = "Katılımcılar bekleniyor..."
                    )
                }
                startMediaAndObserve(createdCall, isStarter = true)
            }.onFailure { err ->
                finishUi(unwrapFirestoreMessage(err, "Grup araması başlatılamadı."))
            }
        }
    }

    fun upgradeFromDirectCall(
        starter: PublicProfile,
        existingPeer: PublicProfile,
        newProfiles: List<PublicProfile>,
        isVideo: Boolean
    ) {
        val invited = (listOf(existingPeer) + newProfiles)
            .filter { it.uid.isNotBlank() && it.uid != currentUserId }
            .distinctBy { it.uid }
        if (invited.isEmpty()) {
            _feedback.value = "Aramaya eklenecek kişi bulunamadı."
            return
        }
        if (_state.value.phase != GroupCallPhase.IDLE && _state.value.phase != GroupCallPhase.ENDED) {
            addParticipants(starter, invited)
            return
        }

        resetSignalingSets()
        autoCloseJob?.cancel()
        val mediaType = if (isVideo) CallMediaType.VIDEO else CallMediaType.AUDIO
        val groupTitle = if (invited.size == 2) {
            invited.joinToString(", ") { it.displayName.ifBlank { it.username } }
        } else {
            "${invited.first().displayName.ifBlank { invited.first().username }} +${invited.size - 1}"
        }

        _state.value = ActiveGroupCallState(
            call = null,
            phase = GroupCallPhase.JOINING,
            statusText = if (isVideo) "Görüntülü grup aramasına geçiliyor..." else "Grup aramasına geçiliyor...",
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        viewModelScope.launch {
            repository.createAdHocGroupCall(
                starter = starter,
                invitedProfiles = invited,
                title = groupTitle,
                mediaType = mediaType
            ).onSuccess { createdCall ->
                ignoredIncomingCallIds.add(createdCall.id)
                _state.update {
                    it.copy(
                        call = createdCall,
                        phase = GroupCallPhase.CONNECTED,
                        statusText = "Davet edildi, bağlanılıyor..."
                    )
                }
                if (isVideo) {
                    delay(250L)
                }
                startMediaAndObserve(createdCall, isStarter = true)
            }.onFailure { err ->
                finishUi(unwrapFirestoreMessage(err, "Kişiler aramaya eklenemedi."))
            }
        }
    }

    /**
     * Rings additional participants while keeping the current 1-to-1 voice/video call alive.
     * The active 1-to-1 call is NOT closed or disconnected when inviting someone.
     * Only after an invited person actually accepts does it add the existing peer and hand off
     * seamlessly to the multi-party group call.
     */
    fun inviteParticipantsWhileInDirectCall(
        starter: PublicProfile,
        existingPeer: PublicProfile,
        newProfiles: List<PublicProfile>,
        isVideo: Boolean,
        onReadyToTransition: () -> Unit
    ) {
        val additions = newProfiles
            .filter { it.uid.isNotBlank() && it.uid != currentUserId && it.uid != existingPeer.uid }
            .distinctBy { it.uid }
        if (additions.isEmpty()) {
            _feedback.value = "Aramaya eklenecek yeni kişi seçin."
            return
        }
        if (_state.value.phase != GroupCallPhase.IDLE && _state.value.phase != GroupCallPhase.ENDED) {
            addParticipants(starter, additions)
            return
        }

        val existingInvite = _pendingDirectInvite.value
        if (existingInvite != null) {
            val extra = additions.filter { candidate ->
                existingInvite.invitedProfiles.none { it.uid == candidate.uid }
            }
            if (extra.isEmpty()) {
                _feedback.value = "Seçilen kişiler zaten aranıyor."
                return
            }
            viewModelScope.launch {
                repository.addParticipantsToGroupCall(existingInvite.call, starter, extra)
                    .onSuccess { added ->
                        if (added.isNotEmpty()) {
                            val combined = (existingInvite.invitedProfiles + added).distinctBy { it.uid }
                            val label = if (combined.size == 1) {
                                "${combined.first().displayName.ifBlank { combined.first().username }} aranıyor..."
                            } else {
                                "${combined.size} kişi aranıyor..."
                            }
                            _pendingDirectInvite.update { cur ->
                                cur?.copy(
                                    call = cur.call.copy(
                                        participantUids = (cur.call.participantUids + added.map { it.uid }).distinct()
                                    ),
                                    invitedProfiles = combined,
                                    statusText = label
                                )
                            }
                            _feedback.value = label
                        }
                    }
                    .onFailure { err ->
                        _feedback.value = unwrapFirestoreMessage(err, "Kişi davet edilemedi.")
                    }
            }
            return
        }

        val mediaType = if (isVideo) CallMediaType.VIDEO else CallMediaType.AUDIO
        val allNames = (listOf(existingPeer) + additions)
            .filter { it.uid.isNotBlank() }
            .distinctBy { it.uid }
        val groupTitle = if (allNames.size == 2) {
            allNames.joinToString(", ") { it.displayName.ifBlank { it.username } }
        } else {
            "${allNames.first().displayName.ifBlank { allNames.first().username }} +${allNames.size - 1}"
        }
        val statusLabel = if (additions.size == 1) {
            "${additions.first().displayName.ifBlank { additions.first().username }} aranıyor..."
        } else {
            "${additions.size} kişi aranıyor..."
        }

        viewModelScope.launch {
            repository.createAdHocGroupCall(
                starter = starter,
                invitedProfiles = additions,
                title = groupTitle,
                mediaType = mediaType
            ).onSuccess { createdCall ->
                ignoredIncomingCallIds.add(createdCall.id)
                _pendingDirectInvite.value = PendingDirectInvite(
                    call = createdCall,
                    existingPeer = existingPeer,
                    invitedProfiles = additions,
                    statusText = statusLabel
                )
                _feedback.value = statusLabel

                pendingInviteTimeoutJob?.cancel()
                pendingInviteTimeoutJob = viewModelScope.launch {
                    delay(60_000L)
                    if (_pendingDirectInvite.value?.call?.id == createdCall.id && !isTransitioningFromDirect) {
                        cancelPendingDirectInvite(showFeedback = true, reason = "Cevap yok, görüşme devam ediyor.")
                    }
                }

                pendingInviteJob?.cancel()
                pendingInviteJob = viewModelScope.launch {
                    repository.observeGroupCallById(createdCall.id)
                        .catch { }
                        .collect { latest ->
                            val activeInvite = _pendingDirectInvite.value ?: return@collect
                            if (activeInvite.call.id != createdCall.id) return@collect
                            if (latest == null || latest.status == GroupCallStatus.ENDED.name) {
                                pendingInviteTimeoutJob?.cancel()
                                _pendingDirectInvite.value = null
                                return@collect
                            }

                            val invitedUids = activeInvite.invitedProfiles.map { it.uid }.toSet()
                            val someoneAccepted = latest.joinedUids.any { it in invitedUids }
                            if (someoneAccepted && !isTransitioningFromDirect) {
                                isTransitioningFromDirect = true
                                pendingInviteTimeoutJob?.cancel()
                                pendingInviteJob?.cancel()
                                _pendingDirectInvite.value = null

                                // Now invite the existing 1-to-1 peer into the active group call
                                val updatedCall = if (existingPeer.uid.isNotBlank() && existingPeer.uid !in latest.participantUids) {
                                    repository.addParticipantsToGroupCall(latest, starter, listOf(existingPeer))
                                    latest.copy(
                                        participantUids = (latest.participantUids + existingPeer.uid).distinct()
                                    )
                                } else {
                                    latest
                                }

                                // Transition cleanly only now that the new person answered
                                onReadyToTransition()
                                resetSignalingSets()
                                autoCloseJob?.cancel()
                                _state.value = ActiveGroupCallState(
                                    call = updatedCall,
                                    phase = GroupCallPhase.CONNECTED,
                                    statusText = "Grup görüşmesine bağlanılıyor...",
                                    isVideo = isVideo,
                                    isCameraOn = isVideo,
                                    availableRoutes = engine.queryAvailableAudioRoutes(),
                                    currentRoute = AudioRouteOption.SPEAKER,
                                    isMinimized = false
                                )
                                if (isVideo) {
                                    delay(250L)
                                }
                                startMediaAndObserve(updatedCall, isStarter = true)
                                isTransitioningFromDirect = false
                                return@collect
                            }

                            val allDeclined = invitedUids.isNotEmpty() && invitedUids.all { it in latest.declinedUids }
                            if (allDeclined && !isTransitioningFromDirect) {
                                cancelPendingDirectInvite(
                                    showFeedback = true,
                                    reason = "Davet reddedildi, mevcut görüşme devam ediyor."
                                )
                            }
                        }
                }
            }.onFailure { err ->
                _feedback.value = unwrapFirestoreMessage(err, "Kişi aranamadı, mevcut görüşme devam ediyor.")
            }
        }
    }

    fun cancelPendingDirectInvite(showFeedback: Boolean = false, reason: String? = null) {
        if (isTransitioningFromDirect) return
        val invite = _pendingDirectInvite.value ?: return
        pendingInviteJob?.cancel()
        pendingInviteTimeoutJob?.cancel()
        pendingInviteJob = null
        pendingInviteTimeoutJob = null
        _pendingDirectInvite.value = null
        viewModelScope.launch {
            repository.leaveGroupCall(invite.call, 0L)
        }
        if (showFeedback) {
            _feedback.value = reason ?: "Arama daveti iptal edildi."
        }
    }

    fun joinGroupCall(call: GroupVoiceCall) {
        if (call.status == GroupCallStatus.ENDED.name) {
            _feedback.value = "Bu grup araması sona erdi."
            return
        }
        engine.stopRingFeedback()
        ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
        ignoredIncomingCallIds.add(call.id)

        val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
        if (_state.value.call?.id != call.id) {
            resetSignalingSets()
        }
        autoCloseJob?.cancel()

        _state.value = ActiveGroupCallState(
            call = call,
            phase = GroupCallPhase.JOINING,
            statusText = "Bağlanılıyor...",
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        viewModelScope.launch {
            repository.joinGroupCall(call.id)
                .onSuccess {
                    _state.update { it.copy(phase = GroupCallPhase.CONNECTED, statusText = "Bağlandı") }
                    startMediaAndObserve(call, isStarter = false)
                }
                .onFailure { err ->
                    finishUi(unwrapFirestoreMessage(err, "Aramaya katılınamadı."))
                }
        }
    }

    fun openOrAcceptIncomingGroupCallById(callId: String, autoAccept: Boolean) {
        if (callId.isBlank()) return
        val cur = _state.value
        val existingCall = cur.call
        if (existingCall != null && existingCall.id == callId) {
            if (autoAccept && cur.phase == GroupCallPhase.INCOMING_RINGING) {
                joinGroupCall(existingCall)
            }
            _state.update { it.copy(isMinimized = false) }
            return
        }
        val match = activeGroupCalls.value.firstOrNull { it.id == callId }
        if (match != null) {
            if (autoAccept) {
                joinGroupCall(match)
            } else {
                ignoredIncomingCallIds.remove(match.id)
                inspectIncomingGroupCalls(listOf(match))
            }
        }
    }

    fun createCallLink(
        starter: PublicProfile,
        title: String,
        mediaType: CallMediaType,
        onCreated: (CallInvite, GroupVoiceCall) -> Unit,
        onError: (String) -> Unit = { _feedback.value = it }
    ) {
        viewModelScope.launch {
            repository.createCallLinkInvite(starter, title, mediaType)
                .onSuccess { (invite, call) ->
                    ignoredIncomingCallIds.add(call.id)
                    onCreated(invite, call)
                }
                .onFailure { err ->
                    onError(unwrapFirestoreMessage(err, err.message ?: "Arama bağlantısı oluşturulamadı."))
                }
        }
    }

    fun lookupCallInvite(
        rawInput: String,
        onFound: (CallInvite) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.lookupCallInvite(rawInput)
                .onSuccess { onFound(it) }
                .onFailure { err ->
                    onError(unwrapFirestoreMessage(err, err.message ?: "Arama bağlantısı kontrol edilemedi."))
                }
        }
    }

    fun joinCallByInvite(
        invite: CallInvite,
        joiner: PublicProfile,
        onJoined: () -> Unit = {},
        onError: (String) -> Unit = { _feedback.value = it }
    ) {
        if (_state.value.phase != GroupCallPhase.IDLE &&
            _state.value.phase != GroupCallPhase.ENDED &&
            _state.value.call?.id != invite.callId
        ) {
            onError("Zaten aktif bir grup aramasındasınız.")
            return
        }
        engine.stopRingFeedback()
        autoCloseJob?.cancel()
        resetSignalingSets()
        val isVideo = invite.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)

        _state.value = ActiveGroupCallState(
            call = null,
            phase = GroupCallPhase.JOINING,
            statusText = "Arama bağlantısıyla katılınıyor...",
            isVideo = isVideo,
            isCameraOn = isVideo,
            availableRoutes = engine.queryAvailableAudioRoutes(),
            currentRoute = AudioRouteOption.SPEAKER,
            isMinimized = false
        )

        viewModelScope.launch {
            repository.joinGroupCallByInvite(invite, joiner)
                .onSuccess { joinedCall ->
                    ignoredIncomingCallIds.add(joinedCall.id)
                    _state.update {
                        it.copy(
                            call = joinedCall,
                            phase = GroupCallPhase.CONNECTED,
                            statusText = if (joinedCall.joinedUids.size <= 1) {
                                "Katılımcılar bekleniyor..."
                            } else {
                                "Bağlandı"
                            }
                        )
                    }
                    startMediaAndObserve(joinedCall, isStarter = joinedCall.joinedUids.size <= 1)
                    onJoined()
                }
                .onFailure { err ->
                    val msg = unwrapFirestoreMessage(err, err.message ?: "Aramaya katılınamadı.")
                    finishUi(msg)
                    onError(msg)
                }
        }
    }

    fun revokeCallInvite(inviteCode: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.revokeCallInvite(inviteCode)
                .onSuccess {
                    _feedback.value = "Arama bağlantısı iptal edildi."
                    onDone()
                }
                .onFailure { err ->
                    _feedback.value = unwrapFirestoreMessage(err, err.message ?: "Arama bağlantısı iptal edilemedi.")
                }
        }
    }

    fun addParticipants(inviter: PublicProfile, newProfiles: List<PublicProfile>) {
        val currentCall = _state.value.call ?: return
        val filtered = newProfiles.filter { it.uid.isNotBlank() && it.uid != currentUserId && it.uid !in currentCall.participantUids }
        if (filtered.isEmpty()) {
            _feedback.value = "Seçilen kişiler zaten aramada."
            return
        }
        viewModelScope.launch {
            repository.addParticipantsToGroupCall(currentCall, inviter, filtered)
                .onSuccess { added ->
                    if (added.isNotEmpty()) {
                        _feedback.value = "${added.size} kişi aramaya davet edildi."
                    }
                }
                .onFailure { err ->
                    _feedback.value = unwrapFirestoreMessage(err, "Kişiler aramaya eklenemedi.")
                }
        }
    }

    private fun startMediaAndObserve(call: GroupVoiceCall, isStarter: Boolean) {
        val isVideo = call.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
        try {
            engine.prepareSession(
                defaultSpeaker = true,
                enableNoiseSuppression = currentSettings.callNoiseSuppression,
                enableVideo = isVideo
            )
            if (isStarter) {
                engine.startOutgoingRingbackTone(playSound = currentSettings.soundEnabled)
            }
            startTimerIfNeeded()
            observeActiveCall(call.id)
            syncPeerConnections(call)
        } catch (e: Throwable) {
            Log.e("GroupCallsVM", "startMediaAndObserve failed: ${e.message}", e)
            leaveCurrentCall("Arama motoru başlatılamadı")
        }
    }

    fun declineIncomingCall() {
        val call = _state.value.call
        engine.release()
        cancelJobs()
        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
            viewModelScope.launch {
                repository.declineGroupCall(call.id)
            }
        }
        finishUi("Arama reddedildi")
    }

    fun leaveCurrentCall(reason: String? = null) {
        val snapshot = _state.value
        val call = snapshot.call
        val elapsed = snapshot.durationSec
        engine.release()
        cancelJobs()
        if (call != null) {
            ImaChatNotificationHelper.cancelCallNotification(context, "grp_${call.id}")
            viewModelScope.launch {
                repository.leaveGroupCall(call, elapsed)
            }
        }
        val label = reason ?: if (elapsed > 0L) {
            "Aramadan ayrıldınız • ${formatCallDuration(elapsed)}"
        } else {
            "Aramadan ayrıldınız"
        }
        finishUi(label)
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        engine.setMuted(next)
        _state.update { it.copy(isMuted = next) }
    }

    fun toggleCamera() {
        if (!_state.value.isVideo) return
        val next = !_state.value.isCameraOn
        engine.setCameraEnabled(next)
        _state.update { it.copy(isCameraOn = next) }
    }

    fun switchCamera() {
        if (!_state.value.isVideo || _state.value.isScreenSharing) return
        engine.switchCamera()
    }

    fun startScreenShare(permissionData: Intent) {
        if (!_state.value.isVideo) {
            _feedback.value = "Ekran paylaşımı yalnızca görüntülü grup aramalarında kullanılabilir."
            return
        }
        viewModelScope.launch {
            val groupName = _state.value.call?.groupName?.ifBlank { "Grup araması" } ?: "Grup araması"
            ScreenShareServiceController.start(
                context = context,
                title = "Ekran paylaşılıyor",
                body = "$groupName görüşmesinde ekranınız paylaşılıyor."
            )
            var waited = 0L
            while (!ScreenShareServiceController.isServiceRunning && waited < 1500L) {
                delay(50L)
                waited += 50L
            }
            engine.startScreenShare(
                mediaProjectionData = permissionData,
                onStarted = {
                    _state.update { it.copy(isScreenSharing = true) }
                    _feedback.value = "Ekran paylaşımı başladı. Göstermek istediğiniz uygulamayı açabilirsiniz."
                },
                onError = { msg ->
                    ScreenShareServiceController.stop(context)
                    _state.update { it.copy(isScreenSharing = false) }
                    _feedback.value = msg
                }
            )
        }
    }

    fun stopScreenShare() {
        engine.stopScreenShare(resumeCamera = true)
        _state.update { it.copy(isScreenSharing = false) }
    }

    fun attachLocalVideoRenderer(renderer: SurfaceViewRenderer, isPip: Boolean = false) {
        engine.attachLocalRenderer(renderer, isPip)
    }

    fun detachLocalVideoRenderer(renderer: SurfaceViewRenderer? = null) {
        engine.detachLocalRenderer(renderer)
    }

    fun attachRemoteVideoRenderer(remoteUid: String, renderer: SurfaceViewRenderer, isPip: Boolean = false) {
        engine.attachRemoteRenderer(remoteUid, renderer, isPip)
    }

    fun detachRemoteVideoRenderer(remoteUid: String, renderer: SurfaceViewRenderer? = null) {
        engine.detachRemoteRenderer(remoteUid, renderer)
    }

    fun toggleSpeakerQuick() {
        val cur = _state.value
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
        engine.selectAudioRoute(route)
        _state.update { it.copy(currentRoute = route) }
    }

    fun setMinimized(minimized: Boolean) {
        _state.update { it.copy(isMinimized = minimized) }
    }

    private fun observeActiveCall(callId: String) {
        callDocJob?.cancel()
        peerSignalsJob?.cancel()
        candidatesJob?.cancel()

        callDocJob = viewModelScope.launch {
            repository.observeGroupCallById(callId)
                .catch { emit(null) }
                .collect { updated ->
                    if (updated == null) return@collect
                    _state.update { it.copy(call = updated) }
                    if (updated.status == GroupCallStatus.ENDED.name) {
                        ImaChatNotificationHelper.cancelCallNotification(context, "grp_${updated.id}")
                        val elapsed = maxOf(_state.value.durationSec, updated.durationSec)
                        engine.release()
                        cancelJobs()
                        finishUi(
                            if (elapsed > 0L) "Grup araması sona erdi • ${formatCallDuration(elapsed)}"
                            else "Grup araması sona erdi"
                        )
                        return@collect
                    }
                    val phase = _state.value.phase
                    if (phase == GroupCallPhase.CONNECTED || phase == GroupCallPhase.JOINING) {
                        syncPeerConnections(updated)
                    }
                }
        }

        peerSignalsJob = viewModelScope.launch {
            repository.observePeerSignals(callId)
                .catch { emit(emptyList()) }
                .collect { signals ->
                    val phase = _state.value.phase
                    if (phase != GroupCallPhase.CONNECTED && phase != GroupCallPhase.JOINING) return@collect
                    signals.forEach { signal ->
                        if (signal.toUid == currentUserId && signal.offerSdp.isNotBlank() &&
                            signal.fromUid !in answeredFromUids
                        ) {
                            answeredFromUids.add(signal.fromUid)
                            engine.handleOfferAndCreateAnswer(
                                remoteUid = signal.fromUid,
                                offerSdp = signal.offerSdp,
                                onAnswerCreated = { answerSdp ->
                                    viewModelScope.launch {
                                        repository.upsertPeerAnswer(
                                            callId = callId,
                                            fromUid = signal.fromUid,
                                            toUid = currentUserId,
                                            answerSdp = answerSdp
                                        )
                                    }
                                }
                            )
                        } else if (signal.fromUid == currentUserId && signal.answerSdp.isNotBlank() &&
                            signal.toUid !in appliedAnswersFromUids
                        ) {
                            appliedAnswersFromUids.add(signal.toUid)
                            engine.applyRemoteAnswer(signal.toUid, signal.answerSdp)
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
                        val rawMid = cand.sdpMid
                        val sepIdx = rawMid.indexOf('|')
                        val targetUid = if (sepIdx > 0) rawMid.substring(0, sepIdx) else return@forEach
                        if (targetUid != currentUserId) return@forEach
                        val actualMid = rawMid.substring(sepIdx + 1)
                        val dedupKey = cand.id.ifBlank { "${cand.senderUid}_${actualMid}_${cand.sdpMLineIndex}_${cand.candidate}" }
                        if (processedCandidateIds.add(dedupKey)) {
                            engine.addRemoteIceCandidate(
                                remoteUid = cand.senderUid,
                                candidate = IceCandidate(actualMid, cand.sdpMLineIndex, cand.candidate)
                            )
                        }
                    }
                }
        }
    }

    private fun syncPeerConnections(call: GroupVoiceCall) {
        val activeOthers = call.joinedUids.filter { it != currentUserId }.toSet()
        // Drop peers who left
        val connectedCopy = _state.value.connectedPeerUids.toList()
        connectedCopy.forEach { uid ->
            if (uid !in activeOthers) {
                engine.removePeer(uid)
                offeredToUids.remove(uid)
                answeredFromUids.remove(uid)
                appliedAnswersFromUids.remove(uid)
            }
        }
        if (activeOthers.isNotEmpty()) {
            engine.stopRingFeedback()
        }
        // Deterministic offerer: lexicographically smaller UID initiates offer to avoid glare
        activeOthers.forEach { peerUid ->
            if (currentUserId < peerUid && peerUid !in offeredToUids) {
                offeredToUids.add(peerUid)
                engine.createOfferForPeer(
                    remoteUid = peerUid,
                    onOfferCreated = { offerSdp ->
                        viewModelScope.launch {
                            repository.upsertPeerOffer(
                                callId = call.id,
                                fromUid = currentUserId,
                                toUid = peerUid,
                                offerSdp = offerSdp
                            )
                        }
                    },
                    onError = { err ->
                        Log.w("GroupCallsVM", "Offer to $peerUid failed: $err")
                        offeredToUids.remove(peerUid)
                    }
                )
            }
        }
    }

    private fun startTimerIfNeeded() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _state.update { st ->
                    if (st.phase == GroupCallPhase.CONNECTED || st.phase == GroupCallPhase.JOINING) {
                        st.copy(durationSec = st.durationSec + 1L)
                    } else st
                }
            }
        }
    }

    private fun resetSignalingSets() {
        offeredToUids.clear()
        answeredFromUids.clear()
        appliedAnswersFromUids.clear()
        processedCandidateIds.clear()
    }

    private fun finishUi(message: String) {
        _state.update {
            it.copy(
                phase = GroupCallPhase.ENDED,
                statusText = message,
                endReason = message,
                isScreenSharing = false,
                remoteVideoActiveUids = emptySet(),
                connectedPeerUids = emptySet(),
                isMinimized = false
            )
        }
        autoCloseJob?.cancel()
        autoCloseJob = viewModelScope.launch {
            delay(1800L)
            if (_state.value.phase == GroupCallPhase.ENDED) {
                _state.value = ActiveGroupCallState()
            }
        }
    }

    private fun cancelJobs() {
        callDocJob?.cancel()
        peerSignalsJob?.cancel()
        candidatesJob?.cancel()
        timerJob?.cancel()
        statsJob?.cancel()
        peerReconnectJobs.values.forEach { it.cancel() }
        peerReconnectJobs.clear()
        callDocJob = null
        peerSignalsJob = null
        candidatesJob = null
        timerJob = null
        statsJob = null
    }

    override fun onCleared() {
        ScreenShareServiceController.removeStopListener(screenShareStopListener)
        pendingInviteJob?.cancel()
        pendingInviteTimeoutJob?.cancel()
        cancelJobs()
        autoCloseJob?.cancel()
        engine.destroy()
        super.onCleared()
    }
}
