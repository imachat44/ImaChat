package com.example.features.channels

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.model.Channel
import com.example.core.model.ChannelInvite
import com.example.core.model.ChannelMessage
import com.example.core.model.ChannelSenderMode
import com.example.core.model.ChannelSubscription
import com.example.core.model.OFFICIAL_IMACHAT_CHANNEL_ID
import com.example.core.model.OFFICIAL_IMACHAT_CHANNEL_NAME
import com.example.core.model.PublicProfile
import com.example.core.model.isModerationRestricted
import com.example.core.model.isOfficialImaChatChannel
import com.example.core.model.safeEnum
import com.example.core.util.InviteLinkUtils
import com.example.ui.components.isOfficialVerifiedUsername
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

class ChannelRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum bulunamadı.")

    fun observeSubscriptions(uid: String): Flow<List<ChannelSubscription>> = callbackFlow {
        val reg = db.collection("users")
            .document(uid)
            .collection("channel_subscriptions")
            .orderBy("joinedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "users/$uid/channel_subscriptions")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(ChannelSubscription::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    private fun observeAdminChannels(uid: String): Flow<List<Channel>> = callbackFlow {
        val reg = db.collection("channels")
            .whereArrayContains("adminUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "channels(adminUids)")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Channel::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMyChannels(uid: String): Flow<List<Channel>> {
        return combine(
            observeSubscriptions(uid),
            observeAdminChannels(uid)
        ) { subs, adminChannels ->
            subs to adminChannels
        }.flatMapLatest { (subs, adminChannels) ->
            val adminMap = adminChannels.associateBy { it.id }
            val extraSubIds = subs.map { it.channelId }.filter { it.isNotBlank() && it !in adminMap }
            if (extraSubIds.isEmpty()) {
                flowOf(
                    adminChannels.sortedByDescending {
                        it.lastMessageAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                    }
                )
            } else {
                combine(extraSubIds.map { observeChannel(it) }) { fetched ->
                    val merged = (adminChannels + fetched.filterNotNull())
                        .associateBy { it.id }
                        .values
                        .sortedByDescending {
                            it.lastMessageAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                        }
                    merged
                }
            }
        }
    }

    fun observeSuggestedChannels(): Flow<List<Channel>> = callbackFlow {
        val reg = db.collection("channels")
            .whereEqualTo("showInSuggestions", true)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "channels(suggested)")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Channel::class.java)?.copy(id = doc.id)
                }.orEmpty()
                    .filter { !it.isModerationRestricted() }
                    .sortedWith(
                        compareByDescending<Channel> { it.isOfficialImaChatChannel() }
                            .thenByDescending { it.subscribersCount }
                    )
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun ensureOfficialImaChatChannel(
        currentUid: String,
        myProfile: PublicProfile?,
        directoryProfiles: List<PublicProfile> = emptyList()
    ) {
        if (currentUid.isBlank()) return
        try {
            val channelRef = db.collection("channels").document(OFFICIAL_IMACHAT_CHANNEL_ID)
            val existingSnap = channelRef.get().await()
            if (existingSnap.exists()) return

            val imachatProfile = when {
                isOfficialVerifiedUsername(myProfile?.username) -> myProfile
                else -> directoryProfiles.firstOrNull { isOfficialVerifiedUsername(it.username) && !it.accountFrozen }
                    ?: db.collection("public_profiles")
                        .whereEqualTo("usernameLower", "imachat")
                        .whereEqualTo("accountFrozen", false)
                        .limit(1)
                        .get()
                        .await()
                        .documents
                        .firstOrNull()
                        ?.let { doc -> doc.toObject(PublicProfile::class.java)?.copy(uid = doc.id) }
            } ?: return

            val ownerUid = imachatProfile.uid.ifBlank { return }
            val isMeOfficial = ownerUid == currentUid

            val channelPayload = hashMapOf<String, Any>(
                "name" to OFFICIAL_IMACHAT_CHANNEL_NAME,
                "description" to "İmaChat resmi duyuru, güncelleme ve yenilik kanalı.",
                "photoUrl" to "",
                "ownerUid" to ownerUid,
                "adminUids" to listOf(ownerUid),
                "showInSuggestions" to true,
                "senderDisplayMode" to ChannelSenderMode.CUSTOM.name,
                "customSenderName" to "@imachat",
                "subscribersCount" to if (isMeOfficial) 1L else 0L,
                "lastMessageText" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isMeOfficial) {
                val subRef = db.collection("users").document(currentUid)
                    .collection("channel_subscriptions").document(OFFICIAL_IMACHAT_CHANNEL_ID)
                val batch = db.batch()
                batch.set(channelRef, channelPayload)
                batch.set(
                    subRef,
                    hashMapOf<String, Any>(
                        "channelId" to OFFICIAL_IMACHAT_CHANNEL_ID,
                        "channelName" to OFFICIAL_IMACHAT_CHANNEL_NAME,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                channelRef.set(channelPayload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking best-effort bootstrap
        }
    }

    fun observeChannel(channelId: String): Flow<Channel?> = callbackFlow {
        val reg = db.collection("channels").document(channelId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "channels/$channelId")
                    trySend(null)
                    return@addSnapshotListener
                }
                val ch = if (snap != null && snap.exists()) {
                    snap.toObject(Channel::class.java)?.copy(id = snap.id)
                } else null
                trySend(ch)
            }
        awaitClose { reg.remove() }
    }

    fun observeChannelMessages(channelId: String): Flow<List<ChannelMessage>> = callbackFlow {
        val reg = db.collection("channels")
            .document(channelId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "channels/$channelId/messages")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(ChannelMessage::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyReactions(channelId: String, messageId: String, uid: String): Flow<Set<String>> = callbackFlow {
        val reg = db.collection("channels")
            .document(channelId)
            .collection("messages")
            .document(messageId)
            .collection("user_reactions")
            .document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptySet())
                    return@addSnapshotListener
                }
                val emojis = (snap?.get("emojis") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toSet()
                    ?: emptySet()
                trySend(emojis)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createChannel(
        name: String,
        description: String,
        photoUrl: String,
        showInSuggestions: Boolean,
        senderMode: ChannelSenderMode,
        customSenderName: String
    ): Result<String> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Kanal adı boş olamaz."))
        }
        val path = "channels"
        return try {
            val uid = requireUid()
            val channelRef = db.collection("channels").document()
            val subRef = db.collection("users").document(uid)
                .collection("channel_subscriptions").document(channelRef.id)

            val channelPayload = hashMapOf<String, Any>(
                "name" to cleanName.take(80),
                "description" to description.trim().take(400),
                "photoUrl" to photoUrl,
                "ownerUid" to uid,
                "adminUids" to listOf(uid),
                "showInSuggestions" to showInSuggestions,
                "senderDisplayMode" to senderMode.name,
                "customSenderName" to customSenderName.trim().take(60),
                "subscribersCount" to 1L,
                "lastMessageText" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val subPayload = hashMapOf<String, Any>(
                "channelId" to channelRef.id,
                "channelName" to cleanName.take(80),
                "joinedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(channelRef, channelPayload)
            batch.set(subRef, subPayload)
            batch.commit().await()
            Result.success(channelRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinChannel(channel: Channel): Result<Unit> {
        if (channel.isModerationRestricted()) {
            return Result.failure(IllegalStateException("Bu kanal @imachat tarafından erişime kapatılmıştır."))
        }
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUid()
            val channelRef = db.collection("channels").document(channel.id)
            val subRef = db.collection("users").document(uid)
                .collection("channel_subscriptions").document(channel.id)

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                if (subSnap.exists()) return@runTransaction
                val chSnap = tx.get(channelRef)
                if (!chSnap.exists()) return@runTransaction
                val liveChannel = chSnap.toObject(Channel::class.java)?.copy(id = chSnap.id)
                if (liveChannel?.isModerationRestricted() == true) {
                    throw IllegalStateException("Bu kanal @imachat tarafından erişime kapatılmıştır.")
                }
                val currentCount = (chSnap.getLong("subscribersCount") ?: 0L).coerceAtLeast(0L)
                tx.set(
                    subRef,
                    mapOf(
                        "channelId" to channel.id,
                        "channelName" to (chSnap.getString("name") ?: channel.name).take(80),
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    channelRef,
                    mapOf(
                        "subscribersCount" to currentCount + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveChannel(channelId: String): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            val uid = requireUid()
            val channelRef = db.collection("channels").document(channelId)
            val subRef = db.collection("users").document(uid)
                .collection("channel_subscriptions").document(channelId)

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                if (!subSnap.exists()) return@runTransaction
                val chSnap = tx.get(channelRef)
                tx.delete(subRef)
                if (chSnap.exists()) {
                    val currentCount = chSnap.getLong("subscribersCount") ?: 0L
                    if (currentCount > 0L) {
                        tx.update(
                            channelRef,
                            mapOf(
                                "subscribersCount" to (currentCount - 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChannelSettings(
        channel: Channel,
        name: String,
        description: String,
        photoUrl: String,
        showInSuggestions: Boolean,
        senderMode: ChannelSenderMode,
        customSenderName: String
    ): Result<Unit> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Kanal adı boş olamaz."))
        }
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Bu kanal @imachat tarafından kısıtlandığı için ayarları düzenlenemez."))
            }
            if (uid !in channel.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca kanal yöneticileri ayarları güncelleyebilir."))
            }
            db.document(path).update(
                mapOf(
                    "name" to cleanName.take(80),
                    "description" to description.trim().take(400),
                    "photoUrl" to photoUrl,
                    "showInSuggestions" to showInSuggestions,
                    "senderDisplayMode" to senderMode.name,
                    "customSenderName" to customSenderName.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChannelAdmin(channel: Channel, targetUid: String): Result<Unit> {
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Kısıtlı kanalda yönetici değişikliği yapılamaz."))
            }
            if (uid !in channel.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca yöneticiler yeni yönetici ekleyebilir."))
            }
            if (targetUid in channel.adminUids) {
                return Result.success(Unit)
            }
            db.document(path).update(
                mapOf(
                    "adminUids" to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeChannelAdmin(channel: Channel, targetUid: String): Result<Unit> {
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Kısıtlı kanalda yönetici değişikliği yapılamaz."))
            }
            if (uid !in channel.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca yöneticiler yönetici çıkarabilir."))
            }
            if (targetUid == channel.ownerUid) {
                return Result.failure(IllegalArgumentException("Kanal kurucusunun yöneticiliği kaldırılamaz."))
            }
            db.document(path).update(
                mapOf(
                    "adminUids" to FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChannelMessage(
        channel: Channel,
        senderProfile: PublicProfile,
        text: String,
        mediaUrl: String = "",
        mediaName: String = "",
        customPreview: String? = null
    ): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && mediaUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Boş mesaj gönderilemez."))
        }
        val path = "channels/${channel.id}/messages"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Bu kanal @imachat tarafından kısıtlandığı için paylaşım yapılamaz."))
            }
            if (uid !in channel.adminUids) {
                return Result.failure(IllegalStateException("Bu kanalda yalnızca yöneticiler paylaşım yapabilir."))
            }
            val mode = safeEnum(channel.senderDisplayMode, ChannelSenderMode.HIDDEN)
            val resolvedSenderLabel = when (mode) {
                ChannelSenderMode.HIDDEN -> ""
                ChannelSenderMode.CUSTOM -> channel.customSenderName.trim().take(60)
                ChannelSenderMode.ADMIN_NAME -> senderProfile.displayName
                    .ifBlank { senderProfile.username }
                    .trim()
                    .take(60)
            }
            val channelRef = db.collection("channels").document(channel.id)
            val msgRef = channelRef.collection("messages").document()

            val msgPayload = hashMapOf<String, Any>(
                "channelId" to channel.id,
                "senderUid" to uid,
                "senderDisplayLabel" to resolvedSenderLabel,
                "text" to cleanText.take(4000),
                "mediaUrl" to mediaUrl,
                "mediaName" to mediaName.take(200),
                "reactionCounts" to emptyMap<String, Long>(),
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val preview = customPreview?.takeIf { it.isNotBlank() } ?: cleanText.ifBlank {
                when {
                    com.example.core.util.MediaAlbumMeta.isAlbum(mediaName) -> "📷 Fotoğraf"
                    mediaName.isNotBlank() -> "📎 ${mediaName.take(80)}"
                    mediaUrl.startsWith("data:image") -> "📷 Fotoğraf"
                    mediaUrl.isNotBlank() -> "📎 Dosya"
                    else -> ""
                }
            }.take(500)
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                channelRef,
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editChannelMessage(
        channel: Channel,
        message: ChannelMessage,
        newText: String
    ): Result<Unit> {
        val cleanText = newText.trim().take(4000)
        if (cleanText.isEmpty() && message.mediaUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Kanal mesajı boş olamaz."))
        }
        val path = "channels/${channel.id}/messages/${message.id}"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Bu kanal @imachat tarafından kısıtlandığı için mesaj düzenlenemez."))
            }
            if (uid !in channel.adminUids) {
                return Result.failure(IllegalStateException("Yalnızca kanal yöneticileri mesajları düzenleyebilir."))
            }
            val msgRef = db.collection("channels").document(channel.id)
                .collection("messages").document(message.id)
            msgRef.update(
                mapOf(
                    "text" to cleanText,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            refreshChannelLastMessagePreview(channel.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelMessage(channelId: String, messageId: String): Result<Unit> {
        val path = "channels/$channelId/messages/$messageId"
        return try {
            requireUid()
            db.document(path).delete().await()
            refreshChannelLastMessagePreview(channelId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelAlbumPhoto(
        channel: Channel,
        targetMessage: ChannelMessage,
        albumMessages: List<ChannelMessage>
    ): Result<Unit> {
        val path = "channels/${channel.id}/messages/${targetMessage.id}"
        return try {
            val uid = requireUid()
            if (uid !in channel.adminUids && channel.ownerUid != uid) {
                return Result.failure(IllegalStateException("Bu fotoğrafı yalnızca kanal yöneticileri silebilir."))
            }
            val remaining = albumMessages.filter { it.id != targetMessage.id }
            val captionToCarry = targetMessage.text.trim()
            if (captionToCarry.isNotEmpty() &&
                remaining.isNotEmpty() &&
                remaining.none { it.text.isNotBlank() } &&
                !channel.isModerationRestricted() &&
                uid in channel.adminUids
            ) {
                val carryTarget = remaining.first()
                runCatching {
                    db.collection("channels").document(channel.id)
                        .collection("messages").document(carryTarget.id)
                        .update(
                            mapOf(
                                "text" to captionToCarry.take(4000),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }
            db.document(path).delete().await()
            refreshChannelLastMessagePreview(channel.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun refreshChannelLastMessagePreview(channelId: String) {
        runCatching {
            val channelRef = db.collection("channels").document(channelId)
            val msgsSnap = channelRef.collection("messages").get().await()
            val allMsgs = msgsSnap.toObjects(ChannelMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val newest = allMsgs.maxByOrNull { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            val preview = newest?.let { msg ->
                val albumInfo = com.example.core.util.MediaAlbumMeta.parse(msg.mediaName)
                if (albumInfo != null) {
                    val albumCount = allMsgs.count {
                        com.example.core.util.MediaAlbumMeta.parse(it.mediaName)?.albumId == albumInfo.albumId
                    }
                    msg.text.trim().ifBlank { com.example.core.util.MediaAlbumMeta.albumPreviewLabel(albumCount) }
                } else {
                    msg.text.trim().ifBlank {
                        when {
                            msg.mediaUrl.startsWith("data:image") -> "📷 Fotoğraf"
                            msg.mediaName.isNotBlank() -> "📎 ${msg.mediaName.take(80)}"
                            msg.mediaUrl.isNotBlank() -> "📎 Dosya"
                            else -> ""
                        }
                    }
                }
            }?.take(500).orEmpty()
            channelRef.update(
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageAt" to newest?.createdAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteChannel(
        channel: Channel,
        isOfficialImaChat: Boolean = false
    ): Result<Unit> {
        val cleanChannelId = channel.id.trim()
        if (cleanChannelId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz kanal kimliği."))
        }
        val path = "channels/$cleanChannelId"
        return try {
            val uid = requireUid()
            if (channel.ownerUid != uid && !isOfficialImaChat) {
                return Result.failure(
                    IllegalStateException("Bu kanalı yalnızca kanal sahibi veya @imachat silebilir.")
                )
            }
            val channelRef = db.collection("channels").document(cleanChannelId)
            while (true) {
                val snap = channelRef.collection("messages").limit(400).get().await()
                if (snap.isEmpty) break
                val batch = db.batch()
                snap.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            channelRef.delete().await()
            runCatching {
                db.collection("users").document(uid)
                    .collection("channel_subscriptions").document(cleanChannelId)
                    .delete()
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChannelReaction(channelId: String, messageId: String, emoji: String): Result<Unit> {
        val path = "channels/$channelId/messages/$messageId"
        return try {
            val uid = requireUid()
            val msgRef = db.collection("channels").document(channelId)
                .collection("messages").document(messageId)
            val userReactRef = msgRef.collection("user_reactions").document(uid)

            db.runTransaction { tx ->
                val msgSnap = tx.get(msgRef)
                if (!msgSnap.exists()) return@runTransaction
                val userReactSnap = tx.get(userReactRef)

                val currentEmojis = (userReactSnap.get("emojis") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableList()
                    ?: mutableListOf()

                val counts = (msgSnap.get("reactionCounts") as? Map<*, *>)
                    ?.entries
                    ?.associate { (k, v) -> k.toString() to ((v as? Number)?.toLong() ?: 0L) }
                    ?.toMutableMap()
                    ?: mutableMapOf()

                if (emoji in currentEmojis) {
                    currentEmojis.remove(emoji)
                    val nextCount = (counts[emoji] ?: 1L) - 1L
                    if (nextCount <= 0L) {
                        counts.remove(emoji)
                    } else {
                        counts[emoji] = nextCount
                    }
                } else {
                    if (currentEmojis.size < 20) {
                        currentEmojis.add(emoji)
                        counts[emoji] = (counts[emoji] ?: 0L) + 1L
                    }
                }

                if (currentEmojis.isEmpty()) {
                    if (userReactSnap.exists()) {
                        tx.delete(userReactRef)
                    }
                } else {
                    tx.set(
                        userReactRef,
                        mapOf(
                            "userId" to uid,
                            "emojis" to currentEmojis,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    msgRef,
                    mapOf(
                        "reactionCounts" to counts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrGetChannelInvite(channel: Channel): Result<ChannelInvite> {
        val cleanChannelId = channel.id.trim()
        if (cleanChannelId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz kanal kimliği."))
        }
        val path = "channel_invites"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Bu kanal @imachat tarafından kısıtlandığı için bağlantı oluşturulamaz."))
            }
            val existingCode = channel.inviteCode.trim()
            if (existingCode.length in 8..32) {
                val existingSnap = db.collection("channel_invites").document(existingCode).get().await()
                val existingInvite = existingSnap.toObject(ChannelInvite::class.java)?.copy(id = existingSnap.id)
                if (existingInvite != null && existingInvite.active && existingInvite.channelId == cleanChannelId) {
                    return Result.success(
                        existingInvite.copy(
                            channelName = channel.name.ifBlank { existingInvite.channelName },
                            channelDescription = channel.description,
                            channelPhotoUrl = channel.photoUrl.takeIf { it.length <= 350000 }.orEmpty(),
                            subscribersCount = channel.subscribersCount.coerceAtLeast(0L)
                        )
                    )
                }
            }
            if (uid !in channel.adminUids && channel.ownerUid != uid) {
                return Result.failure(IllegalStateException("Kanal bağlantısını yalnızca yöneticiler oluşturabilir."))
            }
            createNewChannelInviteInternal(channel, uid, oldCode = existingCode.takeIf { it.length in 8..32 })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetChannelInvite(channel: Channel): Result<ChannelInvite> {
        val cleanChannelId = channel.id.trim()
        if (cleanChannelId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz kanal kimliği."))
        }
        val path = "channel_invites"
        return try {
            val uid = requireUid()
            if (channel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Bu kanal @imachat tarafından kısıtlandığı için bağlantı yenilenemez."))
            }
            if (uid !in channel.adminUids && channel.ownerUid != uid) {
                return Result.failure(IllegalStateException("Kanal bağlantısını yalnızca yöneticiler yenileyebilir."))
            }
            val oldCode = channel.inviteCode.trim().takeIf { it.length in 8..32 }
            createNewChannelInviteInternal(channel, uid, oldCode = oldCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun createNewChannelInviteInternal(
        channel: Channel,
        uid: String,
        oldCode: String?
    ): Result<ChannelInvite> {
        val newCode = InviteLinkUtils.generateCode(12)
        val safeName = channel.name.trim().ifBlank { "İmaChat Kanalı" }.take(80)
        val safeDesc = channel.description.trim().take(400)
        val safePhoto = channel.photoUrl.takeIf { it.length <= 350000 }.orEmpty()
        val safeSubs = channel.subscribersCount.coerceAtLeast(0L)

        val inviteRef = db.collection("channel_invites").document(newCode)
        val channelRef = db.collection("channels").document(channel.id)
        val payload = hashMapOf<String, Any>(
            "inviteCode" to newCode,
            "channelId" to channel.id,
            "channelName" to safeName,
            "channelDescription" to safeDesc,
            "channelPhotoUrl" to safePhoto,
            "subscribersCount" to safeSubs,
            "createdBy" to uid,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val batch = db.batch()
        if (oldCode != null && oldCode != newCode) {
            batch.update(
                db.collection("channel_invites").document(oldCode),
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(inviteRef, payload)
        batch.update(
            channelRef,
            mapOf(
                "inviteCode" to newCode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return Result.success(
            ChannelInvite(
                id = newCode,
                inviteCode = newCode,
                channelId = channel.id,
                channelName = safeName,
                channelDescription = safeDesc,
                channelPhotoUrl = safePhoto,
                subscribersCount = safeSubs,
                createdBy = uid,
                active = true
            )
        )
    }

    suspend fun lookupChannelInvite(rawInput: String): Result<ChannelInvite> {
        val code = InviteLinkUtils.extractRawCodeOrFromUrl(rawInput, "channel")
            ?: return Result.failure(IllegalArgumentException("Geçersiz kanal bağlantısı veya kodu."))
        val path = "channel_invites/$code"
        return try {
            requireUid()
            val snap = db.collection("channel_invites").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Kanal bağlantısı bulunamadı."))
            }
            val invite = snap.toObject(ChannelInvite::class.java)?.copy(id = snap.id)
                ?: return Result.failure(IllegalStateException("Kanal bağlantısı okunamadı."))
            if (!invite.active) {
                return Result.failure(IllegalStateException("Bu kanal bağlantısı iptal edilmiş veya yenilenmiş."))
            }
            val liveChannel = runCatching {
                val chSnap = db.collection("channels").document(invite.channelId).get().await()
                if (chSnap.exists()) chSnap.toObject(Channel::class.java)?.copy(id = chSnap.id) else null
            }.getOrNull()
            if (liveChannel != null && liveChannel.isModerationRestricted()) {
                return Result.failure(IllegalStateException("Bu kanal @imachat tarafından erişime kapatılmıştır."))
            }
            val enriched = if (liveChannel != null) {
                invite.copy(
                    channelName = liveChannel.name.ifBlank { invite.channelName },
                    channelDescription = liveChannel.description,
                    channelPhotoUrl = liveChannel.photoUrl.takeIf { it.length <= 350000 } ?: invite.channelPhotoUrl,
                    subscribersCount = liveChannel.subscribersCount.coerceAtLeast(0L)
                )
            } else {
                invite
            }
            Result.success(enriched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }
}
