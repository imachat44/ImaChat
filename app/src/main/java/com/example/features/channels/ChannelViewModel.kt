package com.example.features.channels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.unwrapFirestoreMessage
import com.example.core.model.Channel
import com.example.core.model.ChannelInvite
import com.example.core.model.ChannelMessage
import com.example.core.model.ChannelSenderMode
import com.example.core.model.ChannelSubscription
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.util.MediaAlbumMeta
import com.example.core.util.MediaUtils
import com.example.core.util.PendingAlbumPhoto
import com.example.core.util.PendingPhotoAlbumUpload
import com.example.core.util.PendingPhotoUploadStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChannelViewModel(
    private val repository: ChannelRepository,
    val currentUserId: String
) : ViewModel() {

    val subscriptions: StateFlow<List<ChannelSubscription>> = repository.observeSubscriptions(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val myChannelsState: StateFlow<UiState<List<Channel>>> = repository.observeMyChannels(currentUserId)
        .map<List<Channel>, UiState<List<Channel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(unwrapFirestoreMessage(error, "Kanallar yüklenemedi.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val suggestedChannels: StateFlow<List<Channel>> = repository.observeSuggestedChannels()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _activeChannel = MutableStateFlow<Channel?>(null)
    val activeChannel: StateFlow<Channel?> = _activeChannel.asStateFlow()

    private val _activeMessages = MutableStateFlow<UiState<List<ChannelMessage>>>(UiState.Loading)
    val activeMessages: StateFlow<UiState<List<ChannelMessage>>> = _activeMessages.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _pendingAlbumUploads = MutableStateFlow<List<PendingPhotoAlbumUpload>>(emptyList())
    val pendingAlbumUploads: StateFlow<List<PendingPhotoAlbumUpload>> = _pendingAlbumUploads.asStateFlow()

    private var channelJob: Job? = null
    private var messagesJob: Job? = null

    fun clearFeedback() {
        _feedback.value = null
    }

    fun ensureOfficialImaChatChannel(
        myProfile: PublicProfile?,
        directoryProfiles: List<PublicProfile>
    ) {
        viewModelScope.launch {
            repository.ensureOfficialImaChatChannel(currentUserId, myProfile, directoryProfiles)
        }
    }

    fun openChannel(channelId: String) {
        channelJob?.cancel()
        messagesJob?.cancel()
        if (_activeChannel.value?.id != channelId) {
            _activeChannel.value = null
        }
        _activeMessages.value = UiState.Loading

        channelJob = viewModelScope.launch {
            repository.observeChannel(channelId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { ch -> _activeChannel.value = ch }
        }

        messagesJob = viewModelScope.launch {
            repository.observeChannelMessages(channelId)
                .map<List<ChannelMessage>, UiState<List<ChannelMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error(unwrapFirestoreMessage(error, "Kanal mesajları yüklenemedi.")))
                }
                .collect { state -> _activeMessages.value = state }
        }
    }

    fun observeMyReactions(channelId: String, messageId: String): Flow<Set<String>> =
        repository.observeMyReactions(channelId, messageId, currentUserId)

    fun createChannel(
        name: String,
        description: String,
        photoUrl: String,
        showInSuggestions: Boolean,
        senderMode: ChannelSenderMode,
        customSenderName: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.createChannel(
                name = name,
                description = description,
                photoUrl = photoUrl,
                showInSuggestions = showInSuggestions,
                senderMode = senderMode,
                customSenderName = customSenderName
            ).onSuccess { id ->
                _feedback.value = "Kanal oluşturuldu."
                onCreated(id)
            }.onFailure {
                _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Kanal oluşturulamadı.")
            }
        }
    }

    fun joinChannel(channel: Channel) {
        viewModelScope.launch {
            repository.joinChannel(channel)
                .onSuccess { _feedback.value = "${channel.name} takip edilmeye başlandı." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Kanala katılınamadı.") }
        }
    }

    fun leaveChannel(channel: Channel) {
        viewModelScope.launch {
            repository.leaveChannel(channel.id)
                .onSuccess { _feedback.value = "${channel.name} kanalından ayrıldınız." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Kanaldan ayrılınamadı.") }
        }
    }

    fun updateChannelSettings(
        channel: Channel,
        name: String,
        description: String,
        photoUrl: String,
        showInSuggestions: Boolean,
        senderMode: ChannelSenderMode,
        customSenderName: String
    ) {
        viewModelScope.launch {
            repository.updateChannelSettings(
                channel = channel,
                name = name,
                description = description,
                photoUrl = photoUrl,
                showInSuggestions = showInSuggestions,
                senderMode = senderMode,
                customSenderName = customSenderName
            ).onSuccess {
                _feedback.value = "Kanal ayarları güncellendi."
            }.onFailure {
                _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Ayarlar güncellenemedi.")
            }
        }
    }

    fun addAdmin(channel: Channel, profile: PublicProfile) {
        viewModelScope.launch {
            repository.addChannelAdmin(channel, profile.uid)
                .onSuccess { _feedback.value = "${profile.displayName} kanal yöneticisi yapıldı." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Yönetici eklenemedi.") }
        }
    }

    fun removeAdmin(channel: Channel, targetUid: String) {
        viewModelScope.launch {
            repository.removeChannelAdmin(channel, targetUid)
                .onSuccess { _feedback.value = "Yönetici yetkisi kaldırıldı." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Yönetici kaldırılamadı.") }
        }
    }

    fun sendMessage(
        channel: Channel,
        senderProfile: PublicProfile,
        text: String,
        mediaUrl: String = "",
        mediaName: String = ""
    ) {
        viewModelScope.launch {
            repository.sendChannelMessage(channel, senderProfile, text, mediaUrl, mediaName)
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Mesaj gönderilemedi.") }
        }
    }

    fun editMessage(channel: Channel, message: ChannelMessage, newText: String) {
        viewModelScope.launch {
            repository.editChannelMessage(channel, message, newText)
                .onSuccess { _feedback.value = "Paylaşım güncellendi." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Paylaşım düzenlenemedi.") }
        }
    }

    fun deleteMessage(channelId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteChannelMessage(channelId, messageId)
                .onSuccess { _feedback.value = "Gönderi silindi." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Gönderi silinemedi.") }
        }
    }

    fun deleteAlbumPhoto(
        channel: Channel,
        targetMessage: ChannelMessage,
        albumMessages: List<ChannelMessage>
    ) {
        viewModelScope.launch {
            repository.deleteChannelAlbumPhoto(channel, targetMessage, albumMessages)
                .onSuccess { _feedback.value = "Fotoğraf silindi." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Fotoğraf silinemedi.") }
        }
    }

    fun sendPhotoAlbum(
        channel: Channel,
        senderProfile: PublicProfile,
        uris: List<Uri>,
        caption: String,
        context: Context
    ) {
        val cleanUris = uris.take(MediaAlbumMeta.MAX_ALBUM_PHOTOS)
        if (cleanUris.isEmpty()) return
        val appContext = context.applicationContext
        val albumId = MediaAlbumMeta.newAlbumId()
        val initial = PendingPhotoAlbumUpload(
            albumId = albumId,
            targetId = channel.id,
            caption = caption.trim(),
            photos = cleanUris.mapIndexed { idx, uri ->
                PendingAlbumPhoto(localUri = uri, index = idx)
            }
        )
        _pendingAlbumUploads.update { it + initial }
        viewModelScope.launch {
            executeAlbumUpload(albumId, channel, senderProfile, appContext)
        }
    }

    fun retryFailedAlbumUpload(
        albumId: String,
        channel: Channel,
        senderProfile: PublicProfile,
        context: Context
    ) {
        val existing = _pendingAlbumUploads.value.firstOrNull { it.albumId == albumId } ?: return
        if (existing.isUploading) return
        val appContext = context.applicationContext
        _pendingAlbumUploads.update { list ->
            list.map { up ->
                if (up.albumId != albumId) up
                else up.copy(
                    isRetrying = true,
                    photos = up.photos.map { p ->
                        if (p.status == PendingPhotoUploadStatus.FAILED) {
                            p.copy(status = PendingPhotoUploadStatus.PENDING, errorMessage = null)
                        } else p
                    }
                )
            }
        }
        viewModelScope.launch {
            executeAlbumUpload(albumId, channel, senderProfile, appContext)
        }
    }

    fun dismissPendingAlbumUpload(albumId: String) {
        _pendingAlbumUploads.update { list -> list.filterNot { it.albumId == albumId } }
    }

    private suspend fun executeAlbumUpload(
        albumId: String,
        channel: Channel,
        senderProfile: PublicProfile,
        appContext: Context
    ) {
        val snapshot = _pendingAlbumUploads.value.firstOrNull { it.albumId == albumId } ?: return
        val total = snapshot.totalCount
        val previewLabel = snapshot.caption.ifBlank { MediaAlbumMeta.albumPreviewLabel(total) }

        for (photo in snapshot.photos) {
            if (photo.status == PendingPhotoUploadStatus.UPLOADED) continue
            updateAlbumPhoto(albumId, photo.index) {
                it.copy(status = PendingPhotoUploadStatus.UPLOADING, errorMessage = null)
            }

            val compressed = if (photo.cachedDataUrl != null) {
                Triple(photo.cachedDataUrl, photo.width, photo.height)
            } else {
                withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriWithDimensions(appContext, photo.localUri, maxDimension = 1080)
                }
            }

            if (compressed == null) {
                updateAlbumPhoto(albumId, photo.index) {
                    it.copy(status = PendingPhotoUploadStatus.FAILED, errorMessage = "Fotoğraf işlenemedi.")
                }
                continue
            }

            val (dataUrl, w, h) = compressed
            val mediaName = MediaAlbumMeta.encode(albumId, photo.index, w, h)
            val photoCaption = if (photo.index == 0) snapshot.caption else ""

            val result = repository.sendChannelMessage(
                channel = channel,
                senderProfile = senderProfile,
                text = photoCaption,
                mediaUrl = dataUrl,
                mediaName = mediaName,
                customPreview = previewLabel
            )

            if (result.isSuccess) {
                updateAlbumPhoto(albumId, photo.index) {
                    it.copy(
                        status = PendingPhotoUploadStatus.UPLOADED,
                        cachedDataUrl = dataUrl,
                        width = w,
                        height = h,
                        errorMessage = null
                    )
                }
            } else {
                val err = result.exceptionOrNull()?.message ?: "Yüklenemedi."
                updateAlbumPhoto(albumId, photo.index) {
                    it.copy(
                        status = PendingPhotoUploadStatus.FAILED,
                        cachedDataUrl = dataUrl,
                        width = w,
                        height = h,
                        errorMessage = err
                    )
                }
            }
        }

        val finished = _pendingAlbumUploads.value.firstOrNull { it.albumId == albumId }
        if (finished != null && finished.isComplete) {
            _pendingAlbumUploads.update { list -> list.filterNot { it.albumId == albumId } }
        } else if (finished != null && finished.failedCount > 0) {
            _feedback.value = "${finished.failedCount}/${finished.totalCount} fotoğraf yüklenemedi."
        }
    }

    private fun updateAlbumPhoto(
        albumId: String,
        index: Int,
        transform: (PendingAlbumPhoto) -> PendingAlbumPhoto
    ) {
        _pendingAlbumUploads.update { list ->
            list.map { up ->
                if (up.albumId != albumId) up
                else up.copy(
                    photos = up.photos.map { p ->
                        if (p.index == index) transform(p) else p
                    }
                )
            }
        }
    }

    fun deleteChannel(
        channel: Channel,
        isOfficialImaChat: Boolean = false,
        onDeleted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.deleteChannel(channel, isOfficialImaChat)
                .onSuccess {
                    if (_activeChannel.value?.id == channel.id) {
                        _activeChannel.value = null
                    }
                    _feedback.value = "${channel.name} kanalı kalıcı olarak silindi."
                    onDeleted()
                }
                .onFailure {
                    _feedback.value = unwrapFirestoreMessage(it, it.message ?: "Kanal silinemedi.")
                }
        }
    }

    fun toggleReaction(channelId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleChannelReaction(channelId, messageId, emoji)
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Tepki güncellenemedi.") }
        }
    }

    fun createOrGetChannelInvite(
        channel: Channel,
        onResult: (ChannelInvite) -> Unit,
        onError: (String) -> Unit = { _feedback.value = it }
    ) {
        viewModelScope.launch {
            repository.createOrGetChannelInvite(channel)
                .onSuccess { onResult(it) }
                .onFailure { onError(unwrapFirestoreMessage(it, it.message ?: "Kanal bağlantısı oluşturulamadı.")) }
        }
    }

    fun resetChannelInvite(
        channel: Channel,
        onResult: (ChannelInvite) -> Unit,
        onError: (String) -> Unit = { _feedback.value = it }
    ) {
        viewModelScope.launch {
            repository.resetChannelInvite(channel)
                .onSuccess {
                    _feedback.value = "Kanal bağlantısı yenilendi."
                    onResult(it)
                }
                .onFailure { onError(unwrapFirestoreMessage(it, it.message ?: "Kanal bağlantısı yenilenemedi.")) }
        }
    }

    fun lookupChannelInvite(
        rawInput: String,
        onFound: (ChannelInvite) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.lookupChannelInvite(rawInput)
                .onSuccess { onFound(it) }
                .onFailure { onError(unwrapFirestoreMessage(it, it.message ?: "Kanal bağlantısı kontrol edilemedi.")) }
        }
    }
}
