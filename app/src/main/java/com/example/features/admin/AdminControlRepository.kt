package com.example.features.admin

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.model.Channel
import com.example.core.model.ChatType
import com.example.core.model.ErrorModeConfig
import com.example.core.model.LiveCustomizationConfig
import com.example.core.model.MaintenanceConfig
import com.example.core.model.MessageType
import com.example.core.model.ProfilePost
import com.example.core.model.ReportEntry
import com.example.core.model.SystemNotificationBroadcast
import com.example.core.model.UserModerationRecord
import com.example.core.util.DateFormatUtils
import com.example.core.util.PostMetaUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale

class AdminControlRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum bulunamadı")

    fun observeMaintenanceConfig(): Flow<MaintenanceConfig> {
        return db.collection("app_config")
            .document("maintenance")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    MaintenanceConfig(enabled = false)
                } else {
                    snap.toObject(MaintenanceConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: MaintenanceConfig(enabled = false)
                }
            }
    }

    suspend fun updateMaintenanceConfig(
        enabled: Boolean,
        title: String,
        message: String,
        senderUsername: String,
        startsAtMillis: Long? = null,
        endsAtMillis: Long? = null,
        durationMinutes: Int = 0
    ): Result<Unit> {
        val path = "app_config/maintenance"
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().ifBlank { "Uygulama Bakımda" }.take(100)
            val cleanMessage = message.trim()
                .ifBlank { "İmaChat şu anda bakım çalışması nedeniyle geçici olarak kullanıma kapalıdır. Lütfen daha sonra tekrar deneyin." }
                .take(600)
            val safeDuration = durationMinutes.coerceIn(0, 525_600)
            if (startsAtMillis != null && endsAtMillis != null && endsAtMillis <= startsAtMillis) {
                return Result.failure(
                    IllegalArgumentException("Bitiş zamanı başlangıç zamanından sonra olmalıdır.")
                )
            }
            val payload = mutableMapOf<String, Any>(
                "enabled" to enabled,
                "title" to cleanTitle,
                "message" to cleanMessage,
                "durationMinutes" to safeDuration,
                "updatedByUid" to uid,
                "updatedByUsername" to senderUsername.trim().ifBlank { "imachat" }.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (startsAtMillis != null) {
                payload["startsAt"] = Timestamp(Date(startsAtMillis))
            }
            if (endsAtMillis != null) {
                payload["endsAt"] = Timestamp(Date(endsAtMillis))
            }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun autoDisableExpiredMaintenance(
        config: MaintenanceConfig,
        senderUsername: String
    ): Result<Unit> {
        return updateMaintenanceConfig(
            enabled = false,
            title = config.title,
            message = config.message,
            senderUsername = senderUsername,
            startsAtMillis = config.startsAtMillis(),
            endsAtMillis = config.endsAtMillis(),
            durationMinutes = config.durationMinutes
        )
    }

    fun observeErrorModeConfig(): Flow<ErrorModeConfig> {
        return db.collection("app_config")
            .document("error_mode")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    ErrorModeConfig(enabled = false)
                } else {
                    snap.toObject(ErrorModeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: ErrorModeConfig(enabled = false)
                }
            }
    }

    suspend fun updateErrorModeConfig(
        enabled: Boolean,
        senderUsername: String,
        errorCode: Int = 404,
        title: String = "404 · Sayfa Bulunamadı",
        message: String = "İstenen uygulama özelliği şu anda kullanılamıyor veya bulunamadı."
    ): Result<Unit> {
        val path = "app_config/error_mode"
        return try {
            val uid = requireUid()
            val safeCode = errorCode.coerceIn(400, 599)
            val cleanTitle = title.trim().ifBlank { "404 · Sayfa Bulunamadı" }.take(100)
            val cleanMessage = message.trim()
                .ifBlank { "İstenen uygulama özelliği şu anda kullanılamıyor veya bulunamadı." }
                .take(600)
            db.document(path).set(
                mapOf(
                    "enabled" to enabled,
                    "errorCode" to safeCode,
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "updatedByUid" to uid,
                    "updatedByUsername" to senderUsername.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeLiveCustomizationConfig(): Flow<LiveCustomizationConfig> {
        return db.collection("app_config")
            .document("live_customization")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    LiveCustomizationConfig(enabled = false)
                } else {
                    snap.toObject(LiveCustomizationConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: LiveCustomizationConfig(enabled = false)
                }
            }
    }

    suspend fun updateLiveCustomizationConfig(
        enabled: Boolean,
        primaryColorHex: String,
        secondaryColorHex: String,
        backgroundColorLightHex: String,
        backgroundColorDarkHex: String,
        surfaceColorLightHex: String,
        surfaceColorDarkHex: String,
        textOverrides: Map<String, String>,
        senderUsername: String
    ): Result<Unit> {
        val path = "app_config/live_customization"
        return try {
            val uid = requireUid()
            val sanitizedOverrides = textOverrides
                .entries
                .mapNotNull { (k, v) ->
                    val cleanKey = k.trim().take(48)
                    val cleanVal = v.trim().take(120)
                    if (cleanKey.isNotEmpty() && cleanVal.isNotEmpty()) cleanKey to cleanVal else null
                }
                .take(50)
                .toMap()

            fun cleanHex(raw: String): String {
                val trimmed = raw.trim().uppercase(Locale.US)
                if (trimmed.isEmpty()) return ""
                val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                return if (Regex("^#[0-9A-F]{6}$").matches(normalized)) normalized else ""
            }

            db.document(path).set(
                mapOf(
                    "enabled" to enabled,
                    "primaryColorHex" to cleanHex(primaryColorHex),
                    "secondaryColorHex" to cleanHex(secondaryColorHex),
                    "backgroundColorLightHex" to cleanHex(backgroundColorLightHex),
                    "backgroundColorDarkHex" to cleanHex(backgroundColorDarkHex),
                    "surfaceColorLightHex" to cleanHex(surfaceColorLightHex),
                    "surfaceColorDarkHex" to cleanHex(surfaceColorDarkHex),
                    "textOverrides" to sanitizedOverrides,
                    "updatedByUid" to uid,
                    "updatedByUsername" to senderUsername.trim().ifBlank { "imachat" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetLiveCustomizationConfig(senderUsername: String): Result<Unit> {
        return updateLiveCustomizationConfig(
            enabled = false,
            primaryColorHex = "",
            secondaryColorHex = "",
            backgroundColorLightHex = "",
            backgroundColorDarkHex = "",
            surfaceColorLightHex = "",
            surfaceColorDarkHex = "",
            textOverrides = emptyMap(),
            senderUsername = senderUsername
        )
    }

    fun observeSystemNotifications(): Flow<List<SystemNotificationBroadcast>> {
        return db.collection("system_notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    SystemNotificationBroadcast::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    }

    suspend fun sendSystemNotification(
        title: String,
        body: String,
        senderUsername: String
    ): Result<String> {
        val docRef = db.collection("system_notifications").document()
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().take(100)
            val cleanBody = body.trim().take(500)
            if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
                return Result.failure(IllegalArgumentException("Bildirim başlığı ve mesajı boş olamaz."))
            }
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "senderUid" to uid,
                    "senderUsername" to senderUsername.trim().take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSystemNotification(notificationId: String): Result<Unit> {
        val path = "system_notifications/$notificationId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyModeration(uid: String): Flow<UserModerationRecord?> {
        return db.collection("user_moderation")
            .document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserModerationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    fun observeMyReports(uid: String): Flow<List<ReportEntry>> {
        return db.collection("reports")
            .whereEqualTo("reporterUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReportEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    }

    suspend fun submitModerationAppeal(
        reason: String,
        details: String
    ): Result<String> {
        val docRef = db.collection("reports").document()
        return try {
            val uid = requireUid()
            val cleanReason = reason.trim().ifBlank { "Hesap Açma Talebi" }.take(120)
            val cleanDetails = details.trim().take(1000)
            if (cleanDetails.isEmpty()) {
                return Result.failure(IllegalArgumentException("Lütfen geri bildirim açıklamanızı yazın."))
            }
            docRef.set(
                mapOf(
                    "reporterUid" to uid,
                    "targetId" to uid,
                    "targetType" to "APPEAL",
                    "reason" to cleanReason,
                    "details" to cleanDetails,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeAllReports(): Flow<List<ReportEntry>> {
        return db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReportEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    }

    fun observeAllModerations(): Flow<Map<String, UserModerationRecord>> {
        return db.collection("user_moderation")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserModerationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.uid.ifBlank { it.id } }
            }
    }

    fun observeAllChannelsForAdmin(): Flow<List<Channel>> {
        return db.collection("channels")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.copy(id = doc.id)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
    }

    suspend fun suspendUser(
        targetUid: String,
        durationDays: Int,
        durationLabel: String,
        reason: String,
        adminUsername: String
    ): Result<Unit> {
        val path = "user_moderation/$targetUid"
        return try {
            val uid = requireUid()
            if (targetUid.isBlank() || targetUid == uid) {
                return Result.failure(IllegalArgumentException("Bu hesap üzerinde erişim engeli uygulanamaz."))
            }
            val isUnlimited = durationDays <= 0 || durationLabel == "Sınırsız"
            val safeDurationLabel = if (isUnlimited) {
                "Sınırsız"
            } else {
                when (durationDays) {
                    1 -> "1 Gün"
                    3 -> "3 Gün"
                    7 -> "7 Gün"
                    30 -> "1 Ay"
                    else -> durationLabel.ifBlank { "1 Gün" }
                }
            }
            val suspendedUntil: Timestamp? = if (isUnlimited) {
                null
            } else {
                val untilMs = System.currentTimeMillis() + (durationDays.toLong() * 86_400_000L)
                Timestamp(Date(untilMs))
            }
            db.document(path).set(
                mapOf(
                    "uid" to targetUid,
                    "status" to "SUSPENDED",
                    "reason" to reason.trim().ifBlank { "Topluluk kuralları ihlali" }.take(300),
                    "durationLabel" to safeDurationLabel,
                    "suspendedUntil" to suspendedUntil,
                    "updatedByUid" to uid,
                    "updatedByUsername" to adminUsername.trim().ifBlank { "imachat" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("public_profiles").document(targetUid).update(
                    mapOf(
                        "accountFrozen" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun liftUserSuspension(
        targetUid: String,
        adminUsername: String
    ): Result<Unit> {
        val path = "user_moderation/$targetUid"
        return try {
            val uid = requireUid()
            if (targetUid.isBlank() || targetUid == uid) {
                return Result.failure(IllegalArgumentException("Geçersiz kullanıcı"))
            }
            db.document(path).set(
                mapOf(
                    "uid" to targetUid,
                    "status" to "ACTIVE",
                    "reason" to "",
                    "durationLabel" to "",
                    "suspendedUntil" to null,
                    "updatedByUid" to uid,
                    "updatedByUsername" to adminUsername.trim().ifBlank { "imachat" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("public_profiles").document(targetUid).update(
                    mapOf(
                        "accountFrozen" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptAppealAndReopenUser(
        reportId: String,
        targetUid: String,
        adminUsername: String
    ): Result<Unit> {
        val modPath = "user_moderation/$targetUid"
        val reportPath = "reports/$reportId"
        return try {
            val uid = requireUid()
            if (targetUid.isBlank() || targetUid == uid) {
                return Result.failure(IllegalArgumentException("Geçersiz kullanıcı"))
            }
            val batch = db.batch()
            batch.set(
                db.document(modPath),
                mapOf(
                    "uid" to targetUid,
                    "status" to "ACTIVE",
                    "reason" to "",
                    "durationLabel" to "",
                    "suspendedUntil" to null,
                    "updatedByUid" to uid,
                    "updatedByUsername" to adminUsername.trim().ifBlank { "imachat" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.document(reportPath),
                mapOf(
                    "status" to "RESOLVED",
                    "resolutionNote" to "İtiraz kabul edildi ve hesap yeniden açıldı.",
                    "resolvedByUid" to uid,
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            runCatching {
                db.collection("public_profiles").document(targetUid).update(
                    mapOf(
                        "accountFrozen" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, modPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountByAdmin(
        targetUid: String,
        targetUsername: String?,
        reason: String,
        adminUsername: String
    ): Result<Unit> {
        val modPath = "user_moderation/$targetUid"
        return try {
            val uid = requireUid()
            if (targetUid.isBlank() || targetUid == uid) {
                return Result.failure(IllegalArgumentException("Resmi @imachat hesabı silinemez."))
            }
            val purgeAfterMs = com.example.features.auth.AccountClosureLifecycle
                .computeAdminPurgeAfterMs(System.currentTimeMillis())
            db.document(modPath).set(
                mapOf(
                    "uid" to targetUid,
                    "status" to "DELETED",
                    "reason" to reason.trim().ifBlank { "Hesap @imachat yönetimi tarafından silindi. 7 gün içinde tüm veriler kalıcı olarak kaldırılacaktır." }.take(300),
                    "durationLabel" to "Kalıcı Silme (7 Gün)",
                    "suspendedUntil" to null,
                    "deletedAt" to FieldValue.serverTimestamp(),
                    "purgeAfter" to Timestamp(Date(purgeAfterMs)),
                    "purged" to false,
                    "updatedByUid" to uid,
                    "updatedByUsername" to adminUsername.trim().ifBlank { "imachat" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching { db.collection("public_profiles").document(targetUid).delete().await() }
            runCatching { db.collection("users").document(targetUid).delete().await() }

            runCatching {
                val postsSnap = db.collection("posts").whereEqualTo("authorUid", targetUid).get().await()
                for (postDoc in postsSnap.documents) {
                    runCatching { postDoc.reference.delete().await() }
                }
            }

            val rawName = targetUsername?.trim()?.removePrefix("@")?.trim().orEmpty()
            if (rawName.length >= 3) {
                val keys = listOf(
                    rawName.lowercase(Locale.ROOT).replace("\u0307", ""),
                    rawName.lowercase(Locale.ROOT),
                    rawName
                ).distinct()
                for (key in keys) {
                    runCatching { db.collection("usernames").document(key).delete().await() }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, modPath)
            Result.failure(e)
        }
    }

    suspend fun moderateChannel(
        channelId: String,
        status: String,
        durationDays: Int,
        durationLabel: String,
        reason: String
    ): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            val uid = requireUid()
            val cleanReason = reason.trim().ifBlank {
                if (status == "CLOSED") "Kanal @imachat yönetimi tarafından kapatıldı."
                else "Kanal topluluk kuralları nedeniyle kısıtlandı."
            }.take(300)
            val isClosed = status == "CLOSED"
            val isUnlimited = !isClosed && (durationDays <= 0 || durationLabel == "Sınırsız")
            val safeDurationLabel = when {
                isClosed -> "Kalıcı Kapatma"
                isUnlimited -> "Sınırsız"
                durationDays == 1 -> "1 Gün"
                durationDays == 3 -> "3 Gün"
                durationDays == 7 -> "7 Gün"
                durationDays == 30 -> "1 Ay"
                else -> durationLabel.ifBlank { "1 Gün" }
            }
            val moderatedUntil: Timestamp? = when {
                isClosed || isUnlimited -> null
                else -> Timestamp(Date(System.currentTimeMillis() + (durationDays.toLong() * 86_400_000L)))
            }
            db.document(path).update(
                mapOf(
                    "moderationStatus" to if (isClosed) "CLOSED" else "SUSPENDED",
                    "moderationReason" to cleanReason,
                    "moderationDurationLabel" to safeDurationLabel,
                    "moderatedUntil" to moderatedUntil,
                    "moderatedByUid" to uid,
                    "moderatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun reopenChannel(channelId: String): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            val uid = requireUid()
            db.document(path).update(
                mapOf(
                    "moderationStatus" to "ACTIVE",
                    "moderationReason" to "",
                    "moderationDurationLabel" to "",
                    "moderatedUntil" to null,
                    "moderatedByUid" to uid,
                    "moderatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteChannelByAdmin(channelId: String): Result<Unit> {
        val cleanChannelId = channelId.trim()
        if (cleanChannelId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz kanal kimliği."))
        }
        val path = "channels/$cleanChannelId"
        return try {
            val uid = requireUid()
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

    suspend fun markReportResolved(reportId: String, resolutionNote: String = ""): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUid()
            db.document(path).update(
                mapOf(
                    "status" to "RESOLVED",
                    "resolutionNote" to resolutionNote.trim().take(300),
                    "resolvedByUid" to uid,
                    "resolvedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllPostsForAdmin(): Flow<List<ProfilePost>> {
        return db.collection("posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(ProfilePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
    }

    suspend fun warnPost(
        post: ProfilePost,
        reason: String,
        adminUsername: String
    ): Result<Boolean> {
        val postId = post.id.trim()
        if (postId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz gönderi kimliği."))
        }
        val path = "posts/$postId"
        return try {
            val uid = requireUid()
            val cleanReason = reason.trim()
                .ifBlank { "Gönderiniz topluluk kuralları kapsamında uyarıldı." }
                .take(300)
            db.document(path).update(
                mapOf(
                    "moderationStatus" to "WARNED",
                    "moderationReason" to cleanReason,
                    "moderationDurationLabel" to "",
                    "moderatedUntil" to null,
                    "moderatedByUid" to uid,
                    "moderatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val postLabel = resolvePostModerationLabel(post)
            val dmText = buildString {
                append("⚠️ @imachat Gönderi Uyarısı\n\n")
                append("$postLabel hakkında topluluk kuralları kapsamında bir uyarı verildi.\n")
                append("Sebep: $cleanReason\n\n")
                append("Lütfen topluluk kurallarına uygun içerikler paylaşmaya özen gösterin.")
            }
            val dmSent = sendOfficialPostModerationMessage(
                adminUid = uid,
                adminUsername = adminUsername,
                targetUid = post.authorUid,
                targetFallbackUsername = post.authorUsername,
                targetFallbackDisplayName = post.authorDisplayName,
                targetFallbackPhotoUrl = post.authorPhotoUrl,
                messageText = dmText
            )
            Result.success(dmSent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun restrictPost(
        post: ProfilePost,
        durationDays: Int,
        durationLabel: String,
        reason: String,
        adminUsername: String
    ): Result<Boolean> {
        val postId = post.id.trim()
        if (postId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz gönderi kimliği."))
        }
        val path = "posts/$postId"
        return try {
            val uid = requireUid()
            val cleanReason = reason.trim()
                .ifBlank { "Gönderiniz topluluk kuralları nedeniyle erişime kapatıldı." }
                .take(300)
            val isUnlimited = durationDays <= 0 || durationLabel == "Sınırsız"
            val safeDurationLabel = when {
                isUnlimited -> "Sınırsız"
                durationDays == 1 -> "1 Gün"
                durationDays == 3 -> "3 Gün"
                durationDays == 7 -> "7 Gün"
                durationDays == 30 -> "1 Ay"
                else -> durationLabel.ifBlank { "1 Gün" }
            }
            val moderatedUntil: Timestamp? = if (isUnlimited) {
                null
            } else {
                Timestamp(Date(System.currentTimeMillis() + (durationDays.toLong() * 86_400_000L)))
            }
            db.document(path).update(
                mapOf(
                    "moderationStatus" to "RESTRICTED",
                    "moderationReason" to cleanReason,
                    "moderationDurationLabel" to safeDurationLabel,
                    "moderatedUntil" to moderatedUntil,
                    "moderatedByUid" to uid,
                    "moderatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val postLabel = resolvePostModerationLabel(post)
            val dmText = buildString {
                append("⛔ @imachat Gönderi Erişim Engeli\n\n")
                append("$postLabel için erişim engeli uygulandı.\n")
                append("Süre: $safeDurationLabel\n")
                if (moderatedUntil != null) {
                    append("Bitiş: ${DateFormatUtils.formatFullDateTime(moderatedUntil)}\n")
                }
                append("Sebep: $cleanReason\n\n")
                append("Bu süre boyunca gönderiniz diğer kullanıcılara gösterilmeyecektir.")
            }
            val dmSent = sendOfficialPostModerationMessage(
                adminUid = uid,
                adminUsername = adminUsername,
                targetUid = post.authorUid,
                targetFallbackUsername = post.authorUsername,
                targetFallbackDisplayName = post.authorDisplayName,
                targetFallbackPhotoUrl = post.authorPhotoUrl,
                messageText = dmText
            )
            Result.success(dmSent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearPostModeration(
        post: ProfilePost,
        adminUsername: String
    ): Result<Boolean> {
        val postId = post.id.trim()
        if (postId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz gönderi kimliği."))
        }
        val path = "posts/$postId"
        return try {
            val uid = requireUid()
            val previousAction = if (post.moderationStatus == "RESTRICTED") "erişim engeli" else "uyarı"
            db.document(path).update(
                mapOf(
                    "moderationStatus" to "ACTIVE",
                    "moderationReason" to "",
                    "moderationDurationLabel" to "",
                    "moderatedUntil" to null,
                    "moderatedByUid" to uid,
                    "moderatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val postLabel = resolvePostModerationLabel(post)
            val dmText = buildString {
                append("✅ @imachat Gönderi Erişimi Açıldı\n\n")
                append("$postLabel üzerindeki $previousAction kaldırıldı. ")
                append("Gönderiniz artık normal şekilde görüntülenebilir ve etkileşim alabilir.")
            }
            val dmSent = sendOfficialPostModerationMessage(
                adminUid = uid,
                adminUsername = adminUsername,
                targetUid = post.authorUid,
                targetFallbackUsername = post.authorUsername,
                targetFallbackDisplayName = post.authorDisplayName,
                targetFallbackPhotoUrl = post.authorPhotoUrl,
                messageText = dmText
            )
            Result.success(dmSent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePostByAdmin(
        post: ProfilePost,
        reason: String,
        adminUsername: String
    ): Result<Boolean> {
        val postId = post.id.trim()
        if (postId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Geçersiz gönderi kimliği."))
        }
        val path = "posts/$postId"
        return try {
            val uid = requireUid()
            val cleanReason = reason.trim()
                .ifBlank { "Gönderiniz topluluk kurallarının ihlali nedeniyle kaldırıldı." }
                .take(300)
            val postRef = db.collection("posts").document(postId)
            for (sub in listOf("likes", "comments")) {
                while (true) {
                    val snap = postRef.collection(sub).limit(400).get().await()
                    if (snap.isEmpty) break
                    val batch = db.batch()
                    snap.documents.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            postRef.delete().await()
            runCatching {
                db.collection("users").document(uid)
                    .collection("saved_posts").document(postId)
                    .delete()
                    .await()
            }
            val postLabel = resolvePostModerationLabel(post)
            val dmText = buildString {
                append("🗑️ @imachat Gönderi Kaldırıldı\n\n")
                append("$postLabel topluluk kuralları kapsamında kaldırıldı.\n")
                append("Sebep: $cleanReason\n\n")
                append("Gönderi profilinizden ve diğer kullanıcıların akışından kalıcı olarak silinmiştir.")
            }
            val dmSent = sendOfficialPostModerationMessage(
                adminUid = uid,
                adminUsername = adminUsername,
                targetUid = post.authorUid,
                targetFallbackUsername = post.authorUsername,
                targetFallbackDisplayName = post.authorDisplayName,
                targetFallbackPhotoUrl = post.authorPhotoUrl,
                messageText = dmText
            )
            Result.success(dmSent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun resolvePostModerationLabel(post: ProfilePost): String {
        val title = post.title.trim()
        if (title.isNotBlank()) return "\"${title.take(80)}\" başlıklı gönderiniz"
        val cleanDesc = PostMetaUtils.cleanDescription(post.description).trim()
        if (cleanDesc.isNotBlank()) return "\"${cleanDesc.take(60)}\" açıklamalı gönderiniz"
        return "Paylaştığınız gönderi"
    }

    private suspend fun sendOfficialPostModerationMessage(
        adminUid: String,
        adminUsername: String,
        targetUid: String,
        targetFallbackUsername: String,
        targetFallbackDisplayName: String,
        targetFallbackPhotoUrl: String,
        messageText: String
    ): Boolean {
        if (targetUid.isBlank() || targetUid == adminUid) return false
        return try {
            val cleanText = messageText.trim().take(4000)
            if (cleanText.isEmpty()) return false

            val adminProfileSnap = runCatching {
                db.collection("public_profiles").document(adminUid).get().await()
            }.getOrNull()
            val targetProfileSnap = runCatching {
                db.collection("public_profiles").document(targetUid).get().await()
            }.getOrNull()

            val adminUser = adminProfileSnap?.getString("username")?.trim().orEmpty()
                .ifBlank { adminUsername.trim().ifBlank { "imachat" } }
                .take(60)
            val adminDisplay = adminProfileSnap?.getString("displayName")?.trim().orEmpty()
                .ifBlank { "İmaChat" }
                .take(60)
            val adminPhoto = adminProfileSnap?.getString("photoUrl")?.trim().orEmpty()
                .takeIf { it.length <= 350000 }.orEmpty()

            val targetUser = targetProfileSnap?.getString("username")?.trim().orEmpty()
                .ifBlank { targetFallbackUsername.trim().ifBlank { "kullanici" } }
                .take(60)
            val targetDisplay = targetProfileSnap?.getString("displayName")?.trim().orEmpty()
                .ifBlank { targetFallbackDisplayName.trim().ifBlank { targetUser } }
                .take(60)
            val targetPhoto = targetProfileSnap?.getString("photoUrl")?.trim().orEmpty()
                .ifBlank { targetFallbackPhotoUrl.trim() }
                .takeIf { it.length <= 350000 }.orEmpty()

            val sortedIds = listOf(adminUid, targetUid).sorted()
            val chatId = "dm_${sortedIds[0]}_${sortedIds[1]}"
            val chatRef = db.collection("chats").document(chatId)
            val existingChat = chatRef.get().await()

            val existingUnread = mutableMapOf<String, Long>()
            if (!existingChat.exists()) {
                val summaries = mapOf(
                    adminUid to mapOf(
                        "uid" to adminUid,
                        "username" to adminUser,
                        "displayName" to adminDisplay,
                        "photoUrl" to adminPhoto
                    ),
                    targetUid to mapOf(
                        "uid" to targetUid,
                        "username" to targetUser,
                        "displayName" to targetDisplay,
                        "photoUrl" to targetPhoto
                    )
                )
                chatRef.set(
                    mapOf(
                        "chatType" to ChatType.DIRECT.name,
                        "createdBy" to adminUid,
                        "groupName" to "",
                        "groupDescription" to "",
                        "groupPhotoUrl" to "",
                        "inviteCode" to "",
                        "onlyAdminsCanMessage" to false,
                        "memberUids" to sortedIds,
                        "leftMemberUids" to emptyList<String>(),
                        "adminUids" to sortedIds,
                        "memberSummaries" to summaries,
                        "pinnedByUids" to emptyList<String>(),
                        "archivedByUids" to emptyList<String>(),
                        "mutedByUids" to emptyList<String>(),
                        "hiddenByUids" to emptyList<String>(),
                        "typingUids" to emptyList<String>(),
                        "unreadCounts" to mapOf(adminUid to 0L, targetUid to 0L),
                        "lastMessageText" to "",
                        "lastMessageType" to MessageType.TEXT.name,
                        "lastMessageSenderId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val rawUnread = existingChat.get("unreadCounts") as? Map<*, *>
                rawUnread?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    existingUnread[key] = (v as? Number)?.toLong() ?: 0L
                }
            }

            existingUnread[adminUid] = 0L
            existingUnread[targetUid] = (existingUnread[targetUid] ?: 0L) + 1L

            val msgRef = chatRef.collection("messages").document()
            val msgPayload = mapOf(
                "chatId" to chatId,
                "senderId" to adminUid,
                "senderName" to adminDisplay,
                "memberUids" to sortedIds,
                "text" to cleanText,
                "messageType" to MessageType.TEXT.name,
                "reactions" to emptyMap<String, String>(),
                "deliveredToUids" to listOf(adminUid),
                "deliveredAtBy" to emptyMap<String, Any>(),
                "readByUids" to listOf(adminUid),
                "readAtBy" to emptyMap<String, Any>(),
                "starredByUids" to emptyList<String>(),
                "deletedForUids" to emptyList<String>(),
                "deletedForEveryone" to false,
                "edited" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val preview = cleanText.replace("\n", " ").take(450)
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessageText" to preview,
                    "perUserLastMessageText" to emptyMap<String, String>(),
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to adminUid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "unreadCounts" to existingUnread,
                    "hiddenByUids" to emptyList<String>(),
                    "typingUids" to FieldValue.arrayRemove(adminUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/post_moderation_dm")
            false
        }
    }
}

