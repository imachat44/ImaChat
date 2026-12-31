package com.example.core.util

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

enum class LockType(val displayLabel: String, val shortHint: String) {
    PATTERN("Desen", "En az 4 noktayı birleştirerek desen çizin"),
    PIN6("6 Haneli Şifre", "6 rakamdan oluşan bir şifre belirleyin"),
    PASSWORD("Serbest Şifre", "En az 3 karakterli özel bir şifre girin");

    companion object {
        fun fromStored(raw: String?): LockType =
            entries.firstOrNull { it.name == raw } ?: PIN6
    }
}

/**
 * Device-local salted-hash vault for:
 * - App Lock (locks opening/resuming the entire application)
 * - Chat Lock (hides individual & group chats, silences their notifications,
 *   and unlocks them strictly via the search bar or pattern drawer)
 */
object AppAndChatLockStore {
    private const val PREFS_NAME = "imachat_lock_vault_prefs"

    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_APP_LOCK_TYPE = "app_lock_type"
    private const val KEY_APP_LOCK_SALT = "app_lock_salt"
    private const val KEY_APP_LOCK_HASH = "app_lock_hash"

    private const val KEY_CHAT_LOCK_ENABLED = "chat_lock_enabled"
    private const val KEY_CHAT_LOCK_TYPE = "chat_lock_type"
    private const val KEY_CHAT_LOCK_SALT = "chat_lock_salt"
    private const val KEY_CHAT_LOCK_HASH = "chat_lock_hash"
    private const val KEY_LOCKED_CHAT_IDS = "locked_chat_ids"

    private val secureRandom = SecureRandom()

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _appLockEnabledFlow = MutableStateFlow(false)
    val appLockEnabledFlow: StateFlow<Boolean> = _appLockEnabledFlow.asStateFlow()

    private val _appLockTypeFlow = MutableStateFlow(LockType.PIN6)
    val appLockTypeFlow: StateFlow<LockType> = _appLockTypeFlow.asStateFlow()

    private val _chatLockEnabledFlow = MutableStateFlow(false)
    val chatLockEnabledFlow: StateFlow<Boolean> = _chatLockEnabledFlow.asStateFlow()

    private val _chatLockTypeFlow = MutableStateFlow(LockType.PIN6)
    val chatLockTypeFlow: StateFlow<LockType> = _chatLockTypeFlow.asStateFlow()

    private val _lockedChatIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val lockedChatIdsFlow: StateFlow<Set<String>> = _lockedChatIdsFlow.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val appPrefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = appPrefs
        val appHash = appPrefs.getString(KEY_APP_LOCK_HASH, "").orEmpty()
        val appSalt = appPrefs.getString(KEY_APP_LOCK_SALT, "").orEmpty()
        _appLockEnabledFlow.value = appPrefs.getBoolean(KEY_APP_LOCK_ENABLED, false) && appHash.isNotBlank() && appSalt.isNotBlank()
        _appLockTypeFlow.value = LockType.fromStored(appPrefs.getString(KEY_APP_LOCK_TYPE, null))

        val chatHash = appPrefs.getString(KEY_CHAT_LOCK_HASH, "").orEmpty()
        val chatSalt = appPrefs.getString(KEY_CHAT_LOCK_SALT, "").orEmpty()
        _chatLockEnabledFlow.value = appPrefs.getBoolean(KEY_CHAT_LOCK_ENABLED, false) && chatHash.isNotBlank() && chatSalt.isNotBlank()
        _chatLockTypeFlow.value = LockType.fromStored(appPrefs.getString(KEY_CHAT_LOCK_TYPE, null))
        _lockedChatIdsFlow.value = appPrefs.getStringSet(KEY_LOCKED_CHAT_IDS, emptySet())
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    private fun ensurePrefs(context: Context): SharedPreferences {
        prefs?.let { return it }
        init(context)
        return prefs!!
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashSecret(saltBase64: String, secret: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val digest = MessageDigest.getInstance("SHA-256")
        // Multi-round salted SHA-256 stretch to harden short PINs/patterns locally
        var data = salt + secret.toByteArray(Charsets.UTF_8)
        repeat(2048) {
            digest.reset()
            digest.update(salt)
            data = digest.digest(data)
        }
        return Base64.encodeToString(data, Base64.NO_WRAP)
    }

    private fun verifyHash(saltBase64: String?, storedHashBase64: String?, candidate: String): Boolean {
        if (saltBase64.isNullOrBlank() || storedHashBase64.isNullOrBlank() || candidate.isEmpty()) return false
        return try {
            val expected = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val actual = Base64.decode(hashSecret(saltBase64, candidate), Base64.NO_WRAP)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun isSecretValid(type: LockType, rawSecret: String): Boolean = when (type) {
        LockType.PATTERN -> {
            val parts = rawSecret.split("-").filter { it.isNotBlank() }
            parts.size >= 4 && parts.distinct().size == parts.size
        }
        LockType.PIN6 -> rawSecret.length == 6 && rawSecret.all { it.isDigit() }
        LockType.PASSWORD -> rawSecret.length >= 3
    }

    fun setAppLock(context: Context, type: LockType, secret: String): Boolean {
        if (!isSecretValid(type, secret)) return false
        val p = ensurePrefs(context)
        val salt = generateSalt()
        val hash = hashSecret(salt, secret)
        p.edit()
            .putBoolean(KEY_APP_LOCK_ENABLED, true)
            .putString(KEY_APP_LOCK_TYPE, type.name)
            .putString(KEY_APP_LOCK_SALT, salt)
            .putString(KEY_APP_LOCK_HASH, hash)
            .apply()
        _appLockTypeFlow.value = type
        _appLockEnabledFlow.value = true
        return true
    }

    fun clearAppLock(context: Context) {
        val p = ensurePrefs(context)
        p.edit()
            .putBoolean(KEY_APP_LOCK_ENABLED, false)
            .remove(KEY_APP_LOCK_SALT)
            .remove(KEY_APP_LOCK_HASH)
            .apply()
        _appLockEnabledFlow.value = false
    }

    fun verifyAppLock(context: Context, candidate: String): Boolean {
        if (!_appLockEnabledFlow.value) return true
        val p = ensurePrefs(context)
        return verifyHash(
            p.getString(KEY_APP_LOCK_SALT, null),
            p.getString(KEY_APP_LOCK_HASH, null),
            candidate
        )
    }

    fun setChatLock(context: Context, type: LockType, secret: String): Boolean {
        if (!isSecretValid(type, secret)) return false
        val p = ensurePrefs(context)
        val salt = generateSalt()
        val hash = hashSecret(salt, secret)
        p.edit()
            .putBoolean(KEY_CHAT_LOCK_ENABLED, true)
            .putString(KEY_CHAT_LOCK_TYPE, type.name)
            .putString(KEY_CHAT_LOCK_SALT, salt)
            .putString(KEY_CHAT_LOCK_HASH, hash)
            .apply()
        _chatLockTypeFlow.value = type
        _chatLockEnabledFlow.value = true
        return true
    }

    fun clearChatLock(context: Context, unlockAllChats: Boolean = true) {
        val p = ensurePrefs(context)
        val editor = p.edit()
            .putBoolean(KEY_CHAT_LOCK_ENABLED, false)
            .remove(KEY_CHAT_LOCK_SALT)
            .remove(KEY_CHAT_LOCK_HASH)
        if (unlockAllChats) {
            editor.remove(KEY_LOCKED_CHAT_IDS)
            _lockedChatIdsFlow.value = emptySet()
        }
        editor.apply()
        _chatLockEnabledFlow.value = false
    }

    fun verifyChatLock(context: Context, candidate: String): Boolean {
        if (!_chatLockEnabledFlow.value) return false
        val p = ensurePrefs(context)
        return verifyHash(
            p.getString(KEY_CHAT_LOCK_SALT, null),
            p.getString(KEY_CHAT_LOCK_HASH, null),
            candidate
        )
    }

    fun lockChat(context: Context, chatId: String) {
        if (chatId.isBlank()) return
        val p = ensurePrefs(context)
        val updated = _lockedChatIdsFlow.value + chatId
        _lockedChatIdsFlow.value = updated
        p.edit().putStringSet(KEY_LOCKED_CHAT_IDS, updated).apply()
        ImaChatNotificationHelper.cancelChatNotification(context, chatId)
    }

    fun unlockChat(context: Context, chatId: String) {
        if (chatId.isBlank()) return
        val p = ensurePrefs(context)
        val updated = _lockedChatIdsFlow.value - chatId
        _lockedChatIdsFlow.value = updated
        p.edit().putStringSet(KEY_LOCKED_CHAT_IDS, updated).apply()
    }

    fun isChatLocked(context: Context, chatId: String): Boolean {
        if (chatId.isBlank()) return false
        ensurePrefs(context)
        return chatId in _lockedChatIdsFlow.value
    }

    fun isChatLocked(chatId: String): Boolean {
        if (chatId.isBlank()) return false
        return chatId in _lockedChatIdsFlow.value
    }

    /**
     * Checks whether the current signed-in Firebase account supports password verification.
     */
    fun hasEmailPasswordProvider(): Boolean {
        val user = Firebase.auth.currentUser ?: return false
        return user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
    }

    /**
     * Re-authenticates the user with their real Firebase account password
     * so they can reset a forgotten App Lock or Chat Lock.
     */
    fun verifyAccountPassword(
        accountPassword: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onResult(false, "Aktif oturum bulunamadı.")
            return
        }
        val email = user.email
        if (email.isNullOrBlank() || !hasEmailPasswordProvider()) {
            onResult(
                false,
                "Bu hesap Google ile giriş yaptığı için şifre doğrulaması desteklenmiyor. Ayarlar bölümünden hesabınızla yeniden giriş yaparak kilidi yönetebilirsiniz."
            )
            return
        }
        if (accountPassword.isEmpty()) {
            onResult(false, "Lütfen hesap şifrenizi girin.")
            return
        }
        val credential = EmailAuthProvider.getCredential(email, accountPassword)
        user.reauthenticate(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    onResult(false, "Hesap şifresi hatalı. Lütfen tekrar deneyin.")
                }
            }
    }
}
