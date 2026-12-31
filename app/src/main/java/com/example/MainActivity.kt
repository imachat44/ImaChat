package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsForLanguage
import com.example.core.util.AuthActionLinkUtils
import com.example.core.util.AuthActionPayload
import com.example.core.util.DataUriFetcher
import com.example.core.util.GroupInviteUtils
import com.example.core.util.ImaChatNotificationHelper
import com.example.core.util.InviteLinkUtils
import com.example.core.util.LocalAppearanceState
import com.example.core.util.PostShareLinkUtils
import androidx.compose.runtime.LaunchedEffect
import com.example.core.util.AppIconManager
import com.example.core.util.SpecialDayResolver
import com.example.core.util.ThemePreferences
import com.example.navigation.ImaChatRoot
import com.example.ui.components.ImeDismissOnBackEffect
import com.example.ui.theme.ImaChatTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingNotificationChatId by mutableStateOf<String?>(null)
    private var pendingOpenNotifications by mutableStateOf(false)
    private var pendingGroupInviteCode by mutableStateOf<String?>(null)
    private var pendingCallInviteCode by mutableStateOf<String?>(null)
    private var pendingChannelInviteCode by mutableStateOf<String?>(null)
    private var pendingOpenPostId by mutableStateOf<String?>(null)
    private var pendingAuthActionPayload by mutableStateOf<AuthActionPayload?>(null)
    private var pendingOpenCallId by mutableStateOf<String?>(null)
    private var pendingOpenGroupCallId by mutableStateOf<String?>(null)
    private var pendingCallIsVideo by mutableStateOf(false)
    private var pendingAutoAcceptCall by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractIntentExtras(intent)
        ImaChatNotificationHelper.recordInstallTimeIfNeeded(applicationContext)
        com.example.core.util.ChatDraftStore.init(applicationContext)
        com.example.core.util.SpecialDayPrefs.init(applicationContext)
        com.example.core.util.SectionVisibilityPrefs.init(applicationContext)
        com.example.core.util.AppAndChatLockStore.init(applicationContext)
        runCatching {
            com.google.firebase.Firebase.let {
                com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }?.let { signedInUid ->
            com.example.core.notifications.BackgroundCallWatcher.ensureStarted(applicationContext, signedInUid)
        }
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .components {
                    add(DataUriFetcher.Factory())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .build()
        )
        enableEdgeToEdge()
        setContent {
            val themePreferences = remember { ThemePreferences(applicationContext) }
            val appearance by themePreferences.appearanceFlow
                .collectAsStateWithLifecycle(initialValue = LocalAppearanceState())
            val activeLanguage = remember(appearance.languageCode) {
                AppLanguage.fromCode(appearance.languageCode)
            }
            val activeLocale = remember(activeLanguage) {
                Locale.forLanguageTag(if (activeLanguage == AppLanguage.MICE) "tr" else activeLanguage.code)
            }
            SideEffect {
                Locale.setDefault(activeLocale)
            }
            val baseConfig = LocalConfiguration.current
            val localizedConfig = remember(baseConfig, activeLocale) {
                Configuration(baseConfig).apply {
                    setLocale(activeLocale)
                    setLayoutDirection(activeLocale)
                }
            }
            val layoutDirection = if (activeLanguage == AppLanguage.AR) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            val localizedStrings = remember(activeLanguage) {
                stringsForLanguage(activeLanguage)
            }

            CompositionLocalProvider(
                LocalAppLanguage provides activeLanguage,
                LocalAppStrings provides localizedStrings,
                LocalConfiguration provides localizedConfig,
                LocalLayoutDirection provides layoutDirection
            ) {
                val todayKey = com.example.features.chat.rememberTodaySpecialDayKey()
                val isNewYearSnowTheme = remember(todayKey) {
                    SpecialDayResolver.isTodayNewYearSnowTheme()
                }
                LaunchedEffect(todayKey, appearance.appIconOption) {
                    AppIconManager.syncActiveIcon(applicationContext, appearance.appIconOption)
                }
                ImaChatTheme(
                    themeMode = appearance.themeMode,
                    fontScaleOption = appearance.fontScale,
                    isNewYearSnowTheme = isNewYearSnowTheme,
                    useMiceFont = activeLanguage == AppLanguage.MICE
                ) {
                    ImeDismissOnBackEffect()
                    Box(modifier = Modifier.fillMaxSize()) {
                        ImaChatRoot(
                            themePreferences = themePreferences,
                            currentLanguage = activeLanguage,
                            pendingOpenChatId = pendingNotificationChatId,
                            onConsumePendingOpenChatId = { pendingNotificationChatId = null },
                            pendingOpenNotifications = pendingOpenNotifications,
                            onConsumePendingOpenNotifications = { pendingOpenNotifications = false },
                            pendingGroupInviteCode = pendingGroupInviteCode,
                            onConsumePendingGroupInviteCode = { pendingGroupInviteCode = null },
                            pendingCallInviteCode = pendingCallInviteCode,
                            onConsumePendingCallInviteCode = { pendingCallInviteCode = null },
                            pendingChannelInviteCode = pendingChannelInviteCode,
                            onConsumePendingChannelInviteCode = { pendingChannelInviteCode = null },
                            pendingOpenPostId = pendingOpenPostId,
                            onConsumePendingOpenPostId = { pendingOpenPostId = null },
                            pendingAuthActionPayload = pendingAuthActionPayload,
                            onConsumePendingAuthActionPayload = { pendingAuthActionPayload = null },
                            pendingOpenCallId = pendingOpenCallId,
                            pendingOpenGroupCallId = pendingOpenGroupCallId,
                            pendingCallIsVideo = pendingCallIsVideo,
                            pendingAutoAcceptCall = pendingAutoAcceptCall,
                            onConsumePendingCall = {
                                pendingOpenCallId = null
                                pendingOpenGroupCallId = null
                                pendingCallIsVideo = false
                                pendingAutoAcceptCall = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIntentExtras(intent)
    }

    private fun extractIntentExtras(intent: Intent?) {
        if (intent == null) return
        val chatId = intent.getStringExtra(ImaChatNotificationHelper.EXTRA_OPEN_CHAT_ID)
            ?.takeIf { it.isNotBlank() }
        if (chatId != null) {
            pendingNotificationChatId = chatId
        }
        if (intent.getBooleanExtra(ImaChatNotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false)) {
            pendingOpenNotifications = true
        }
        val callId = intent.getStringExtra(ImaChatNotificationHelper.EXTRA_OPEN_CALL_ID)
            ?.takeIf { it.isNotBlank() }
        val groupCallId = intent.getStringExtra(ImaChatNotificationHelper.EXTRA_OPEN_GROUP_CALL_ID)
            ?.takeIf { it.isNotBlank() }
        if (callId != null || groupCallId != null) {
            pendingOpenCallId = callId
            pendingOpenGroupCallId = groupCallId
            pendingCallIsVideo = intent.getBooleanExtra(ImaChatNotificationHelper.EXTRA_CALL_IS_VIDEO, false)
            pendingAutoAcceptCall = intent.getBooleanExtra(ImaChatNotificationHelper.EXTRA_AUTO_ACCEPT_CALL, false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
            }
        }
        GroupInviteUtils.extractInviteCode(intent.dataString)?.let { code ->
            pendingGroupInviteCode = code
        }
        InviteLinkUtils.extractCallInviteCode(intent.dataString)?.let { code ->
            pendingCallInviteCode = code
        }
        InviteLinkUtils.extractChannelInviteCode(intent.dataString)?.let { code ->
            pendingChannelInviteCode = code
        }
        PostShareLinkUtils.extractPostId(intent.dataString)?.let { postId ->
            pendingOpenPostId = postId
        }
        AuthActionLinkUtils.extractPayload(intent.dataString)?.let { payload ->
            pendingAuthActionPayload = payload
        }
    }
}
