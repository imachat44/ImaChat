package com.example.features.profile

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class LinkedDeviceRecord(
    val deviceId: String = "",
    val uid: String = "",
    val deviceName: String = "",
    val browser: String = "",
    val os: String = "",
    val platform: String = "WEB",
    val linkMethod: String = "PASSWORD",
    val sessionId: String? = null,
    val revoked: Boolean = false,
    val createdAt: Timestamp? = null,
    val lastActiveAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class WebLinkSessionRecord(
    val sessionId: String = "",
    val pairingCode: String = "",
    val deviceName: String = "",
    val browser: String = "",
    val os: String = "",
    val platform: String = "WEB",
    val status: String = "PENDING",
    val approvedByUid: String = "",
    val deviceId: String = "",
    val expiresAt: Timestamp? = null
)

sealed interface ParsedLinkPayload {
    data class QrSession(val sessionId: String, val pairingCode: String) : ParsedLinkPayload
    data class PairingCode(val code: String) : ParsedLinkPayload
}

object WebLinkPayloadParser {
    private val SESSION_ID_REGEX = Regex("^[a-zA-Z0-9_-]{20,64}$")
    private val PAIRING_CODE_REGEX = Regex("^[A-Z2-9]{8}$")

    fun normalizeCode(raw: String): String {
        return raw.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
    }

    fun parse(raw: String): ParsedLinkPayload? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.contains("session=")) {
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
            val session = uri?.getQueryParameter("session").orEmpty().trim()
            val code = normalizeCode(uri?.getQueryParameter("code").orEmpty())
            if (SESSION_ID_REGEX.matches(session) && PAIRING_CODE_REGEX.matches(code)) {
                return ParsedLinkPayload.QrSession(sessionId = session, pairingCode = code)
            }
        }

        val normalized = normalizeCode(trimmed)
        if (PAIRING_CODE_REGEX.matches(normalized)) {
            return ParsedLinkPayload.PairingCode(code = normalized)
        }
        return null
    }
}

class LinkedDevicesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Oturum açık değil.")

    fun observeLinkedDevices(uid: String): Flow<List<LinkedDeviceRecord>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("users").document(uid)
            .collection("linked_devices")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toLinkedDeviceRecord()
                }
                    .filter { !it.revoked }
                    .sortedByDescending { it.lastActiveAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
            }
    }

    private fun DocumentSnapshot.toLinkedDeviceRecord(): LinkedDeviceRecord? {
        if (!exists()) return null
        return LinkedDeviceRecord(
            deviceId = getString("deviceId").orEmpty().ifBlank { id },
            uid = getString("uid").orEmpty(),
            deviceName = getString("deviceName").orEmpty().ifBlank { "Web Tarayıcı" },
            browser = getString("browser").orEmpty().ifBlank { "Tarayıcı" },
            os = getString("os").orEmpty().ifBlank { "Web" },
            platform = getString("platform").orEmpty().ifBlank { "WEB" },
            linkMethod = getString("linkMethod").orEmpty().ifBlank { "PASSWORD" },
            sessionId = getString("sessionId"),
            revoked = getBoolean("revoked") ?: false,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            lastActiveAt = getTimestamp("lastActiveAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toWebLinkSessionRecord(): WebLinkSessionRecord? {
        if (!exists()) return null
        return WebLinkSessionRecord(
            sessionId = getString("sessionId").orEmpty().ifBlank { id },
            pairingCode = getString("pairingCode").orEmpty(),
            deviceName = getString("deviceName").orEmpty().ifBlank { "Web Tarayıcı" },
            browser = getString("browser").orEmpty().ifBlank { "Tarayıcı" },
            os = getString("os").orEmpty().ifBlank { "Web" },
            platform = getString("platform").orEmpty().ifBlank { "WEB" },
            status = getString("status").orEmpty(),
            approvedByUid = getString("approvedByUid").orEmpty(),
            deviceId = getString("deviceId").orEmpty(),
            expiresAt = getTimestamp("expiresAt")
        )
    }

    suspend fun findPendingSession(payload: ParsedLinkPayload): Result<WebLinkSessionRecord> {
        requireUid()
        return try {
            val session = when (payload) {
                is ParsedLinkPayload.QrSession -> {
                    val snap = db.collection("web_link_sessions")
                        .document(payload.sessionId)
                        .get()
                        .await()
                    val record = snap.toWebLinkSessionRecord()
                        ?: return Result.failure(IllegalStateException("QR oturumu bulunamadı veya süresi doldu."))
                    if (record.pairingCode != payload.pairingCode) {
                        return Result.failure(IllegalStateException("QR güvenlik kodu eşleşmedi. Web sayfasını yenileyin."))
                    }
                    record
                }
                is ParsedLinkPayload.PairingCode -> {
                    val snap = db.collection("web_link_sessions")
                        .whereEqualTo("status", "PENDING")
                        .whereEqualTo("pairingCode", payload.code)
                        .limit(5)
                        .get()
                        .await()
                    snap.documents
                        .mapNotNull { it.toWebLinkSessionRecord() }
                        .firstOrNull()
                        ?: return Result.failure(IllegalStateException("Bu bağlantı koduna ait bekleyen bir oturum bulunamadı."))
                }
            }

            if (session.status != "PENDING") {
                return Result.failure(IllegalStateException("Bu bağlantı kodu zaten kullanılmış veya iptal edilmiş."))
            }
            val expiresMs = session.expiresAt?.toDate()?.time ?: 0L
            // Allow minor clock skew between browser and phone; Firestore rules enforce server time on approve.
            if (expiresMs > 0L && expiresMs + 60_000L <= System.currentTimeMillis()) {
                return Result.failure(IllegalStateException("QR kodunun süresi doldu. Web sayfasında kodu yenileyin."))
            }
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Bağlantı oturumu doğrulanamadı."))
        }
    }

    suspend fun approveSession(
        session: WebLinkSessionRecord,
        linkMethod: String
    ): Result<Unit> {
        val uid = requireUid()
        return try {
            val profileSnap = runCatching {
                db.collection("public_profiles").document(uid).get().await()
            }.getOrNull()
            val username = profileSnap?.getString("username").orEmpty().take(60)
            val displayName = profileSnap?.getString("displayName").orEmpty().ifBlank { username }.take(60)

            val sessionRef = db.collection("web_link_sessions").document(session.sessionId)
            val deviceRef = db.collection("users").document(uid)
                .collection("linked_devices").document(session.deviceId)
            val existingDeviceSnap = runCatching { deviceRef.get().await() }.getOrNull()
            val normalizedPlatform =
                if (session.platform in setOf("WEB", "DESKTOP", "TABLET", "MOBILE_WEB", "ANDROID")) {
                    session.platform
                } else {
                    "WEB"
                }
            val normalizedMethod =
                if (linkMethod in setOf("QR", "PAIRING_CODE", "PASSWORD")) linkMethod else "QR"

            val batch = db.batch()
            batch.update(
                sessionRef,
                mapOf(
                    "status" to "APPROVED",
                    "approvedByUid" to uid,
                    "approvedByUsername" to username,
                    "approvedByDisplayName" to displayName,
                    "approvedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingDeviceSnap != null && existingDeviceSnap.exists()) {
                // Preserve immutable createdAt field required by Firestore security rules.
                batch.update(
                    deviceRef,
                    mapOf(
                        "deviceName" to session.deviceName.ifBlank { "Web Tarayıcı" }.take(80),
                        "browser" to session.browser.ifBlank { "Tarayıcı" }.take(60),
                        "os" to session.os.ifBlank { "Web" }.take(60),
                        "platform" to normalizedPlatform,
                        "linkMethod" to normalizedMethod,
                        "sessionId" to session.sessionId.take(64),
                        "revoked" to false,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    deviceRef,
                    mapOf(
                        "deviceId" to session.deviceId,
                        "uid" to uid,
                        "deviceName" to session.deviceName.ifBlank { "Web Tarayıcı" }.take(80),
                        "browser" to session.browser.ifBlank { "Tarayıcı" }.take(60),
                        "os" to session.os.ifBlank { "Web" }.take(60),
                        "platform" to normalizedPlatform,
                        "linkMethod" to normalizedMethod,
                        "sessionId" to session.sessionId.take(64),
                        "revoked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Onay reddedildi. QR kodunun süresi dolmuş veya zaten kullanılmış olabilir."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "İnternet bağlantısı kurulamadı. Lütfen tekrar deneyin."
                else -> "Cihaz bağlama onaylanamadı (${e.code.name})."
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Cihaz bağlama onaylanamadı. Kodun süresi dolmuş olabilir."))
        }
    }

    suspend fun revokeDevice(device: LinkedDeviceRecord): Result<Unit> {
        val uid = requireUid()
        return try {
            val deviceRef = db.collection("users").document(uid)
                .collection("linked_devices").document(device.deviceId)
            deviceRef.update(
                mapOf(
                    "revoked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val sid = device.sessionId
            if (!sid.isNullOrBlank()) {
                runCatching {
                    db.collection("web_link_sessions").document(sid).update(
                        mapOf(
                            "status" to "REVOKED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Cihaz bağlantısı kesilemedi."))
        }
    }

    suspend fun revokeAllDevices(devices: List<LinkedDeviceRecord>): Result<Unit> {
        if (devices.isEmpty()) return Result.success(Unit)
        val uid = requireUid()
        return try {
            devices.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { device ->
                    val ref = db.collection("users").document(uid)
                        .collection("linked_devices").document(device.deviceId)
                    batch.update(
                        ref,
                        mapOf(
                            "revoked" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Cihaz bağlantıları kesilemedi."))
        }
    }
}
