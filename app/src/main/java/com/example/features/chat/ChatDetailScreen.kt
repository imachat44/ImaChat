package com.example.features.chat

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.CallMediaType
import com.example.core.model.CallStatus
import com.example.core.model.ChatMessage
import com.example.core.model.ChatRoom
import com.example.core.model.ChatType
import com.example.core.model.GroupVoiceCall
import com.example.core.model.MessageType
import com.example.core.model.PublicProfile
import com.example.core.model.StatusType
import com.example.core.model.UiState
import com.example.core.model.UserSettings
import com.example.core.util.ChatBackgroundConfig
import com.example.core.util.ChatBackgroundMode
import com.example.core.util.ChatDraftStore
import com.example.core.util.DateFormatUtils
import com.example.core.util.GifStudioUtils
import com.example.core.util.GroupInviteUtils
import com.example.core.util.LocalAppearanceState
import com.example.core.util.MediaAlbumMeta
import com.example.core.util.MediaUtils
import com.example.core.util.MentionAndPresenceUtils
import com.example.core.util.RecordedVoiceDraft
import com.example.core.util.ThemePreferences
import com.example.core.util.VoicePlayerHelper
import com.example.core.util.VoiceRecorderHelper
import com.example.features.calls.formatCallDuration
import com.example.features.status.StatusAuthorGroup
import com.example.ui.components.ConfigureFullscreenDialogWindow
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GradientIconBadge
import com.example.ui.components.ImeAwareBackHandler
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.PhotoAlbumCollageGrid
import com.example.ui.components.PhotoAlbumFullscreenViewerDialog
import com.example.ui.components.PhotoAlbumSelectionBar
import com.example.ui.components.PhotoAlbumUploadBubble
import com.example.ui.components.PhotoAlbumViewerItem
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.TonalActionIconButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.components.lazyListScrollbar
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    chatId: String,
    chatViewModel: ChatViewModel,
    myProfile: PublicProfile?,
    settings: UserSettings,
    themePreferences: ThemePreferences,
    allChats: List<ChatRoom>,
    directoryProfiles: List<PublicProfile>,
    activeStatusAuthorUids: Set<String> = emptySet(),
    partnerStatusGroups: Map<String, StatusAuthorGroup> = emptyMap(),
    myFollowingUids: Set<String> = emptySet(),
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenPartnerStatus: (String) -> Unit = {},
    onOpenGroupInviteLink: (String) -> Unit = {},
    onBlockUser: (PublicProfile) -> Unit,
    isOtherBlockedByMe: Boolean = false,
    onUnblockUser: ((PublicProfile) -> Unit)? = null,
    onReport: (String, String, String, String) -> Unit,
    onStartVoiceCall: ((PublicProfile) -> Unit)? = null,
    onStartVideoCall: ((PublicProfile) -> Unit)? = null,
    activeGroupCall: GroupVoiceCall? = null,
    onStartGroupCall: ((ChatRoom, CallMediaType) -> Unit)? = null,
    onJoinGroupCall: ((GroupVoiceCall) -> Unit)? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val activeRoom by chatViewModel.activeChatRoom.collectAsStateWithLifecycle()
    val messagesState by chatViewModel.activeMessages.collectAsStateWithLifecycle()
    val appearanceState by themePreferences.appearanceFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppearanceState()
    )
    val activeBgConfig = appearanceState.chatBackgrounds[chatId]
        ?: appearanceState.chatBackgrounds["GLOBAL"]
        ?: ChatBackgroundConfig()

    LaunchedEffect(chatId) {
        chatViewModel.openChat(chatId)
    }

    val voiceRecorder = remember { VoiceRecorderHelper(context) }
    val voicePlayer = remember { VoicePlayerHelper(context) }
    val voicePlaybackState by voicePlayer.playbackState.collectAsStateWithLifecycle()
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }
    val recordingAmplitudes = remember { mutableStateListOf<Float>() }
    var pendingVoiceDraft by remember { mutableStateOf<RecordedVoiceDraft?>(null) }
    var voiceTrimStartMs by remember { mutableLongStateOf(0L) }
    var voiceTrimEndMs by remember { mutableLongStateOf(0L) }
    var isSendingVoiceDraft by remember { mutableStateOf(false) }
    var voiceDraftError by remember { mutableStateOf<String?>(null) }
    val pendingVoiceSeekMap = remember { mutableStateMapOf<String, Long>() }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            while (isRecordingAudio) {
                recordingElapsedMs = voiceRecorder.elapsedMs()
                val amp = voiceRecorder.sampleAmplitude()
                recordingAmplitudes.add(amp)
                if (recordingAmplitudes.size > 160) {
                    recordingAmplitudes.removeAt(0)
                }
                delay(80L)
            }
        }
    }

    LaunchedEffect(voicePlaybackState.isPlaying, voicePlaybackState.activeKey) {
        if (voicePlaybackState.isPlaying) {
            while (voicePlaybackState.isPlaying) {
                voicePlayer.refreshProgress()
                delay(60L)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndRelease()
            voicePlayer.stop()
            runCatching { pendingVoiceDraft?.file?.delete() }
        }
    }

    val uid = chatViewModel.currentUserId
    val room = activeRoom ?: allChats.firstOrNull { it.id == chatId }
    val isSelfChat = room != null && room.chatType == ChatType.DIRECT.name && room.memberUids == listOf(uid)
    val otherUid = if (isSelfChat) null else room?.memberUids?.firstOrNull { it != uid }
    val otherProfile = otherUid?.let { id -> directoryProfiles.firstOrNull { it.uid == id } }

    val isDirectChat = room?.chatType == ChatType.DIRECT.name && !isSelfChat
    val isGroupChat = room?.chatType == ChatType.GROUP.name
    var wasGroupMemberInSession by remember(chatId) { mutableStateOf(false) }
    if (isGroupChat && uid in room.memberUids) {
        wasGroupMemberInSession = true
    }
    val isKickedFromGroup = (isGroupChat && uid !in room.memberUids && uid !in room.leftMemberUids) ||
        (wasGroupMemberInSession && room == null)
    val isLeftGroupMember = isGroupChat && uid !in room.memberUids && uid in room.leftMemberUids
    val isGroupAdmin = room != null && uid in room.adminUids && !isLeftGroupMember && !isKickedFromGroup
    val isFollowingOther = otherProfile != null && otherProfile.uid in myFollowingUids
    val effectiveWhoCanMessage = when {
        otherProfile == null -> "EVERYONE"
        otherProfile.whoCanMessage.isNotBlank() -> otherProfile.whoCanMessage
        !otherProfile.allowMessageWithoutFollow -> "FOLLOWERS"
        else -> "EVERYONE"
    }
    val isDirectMessagingBlocked = isDirectChat && otherProfile != null && (
        effectiveWhoCanMessage == "NOBODY" ||
            (!otherProfile.allowMessageWithoutFollow && !isFollowingOther)
        )
    val isPrivateDirectNotice = isDirectChat && otherProfile?.privateAccount == true
    val isGroupMessagingBlocked = isGroupChat && room.onlyAdminsCanMessage && !isGroupAdmin
    val onlyAdminsCanPin = isGroupChat && com.example.core.util.ChatPinUtils.parseOnlyAdminsCanPin(room.groupDescription)
    val canPinMessages = room != null && !isLeftGroupMember && !isKickedFromGroup && (!onlyAdminsCanPin || isGroupAdmin)
    val canSendMessages = !isDirectMessagingBlocked && !isGroupMessagingBlocked && !isLeftGroupMember && !isKickedFromGroup

    val scope = rememberCoroutineScope()
    var inputText by rememberSaveable(uid, chatId) {
        mutableStateOf(ChatDraftStore.getDraft(uid, chatId))
    }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val latestInputText by androidx.compose.runtime.rememberUpdatedState(inputText)
    val latestEditingMessage by androidx.compose.runtime.rememberUpdatedState(editingMessage)
    LaunchedEffect(uid, chatId) {
        if (inputText.isEmpty() && editingMessage == null) {
            val savedDraft = ChatDraftStore.getDraft(uid, chatId)
            if (savedDraft.isNotEmpty()) {
                inputText = savedDraft
            }
        }
    }
    DisposableEffect(uid, chatId) {
        onDispose {
            if (latestEditingMessage == null) {
                ChatDraftStore.saveDraft(uid, chatId, latestInputText)
            }
        }
    }
    var selectedMessageForMenu by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageIds by remember { mutableStateOf(emptySet<String>()) }
    val isSelectionMode = selectedMessageIds.isNotEmpty()
    var showBatchDeleteDialog by remember { mutableStateOf(false) }
    var showStarredSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showEditSelfChatSheet by remember { mutableStateOf(false) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var reactionsSheetMessageId by remember { mutableStateOf<String?>(null) }
    var messageInfoTargetId by remember { mutableStateOf<String?>(null) }
    var forwardMessageTargets by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var messageSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSearchDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSearchDatePicker by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showEmojiPanel by rememberSaveable { mutableStateOf(false) }
    var showGifSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showGroupMembersSheet by remember { mutableStateOf(false) }
    var showDetailsAndMediaDialog by remember { mutableStateOf(false) }
    var detailsMediaInitialTab by remember { mutableStateOf(0) }
    val chatLockEnabled by com.example.core.util.AppAndChatLockStore.chatLockEnabledFlow.collectAsStateWithLifecycle()
    val chatLockType by com.example.core.util.AppAndChatLockStore.chatLockTypeFlow.collectAsStateWithLifecycle()
    val lockedChatIds by com.example.core.util.AppAndChatLockStore.lockedChatIdsFlow.collectAsStateWithLifecycle()
    val isCurrentChatLocked = room?.id?.let { it in lockedChatIds } == true
    var showSetChatLockDialog by remember { mutableStateOf(false) }
    var showVerifyUnlockChatDialog by remember { mutableStateOf(false) }
    val handleToggleCurrentChatLock: () -> Unit = {
        val currentId = room?.id.orEmpty()
        if (currentId.isNotBlank()) {
            when {
                currentId in lockedChatIds -> {
                    showVerifyUnlockChatDialog = true
                }
                !chatLockEnabled -> {
                    showSetChatLockDialog = true
                }
                else -> {
                    com.example.core.util.AppAndChatLockStore.lockChat(context, currentId)
                    Toast.makeText(
                        context,
                        if (isGroupChat) "Grup kilitlendi ve gizlendi." else "Sohbet kilitlendi ve gizlendi.",
                        Toast.LENGTH_SHORT
                    ).show()
                    onBack()
                }
            }
        }
    }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var reportTargetId by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reportTargetDetails by remember { mutableStateOf("") }
    var transferAdminTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var kickMemberTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showLeaveGroupConfirm by remember { mutableStateOf(false) }
    var previewImageState by remember { mutableStateOf<Triple<String, String, ChatMessage?>?>(null) }
    var previewVideoState by remember { mutableStateOf<Triple<String, String, ChatMessage?>?>(null) }
    var trimmingVideoState by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    var viewerAlbumState by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedPhotoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var addCameraPhotoToAlbum by remember { mutableStateOf(false) }
    var isDownloadingMedia by remember { mutableStateOf(false) }
    var pendingGalleryDownload by remember { mutableStateOf<Triple<String, Boolean, String>?>(null) }
    var showInAppCamera by remember { mutableStateOf(false) }
    var capturedCameraUri by remember { mutableStateOf<Uri?>(null) }
    val pendingAlbumUploadsAll by chatViewModel.pendingAlbumUploads.collectAsStateWithLifecycle()
    val chatPendingUploads = remember(pendingAlbumUploadsAll, chatId) {
        pendingAlbumUploadsAll.filter { it.targetId == chatId }
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentRoomState by rememberUpdatedState(room)
    val currentProfileState by rememberUpdatedState(myProfile)
    val currentOnBack by rememberUpdatedState(onBack)

    LaunchedEffect(room?.id, room?.memberUids, room?.leftMemberUids) {
        val r = room
        if (r != null && uid !in r.memberUids && uid !in r.leftMemberUids) {
            currentOnBack()
        }
    }

    val listState = rememberLazyListState()
    val allMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val groupActivityEvents = remember(allMessages) {
        allMessages
            .filter { it.messageType == MessageType.SYSTEM.name }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }
    val chatFeedMessages = remember(allMessages, isGroupAdmin) {
        allMessages.filter {
            it.messageType != MessageType.SYSTEM.name || !it.adminsOnly || isGroupAdmin
        }
    }
    val pinnedMessages = remember(allMessages) {
        com.example.core.util.ChatPinUtils.extractPinnedMessages(
            allMessages.filter { it.messageType != MessageType.SYSTEM.name }
        )
    }
    var activePinnedIndex by remember(chatId) { mutableStateOf(0) }
    val latestPinnedId = pinnedMessages.firstOrNull()?.id
    LaunchedEffect(latestPinnedId, pinnedMessages.size) {
        if (pinnedMessages.isEmpty()) {
            activePinnedIndex = 0
        } else if (activePinnedIndex >= pinnedMessages.size) {
            activePinnedIndex = 0
        }
    }
    LaunchedEffect(latestPinnedId) {
        activePinnedIndex = 0
    }
    val filteredMessages = remember(chatFeedMessages, messageSearchQuery, selectedSearchDateMillis) {
        ChatMessageSearchHelper.filterMessages(
            messages = chatFeedMessages,
            query = messageSearchQuery,
            selectedUtcDateMillis = selectedSearchDateMillis
        )
    }
    val groupedMessages = remember(filteredMessages) {
        MediaAlbumMeta.groupItems(
            items = filteredMessages,
            idProvider = { it.id },
            mediaNameProvider = { it.mediaName },
            isEligibleForAlbum = { msg ->
                !msg.deletedForEveryone &&
                    msg.messageType == MessageType.IMAGE.name &&
                    msg.mediaUrl.isNotBlank() &&
                    MediaAlbumMeta.isAlbum(msg.mediaName)
            },
            groupOwnerProvider = { it.senderId },
            captionProvider = { it.text },
            timestampProvider = { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        )
    }
    val allGroupedMessages = remember(chatFeedMessages) {
        MediaAlbumMeta.groupItems(
            items = chatFeedMessages,
            idProvider = { it.id },
            mediaNameProvider = { it.mediaName },
            isEligibleForAlbum = { msg ->
                !msg.deletedForEveryone &&
                    msg.messageType == MessageType.IMAGE.name &&
                    msg.mediaUrl.isNotBlank() &&
                    MediaAlbumMeta.isAlbum(msg.mediaName)
            },
            groupOwnerProvider = { it.senderId },
            captionProvider = { it.text },
            timestampProvider = { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        )
    }
    val starredMessages = remember(allMessages, uid) {
        allMessages.filter {
            it.messageType != MessageType.SYSTEM.name &&
                uid in it.starredByUids &&
                !it.deletedForEveryone
        }
    }
    val sharedPhotos = remember(allMessages) { extractSharedPhotos(allMessages) }
    val sharedVideos = remember(allMessages) { extractSharedVideos(allMessages) }
    val sharedFiles = remember(allMessages) { extractSharedFiles(allMessages) }
    val totalSharedMediaCount = sharedPhotos.size + sharedVideos.size + sharedFiles.size
    val activeMyLiveLocations = remember(allMessages, uid) {
        val now = System.currentTimeMillis()
        allMessages.filter {
            it.senderId == uid &&
                it.messageType == MessageType.LOCATION.name &&
                it.locationLive &&
                it.locationActive &&
                !it.deletedForEveryone &&
                (it.locationExpiresAt == null || it.locationExpiresAt.toDate().time > now)
        }
    }

    ImeAwareBackHandler {
        when {
            isSelectionMode -> selectedMessageIds = emptySet()
            showDetailsAndMediaDialog -> showDetailsAndMediaDialog = false
            showTopMenu -> showTopMenu = false
            showEmojiPanel -> showEmojiPanel = false
            showSearchBar -> {
                showSearchBar = false
                messageSearchQuery = ""
                selectedSearchDateMillis = null
            }
            else -> onBack()
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1800L)
            highlightedMessageId = null
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MediaAlbumMeta.MAX_ALBUM_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (MediaAlbumMeta.MAX_ALBUM_PHOTOS - selectedPhotoUris.size).coerceAtLeast(0)
            if (remaining <= 0) {
                Toast.makeText(
                    context,
                    "En fazla ${MediaAlbumMeta.MAX_ALBUM_PHOTOS} fotoğraf seçebilirsiniz.",
                    Toast.LENGTH_SHORT
                ).show()
                return@rememberLauncherForActivityResult
            }
            val existingSet = selectedPhotoUris.toSet()
            val fresh = uris.filterNot { it in existingSet }
            if (fresh.size > remaining) {
                Toast.makeText(
                    context,
                    "En fazla ${MediaAlbumMeta.MAX_ALBUM_PHOTOS} fotoğraf eklenebilir. İlk $remaining fotoğraf eklendi.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            if (fresh.isNotEmpty()) {
                selectedPhotoUris = selectedPhotoUris + fresh.take(remaining)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val (copied, durationSec) = withContext(Dispatchers.IO) {
                    val media = MediaUtils.copyMediaToAppCache(context, uri, "video")
                    val dur = MediaUtils.extractVideoDurationSec(context, uri)
                    if (media != null) {
                        val filePath = media.first.toUri().path
                        val smallDataUrl = filePath?.let { path ->
                            MediaUtils.encodeVideoFileToDataUrlIfSmall(File(path))
                        }
                        ((smallDataUrl ?: media.first) to media.second) to dur
                    } else {
                        null to 0L
                    }
                }
                if (copied == null) {
                    Toast.makeText(context, "Video yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val targetRoom = currentRoomState ?: return@launch
                val sender = currentProfileState ?: return@launch
                chatViewModel.sendMediaOrFileMessage(
                    chatRoom = targetRoom,
                    sender = sender,
                    type = MessageType.VIDEO,
                    caption = "",
                    mediaUrl = copied.first,
                    mediaName = copied.second,
                    durationSec = durationSec.takeIf { it > 0L }
                )
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    val copied = MediaUtils.copyMediaToAppCache(context, uri, "doc")
                        ?: return@withContext null
                    val (fileUriStr, name) = copied
                    val path = fileUriStr.toUri().path
                    val file = path?.let { java.io.File(it) }
                    if (file == null || !file.exists()) return@withContext null
                    val mime = context.contentResolver.getType(uri)
                        ?: MediaUtils.guessMimeFromName(name)
                    val dataUrl = MediaUtils.encodeFileToDataUrl(file, mime)
                    if (dataUrl == null) "TOO_LARGE" to name else dataUrl to name
                }
                if (prepared == null) {
                    Toast.makeText(context, "Dosya yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                if (prepared.first == "TOO_LARGE") {
                    Toast.makeText(
                        context,
                        "Dosya çok büyük. Lütfen 650 KB altındaki dosyaları gönderin.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
                val targetRoom = currentRoomState ?: return@launch
                val sender = currentProfileState ?: return@launch
                chatViewModel.sendMediaOrFileMessage(
                    chatRoom = targetRoom,
                    sender = sender,
                    type = MessageType.FILE,
                    caption = "",
                    mediaUrl = prepared.first,
                    mediaName = prepared.second
                )
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voicePlayer.stop()
            recordingAmplitudes.clear()
            recordingElapsedMs = 0L
            voiceDraftError = null
            isRecordingAudio = voiceRecorder.startRecording()
        }
    }

    val sendVideoUriToChat: (Uri, String) -> Unit = { uri, caption ->
        scope.launch {
            val (copied, durationSec) = withContext(Dispatchers.IO) {
                val media = MediaUtils.copyMediaToAppCache(context, uri, "video")
                val dur = MediaUtils.extractVideoDurationSec(context, uri)
                if (media != null) {
                    val filePath = media.first.toUri().path
                    val smallDataUrl = filePath?.let { path ->
                        MediaUtils.encodeVideoFileToDataUrlIfSmall(File(path))
                    }
                    ((smallDataUrl ?: media.first) to media.second) to dur
                } else {
                    null to 0L
                }
            }
            if (copied == null) {
                Toast.makeText(context, "Video yüklenemedi.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val targetRoom = currentRoomState ?: return@launch
            val sender = currentProfileState ?: return@launch
            chatViewModel.sendMediaOrFileMessage(
                chatRoom = targetRoom,
                sender = sender,
                type = MessageType.VIDEO,
                caption = caption,
                mediaUrl = copied.first,
                mediaName = copied.second,
                durationSec = durationSec.takeIf { it > 0L }
            )
        }
    }

    val sendImageUriToChat: (Uri, String) -> Unit = { uri, caption ->
        scope.launch {
            val dataUrl = withContext(Dispatchers.IO) {
                MediaUtils.compressImageUriToDataUrl(
                    context = context,
                    uri = uri,
                    maxDimension = 1280,
                    quality = 82,
                    maxBytes = 600_000
                )
            }
            if (dataUrl == null) {
                Toast.makeText(context, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val targetRoom = currentRoomState ?: return@launch
            val sender = currentProfileState ?: return@launch
            chatViewModel.sendMediaOrFileMessage(
                chatRoom = targetRoom,
                sender = sender,
                type = MessageType.IMAGE,
                caption = caption,
                mediaUrl = dataUrl,
                mediaName = "Fotoğraf"
            )
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showInAppCamera = true
        } else {
            Toast.makeText(context, "Kamera izni gerekli.", Toast.LENGTH_SHORT).show()
        }
    }

    val openCameraWithPermission: () -> Unit = {
        showEmojiPanel = false
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            showInAppCamera = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var pendingBatchGalleryDownload by remember { mutableStateOf<List<Triple<String, Boolean, String>>>(emptyList()) }

    val executeBatchGalleryDownload: (List<Triple<String, Boolean, String>>) -> Unit = { items ->
        if (!isDownloadingMedia && items.isNotEmpty()) {
            isDownloadingMedia = true
            scope.launch {
                var savedCount = 0
                var lastError: String? = null
                withContext(Dispatchers.IO) {
                    items.forEach { (url, isVideo, fileName) ->
                        val res = MediaUtils.saveChatMediaToGallery(
                            context = context,
                            mediaUrl = url,
                            isVideo = isVideo,
                            suggestedName = fileName
                        )
                        if (res.isSuccess) {
                            savedCount++
                        } else {
                            lastError = res.exceptionOrNull()?.message
                        }
                    }
                }
                isDownloadingMedia = false
                val feedback = when {
                    items.size == 1 && savedCount == 1 ->
                        if (items.first().second) "Video galeriye kaydedildi" else "Fotoğraf galeriye kaydedildi"
                    savedCount == items.size -> "$savedCount medya galeriye kaydedildi"
                    savedCount > 0 -> "$savedCount / ${items.size} medya galeriye kaydedildi"
                    else -> lastError ?: "Medya galeriye kaydedilemedi."
                }
                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingSingle = pendingGalleryDownload
        val pendingBatch = pendingBatchGalleryDownload
        pendingGalleryDownload = null
        pendingBatchGalleryDownload = emptyList()
        if (granted) {
            when {
                pendingBatch.isNotEmpty() -> executeBatchGalleryDownload(pendingBatch)
                pendingSingle != null -> executeBatchGalleryDownload(listOf(pendingSingle))
            }
        } else {
            Toast.makeText(
                context,
                "Galeriye kaydetmek için depolama izni gerekli.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val triggerGalleryDownload: (String, Boolean, String) -> Unit = { url, isVideo, fileName ->
        val item = Triple(url, isVideo, fileName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            executeBatchGalleryDownload(listOf(item))
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                executeBatchGalleryDownload(listOf(item))
            } else {
                pendingGalleryDownload = item
                galleryPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    val triggerBatchGalleryDownload: (List<Triple<String, Boolean, String>>) -> Unit = { items ->
        if (items.isNotEmpty()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                executeBatchGalleryDownload(items)
            } else {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    executeBatchGalleryDownload(items)
                } else {
                    pendingBatchGalleryDownload = items
                    galleryPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }
    }

    // Mark read whenever messages update
    LaunchedEffect(room, messagesState, isLeftGroupMember) {
        if (isLeftGroupMember) return@LaunchedEffect
        val currentRoom = room ?: return@LaunchedEffect
        val msgs = (messagesState as? UiState.Success)?.data ?: return@LaunchedEffect
        chatViewModel.markRead(currentRoom, msgs, settings.readReceiptsEnabled)
    }

    LaunchedEffect(groupedMessages.size, chatPendingUploads.size, allMessages.lastOrNull()?.id) {
        val totalFeedItems = groupedMessages.size + chatPendingUploads.size
        if (totalFeedItems > 0 &&
            messageSearchQuery.isBlank() &&
            selectedSearchDateMillis == null &&
            highlightedMessageId == null
        ) {
            listState.animateScrollToItem(totalFeedItems - 1)
        }
    }

    val otherUsername = if (isDirectChat) {
        otherProfile?.username ?: (room.memberSummaries[otherUid]?.get("username") as? String)
    } else null
    val headerTitle = room?.let { resolveChatTitle(it, uid, directoryProfiles, strings.selfChatDefaultTitle) } ?: strings.tabChat
    val othersTyping = !isLeftGroupMember && room?.typingUids?.any { it != uid } == true
    val partnerStatusGroup = if (isDirectChat && otherUid != null) partnerStatusGroups[otherUid] else null
    val partnerHasUnseenStatus = partnerStatusGroup?.hasUnseen == true ||
        (partnerStatusGroup == null && isDirectChat && otherUid != null && otherUid in activeStatusAuthorUids)
    val partnerHasSeenStatus = partnerStatusGroup != null && !partnerStatusGroup.hasUnseen
    val headerSubtitle = when {
        isKickedFromGroup -> "Bu gruptan çıkarıldınız"
        isLeftGroupMember -> "Gruptan ayrıldınız • Salt okunur"
        isOtherBlockedByMe && isDirectChat -> "Engellediğiniz kişi"
        othersTyping -> strings.typing
        isSelfChat -> strings.selfChatSubtitle
        room?.chatType == ChatType.GROUP.name -> "${room.memberUids.size} üye • Bilgi için dokunun"
        otherProfile != null -> {
            if (MentionAndPresenceUtils.isProfileActiveNow(otherProfile)) strings.online
            else DateFormatUtils.formatLastSeen(otherProfile.lastSeen)
        }
        else -> ""
    }
    val isOtherOnline = isDirectChat && !isOtherBlockedByMe && MentionAndPresenceUtils.isProfileActiveNow(otherProfile) && !othersTyping

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            if (isSelectionMode) {
                val selectedMessages = allMessages.filter { it.id in selectedMessageIds }
                val allSelectedStarred = selectedMessages.isNotEmpty() && selectedMessages.all { uid in it.starredByUids }
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { selectedMessageIds = emptySet() },
                            modifier = Modifier.testTag("selection_clear_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                    },
                    title = {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                PrimaryBlue.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = "${selectedMessageIds.size} ${strings.selectedCount}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue,
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                PrimaryBlue.copy(alpha = 0.14f),
                                                Turquoise.copy(alpha = 0.12f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    },
                    actions = {
                        val batchCopyText = buildMultiMessageCopyText(selectedMessages)
                        if (batchCopyText.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val copiedLabel = if (selectedMessages.size > 1) {
                                        "${selectedMessages.size} mesaj kopyalandı"
                                    } else {
                                        "Mesaj kopyalandı"
                                    }
                                    copyTextToClipboard(context, batchCopyText, copiedLabel)
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Kopyala"
                                )
                            }
                        }
                        val downloadableSelected = selectedMessages.filter {
                            !it.deletedForEveryone &&
                                it.mediaUrl.isNotBlank() &&
                                (it.messageType == MessageType.IMAGE.name ||
                                    it.messageType == MessageType.VIDEO.name ||
                                    it.messageType == MessageType.GIF.name)
                        }
                        if (downloadableSelected.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    triggerBatchGalleryDownload(
                                        downloadableSelected.map { item ->
                                            Triple(
                                                item.mediaUrl,
                                                item.messageType == MessageType.VIDEO.name,
                                                item.mediaName
                                            )
                                        }
                                    )
                                    selectedMessageIds = emptySet()
                                },
                                enabled = !isDownloadingMedia,
                                modifier = Modifier.testTag("selection_download_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Galeriye indir",
                                    tint = PrimaryBlue
                                )
                            }
                        }
                        val forwardableSelected = selectedMessages.filter { !it.deletedForEveryone }
                        if (forwardableSelected.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    forwardMessageTargets = forwardableSelected
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_forward_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                    contentDescription = strings.forward,
                                    tint = PrimaryBlue
                                )
                            }
                        }
                        if (selectedMessages.size == 1 && !selectedMessages.first().deletedForEveryone && canSendMessages) {
                            IconButton(
                                onClick = {
                                    replyTarget = selectedMessages.first()
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_reply_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = strings.reply)
                            }
                        }
                        IconButton(
                            onClick = {
                                chatViewModel.setMessagesStarred(
                                    chatId = chatId,
                                    messageIds = selectedMessageIds.toList(),
                                    starred = !allSelectedStarred
                                )
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("selection_star_button")
                        ) {
                            Icon(
                                imageVector = if (allSelectedStarred) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                                contentDescription = if (allSelectedStarred) strings.unstarMessage else strings.starMessage,
                                tint = PrimaryBlue
                            )
                        }
                        IconButton(
                            onClick = { showBatchDeleteDialog = true },
                            modifier = Modifier.testTag("selection_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = strings.deleteSelected,
                                tint = ErrorRed
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            } else {
                Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .border(
                                        0.8.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.back,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                UserAvatar(
                                    photoUrl = when {
                                        isSelfChat -> room.groupPhotoUrl.ifBlank { myProfile?.photoUrl }
                                        room?.chatType == ChatType.GROUP.name -> room.groupPhotoUrl
                                        else -> otherProfile?.photoUrl
                                    },
                                    displayName = headerTitle,
                                    size = 40.dp,
                                    isOnline = false,
                                    hasUnseenStory = partnerHasUnseenStatus,
                                    hasSeenStory = partnerHasSeenStatus,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .then(
                                            if (isGroupChat) {
                                                Modifier.border(
                                                    1.6.dp,
                                                    Brush.linearGradient(listOf(PrimaryBlue, Turquoise)),
                                                    CircleShape
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            when {
                                                isDirectChat && otherUid != null && partnerStatusGroup != null ->
                                                    onOpenPartnerStatus(otherUid)
                                                room?.chatType == ChatType.GROUP.name -> showGroupMembersSheet = true
                                                isSelfChat -> showEditSelfChatSheet = true
                                                otherUid != null -> onOpenUserProfile(otherUid)
                                            }
                                        }
                                        .testTag("chat_header_avatar_status_button")
                                )
                                if (isGroupChat) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(1.2.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        when {
                                            room?.chatType == ChatType.GROUP.name -> showGroupMembersSheet = true
                                            isSelfChat || otherUid != null -> {
                                                detailsMediaInitialTab = 0
                                                showDetailsAndMediaDialog = true
                                            }
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("chat_header_info_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = headerTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VerifiedAccountBadge(
                                        username = otherUsername,
                                        iconSize = 17.dp
                                    )
                                }
                                if (headerSubtitle.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isOtherOnline) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(Turquoise)
                                            )
                                        }
                                        Text(
                                            text = headerSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (othersTyping || isOtherOnline) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (othersTyping || isOtherOnline) Turquoise else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        if (!isSelfChat && otherProfile != null) {
                            if (onStartVoiceCall != null) {
                                TonalActionIconButton(
                                    icon = Icons.Rounded.Call,
                                    contentDescription = "Sesli Arama",
                                    tint = PrimaryBlue,
                                    containerColor = PrimaryBlue.copy(alpha = 0.12f),
                                    onClick = { onStartVoiceCall(otherProfile) },
                                    modifier = Modifier.testTag("chat_voice_call_button")
                                )
                            }
                            if (onStartVideoCall != null) {
                                TonalActionIconButton(
                                    icon = Icons.Rounded.Videocam,
                                    contentDescription = "Görüntülü Arama",
                                    tint = Turquoise,
                                    containerColor = Turquoise.copy(alpha = 0.12f),
                                    onClick = { onStartVideoCall(otherProfile) },
                                    modifier = Modifier.testTag("chat_video_call_button")
                                )
                            }
                        } else if (isGroupChat && !isLeftGroupMember && onStartGroupCall != null) {
                            val canStartGroupCall = !room.onlyAdminsCanCall || isGroupAdmin
                            TonalActionIconButton(
                                icon = Icons.Rounded.Call,
                                contentDescription = "Grup Sesli Arama",
                                tint = if (canStartGroupCall) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                containerColor = if (canStartGroupCall) PrimaryBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                onClick = {
                                    if (canStartGroupCall) {
                                        onStartGroupCall(room, CallMediaType.AUDIO)
                                    } else {
                                        Toast.makeText(context, "Bu grupta yalnızca yöneticiler arama başlatabilir.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("group_voice_call_button")
                            )
                            TonalActionIconButton(
                                icon = Icons.Rounded.Videocam,
                                contentDescription = "Grup Görüntülü Arama",
                                tint = if (canStartGroupCall) Turquoise else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                containerColor = if (canStartGroupCall) Turquoise.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                onClick = {
                                    if (canStartGroupCall) {
                                        onStartGroupCall(room, CallMediaType.VIDEO)
                                    } else {
                                        Toast.makeText(context, "Bu grupta yalnızca yöneticiler arama başlatabilir.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("group_video_call_button")
                            )
                        }
                        TonalActionIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Mesajlarda Ara",
                            onClick = { showSearchBar = !showSearchBar }
                        )
                        Box {
                            TonalActionIconButton(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = if (isGroupChat) "Grup Bilgileri" else "Seçenekler",
                                onClick = {
                                    if (isGroupChat) {
                                        showGroupMembersSheet = true
                                    } else {
                                        showTopMenu = true
                                    }
                                }
                            )
                            DropdownMenu(expanded = !isGroupChat && showTopMenu, onDismissRequest = { showTopMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("${strings.starredMessages} (${starredMessages.size})") },
                                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, tint = PrimaryBlue) },
                                    onClick = { showTopMenu = false; showStarredSheet = true }
                                )
                                val selectableMessages = chatFeedMessages.filter { it.messageType != MessageType.SYSTEM.name }
                                if (selectableMessages.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(strings.selectMessages) },
                                        leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                        onClick = {
                                            showTopMenu = false
                                            selectableMessages.lastOrNull()?.let { selectedMessageIds = setOf(it.id) }
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Medya, Video ve Dosyalar ($totalSharedMediaCount)") },
                                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = PrimaryBlue) },
                                    onClick = {
                                        showTopMenu = false
                                        detailsMediaInitialTab = 0
                                        showDetailsAndMediaDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Arka Plan Rengi / Fotoğrafı") },
                                    leadingIcon = { Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = PrimaryBlue) },
                                    onClick = { showTopMenu = false; showBackgroundSheet = true }
                                )
                                if (isSelfChat) {
                                    DropdownMenuItem(
                                        text = { Text(strings.editSelfChat) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = { showTopMenu = false; showEditSelfChatSheet = true }
                                    )
                                } else if (isGroupChat) {
                                    DropdownMenuItem(
                                        text = { Text("Grup Bilgisi ve Üyeler") },
                                        leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null, tint = PrimaryBlue) },
                                        onClick = { showTopMenu = false; showGroupMembersSheet = true }
                                    )
                                    if (isLeftGroupMember) {
                                        DropdownMenuItem(
                                            text = { Text("Sohbeti Listeden Kaldır", color = ErrorRed) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = ErrorRed
                                                )
                                            },
                                            onClick = {
                                                showTopMenu = false
                                                chatViewModel.removeLeftGroupFromList(room) { onBack() }
                                            }
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text("Gruptan Ayrıl", color = ErrorRed) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.ExitToApp,
                                                    contentDescription = null,
                                                    tint = ErrorRed
                                                )
                                            },
                                            onClick = {
                                                showTopMenu = false
                                                showLeaveGroupConfirm = true
                                            }
                                        )
                                    }
                                } else if (isDirectChat && otherProfile != null) {
                                    DropdownMenuItem(
                                        text = { Text("Sohbet Ayrıntıları") },
                                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = PrimaryBlue) },
                                        onClick = {
                                            showTopMenu = false
                                            detailsMediaInitialTab = 0
                                            showDetailsAndMediaDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Profili Görüntüle") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = PrimaryBlue) },
                                        onClick = { showTopMenu = false; onOpenUserProfile(otherProfile.uid) }
                                    )
                                    if (isOtherBlockedByMe && onUnblockUser != null) {
                                        DropdownMenuItem(
                                            text = { Text("Engeli Kaldır", color = PrimaryBlue) },
                                            leadingIcon = { Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = PrimaryBlue) },
                                            onClick = { showTopMenu = false; onUnblockUser(otherProfile) }
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text("Kullanıcıyı Engelle") },
                                            leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                            onClick = { showTopMenu = false; onBlockUser(otherProfile) }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Kullanıcıyı Raporla") },
                                        leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                        onClick = {
                                            showTopMenu = false
                                            reportTargetDetails = ""
                                            reportTargetId = otherProfile.uid to "USER"
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                    )
                )
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            ChatBackgroundLayer(
                config = activeBgConfig,
                presetWallpaper = settings.chatWallpaper,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            if (isOtherBlockedByMe && isDirectChat) {
                Surface(
                    color = ErrorRed.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, ErrorRed.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_blocked_person_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = "Engellediğiniz kişi",
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Engellediğiniz kişi",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        if (otherProfile != null && onUnblockUser != null) {
                            TextButton(
                                onClick = { onUnblockUser(otherProfile) },
                                modifier = Modifier.testTag("chat_unblock_person_button")
                            ) {
                                Text(
                                    text = "Engeli Kaldır",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
            }
            if (!isKickedFromGroup) {
                AnimatedVisibility(visible = showSearchBar) {
                val filteredCount = if (messagesState is UiState.Success) {
                    ChatMessageSearchHelper.filterMessages(
                        messages = (messagesState as UiState.Success<List<ChatMessage>>).data,
                        query = messageSearchQuery,
                        selectedUtcDateMillis = selectedSearchDateMillis
                    ).size
                } else 0
                val todayMillis = remember { ChatMessageSearchHelper.localTodayUtcPickerMillis() }
                val yesterdayMillis = remember { ChatMessageSearchHelper.localYesterdayUtcPickerMillis() }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = messageSearchQuery,
                            onValueChange = { messageSearchQuery = it },
                            placeholder = { Text("Mesaj veya tarih ara (örn. 15.12.2026)...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = PrimaryBlue)
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { showSearchDatePicker = true },
                                        modifier = Modifier.testTag("chat_search_date_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = "Tarihe göre ara",
                                            tint = if (selectedSearchDateMillis != null) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            messageSearchQuery = ""
                                            selectedSearchDateMillis = null
                                            showSearchBar = false
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_search_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedSearchDateMillis != null,
                                onClick = { showSearchDatePicker = true },
                                label = {
                                    Text(
                                        selectedSearchDateMillis?.let {
                                            ChatMessageSearchHelper.formatPickerDateLabel(it)
                                        } ?: "Tarih Seç"
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = if (selectedSearchDateMillis != null) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Tarihi temizle",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { selectedSearchDateMillis = null }
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                                    selectedLabelColor = PrimaryBlue
                                )
                            )
                            FilterChip(
                                selected = selectedSearchDateMillis == todayMillis,
                                onClick = {
                                    selectedSearchDateMillis = if (selectedSearchDateMillis == todayMillis) null else todayMillis
                                },
                                label = { Text("Bugün") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                                    selectedLabelColor = PrimaryBlue
                                )
                            )
                            FilterChip(
                                selected = selectedSearchDateMillis == yesterdayMillis,
                                onClick = {
                                    selectedSearchDateMillis = if (selectedSearchDateMillis == yesterdayMillis) null else yesterdayMillis
                                },
                                label = { Text("Dün") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                                    selectedLabelColor = PrimaryBlue
                                )
                            )
                            if (messageSearchQuery.isNotBlank() || selectedSearchDateMillis != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PrimaryBlue.copy(alpha = 0.10f)
                                ) {
                                    Text(
                                        text = "$filteredCount mesaj",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            if (isGroupChat && activeGroupCall != null && onJoinGroupCall != null && !isLeftGroupMember && !isKickedFromGroup) {
                val isGroupVideo = activeGroupCall.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                val callGradient = if (isGroupVideo) {
                    listOf(Color(0xFF0284C7), PrimaryBlue)
                } else {
                    listOf(Color(0xFF0F766E), Turquoise)
                }
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("group_active_call_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(callGradient))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isGroupVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGroupVideo) "Devam eden görüntülü grup araması" else "Devam eden sesli grup araması",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeGroupCall.joinedUids.size} katılımcı şu an görüşmede",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                        Surface(
                            onClick = { onJoinGroupCall(activeGroupCall) },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("group_active_call_join_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = if (isGroupVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = callGradient.first(),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Katıl",
                                    color = callGradient.first(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (isDirectChat && (isPrivateDirectNotice || isDirectMessagingBlocked)) {
                val noticeTint = if (isDirectMessagingBlocked) ErrorRed else PrimaryBlue
                Surface(
                    color = noticeTint.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, noticeTint.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(noticeTint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDirectMessagingBlocked && !isPrivateDirectNotice) {
                                    Icons.Rounded.Block
                                } else {
                                    Icons.Rounded.Lock
                                },
                                contentDescription = null,
                                tint = noticeTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (isPrivateDirectNotice) {
                                Text(
                                    text = strings.privateAccountBanner,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = noticeTint
                                )
                            }
                            if (isDirectMessagingBlocked) {
                                Text(
                                    text = strings.messagingDisabledWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
            }

            if (activeMyLiveLocations.isNotEmpty()) {
                Surface(
                    color = Turquoise.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.30f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Turquoise.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShareLocation,
                                    contentDescription = null,
                                    tint = Turquoise,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(9.dp))
                            Text(
                                text = strings.liveLocationActive,
                                style = MaterialTheme.typography.labelLarge,
                                color = Turquoise,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = {
                                activeMyLiveLocations.forEach { liveMsg ->
                                    chatViewModel.stopLiveLocation(chatId, liveMsg.id)
                                }
                            }
                        ) {
                            Text(
                                text = strings.stopSharing,
                                color = ErrorRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!isKickedFromGroup && pinnedMessages.isNotEmpty() && room != null) {
                PinnedMessagesBanner(
                    pinnedMessages = pinnedMessages,
                    activeIndex = activePinnedIndex,
                    canPin = canPinMessages,
                    onBannerClick = { targetMsg ->
                        val hadFilter = messageSearchQuery.isNotBlank() || selectedSearchDateMillis != null
                        if (hadFilter) {
                            messageSearchQuery = ""
                            selectedSearchDateMillis = null
                            showSearchBar = false
                        }
                        val targetGrouped = if (hadFilter) allGroupedMessages else groupedMessages
                        val targetIdx = targetGrouped.indexOfFirst { entry ->
                            when (entry) {
                                is MediaAlbumMeta.GroupedMediaItem.Single -> entry.item.id == targetMsg.id
                                is MediaAlbumMeta.GroupedMediaItem.Album -> entry.items.any { it.id == targetMsg.id }
                            }
                        }
                        if (targetIdx >= 0) {
                            highlightedMessageId = targetMsg.id
                            scope.launch {
                                listState.animateScrollToItem(targetIdx)
                            }
                        }
                        if (pinnedMessages.size > 1) {
                            activePinnedIndex = (activePinnedIndex + 1) % pinnedMessages.size
                        }
                    },
                    onUnpinClick = { targetMsg ->
                        chatViewModel.togglePinMessage(room, targetMsg, allMessages)
                    }
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                if (isKickedFromGroup) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_kicked_from_group_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Bu gruptan çıkarıldınız",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ErrorRed,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Artık bu grubun mesajlarını görüntüleyemez veya gruba mesaj gönderemezsiniz.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("chat_kicked_back_button")
                                ) {
                                    Text("Sohbetlere Dön")
                                }
                            }
                        }
                    }
                } else when (val state = messagesState) {
                    is UiState.Loading -> SkeletonListPlaceholder(count = 5)
                    is UiState.Error -> {
                        EmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = "Mesajlar yüklenemedi",
                            subtitle = state.message
                        )
                    }
                    is UiState.Success -> {
                        val hasSearchFilter = messageSearchQuery.isNotBlank() || selectedSearchDateMillis != null
                        if (groupedMessages.isEmpty() && chatPendingUploads.isEmpty()) {
                            EmptyStateView(
                                icon = if (hasSearchFilter) Icons.Rounded.Search else Icons.AutoMirrored.Rounded.Send,
                                title = if (hasSearchFilter) "Sonuç bulunamadı" else "Henüz mesaj yok",
                                subtitle = if (hasSearchFilter) {
                                    "Arama veya seçilen tarihle eşleşen mesaj bulunamadı."
                                } else {
                                    "İlk mesajı göndererek sohbeti başlatın."
                                },
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .lazyListScrollbar(listState),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(groupedMessages, key = { _, entry -> entry.stableKey }) { idx, entry ->
                                    val msg = when (entry) {
                                        is MediaAlbumMeta.GroupedMediaItem.Single -> entry.item
                                        is MediaAlbumMeta.GroupedMediaItem.Album -> entry.items.first()
                                    }
                                    val albumMessages = when (entry) {
                                        is MediaAlbumMeta.GroupedMediaItem.Single -> listOf(entry.item)
                                        is MediaAlbumMeta.GroupedMediaItem.Album -> entry.items
                                    }
                                    val albumCaption = when (entry) {
                                        is MediaAlbumMeta.GroupedMediaItem.Single -> entry.item.text
                                        is MediaAlbumMeta.GroupedMediaItem.Album -> entry.caption
                                    }
                                    val albumIdSet = remember(albumMessages) {
                                        albumMessages.map { it.id }.toSet()
                                    }
                                    val prevPrimaryMsg = if (idx > 0) {
                                        when (val prevEntry = groupedMessages[idx - 1]) {
                                            is MediaAlbumMeta.GroupedMediaItem.Single -> prevEntry.item
                                            is MediaAlbumMeta.GroupedMediaItem.Album -> prevEntry.items.first()
                                        }
                                    } else null
                                    val prevDate = if (prevPrimaryMsg != null) DateFormatUtils.formatDateSeparator(prevPrimaryMsg.createdAt) else null
                                    val currDate = DateFormatUtils.formatDateSeparator(msg.createdAt)
                                    if (prevDate != currDate) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                                shadowElevation = 2.dp,
                                                border = BorderStroke(
                                                    width = 0.8.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                                )
                                            ) {
                                                Text(
                                                    text = currDate,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.3.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (msg.messageType == MessageType.SYSTEM.name) {
                                        GroupSystemEventPill(message = msg)
                                        return@itemsIndexed
                                    }

                                    val isMine = msg.senderId == uid
                                    val senderProfile = if (isMine) {
                                        myProfile
                                    } else {
                                        directoryProfiles.firstOrNull { it.uid == msg.senderId }
                                    }
                                    val summary = room?.memberSummaries?.get(msg.senderId)
                                    val senderPhotoUrl = senderProfile?.photoUrl?.takeIf { it.isNotBlank() }
                                        ?: (summary?.get("photoUrl") as? String)
                                    val senderDisplayName = senderProfile?.displayName?.takeIf { it.isNotBlank() }
                                        ?: msg.senderName.ifBlank { (summary?.get("displayName") as? String) ?: "Kullanıcı" }
                                    val senderUsername = senderProfile?.username
                                        ?: (summary?.get("username") as? String)
                                    val senderOnline = !isMine && isDirectChat && (senderProfile?.onlineNow == true)

                                    val isSelected = albumMessages.any { it.id in selectedMessageIds }
                                    val isStarred = albumMessages.any { uid in it.starredByUids }
                                    val isHighlighted = albumMessages.any { highlightedMessageId == it.id }
                                    val rowBgColor by animateColorAsState(
                                        targetValue = when {
                                            isSelected -> PrimaryBlue.copy(alpha = 0.14f)
                                            isHighlighted -> PrimaryBlue.copy(alpha = 0.22f)
                                            else -> Color.Transparent
                                        },
                                        label = "msg_row_bg"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(rowBgColor)
                                            .then(
                                                if (isSelectionMode) {
                                                    Modifier.clickable {
                                                        selectedMessageIds = if (isSelected) {
                                                            selectedMessageIds - albumIdSet
                                                        } else {
                                                            selectedMessageIds + albumIdSet
                                                        }
                                                    }
                                                } else Modifier
                                            )
                                            .padding(horizontal = if (isSelectionMode) 4.dp else 0.dp, vertical = 2.dp)
                                    ) {
                                        SwipeToReplyMessageContainer(
                                            enabled = !isSelectionMode && !msg.deletedForEveryone && canSendMessages,
                                            onSwipeReply = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                replyTarget = msg
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (isSelectionMode) {
                                                    Icon(
                                                        imageVector = if (isSelected) {
                                                            Icons.Rounded.CheckCircle
                                                        } else {
                                                            Icons.Rounded.RadioButtonUnchecked
                                                        },
                                                        contentDescription = null,
                                                        tint = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier
                                                            .padding(end = 6.dp)
                                                            .size(22.dp)
                                                    )
                                                }
                                                Box(modifier = Modifier.weight(1f)) {
                                                    MessageBubble(
                                                        message = msg,
                                                        albumMessages = albumMessages,
                                                        albumCaption = albumCaption,
                                                        currentUid = uid,
                                                        isMine = isMine,
                                                        isGroup = room?.chatType == ChatType.GROUP.name,
                                                        senderPhotoUrl = senderPhotoUrl,
                                                        senderDisplayName = senderDisplayName,
                                                        senderUsername = senderUsername,
                                                        senderOnline = senderOnline,
                                                        isStarred = isStarred,
                                                        isPlayingAudio = voicePlaybackState.activeKey == msg.id && voicePlaybackState.isPlaying,
                                                        isAudioActive = voicePlaybackState.activeKey == msg.id,
                                                        audioPositionMs = if (voicePlaybackState.activeKey == msg.id) {
                                                            voicePlaybackState.positionMs
                                                        } else {
                                                            pendingVoiceSeekMap[msg.id] ?: 0L
                                                        },
                                                        audioTotalDurationMs = if (voicePlaybackState.activeKey == msg.id && voicePlaybackState.durationMs > 0L) {
                                                            voicePlaybackState.durationMs
                                                        } else {
                                                            (msg.mediaDurationSec * 1000L).coerceAtLeast(1000L)
                                                        },
                                                        audioSpeed = voicePlaybackState.speed,
                                                        onSenderAvatarClick = {
                                                            if (!isMine && msg.senderId.isNotBlank()) {
                                                                onOpenUserProfile(msg.senderId)
                                                            }
                                                        },
                                                        onPlayToggle = {
                                                            pendingVoiceSeekMap.remove(msg.id)
                                                            voicePlayer.togglePlay(
                                                                key = msg.id,
                                                                mediaUrl = msg.mediaUrl,
                                                                fallbackDurationMs = (msg.mediaDurationSec * 1000L).coerceAtLeast(1000L),
                                                                onCompletion = {
                                                                    pendingVoiceSeekMap.remove(msg.id)
                                                                },
                                                                onError = {
                                                                    Toast.makeText(context, "Sesli mesaj oynatılamadı.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            )
                                                        },
                                                        onAudioSeekMs = { targetMs ->
                                                            if (voicePlaybackState.activeKey == msg.id) {
                                                                voicePlayer.seekTo(msg.id, targetMs, (msg.mediaDurationSec * 1000L).coerceAtLeast(1000L))
                                                            } else {
                                                                pendingVoiceSeekMap[msg.id] = targetMs
                                                                voicePlayer.seekTo(msg.id, targetMs, (msg.mediaDurationSec * 1000L).coerceAtLeast(1000L))
                                                            }
                                                        },
                                                        onAudioCycleSpeed = {
                                                            voicePlayer.cycleSpeed()
                                                        },
                                                        onVotePoll = { optIndex ->
                                                            if (!isLeftGroupMember) {
                                                                chatViewModel.votePoll(chatId, msg, optIndex)
                                                            }
                                                        },
                                                        onOpenImage = { url ->
                                                            if (isSelectionMode) {
                                                                selectedMessageIds = if (isSelected) {
                                                                    selectedMessageIds - albumIdSet
                                                                } else {
                                                                    selectedMessageIds + albumIdSet
                                                                }
                                                            } else {
                                                                previewImageState = Triple(url, msg.mediaName, msg)
                                                            }
                                                        },
                                                        onOpenAlbumPhoto = { photoIdx ->
                                                            if (isSelectionMode) {
                                                                selectedMessageIds = if (isSelected) {
                                                                    selectedMessageIds - albumIdSet
                                                                } else {
                                                                    selectedMessageIds + albumIdSet
                                                                }
                                                            } else {
                                                                val viewerKey = when (entry) {
                                                                    is MediaAlbumMeta.GroupedMediaItem.Album -> "album:${entry.albumId}"
                                                                    is MediaAlbumMeta.GroupedMediaItem.Single -> "single:${msg.id}"
                                                                }
                                                                viewerAlbumState = viewerKey to photoIdx
                                                            }
                                                        },
                                                        onOpenVideo = { url, title ->
                                                            if (isSelectionMode) {
                                                                selectedMessageIds = if (isSelected) {
                                                                    selectedMessageIds - albumIdSet
                                                                } else {
                                                                    selectedMessageIds + albumIdSet
                                                                }
                                                            } else {
                                                                previewVideoState = Triple(url, title, msg)
                                                            }
                                                        },
                                                        onOpenMedia = { url ->
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {
                                                            }
                                                        },
                                                        onOpenMap = { lat, lng, label ->
                                                            val geoUri = "geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})".toUri()
                                                            val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                                            try {
                                                                context.startActivity(mapIntent)
                                                            } catch (_: Exception) {
                                                                try {
                                                                    val webUri = "https://maps.google.com/?q=$lat,$lng".toUri()
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                                                                } catch (_: Exception) {
                                                                }
                                                            }
                                                        },
                                                        onStopLiveLocation = {
                                                            chatViewModel.stopLiveLocation(chatId, msg.id)
                                                        },
                                                        onReactionsClick = {
                                                            reactionsSheetMessageId = msg.id
                                                        },
                                                        onOpenSharedPostAuthor = { authorUid ->
                                                            if (authorUid.isNotBlank()) {
                                                                onOpenUserProfile(authorUid)
                                                            }
                                                        },
                                                        onOpenInviteLink = { link ->
                                                            onOpenGroupInviteLink(link)
                                                        },
                                                        onCallBack = if (!isSelfChat && otherProfile != null && (onStartVoiceCall != null || onStartVideoCall != null)) {
                                                            {
                                                                val isVideoMsg = msg.mediaUrl.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                                                                if (isVideoMsg && onStartVideoCall != null) {
                                                                    onStartVideoCall(otherProfile)
                                                                } else {
                                                                    onStartVoiceCall?.invoke(otherProfile)
                                                                }
                                                            }
                                                        } else if (isGroupChat && onStartGroupCall != null) {
                                                            {
                                                                val isVideoMsg = msg.mediaUrl.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                                                                if (!room.onlyAdminsCanCall || isGroupAdmin) {
                                                                    onStartGroupCall(room, if (isVideoMsg) CallMediaType.VIDEO else CallMediaType.AUDIO)
                                                                } else {
                                                                    Toast.makeText(context, "Bu grupta yalnızca yöneticiler arama başlatabilir.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            }
                                                        } else null,
                                                        onOpenFile = {
                                                            val url = msg.mediaUrl
                                                            val name = msg.mediaName.ifBlank { "dosya" }
                                                            if (url.isBlank()) {
                                                                Toast.makeText(context, "Dosya adresi bulunamadı.", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                scope.launch {
                                                                    isDownloadingMedia = true
                                                                    val result = withContext(Dispatchers.IO) {
                                                                        MediaUtils.downloadAndOpenChatFile(context, url, name)
                                                                    }
                                                                    isDownloadingMedia = false
                                                                    result.onFailure { err ->
                                                                        Toast.makeText(
                                                                            context,
                                                                            err.message?.takeIf { it.isNotBlank() } ?: "Dosya açılamadı.",
                                                                            Toast.LENGTH_LONG
                                                                        ).show()
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onTap = {
                                                            if (isSelectionMode) {
                                                                selectedMessageIds = if (isSelected) {
                                                                    selectedMessageIds - albumIdSet
                                                                } else {
                                                                    selectedMessageIds + albumIdSet
                                                                }
                                                            } else {
                                                                selectedMessageForMenu = msg
                                                            }
                                                        },
                                                        onLongPress = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            selectedMessageIds = if (isSelected) {
                                                                selectedMessageIds - albumIdSet
                                                            } else {
                                                                selectedMessageIds + albumIdSet
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                items(
                                    items = chatPendingUploads,
                                    key = { "pending_${it.albumId}" }
                                ) { upload ->
                                    PhotoAlbumUploadBubble(
                                        upload = upload,
                                        alignEnd = true,
                                        onRetryFailed = {
                                            val r = currentRoomState
                                            val me = currentProfileState
                                            if (r != null && me != null) {
                                                chatViewModel.retryFailedAlbumUpload(upload.albumId, r, me, context)
                                            }
                                        },
                                        onDismiss = {
                                            chatViewModel.dismissPendingAlbumUpload(upload.albumId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (canSendMessages) {
                // Reply or Edit bar
                AnimatedVisibility(visible = replyTarget != null || editingMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PrimaryBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (editingMessage != null) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (editingMessage != null) "Mesajı düzenle" else "${replyTarget?.senderName} yanıtlanıyor",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                    val replyPreviewText = editingMessage?.text ?: replyTarget?.let { target ->
                                        target.text.ifBlank {
                                            when (target.messageType) {
                                                MessageType.IMAGE.name -> "📷 ${strings.photo}"
                                                MessageType.VIDEO.name -> "🎥 ${strings.video}"
                                                MessageType.AUDIO.name -> "🎤 Sesli mesaj"
                                                MessageType.FILE.name -> "📎 ${target.mediaName.ifBlank { strings.file }}"
                                                MessageType.POLL.name -> "📊 ${target.pollQuestion}"
                                                MessageType.LOCATION.name -> "📍 ${target.locationTitle.ifBlank { strings.location }}"
                                                MessageType.GIF.name -> "🎞️ GIF"
                                                MessageType.STATUS_SHARE.name -> "📖 Paylaşılan durum"
                                                MessageType.STATUS_REPLY.name -> "💬 Durum yanıtı"
                                                MessageType.POST_SHARE.name -> "🖼️ Paylaşılan gönderi"
                                                MessageType.PROFILE_SHARE.name -> "👤 Paylaşılan profil"
                                                MessageType.CALL.name -> "📞 ${target.text.ifBlank { "Sesli arama" }}"
                                                else -> ""
                                            }
                                        }
                                    } ?: ""
                                    Text(
                                        text = replyPreviewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = {
                                    replyTarget = null
                                    editingMessage = null
                                    inputText = ""
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "İptal", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Pre-send multi-photo selection tray
                AnimatedVisibility(visible = selectedPhotoUris.isNotEmpty()) {
                    PhotoAlbumSelectionBar(
                        selectedUris = selectedPhotoUris,
                        onRemoveAt = { idx ->
                            if (idx in selectedPhotoUris.indices) {
                                selectedPhotoUris = selectedPhotoUris.toMutableList().apply { removeAt(idx) }
                            }
                        },
                        onAddMore = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenCamera = {
                            addCameraPhotoToAlbum = true
                            openCameraWithPermission()
                        },
                        onClearAll = { selectedPhotoUris = emptyList() }
                    )
                }

                // Input bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    ) {
                        val activeMentionQuery = remember(inputText) {
                            MentionAndPresenceUtils.findActiveMentionQuery(inputText)
                        }
                        val mentionCandidates = remember(activeMentionQuery, room, directoryProfiles, uid, isDirectChat, otherProfile) {
                            if (activeMentionQuery == null) {
                                emptyList()
                            } else {
                                val normalizedQuery = MentionAndPresenceUtils.normalizeUsername(activeMentionQuery.query)
                                val baseProfiles = if (room?.chatType == ChatType.GROUP.name) {
                                    room.memberUids
                                        .filter { it != uid }
                                        .mapNotNull { memberUid ->
                                            directoryProfiles.firstOrNull { it.uid == memberUid }
                                        }
                                } else if (isDirectChat && otherProfile != null && otherProfile.uid != uid) {
                                    listOf(otherProfile)
                                } else {
                                    emptyList()
                                }
                                baseProfiles
                                    .filter { it.username.isNotBlank() }
                                    .filter { profile ->
                                        normalizedQuery.isEmpty() ||
                                            MentionAndPresenceUtils.normalizeUsername(profile.username).contains(normalizedQuery) ||
                                            profile.displayName.lowercase(java.util.Locale.forLanguageTag("tr-TR")).contains(normalizedQuery)
                                    }
                                    .distinctBy { it.uid }
                                    .take(6)
                            }
                        }
                        val showEveryoneOption = remember(activeMentionQuery, room) {
                            if (activeMentionQuery == null || room?.chatType != ChatType.GROUP.name) {
                                false
                            } else {
                                val q = MentionAndPresenceUtils.normalizeUsername(activeMentionQuery.query)
                                q.isEmpty() || "herkes".startsWith(q) || "everyone".startsWith(q)
                            }
                        }
                        AnimatedVisibility(visible = activeMentionQuery != null && (showEveryoneOption || mentionCandidates.isNotEmpty())) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .testTag("mention_suggestions_panel")
                            ) {
                                if (showEveryoneOption && activeMentionQuery != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                inputText = MentionAndPresenceUtils.applyMentionSuggestion(
                                                    text = inputText,
                                                    query = activeMentionQuery,
                                                    insertHandle = "herkes"
                                                )
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("mention_suggestion_herkes"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = PrimaryBlue.copy(alpha = 0.14f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Campaign,
                                                    contentDescription = null,
                                                    tint = PrimaryBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "@herkes",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryBlue
                                            )
                                            Text(
                                                text = "Gruptaki herkese bildirim gönder",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (mentionCandidates.isNotEmpty()) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                                mentionCandidates.forEachIndexed { idx, candidate ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                activeMentionQuery?.let { query ->
                                                    inputText = MentionAndPresenceUtils.applyMentionSuggestion(
                                                        text = inputText,
                                                        query = query,
                                                        insertHandle = candidate.username
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                            .testTag("mention_suggestion_${candidate.username}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserAvatar(
                                            photoUrl = candidate.photoUrl,
                                            displayName = candidate.displayName.ifBlank { candidate.username },
                                            size = 32.dp,
                                            isOnline = MentionAndPresenceUtils.isProfileActiveNow(candidate)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = candidate.displayName.ifBlank { candidate.username },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "@${candidate.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                        )
                        val currentVoiceDraft = pendingVoiceDraft
                        if (isRecordingAudio) {
                            VoiceRecordingBar(
                                elapsedMs = recordingElapsedMs,
                                amplitudes = recordingAmplitudes,
                                onCancel = {
                                    isRecordingAudio = false
                                    voiceRecorder.cancelRecording()
                                    recordingAmplitudes.clear()
                                    recordingElapsedMs = 0L
                                },
                                onStopForPreview = {
                                    isRecordingAudio = false
                                    val draft = voiceRecorder.stopRecordingDetailed()
                                    recordingAmplitudes.clear()
                                    recordingElapsedMs = 0L
                                    if (draft != null) {
                                        voicePlayer.stop()
                                        pendingVoiceDraft = draft
                                        voiceTrimStartMs = 0L
                                        voiceTrimEndMs = draft.durationMs
                                        voiceDraftError = null
                                    } else {
                                        Toast.makeText(context, "Ses kaydı oluşturulamadı, tekrar deneyin.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        } else if (currentVoiceDraft != null) {
                            val draftKey = "voice_draft_${currentVoiceDraft.file.absolutePath}"
                            val isDraftActive = voicePlaybackState.activeKey == draftKey
                            val draftPlayPos = if (isDraftActive) {
                                voicePlaybackState.positionMs.coerceIn(voiceTrimStartMs, voiceTrimEndMs)
                            } else {
                                voiceTrimStartMs
                            }
                            VoicePreviewTrimCard(
                                draft = currentVoiceDraft,
                                trimStartMs = voiceTrimStartMs,
                                trimEndMs = voiceTrimEndMs,
                                isPlaying = isDraftActive && voicePlaybackState.isPlaying,
                                playPositionMs = draftPlayPos,
                                playbackSpeed = voicePlaybackState.speed,
                                isSending = isSendingVoiceDraft,
                                errorMessage = voiceDraftError,
                                onTrimChanged = { nextStart, nextEnd ->
                                    voiceTrimStartMs = nextStart
                                    voiceTrimEndMs = nextEnd
                                    voiceDraftError = null
                                    if (isDraftActive) {
                                        val clampedPos = voicePlaybackState.positionMs.coerceIn(nextStart, nextEnd)
                                        if (clampedPos != voicePlaybackState.positionMs) {
                                            voicePlayer.seekTo(draftKey, clampedPos, currentVoiceDraft.durationMs)
                                        }
                                    } else {
                                        voicePlayer.seekTo(draftKey, nextStart, currentVoiceDraft.durationMs)
                                    }
                                },
                                onSeek = { targetMs ->
                                    voicePlayer.seekTo(draftKey, targetMs, currentVoiceDraft.durationMs)
                                },
                                onPlayToggle = {
                                    voiceDraftError = null
                                    voicePlayer.togglePlay(
                                        key = draftKey,
                                        mediaUrl = currentVoiceDraft.file.toURI().toString(),
                                        fallbackDurationMs = currentVoiceDraft.durationMs,
                                        rangeStartMs = voiceTrimStartMs,
                                        rangeEndMs = voiceTrimEndMs,
                                        onCompletion = {},
                                        onError = {
                                            voiceDraftError = "Ses önizlemesi oynatılamadı."
                                        }
                                    )
                                },
                                onCycleSpeed = { voicePlayer.cycleSpeed() },
                                onResetTrim = {
                                    voiceTrimStartMs = 0L
                                    voiceTrimEndMs = currentVoiceDraft.durationMs
                                    voiceDraftError = null
                                    voicePlayer.seekTo(draftKey, 0L, currentVoiceDraft.durationMs)
                                },
                                onDiscard = {
                                    voicePlayer.stop()
                                    runCatching { currentVoiceDraft.file.delete() }
                                    pendingVoiceDraft = null
                                    voiceDraftError = null
                                },
                                onReRecord = {
                                    voicePlayer.stop()
                                    runCatching { currentVoiceDraft.file.delete() }
                                    pendingVoiceDraft = null
                                    voiceDraftError = null
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        recordingAmplitudes.clear()
                                        recordingElapsedMs = 0L
                                        isRecordingAudio = voiceRecorder.startRecording()
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                onSend = {
                                    val r = room ?: return@VoicePreviewTrimCard
                                    val me = myProfile ?: return@VoicePreviewTrimCard
                                    if (isSendingVoiceDraft) return@VoicePreviewTrimCard
                                    isSendingVoiceDraft = true
                                    voiceDraftError = null
                                    voicePlayer.stop()
                                    val startSnap = voiceTrimStartMs
                                    val endSnap = voiceTrimEndMs
                                    scope.launch {
                                        val sendPrep = withContext(Dispatchers.IO) {
                                            val trimmedFile = AudioTrimHelper.trimM4a(
                                                context = context,
                                                inputFile = currentVoiceDraft.file,
                                                startMs = startSnap,
                                                endMs = endSnap,
                                                totalDurationMs = currentVoiceDraft.durationMs
                                            ) ?: return@withContext null
                                            val encoded = MediaUtils.encodeAudioFileToDataUrl(trimmedFile)
                                            if (trimmedFile != currentVoiceDraft.file) {
                                                runCatching { trimmedFile.delete() }
                                            }
                                            encoded
                                        }
                                        isSendingVoiceDraft = false
                                        if (sendPrep == null) {
                                            voiceDraftError = "Ses dosyası 650 KB sınırını aşıyor veya kırpılamadı. Aralığı kısaltıp tekrar deneyin."
                                        } else {
                                            val outDurationSec = ((endSnap - startSnap) / 1000L).coerceAtLeast(1L)
                                            chatViewModel.sendMediaOrFileMessage(
                                                chatRoom = r,
                                                sender = me,
                                                type = MessageType.AUDIO,
                                                caption = "",
                                                mediaUrl = sendPrep,
                                                mediaName = "Sesli Mesaj",
                                                durationSec = outDurationSec
                                            )
                                            runCatching { currentVoiceDraft.file.delete() }
                                            pendingVoiceDraft = null
                                        }
                                    }
                                }
                            )
                        } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Tonal circular attach button with full 48.dp target
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        showEmojiPanel = false
                                        showAttachmentSheet = true
                                    }
                                    .testTag("chat_attach_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    PrimaryBlue.copy(alpha = 0.14f),
                                                    Turquoise.copy(alpha = 0.12f)
                                                )
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            PrimaryBlue.copy(alpha = 0.24f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Ek Ekle",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // Floating capsule composer with embedded emoji & camera actions
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                shadowElevation = 1.dp,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (inputText.isNotEmpty()) {
                                        PrimaryBlue.copy(alpha = 0.42f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val next = !showEmojiPanel
                                                showEmojiPanel = next
                                                if (next) keyboardController?.hide()
                                            }
                                            .testTag("chat_emoji_toggle_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (showEmojiPanel) Icons.Rounded.Keyboard else Icons.Rounded.EmojiEmotions,
                                            contentDescription = if (showEmojiPanel) "Klavye" else "Emoji Seçici",
                                            tint = if (showEmojiPanel) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (inputText.isEmpty()) {
                                            LiveEditableSpot(
                                                key = "writeMessage",
                                                colorRole = LiveColorRole.SURFACE_DARK,
                                                showBadge = false
                                            ) {
                                                Text(
                                                    text = when {
                                                        selectedPhotoUris.isNotEmpty() -> "Açıklama ekle..."
                                                        else -> strings.writeMessage
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        BasicTextField(
                                            value = inputText,
                                            onValueChange = {
                                                inputText = it
                                                if (editingMessage == null) {
                                                    ChatDraftStore.saveDraft(uid, room?.id ?: chatId, it)
                                                }
                                                if (room != null) {
                                                    chatViewModel.onTypingChanged(room.id, it.isNotBlank())
                                                }
                                            },
                                            maxLines = 5,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(PrimaryBlue),
                                            keyboardOptions = KeyboardOptions(
                                                imeAction = if (settings.enterToSend) ImeAction.Send else ImeAction.Default
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onSend = {
                                                    val r = room ?: return@KeyboardActions
                                                    val me = myProfile ?: return@KeyboardActions
                                                    val editing = editingMessage
                                                    when {
                                                        editing != null && inputText.isNotBlank() -> {
                                                            chatViewModel.editMessage(r.id, editing.id, inputText)
                                                            editingMessage = null
                                                            inputText = ""
                                                        }
                                                        selectedPhotoUris.isNotEmpty() -> {
                                                            chatViewModel.sendPhotoAlbum(
                                                                chatRoom = r,
                                                                sender = me,
                                                                uris = selectedPhotoUris,
                                                                caption = inputText,
                                                                context = context,
                                                                replyTo = replyTarget
                                                            )
                                                            selectedPhotoUris = emptyList()
                                                            inputText = ""
                                                            replyTarget = null
                                                            ChatDraftStore.clearDraft(uid, r.id)
                                                        }
                                                        inputText.isNotBlank() -> {
                                                            chatViewModel.sendTextMessage(r, me, inputText, replyTarget)
                                                            replyTarget = null
                                                            inputText = ""
                                                            ChatDraftStore.clearDraft(uid, r.id)
                                                        }
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onFocusChanged { focusState ->
                                                    if (focusState.isFocused) {
                                                        showEmojiPanel = false
                                                    }
                                                }
                                                .testTag("chat_message_input")
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = openCameraWithPermission)
                                            .testTag("chat_camera_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoCamera,
                                            contentDescription = "Kamera",
                                            tint = PrimaryBlue.copy(alpha = 0.88f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            if (inputText.isBlank() && selectedPhotoUris.isEmpty()) {
                                Surface(
                                    onClick = {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            voicePlayer.stop()
                                            recordingAmplitudes.clear()
                                            recordingElapsedMs = 0L
                                            voiceDraftError = null
                                            isRecordingAudio = voiceRecorder.startRecording()
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    shape = CircleShape,
                                    shadowElevation = 4.dp,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_voice_record_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(listOf(Turquoise, PrimaryBlue))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "Ses Kaydet",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = {
                                        val r = room ?: return@Surface
                                        val me = myProfile ?: return@Surface
                                        val editing = editingMessage
                                        when {
                                            editing != null -> {
                                                chatViewModel.editMessage(r.id, editing.id, inputText)
                                                editingMessage = null
                                                inputText = ""
                                            }
                                            selectedPhotoUris.isNotEmpty() -> {
                                                chatViewModel.sendPhotoAlbum(
                                                    chatRoom = r,
                                                    sender = me,
                                                    uris = selectedPhotoUris,
                                                    caption = inputText,
                                                    context = context,
                                                    replyTo = replyTarget
                                                )
                                                selectedPhotoUris = emptyList()
                                                inputText = ""
                                                replyTarget = null
                                                ChatDraftStore.clearDraft(uid, r.id)
                                            }
                                            else -> {
                                                chatViewModel.sendTextMessage(r, me, inputText, replyTarget)
                                                replyTarget = null
                                                inputText = ""
                                                ChatDraftStore.clearDraft(uid, r.id)
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    shadowElevation = 4.dp,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_send_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Gönder",
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                        }
                        }
                        AnimatedVisibility(visible = showEmojiPanel) {
                            ChatEmojiPanel(
                                onEmojiSelected = { emoji ->
                                    inputText += emoji
                                    room?.let { chatViewModel.onTypingChanged(it.id, true) }
                                },
                                onBackspace = {
                                    if (inputText.isNotEmpty()) {
                                        inputText = deleteLastGrapheme(inputText)
                                        room?.let { chatViewModel.onTypingChanged(it.id, inputText.isNotBlank()) }
                                    }
                                },
                                onClose = { showEmojiPanel = false }
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("chat_read_only_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isKickedFromGroup -> Icons.Rounded.Block
                                isLeftGroupMember -> Icons.AutoMirrored.Rounded.ExitToApp
                                isGroupMessagingBlocked -> Icons.Rounded.AdminPanelSettings
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (isLeftGroupMember && !isKickedFromGroup) MaterialTheme.colorScheme.onSurfaceVariant else ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = when {
                                isKickedFromGroup -> "Bu gruptan çıkarıldınız. Mesajlara erişemez ve mesaj gönderemezsiniz."
                                isLeftGroupMember -> "Bu gruptan ayrıldınız. Eski mesajları görebilirsiniz ancak mesaj gönderemez veya tepki koyamazsınız."
                                isGroupMessagingBlocked -> strings.onlyAdminsCanMessageNotice
                                else -> strings.messagingDisabledWarning
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isLeftGroupMember && !isKickedFromGroup) MaterialTheme.colorScheme.onSurfaceVariant else ErrorRed,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            }
        }
    }

    if (showAttachmentSheet) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            properties = nonDismissingModalSheetProperties()
        ) {
            ModalSheetImeBackHandler(onDismiss = { showAttachmentSheet = false })
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    PrimaryBlue.copy(alpha = if (isDark) 0.16f else 0.09f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.16f, 0f),
                                radius = size.width * 0.65f
                            ),
                            center = Offset(size.width * 0.16f, 0f),
                            radius = size.width * 0.65f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Turquoise.copy(alpha = if (isDark) 0.12f else 0.07f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.88f, size.height * 0.15f),
                                radius = size.width * 0.50f
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.15f),
                            radius = size.width * 0.50f
                        )
                    }
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(
                                    elevation = if (isDark) 0.dp else 6.dp,
                                    shape = RoundedCornerShape(15.dp),
                                    ambientColor = PrimaryBlue.copy(alpha = 0.35f),
                                    spotColor = PrimaryBlue.copy(alpha = 0.42f)
                                )
                                .clip(RoundedCornerShape(15.dp))
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.34f),
                                    RoundedCornerShape(15.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Paylaşım Seç",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Sohbete medya, dosya veya etkileşim ekleyin",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { showAttachmentSheet = false }) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(
                                    0.8.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.close,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentOption(
                            icon = Icons.Rounded.PhotoLibrary,
                            label = strings.photo,
                            subtitle = "Galeri",
                            accentStart = Color(0xFF2563EB),
                            accentEnd = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f)
                        ) {
                            showAttachmentSheet = false
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        AttachmentOption(
                            icon = Icons.Rounded.VideoLibrary,
                            label = strings.video,
                            subtitle = "Klip",
                            accentStart = Color(0xFF0891B2),
                            accentEnd = Color(0xFF22D3EE),
                            modifier = Modifier.weight(1f)
                        ) {
                            showAttachmentSheet = false
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                        AttachmentOption(
                            icon = Icons.Rounded.FolderOpen,
                            label = strings.file,
                            subtitle = "Belge",
                            accentStart = Color(0xFF059669),
                            accentEnd = Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        ) {
                            showAttachmentSheet = false
                            filePicker.launch(arrayOf("*/*"))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentOption(
                            icon = Icons.Rounded.GifBox,
                            label = "GIF",
                            subtitle = "Hareketli",
                            accentStart = Color(0xFFE11D48),
                            accentEnd = Color(0xFFFB7185),
                            modifier = Modifier.weight(1f)
                        ) {
                            showAttachmentSheet = false
                            showGifSheet = true
                        }
                        AttachmentOption(
                            icon = Icons.Rounded.LocationOn,
                            label = strings.location,
                            subtitle = "Harita",
                            accentStart = Color(0xFFEA580C),
                            accentEnd = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f)
                        ) {
                            showAttachmentSheet = false
                            showLocationSheet = true
                        }
                        AttachmentOption(
                            icon = Icons.Rounded.Poll,
                            label = strings.poll,
                            subtitle = "Oylama",
                            accentStart = Color(0xFF7C3AED),
                            accentEnd = Color(0xFFA78BFA),
                            modifier = Modifier.weight(1f)
                        ) {
                            showAttachmentSheet = false
                            showPollDialog = true
                        }
                    }
                }
            }
        }
    }

    if (showGifSheet && room != null && myProfile != null) {
        ChatGifSheet(
            onDismiss = { showGifSheet = false },
            onSendGif = { gifDataUrl, caption, fileName ->
                chatViewModel.sendMediaOrFileMessage(
                    chatRoom = room,
                    sender = myProfile,
                    type = MessageType.GIF,
                    caption = caption,
                    mediaUrl = gifDataUrl,
                    mediaName = fileName
                )
                replyTarget = null
                showGifSheet = false
            }
        )
    }

    if (showEditSelfChatSheet && isSelfChat) {
        EditSelfChatSheet(
            currentTitle = headerTitle,
            currentPhotoUrl = room.groupPhotoUrl.ifBlank { myProfile?.photoUrl.orEmpty() },
            myDefaultPhotoUrl = myProfile?.photoUrl.orEmpty(),
            onDismiss = { showEditSelfChatSheet = false },
            onSave = { newTitle, newPhotoUrl ->
                val me = myProfile ?: PublicProfile(
                    uid = uid,
                    username = "kullanici",
                    usernameLower = "kullanici",
                    displayName = "Kullanıcı",
                    onlineNow = true
                )
                chatViewModel.updateSelfChatProfile(
                    currentProfile = me,
                    title = newTitle,
                    photoUrl = newPhotoUrl,
                    defaultTitle = strings.selfChatDefaultTitle
                )
                showEditSelfChatSheet = false
            }
        )
    }

    if (showLocationSheet && room != null && myProfile != null) {
        LocationPickerSheet(
            onDismiss = { showLocationSheet = false },
            onShareLocation = { lat, lng, title, address, isLive, durationMins ->
                chatViewModel.sendLocationMessage(
                    context = context,
                    chatRoom = room,
                    sender = myProfile,
                    latitude = lat,
                    longitude = lng,
                    title = title,
                    address = address,
                    isLive = isLive,
                    durationMinutes = durationMins,
                    replyTo = replyTarget
                )
                replyTarget = null
            }
        )
    }

    if (showStarredSheet) {
        StarredMessagesSheet(
            starredMessages = starredMessages,
            resolveSenderPhoto = { senderUid ->
                if (senderUid == uid) myProfile?.photoUrl
                else directoryProfiles.firstOrNull { it.uid == senderUid }?.photoUrl
                    ?: (room?.memberSummaries?.get(senderUid)?.get("photoUrl") as? String)
            },
            onDismiss = { showStarredSheet = false },
            onJumpToMessage = { targetMsg ->
                showStarredSheet = false
                messageSearchQuery = ""
                selectedSearchDateMillis = null
                showSearchBar = false
                val targetIndex = allMessages.indexOfFirst { it.id == targetMsg.id }
                if (targetIndex >= 0) {
                    highlightedMessageId = targetMsg.id
                    scope.launch {
                        listState.animateScrollToItem(targetIndex)
                    }
                }
            },
            onUnstarMessage = { targetMsg ->
                chatViewModel.toggleStarMessage(chatId, targetMsg)
            }
        )
    }

    if (showBatchDeleteDialog && selectedMessageIds.isNotEmpty()) {
        val selectedList = allMessages.filter { it.id in selectedMessageIds }
        val mineDeletableIds = if (isLeftGroupMember) {
            emptyList()
        } else {
            selectedList.filter { it.senderId == uid && !it.deletedForEveryone }.map { it.id }
        }
        BatchDeleteMessagesDialog(
            selectedCount = selectedList.size,
            mineDeletableCount = mineDeletableIds.size,
            strings = strings,
            onDeleteForEveryone = {
                chatViewModel.deleteMessagesForEveryone(chatId, mineDeletableIds)
                val othersIds = selectedList.filter { it.id !in mineDeletableIds }.map { it.id }
                if (othersIds.isNotEmpty()) {
                    chatViewModel.deleteMessagesForMe(chatId, othersIds)
                }
                selectedMessageIds = emptySet()
                showBatchDeleteDialog = false
            },
            onDeleteForMe = {
                chatViewModel.deleteMessagesForMe(chatId, selectedList.map { it.id })
                selectedMessageIds = emptySet()
                showBatchDeleteDialog = false
            },
            onDismiss = { showBatchDeleteDialog = false }
        )
    }

    if (selectedMessageForMenu != null) {
        val rawMsg = selectedMessageForMenu!!
        val msg = allMessages.firstOrNull { it.id == rawMsg.id } ?: rawMsg
        val copyableText = extractCopyableMessageText(msg)
        ChatMessageActionSheet(
            message = msg,
            currentUid = uid,
            isLeftGroupMember = isLeftGroupMember,
            canSendMessages = canSendMessages,
            copyableText = copyableText,
            strings = strings,
            onDismiss = { selectedMessageForMenu = null },
            onToggleReaction = { emoji ->
                chatViewModel.toggleReaction(chatId, msg, emoji)
            },
            onOpenInfo = {
                messageInfoTargetId = msg.id
                selectedMessageForMenu = null
            },
            onForward = {
                forwardMessageTargets = listOf(msg)
                selectedMessageForMenu = null
            },
            onOpenFile = {
                val url = msg.mediaUrl
                val name = msg.mediaName.ifBlank { "dosya" }
                selectedMessageForMenu = null
                if (url.isBlank()) {
                    Toast.makeText(context, "Dosya adresi bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    scope.launch {
                        isDownloadingMedia = true
                        val result = withContext(Dispatchers.IO) {
                            MediaUtils.downloadAndOpenChatFile(context, url, name)
                        }
                        isDownloadingMedia = false
                        result.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message?.takeIf { it.isNotBlank() } ?: "Dosya açılamadı.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onCopy = {
                copyTextToClipboard(context, copyableText)
                selectedMessageForMenu = null
            },
            onDownloadMedia = {
                triggerGalleryDownload(msg.mediaUrl, msg.messageType == MessageType.VIDEO.name, msg.mediaName)
                selectedMessageForMenu = null
            },
            onOpenReactions = {
                reactionsSheetMessageId = msg.id
                selectedMessageForMenu = null
            },
            onReply = {
                replyTarget = msg
                selectedMessageForMenu = null
            },
            onToggleStar = {
                chatViewModel.toggleStarMessage(chatId, msg)
                selectedMessageForMenu = null
            },
            canPin = canPinMessages,
            onTogglePin = if (room != null) {
                {
                    chatViewModel.togglePinMessage(room, msg, allMessages)
                    selectedMessageForMenu = null
                }
            } else null,
            onSelectMessages = {
                selectedMessageIds = setOf(msg.id)
                selectedMessageForMenu = null
            },
            onEdit = {
                editingMessage = msg
                inputText = msg.text
                selectedMessageForMenu = null
            },
            onReport = {
                reportTargetDetails = "Gönderen UID: ${msg.senderId} | Gönderen: ${msg.senderName} | Mesaj: ${msg.text.take(180)}"
                reportTargetId = msg.id to "MESSAGE"
                selectedMessageForMenu = null
            }
        )
    }

    if (messageInfoTargetId != null) {
        val liveMsg = allMessages.firstOrNull { it.id == messageInfoTargetId }
        if (liveMsg == null) {
            messageInfoTargetId = null
        } else {
            ChatMessageInfoSheet(
                message = liveMsg,
                room = room,
                currentUid = uid,
                myProfile = myProfile,
                directoryProfiles = directoryProfiles,
                onOpenProfile = { targetUid ->
                    messageInfoTargetId = null
                    if (targetUid != uid) {
                        onOpenUserProfile(targetUid)
                    }
                },
                onDismiss = { messageInfoTargetId = null }
            )
        }
    }

    if (reactionsSheetMessageId != null) {
        val liveMsg = allMessages.firstOrNull { it.id == reactionsSheetMessageId }
        if (liveMsg == null) {
            reactionsSheetMessageId = null
        } else {
            MessageReactionsSheet(
                message = liveMsg,
                currentUid = uid,
                myProfile = myProfile,
                directoryProfiles = directoryProfiles,
                memberSummaries = room?.memberSummaries.orEmpty(),
                onToggleReaction = { emoji ->
                    if (!isLeftGroupMember) {
                        chatViewModel.toggleReaction(chatId, liveMsg, emoji)
                    }
                },
                onOpenProfile = { targetUid ->
                    reactionsSheetMessageId = null
                    if (targetUid != uid) {
                        onOpenUserProfile(targetUid)
                    }
                },
                onDismiss = { reactionsSheetMessageId = null }
            )
        }
    }

    if (forwardMessageTargets.isNotEmpty()) {
        ForwardMessageSheet(
            messagesCount = forwardMessageTargets.size,
            currentChatId = chatId,
            currentUserId = uid,
            allChats = allChats,
            directoryProfiles = directoryProfiles,
            onForwardToChat = { targetRoom ->
                val sender = myProfile
                if (sender != null) {
                    chatViewModel.forwardMessagesToChat(targetRoom, sender, forwardMessageTargets)
                }
                forwardMessageTargets = emptyList()
            },
            onForwardToUser = { targetUser ->
                val sender = myProfile
                if (sender != null) {
                    chatViewModel.forwardMessagesToUser(sender, targetUser, forwardMessageTargets)
                }
                forwardMessageTargets = emptyList()
            },
            onDismiss = { forwardMessageTargets = emptyList() }
        )
    }

    if (showPollDialog && room != null && myProfile != null) {
        CreatePollSheet(
            onDismiss = { showPollDialog = false },
            onCreatePoll = { question, options, allowMultiple, durationMinutes ->
                chatViewModel.sendPollMessage(
                    chatRoom = room,
                    sender = myProfile,
                    question = question,
                    options = options,
                    allowMultiple = allowMultiple,
                    durationMinutes = durationMinutes,
                    replyTo = replyTarget
                )
                replyTarget = null
                showPollDialog = false
            }
        )
    }

    if (showGroupMembersSheet && room != null) {
        val clipboardManager = LocalClipboardManager.current
        val isAdmin = uid in room.adminUids && !isLeftGroupMember
        val nonMembers = directoryProfiles.filter { it.uid !in room.memberUids }
        var isEditingInfo by remember(room.id) { mutableStateOf(false) }
        var editName by remember(room.groupName) { mutableStateOf(room.groupName) }
        var editDescription by remember(room.groupDescription) {
            mutableStateOf(com.example.core.util.ChatPinUtils.cleanGroupDescription(room.groupDescription))
        }
        var editPhotoUrl by remember(room.groupPhotoUrl) { mutableStateOf(room.groupPhotoUrl) }
        val groupPhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val newUrl = withContext(Dispatchers.IO) {
                        MediaUtils.compressImageUriToDataUrl(context, uri, maxDimension = 512)
                    }
                    if (newUrl != null) {
                        editPhotoUrl = newUrl
                        chatViewModel.updateGroupDetails(
                            chatRoom = room,
                            groupName = editName.ifBlank { room.groupName },
                            groupDescription = editDescription,
                            groupPhotoUrl = newUrl
                        )
                    } else {
                        Toast.makeText(context, "Grup fotoğrafı yüklenemedi.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        val sheetScrollState = rememberScrollState()

        var memberSearchQuery by remember(room.id) { mutableStateOf("") }
        val filteredMemberUids = remember(room.memberUids, memberSearchQuery, directoryProfiles) {
            val q = memberSearchQuery.trim().lowercase()
            if (q.isEmpty()) room.memberUids
            else room.memberUids.filter { memberUid ->
                val p = directoryProfiles.firstOrNull { it.uid == memberUid }
                val name = (p?.displayName ?: (room.memberSummaries[memberUid]?.get("displayName") as? String) ?: "").lowercase()
                val username = (p?.username ?: (room.memberSummaries[memberUid]?.get("username") as? String) ?: "").lowercase()
                name.contains(q) || username.contains(q)
            }
        }
        val filteredNonMembers = remember(nonMembers, memberSearchQuery) {
            val q = memberSearchQuery.trim().lowercase()
            if (q.isEmpty()) nonMembers.take(8)
            else nonMembers.filter {
                it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
            }
        }
        val adminCount = room.adminUids.count { it in room.memberUids }.coerceAtLeast(1)

        Dialog(
            onDismissRequest = { showGroupMembersSheet = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ConfigureFullscreenDialogWindow()
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Grup Bilgileri",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${room.memberUids.size} üye",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { showGroupMembersSheet = false },
                                modifier = Modifier.testTag("group_info_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Geri"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            ) { groupInfoPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(groupInfoPadding)
                        .navigationBarsPadding()
                        .verticalScrollbar(sheetScrollState)
                        .verticalScroll(sheetScrollState)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val onlineMemberCount = remember(room.memberUids, directoryProfiles, uid) {
                    room.memberUids.count { mUid ->
                        mUid != uid && MentionAndPresenceUtils.isProfileActiveNow(
                            directoryProfiles.firstOrNull { it.uid == mUid }
                        )
                    }
                }

                // Sleek Centered Hero Group Card
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                PrimaryBlue.copy(alpha = if (isDark) 0.36f else 0.25f),
                                Turquoise.copy(alpha = if (isDark) 0.28f else 0.18f),
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
                            )
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            PrimaryBlue.copy(alpha = if (isDark) 0.24f else 0.13f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, 0f),
                                        radius = size.width * 0.72f
                                    ),
                                    center = Offset(size.width * 0.5f, 0f),
                                    radius = size.width * 0.72f
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Turquoise.copy(alpha = if (isDark) 0.16f else 0.10f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.90f, size.height * 0.22f),
                                        radius = size.width * 0.44f
                                    ),
                                    center = Offset(size.width * 0.90f, size.height * 0.22f),
                                    radius = size.width * 0.44f
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        if (isAdmin) {
                            IconButton(
                                onClick = { isEditingInfo = !isEditingInfo },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                                        .border(
                                            1.dp,
                                            if (isEditingInfo) ErrorRed.copy(alpha = 0.35f) else PrimaryBlue.copy(alpha = 0.28f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isEditingInfo) Icons.Rounded.Close else Icons.Rounded.Edit,
                                        contentDescription = strings.edit,
                                        tint = if (isEditingInfo) ErrorRed else PrimaryBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Centered Group Avatar with Gradient Halo & Camera Badge
                            Box(
                                modifier = Modifier.size(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .shadow(
                                            elevation = if (isDark) 0.dp else 10.dp,
                                            shape = CircleShape,
                                            ambientColor = PrimaryBlue.copy(alpha = 0.30f),
                                            spotColor = PrimaryBlue.copy(alpha = 0.36f)
                                        )
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            2.6.dp,
                                            Brush.linearGradient(listOf(PrimaryBlue, Turquoise, PurpleAccent)),
                                            CircleShape
                                        )
                                        .padding(3.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    UserAvatar(
                                        photoUrl = editPhotoUrl.ifBlank { room.groupPhotoUrl },
                                        displayName = room.groupName.ifBlank { "Grup" },
                                        size = 82.dp
                                    )
                                }
                                if (isAdmin) {
                                    Surface(
                                        onClick = {
                                            groupPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddAPhoto,
                                                contentDescription = strings.groupPhotoSelect,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Centered Group Title
                            Text(
                                text = room.groupName.ifBlank { "Grup Sohbeti" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )

                            // Compact Pill Stats Row
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = PrimaryBlue.copy(alpha = if (isDark) 0.18f else 0.11f),
                                    border = BorderStroke(0.8.dp, PrimaryBlue.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${room.memberUids.size} üye",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryBlue
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Turquoise.copy(alpha = if (isDark) 0.18f else 0.11f),
                                    border = BorderStroke(0.8.dp, Turquoise.copy(alpha = 0.26f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = Turquoise,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "$adminCount yönetici",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Turquoise
                                        )
                                    }
                                }
                                if (onlineMemberCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(0xFF10B981).copy(alpha = if (isDark) 0.18f else 0.11f),
                                        border = BorderStroke(0.8.dp, Color(0xFF10B981).copy(alpha = 0.28f))
                                    ) {
                                        Text(
                                            text = "$onlineMemberCount aktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            val visibleGroupDesc = com.example.core.util.ChatPinUtils.cleanGroupDescription(room.groupDescription)
                            if (visibleGroupDesc.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = PrimaryBlue.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .padding(top = 1.dp)
                                                .size(16.dp)
                                        )
                                        Text(
                                            text = visibleGroupDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 18.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Actions Strip
                if (!isLeftGroupMember) {
                    val canCall = !room.onlyAdminsCanCall || isGroupAdmin
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onStartGroupCall != null) {
                            GroupQuickActionTile(
                                icon = Icons.Rounded.Call,
                                label = "Sesli",
                                accentStart = Color(0xFF2563EB),
                                accentEnd = Color(0xFF38BDF8),
                                enabled = canCall,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showGroupMembersSheet = false
                                    onStartGroupCall(room, CallMediaType.AUDIO)
                                }
                            )
                            GroupQuickActionTile(
                                icon = Icons.Rounded.Videocam,
                                label = "Görüntülü",
                                accentStart = Color(0xFF0891B2),
                                accentEnd = Color(0xFF22D3EE),
                                enabled = canCall,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showGroupMembersSheet = false
                                    onStartGroupCall(room, CallMediaType.VIDEO)
                                }
                            )
                        }
                        GroupQuickActionTile(
                            icon = Icons.Rounded.Search,
                            label = "Ara",
                            accentStart = Color(0xFFE11D48),
                            accentEnd = Color(0xFFFB7185),
                            enabled = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                showGroupMembersSheet = false
                                showSearchBar = true
                            }
                        )
                        GroupQuickActionTile(
                            icon = Icons.Rounded.Wallpaper,
                            label = "Tema",
                            accentStart = Color(0xFFEA580C),
                            accentEnd = Color(0xFFFB923C),
                            enabled = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                showGroupMembersSheet = false
                                showBackgroundSheet = true
                            }
                        )
                    }
                }

                // Shared Media, Videos & Files preview card
                ChatSharedMediaSummaryCard(
                    photos = sharedPhotos,
                    videos = sharedVideos,
                    files = sharedFiles,
                    onOpenTab = { tabIdx ->
                        showGroupMembersSheet = false
                        detailsMediaInitialTab = tabIdx
                        showDetailsAndMediaDialog = true
                    }
                )

                // Chat Tools Card (consolidates 3-dot menu actions cleanly into Group Info)
                Text(
                    text = "SOHBET ARAÇLARI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showGroupMembersSheet = false
                                    showStarredSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("group_info_starred_messages_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFFF59E0B).copy(alpha = if (isDark) 0.20f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.starredMessages,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (starredMessages.isEmpty()) {
                                        "Henüz yıldızlı mesaj yok"
                                    } else {
                                        "${starredMessages.size} mesaj kaydedildi"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (starredMessages.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.20f else 0.13f)
                                ) {
                                    Text(
                                        text = starredMessages.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF59E0B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val selectableInfoMessages = chatFeedMessages.filter { it.messageType != MessageType.SYSTEM.name }
                        if (selectableInfoMessages.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showGroupMembersSheet = false
                                        selectableInfoMessages.lastOrNull()?.let { selectedMessageIds = setOf(it.id) }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("group_info_select_messages_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(PrimaryBlue.copy(alpha = if (isDark) 0.20f else 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.selectMessages,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Çoklu seçim ve toplu işlem başlat",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                        )
                        val groupLockAccent = if (isCurrentChatLocked) Color(0xFF10B981) else PrimaryBlue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showGroupMembersSheet = false
                                    handleToggleCurrentChatLock()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("group_info_toggle_lock_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(groupLockAccent.copy(alpha = if (isDark) 0.20f else 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCurrentChatLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = groupLockAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCurrentChatLocked) "Grup Kilidini Kaldır" else "Grubu Kilitle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isCurrentChatLocked) {
                                        "Normal sohbet listesinde yeniden göster"
                                    } else {
                                        "Listeden gizle, bildirimleri sustur"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isAdmin && isEditingInfo) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = if (isDark) 0.30f else 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Grup Bilgilerini Düzenle",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                            OutlinedTextField(
                                value = editName,
                                onValueChange = { editName = it.take(80) },
                                label = { Text(strings.groupName) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = editDescription,
                                onValueChange = { editDescription = it.take(300) },
                                label = { Text(strings.groupDescriptionLabel) },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        groupPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.photo, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        chatViewModel.updateGroupDetails(room, editName, editDescription, editPhotoUrl)
                                        isEditingInfo = false
                                    },
                                    enabled = editName.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.save)
                                }
                            }
                        }
                    }
                }

                // Grouped Group Settings Section
                Text(
                    text = "GRUP AYARLARI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp)
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (isAdmin) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(PrimaryBlue.copy(alpha = 0.13f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = strings.everyoneCanMessage,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = strings.everyoneCanMessageSub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = !room.onlyAdminsCanMessage,
                                    onCheckedChange = { everyoneAllowed ->
                                        chatViewModel.setOnlyAdminsCanMessage(room, !everyoneAllowed)
                                    }
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background((if (room.onlyAdminsCanMessage) ErrorRed else Turquoise).copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = if (room.onlyAdminsCanMessage) ErrorRed else Turquoise,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (room.onlyAdminsCanMessage) {
                                        strings.onlyAdminsCanMessageNotice
                                    } else {
                                        strings.everyoneCanMessage
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                        )

                        if (isGroupAdmin) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color(0xFF149E9B).copy(alpha = 0.13f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = null,
                                            tint = Color(0xFF149E9B),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Herkes grup araması başlatabilir",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Kapatılırsa yalnızca yöneticiler arama başlatır",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = !room.onlyAdminsCanCall,
                                    onCheckedChange = { everyoneCanCall ->
                                        chatViewModel.setOnlyAdminsCanCall(room, !everyoneCanCall)
                                    },
                                    modifier = Modifier.testTag("group_only_admins_call_switch")
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background((if (room.onlyAdminsCanCall) ErrorRed else Turquoise).copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = null,
                                        tint = if (room.onlyAdminsCanCall) ErrorRed else Turquoise,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (room.onlyAdminsCanCall) {
                                        "Yalnızca yöneticiler arama başlatabilir"
                                    } else {
                                        "Herkes grup araması başlatabilir"
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                        )

                        val roomOnlyAdminsCanPin = com.example.core.util.ChatPinUtils.parseOnlyAdminsCanPin(room.groupDescription)
                        if (isAdmin) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        chatViewModel.setOnlyAdminsCanPin(room, !roomOnlyAdminsCanPin)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(PrimaryBlue.copy(alpha = 0.13f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Herkes mesaj sabitleyebilir",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Kapatılırsa yalnızca yöneticiler sabitler",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = !roomOnlyAdminsCanPin,
                                    onCheckedChange = { everyoneCanPin ->
                                        chatViewModel.setOnlyAdminsCanPin(room, !everyoneCanPin)
                                    },
                                    modifier = Modifier.testTag("group_only_admins_pin_switch")
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background((if (roomOnlyAdminsCanPin) ErrorRed else Turquoise).copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = if (roomOnlyAdminsCanPin) ErrorRed else Turquoise,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (roomOnlyAdminsCanPin) {
                                        "Yalnızca yöneticiler mesaj sabitleyebilir"
                                    } else {
                                        "Herkes mesaj sabitleyebilir"
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(start = 62.dp, end = 14.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showGroupMembersSheet = false
                                    showBackgroundSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("group_settings_background_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFFEA580C).copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Wallpaper,
                                    contentDescription = null,
                                    tint = Color(0xFFEA580C),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Grup Arka Planı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when (activeBgConfig.mode) {
                                        ChatBackgroundMode.IMAGE -> "Özel fotoğraf ayarlı"
                                        ChatBackgroundMode.COLOR -> "Özel arka plan rengi ayarlı"
                                        else -> "Varsayılan görünüm"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (isAdmin) {
                    val inviteUrl = if (room.inviteCode.isNotBlank()) {
                        GroupInviteUtils.buildInviteUrl(room.inviteCode)
                    } else ""
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = if (isDark) 0.30f else 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            PrimaryBlue.copy(alpha = if (isDark) 0.12f else 0.06f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Grup Davet Bağlantısı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (inviteUrl.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = inviteUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(inviteUrl))
                                            Toast.makeText(context, "Davet bağlantısı kopyalandı", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("group_invite_copy_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kopyala", maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            val shareText = "${room.groupName.ifBlank { "İmaChat Grubu" }} grubuna katıl: $inviteUrl"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(sendIntent, "Grup Davetini Paylaş"))
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("group_invite_share_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Paylaş", maxLines = 1)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        onClick = { chatViewModel.regenerateGroupInviteLink(room) },
                                        modifier = Modifier.testTag("group_invite_regenerate_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Yenile")
                                    }
                                    TextButton(
                                        onClick = { chatViewModel.revokeGroupInviteLink(room) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                                        modifier = Modifier.testTag("group_invite_revoke_button")
                                    ) {
                                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("İptal Et")
                                    }
                                }
                            } else {
                                Text(
                                    text = "Bağlantı oluşturarak diğer kullanıcıların gruba kolayca katılmasını sağlayabilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { chatViewModel.ensureGroupInviteLink(room) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("group_invite_create_button")
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Davet Bağlantısı Oluştur")
                                }
                            }
                        }
                    }
                }

                // Group Activity Log (visible to all active group members)
                GroupActivitySectionCard(
                    events = groupActivityEvents,
                    isDark = isDark
                )

                // Members Section Header + Search
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GRUP ÜYELERİ (${room.memberUids.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.8.sp
                    )
                }

                if (room.memberUids.size > 4 || (isAdmin && nonMembers.size > 3)) {
                    OutlinedTextField(
                        value = memberSearchQuery,
                        onValueChange = { memberSearchQuery = it },
                        placeholder = { Text("Üye veya eklenecek kişi ara...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PrimaryBlue) },
                        trailingIcon = if (memberSearchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { memberSearchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = PrimaryBlue.copy(alpha = 0.55f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_member_search_input")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (filteredMemberUids.isEmpty()) {
                            Text(
                                text = "Aramayla eşleşen üye bulunamadı.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            filteredMemberUids.forEachIndexed { idx, memberUid ->
                                val p = directoryProfiles.firstOrNull { it.uid == memberUid }
                                val name = p?.displayName ?: (room.memberSummaries[memberUid]?.get("displayName") as? String) ?: "Üye"
                                val memberUsername = p?.username ?: (room.memberSummaries[memberUid]?.get("username") as? String)
                                val memberIsAdmin = memberUid in room.adminUids
                                val memberIsSelf = memberUid == uid
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !memberIsSelf) {
                                            showGroupMembersSheet = false
                                            onOpenUserProfile(memberUid)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        UserAvatar(
                                            photoUrl = p?.photoUrl,
                                            displayName = name,
                                            size = 40.dp,
                                            isOnline = MentionAndPresenceUtils.isProfileActiveNow(p) && !memberIsSelf
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = if (memberIsSelf) "$name (Sen)" else name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                VerifiedAccountBadge(username = memberUsername, iconSize = 15.dp)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (!memberUsername.isNullOrBlank()) {
                                                    Text(
                                                        text = "@$memberUsername",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (memberIsAdmin) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = Color.Transparent,
                                                        border = BorderStroke(0.8.dp, PrimaryBlue.copy(alpha = 0.28f))
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            modifier = Modifier
                                                                .background(
                                                                    Brush.horizontalGradient(
                                                                        listOf(
                                                                            PrimaryBlue.copy(alpha = 0.14f),
                                                                            Turquoise.copy(alpha = 0.12f)
                                                                        )
                                                                    )
                                                                )
                                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Shield,
                                                                contentDescription = null,
                                                                tint = PrimaryBlue,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                            Text(
                                                                text = strings.adminBadge,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = PrimaryBlue,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (isAdmin && !memberIsSelf) {
                                        var showMemberMenu by remember(memberUid, memberIsAdmin) { mutableStateOf(false) }
                                        Box {
                                            IconButton(
                                                onClick = { showMemberMenu = true },
                                                modifier = Modifier.testTag("member_actions_$memberUid")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = "Üye işlemleri",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = showMemberMenu,
                                                onDismissRequest = { showMemberMenu = false }
                                            ) {
                                                if (!memberIsAdmin) {
                                                    DropdownMenuItem(
                                                        text = { Text("Yönetici Yap") },
                                                        leadingIcon = {
                                                            Icon(
                                                                Icons.Rounded.AdminPanelSettings,
                                                                contentDescription = null,
                                                                tint = PrimaryBlue
                                                            )
                                                        },
                                                        onClick = {
                                                            showMemberMenu = false
                                                            chatViewModel.addGroupAdmin(room, memberUid, name)
                                                        },
                                                        modifier = Modifier.testTag("promote_admin_$memberUid")
                                                    )
                                                } else if (room.adminUids.size > 1) {
                                                    DropdownMenuItem(
                                                        text = { Text("Yöneticilikten Al") },
                                                        leadingIcon = {
                                                            Icon(
                                                                Icons.Rounded.Shield,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        },
                                                        onClick = {
                                                            showMemberMenu = false
                                                            chatViewModel.removeGroupAdmin(room, memberUid, name)
                                                        },
                                                        modifier = Modifier.testTag("demote_admin_$memberUid")
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text(strings.transferAdmin) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Rounded.SwapHoriz,
                                                            contentDescription = null,
                                                            tint = PrimaryBlue
                                                        )
                                                    },
                                                    onClick = {
                                                        showMemberMenu = false
                                                        transferAdminTarget = memberUid to name
                                                    },
                                                    modifier = Modifier.testTag("transfer_admin_$memberUid")
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Gruptan At", color = ErrorRed) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Rounded.PersonRemove,
                                                            contentDescription = null,
                                                            tint = ErrorRed
                                                        )
                                                    },
                                                    onClick = {
                                                        showMemberMenu = false
                                                        kickMemberTarget = memberUid to name
                                                    },
                                                    modifier = Modifier.testTag("kick_member_$memberUid")
                                                )
                                            }
                                        }
                                    }
                                }
                                if (idx < filteredMemberUids.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                                        modifier = Modifier.padding(start = 66.dp, end = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isAdmin && filteredNonMembers.isNotEmpty()) {
                    Text(
                        text = "ÜYE EKLE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredNonMembers.forEachIndexed { idx, candidate ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { chatViewModel.addGroupMember(room, candidate) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        UserAvatar(candidate.photoUrl, candidate.displayName, size = 38.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = candidate.displayName.ifBlank { candidate.username },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "@${candidate.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = PrimaryBlue.copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonAdd,
                                                contentDescription = null,
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Ekle",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryBlue
                                            )
                                        }
                                    }
                                }
                                if (idx < filteredNonMembers.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f),
                                        modifier = Modifier.padding(start = 64.dp, end = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        showGroupMembersSheet = false
                        if (isLeftGroupMember) {
                            chatViewModel.removeLeftGroupFromList(room) { onBack() }
                        } else {
                            showLeaveGroupConfirm = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ErrorRed.copy(alpha = 0.08f),
                        contentColor = ErrorRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("group_leave_button")
                ) {
                    Icon(
                        imageVector = if (isLeftGroupMember) Icons.Rounded.DeleteOutline else Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLeftGroupMember) "Sohbeti Listeden Kaldır" else "Gruptan Ayrıl",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (kickMemberTarget != null && room != null) {
        val (targetUid, targetName) = kickMemberTarget!!
        AlertDialog(
            onDismissRequest = { kickMemberTarget = null },
            title = { Text("Üyeyi Gruptan At") },
            text = { Text("$targetName kullanıcısını bu gruptan atmak istiyor musunuz?") },
            confirmButton = {
                Button(
                    onClick = {
                        chatViewModel.removeGroupMember(room, targetUid)
                        kickMemberTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Gruptan At")
                }
            },
            dismissButton = {
                TextButton(onClick = { kickMemberTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showLeaveGroupConfirm && room != null && isGroupChat && !isLeftGroupMember) {
        val isLastMember = room.memberUids.size <= 1
        AlertDialog(
            onDismissRequest = { showLeaveGroupConfirm = false },
            title = { Text("Gruptan Ayrıl") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when {
                            isLastMember -> "Grubun son aktif üyesisiniz. Nasıl ayrılmak istediğinizi seçin:"
                            isGroupAdmin && room.adminUids.size <= 1 -> "Gruptan ayrıldığınızda yöneticilik diğer bir üyeye devredilecektir. Nasıl ayrılmak istersiniz?"
                            else -> "${room.groupName.ifBlank { "Bu grup" }} grubundan nasıl ayrılmak istediğinizi seçin:"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        onClick = {
                            showLeaveGroupConfirm = false
                            chatViewModel.leaveGroup(room, deleteMessagesForMe = false)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = PrimaryBlue.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leave_group_only_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Sadece Gruptan Ayrıl",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                            Text(
                                text = "Eski mesajları görmeye devam edersiniz ancak mesaj gönderemez veya tepki koyamazsınız.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            showLeaveGroupConfirm = false
                            chatViewModel.leaveGroup(room, deleteMessagesForMe = true) { onBack() }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = ErrorRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.32f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leave_group_delete_messages_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Gruptan Ayrıl ve Tüm Mesajları Sil",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ErrorRed
                            )
                            Text(
                                text = "Tüm eski mesajlar sizin için silinir ve gruptan tamamen ayrılırsınız.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLeaveGroupConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (transferAdminTarget != null && room != null) {
        val (targetUid, targetName) = transferAdminTarget!!
        AlertDialog(
            onDismissRequest = { transferAdminTarget = null },
            title = { Text(strings.transferAdminConfirmTitle) },
            text = {
                Text(
                    "Yöneticilik yetkisi tamamen $targetName kullanıcısına aktarılacak ve sizin yöneticilik yetkiniz kaldırılacaktır. Devam etmek istiyor musunuz?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        chatViewModel.transferGroupAdmin(room, targetUid, targetName)
                        transferAdminTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text(strings.transferAdmin)
                }
            },
            dismissButton = {
                TextButton(onClick = { transferAdminTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    if (reportTargetId != null) {
        val (targetId, targetType) = reportTargetId!!
        var reason by remember { mutableStateOf("Uygunsuz içerik") }
        AlertDialog(
            onDismissRequest = { reportTargetId = null },
            properties = nonDismissingDialogProperties(),
            title = { Text("Raporla") },
            text = {
                Column {
                    DialogImeBackHandler(onDismiss = { reportTargetId = null })
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Rapor nedeni") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReport(targetId, targetType, reason, reportTargetDetails)
                    reportTargetDetails = ""
                    reportTargetId = null
                }) { Text("Gönder") }
            },
            dismissButton = {
                TextButton(onClick = {
                    reportTargetDetails = ""
                    reportTargetId = null
                }) { Text("İptal") }
            }
        )
    }

    if (showDetailsAndMediaDialog) {
        val detailsAvatarUrl = when {
            isGroupChat -> room?.groupPhotoUrl.orEmpty()
            isSelfChat -> myProfile?.photoUrl.orEmpty()
            else -> otherProfile?.photoUrl.orEmpty()
        }
        val detailsTitle = when {
            isGroupChat -> room?.groupName?.ifBlank { "Grup Sohbeti" } ?: "Grup Sohbeti"
            isSelfChat -> room?.groupName?.ifBlank { "Siz (Notlar)" } ?: "Siz (Notlar)"
            else -> otherProfile?.displayName?.ifBlank { otherProfile.username } ?: "Sohbet"
        }
        val detailsSubtitle = when {
            isGroupChat -> "${room?.memberUids?.size ?: 0} üye"
            isSelfChat -> "Kişisel notlar ve dosyalar"
            otherProfile?.onlineNow == true -> "Çevrimiçi"
            otherProfile?.username?.isNotBlank() == true -> "@${otherProfile.username}"
            else -> ""
        }
        val detailsDescription = when {
            isGroupChat -> com.example.core.util.ChatPinUtils.cleanGroupDescription(room?.groupDescription.orEmpty())
            isDirectChat -> otherProfile?.bio.orEmpty()
            else -> ""
        }

        ChatDetailsAndMediaDialog(
            title = detailsTitle,
            subtitle = detailsSubtitle,
            avatarUrl = detailsAvatarUrl,
            isGroup = isGroupChat,
            isOnline = isDirectChat && otherProfile?.onlineNow == true,
            verifiedUsername = if (isDirectChat) otherProfile?.username.orEmpty() else "",
            description = detailsDescription,
            initialTab = detailsMediaInitialTab,
            allMessages = allMessages,
            onDismiss = { showDetailsAndMediaDialog = false },
            onOpenPhoto = { msg ->
                showDetailsAndMediaDialog = false
                if (msg.messageType == MessageType.IMAGE.name) {
                    val albumEntry = allGroupedMessages.firstOrNull { entry ->
                        entry is MediaAlbumMeta.GroupedMediaItem.Album &&
                            entry.items.any { it.id == msg.id }
                    } as? MediaAlbumMeta.GroupedMediaItem.Album
                    if (albumEntry != null) {
                        val idx = albumEntry.items.indexOfFirst { it.id == msg.id }.coerceAtLeast(0)
                        viewerAlbumState = "album:${albumEntry.albumId}" to idx
                    } else {
                        viewerAlbumState = "single:${msg.id}" to 0
                    }
                } else {
                    val url = if (msg.messageType == MessageType.POST_SHARE.name) msg.sharedPostImageUrl else msg.mediaUrl
                    val name = if (msg.messageType == MessageType.POST_SHARE.name) msg.sharedPostTitle else msg.mediaName
                    previewImageState = Triple(url, name, msg)
                }
            },
            onOpenVideo = { msg ->
                showDetailsAndMediaDialog = false
                previewVideoState = Triple(
                    msg.mediaUrl,
                    MediaAlbumMeta.displayLabel(msg.mediaName, "Video"),
                    msg
                )
            },
            onOpenFile = { msg ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, msg.mediaUrl.toUri()))
                } catch (_: Exception) {
                    Toast.makeText(context, "Dosya açılamadı.", Toast.LENGTH_SHORT).show()
                }
            },
            onDownloadFile = { msg ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, msg.mediaUrl.toUri()))
                } catch (_: Exception) {
                    Toast.makeText(context, "Dosya indirilemedi.", Toast.LENGTH_SHORT).show()
                }
            },
            onOpenProfile = if (isDirectChat && otherProfile != null) {
                {
                    showDetailsAndMediaDialog = false
                    onOpenUserProfile(otherProfile.uid)
                }
            } else null,
            onOpenGroupMembers = if (isGroupChat) {
                {
                    showDetailsAndMediaDialog = false
                    showGroupMembersSheet = true
                }
            } else null,
            onVoiceCall = when {
                isDirectChat && otherProfile != null && onStartVoiceCall != null -> {
                    {
                        showDetailsAndMediaDialog = false
                        onStartVoiceCall(otherProfile)
                    }
                }
                isGroupChat && room != null && !isLeftGroupMember && onStartGroupCall != null -> {
                    {
                        showDetailsAndMediaDialog = false
                        onStartGroupCall(room, CallMediaType.AUDIO)
                    }
                }
                else -> null
            },
            onVideoCall = when {
                isDirectChat && otherProfile != null && onStartVideoCall != null -> {
                    {
                        showDetailsAndMediaDialog = false
                        onStartVideoCall(otherProfile)
                    }
                }
                isGroupChat && room != null && !isLeftGroupMember && onStartGroupCall != null -> {
                    {
                        showDetailsAndMediaDialog = false
                        onStartGroupCall(room, CallMediaType.VIDEO)
                    }
                }
                else -> null
            },
            onSearchChat = {
                showDetailsAndMediaDialog = false
                showSearchBar = true
            },
            isChatLocked = isCurrentChatLocked,
            onToggleChatLock = if (room != null && !isSelfChat) {
                {
                    showDetailsAndMediaDialog = false
                    handleToggleCurrentChatLock()
                }
            } else null
        )
    }

    if (showSetChatLockDialog && room != null) {
        com.example.ui.components.SetOrChangeLockDialog(
            title = "Sohbet Kilidi Oluştur",
            subtitle = "Bu sohbeti gizlemek için desen, 6 haneli şifre veya serbest şifre belirleyin.",
            initialType = chatLockType,
            onDismiss = { showSetChatLockDialog = false },
            onConfirm = { type, secret ->
                if (com.example.core.util.AppAndChatLockStore.setChatLock(context, type, secret)) {
                    com.example.core.util.AppAndChatLockStore.lockChat(context, room.id)
                    showSetChatLockDialog = false
                    Toast.makeText(
                        context,
                        if (isGroupChat) "Grup kilitlendi ve gizlendi." else "Sohbet kilitlendi ve gizlendi.",
                        Toast.LENGTH_SHORT
                    ).show()
                    onBack()
                }
            }
        )
    }

    if (showVerifyUnlockChatDialog && room != null) {
        com.example.ui.components.VerifyLockDialog(
            title = if (isGroupChat) "Grup Kilidini Kaldır" else "Sohbet Kilidini Kaldır",
            subtitle = "Kilidi kaldırmak için sohbet kilidinizi doğrulayın.",
            lockType = chatLockType,
            isChatLock = true,
            onDismiss = { showVerifyUnlockChatDialog = false },
            onVerified = {
                showVerifyUnlockChatDialog = false
                com.example.core.util.AppAndChatLockStore.unlockChat(context, room.id)
                Toast.makeText(context, "Kilit kaldırıldı.", Toast.LENGTH_SHORT).show()
            },
            onForgotResetSuccess = {
                showVerifyUnlockChatDialog = false
                com.example.core.util.AppAndChatLockStore.clearChatLock(context, unlockAllChats = true)
                Toast.makeText(context, "Hesap doğrulandı, sohbet kilidi sıfırlandı.", Toast.LENGTH_LONG).show()
            }
        )
    }

    previewImageState?.let { (imageUrl, imageName, sourceMessage) ->
        val galleryItems = remember(allMessages, imageUrl, imageName, sourceMessage) {
            val collected = allMessages.mapNotNull { msg ->
                if (msg.deletedForEveryone) return@mapNotNull null
                when (msg.messageType) {
                    MessageType.IMAGE.name, MessageType.GIF.name -> {
                        if (msg.mediaUrl.isBlank()) null
                        else Triple(msg.mediaUrl, msg.mediaName, msg)
                    }
                    MessageType.POST_SHARE.name -> {
                        if (msg.sharedPostImageUrl.isBlank()) null
                        else Triple(msg.sharedPostImageUrl, msg.sharedPostTitle.ifBlank { "Gönderi Fotoğrafı" }, msg)
                    }
                    else -> null
                }
            }
            if (collected.any { it.first == imageUrl && (sourceMessage == null || it.third.id == sourceMessage.id) }) {
                collected
            } else {
                listOf(Triple(imageUrl, imageName, sourceMessage))
            }
        }
        val initialGalleryIndex = remember(galleryItems, imageUrl, sourceMessage?.id) {
            val exact = galleryItems.indexOfFirst {
                it.first == imageUrl && (sourceMessage == null || it.third?.id == sourceMessage.id)
            }
            if (exact >= 0) exact else galleryItems.indexOfFirst { it.first == imageUrl }.coerceAtLeast(0)
        }
        val previewPagerState = rememberPagerState(
            initialPage = initialGalleryIndex,
            pageCount = { galleryItems.size }
        )
        val previewScope = rememberCoroutineScope()
        val currentPageIndex = previewPagerState.currentPage.coerceIn(0, (galleryItems.size - 1).coerceAtLeast(0))
        val (activeUrl, activeName, activeMessage) = galleryItems[currentPageIndex]
        var activePageZoomed by remember(activeUrl, currentPageIndex) { mutableStateOf(false) }

        Dialog(
            onDismissRequest = { previewImageState = null },
            properties = nonDismissingDialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ConfigureFullscreenDialogWindow(
                lightStatusBars = false,
                lightNavigationBars = false
            )
            DialogImeBackHandler(onDismiss = { previewImageState = null })
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .safeDrawingPadding()
                    .testTag("image_preview_dialog"),
                contentAlignment = Alignment.Center
            ) {
                val isWideScreen = maxWidth >= 600.dp

                HorizontalPager(
                    state = previewPagerState,
                    userScrollEnabled = !activePageZoomed,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("image_preview_pager")
                ) { page ->
                    val pageUrl = galleryItems[page].first
                    var zoomScale by remember(page, pageUrl) { mutableFloatStateOf(1f) }
                    var panOffset by remember(page, pageUrl) { mutableStateOf(Offset.Zero) }
                    val zoomAnim = remember(page, pageUrl) { Animatable(1f) }

                    LaunchedEffect(previewPagerState.currentPage) {
                        if (page != previewPagerState.currentPage && (zoomScale != 1f || panOffset != Offset.Zero)) {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        }
                        if (page == previewPagerState.currentPage) {
                            activePageZoomed = zoomScale > 1.04f
                        }
                    }

                    LaunchedEffect(zoomScale) {
                        if (page == previewPagerState.currentPage) {
                            activePageZoomed = zoomScale > 1.04f
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(page, pageUrl) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        val target = if (zoomScale > 1.25f) 1f else 2.5f
                                        previewScope.launch {
                                            zoomAnim.snapTo(zoomScale)
                                            zoomAnim.animateTo(target, tween(200)) {
                                                zoomScale = value
                                                if (value <= 1.04f) {
                                                    panOffset = Offset.Zero
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            .pointerInput(page, pageUrl) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val activePointers = event.changes.count { it.pressed }
                                        val isPinching = activePointers >= 2
                                        val isZoomed = zoomScale > 1.04f
                                        if (isPinching || isZoomed) {
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val (nextScale, nextX, nextY) = ChatMediaControlsHelper.applyManualPhotoTransform(
                                                currentScale = zoomScale,
                                                currentOffsetX = panOffset.x,
                                                currentOffsetY = panOffset.y,
                                                zoomChange = zoomChange,
                                                panX = panChange.x,
                                                panY = panChange.y
                                            )
                                            zoomScale = nextScale
                                            panOffset = Offset(nextX, nextY)
                                            if (isPinching || panChange != Offset.Zero) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val previewModel = remember(pageUrl) {
                            GifStudioUtils.toCoilGifModel(pageUrl)
                        }
                        AsyncImage(
                            model = previewModel,
                            contentDescription = "${strings.photo} ${page + 1}/${galleryItems.size}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    horizontal = if (isWideScreen) 72.dp else 16.dp,
                                    vertical = 72.dp
                                )
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                }
                        )
                    }
                }

                if (isWideScreen && galleryItems.size > 1) {
                    AnimatedVisibility(
                        visible = currentPageIndex > 0,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp)
                    ) {
                        Surface(
                            onClick = {
                                previewScope.launch {
                                    previewPagerState.animateScrollToPage((currentPageIndex - 1).coerceAtLeast(0))
                                }
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("image_preview_prev_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Önceki fotoğraf",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = currentPageIndex < galleryItems.lastIndex,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                    ) {
                        Surface(
                            onClick = {
                                previewScope.launch {
                                    previewPagerState.animateScrollToPage((currentPageIndex + 1).coerceAtMost(galleryItems.lastIndex))
                                }
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("image_preview_next_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Sonraki fotoğraf",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }

                if (galleryItems.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .testTag("image_preview_counter")
                    ) {
                        Text(
                            text = "${currentPageIndex + 1}/${galleryItems.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeMessage != null && !activeMessage.deletedForEveryone) {
                        Surface(
                            onClick = {
                                previewImageState = null
                                forwardMessageTargets = listOf(activeMessage)
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("image_preview_forward_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                    contentDescription = strings.forward,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            if (!isDownloadingMedia) {
                                triggerGalleryDownload(activeUrl, false, activeName)
                            }
                        },
                        enabled = !isDownloadingMedia,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("image_preview_download_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDownloadingMedia) {
                                CircularProgressIndicator(
                                    color = Turquoise,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Galeriye indir",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { previewImageState = null },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("image_preview_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.close,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    viewerAlbumState?.let { (viewerKey, initialIndex) ->
        data class ChatPhotoEntry(
            val message: ChatMessage,
            val albumId: String?,
            val albumCaption: String,
            val owningGroup: List<ChatMessage>
        )

        // Expand all non-deleted IMAGE messages (both single photos and albums) in chat order
        // so swiping moves smoothly across every photo shared in this conversation.
        val allChatPhotoEntries = remember(allGroupedMessages) {
            buildList {
                allGroupedMessages.forEach { entry ->
                    when (entry) {
                        is MediaAlbumMeta.GroupedMediaItem.Album -> {
                            val validItems = entry.items.filter {
                                !it.deletedForEveryone &&
                                    it.messageType == MessageType.IMAGE.name &&
                                    it.mediaUrl.isNotBlank()
                            }
                            validItems.forEach { itemMsg ->
                                add(
                                    ChatPhotoEntry(
                                        message = itemMsg,
                                        albumId = entry.albumId,
                                        albumCaption = entry.caption,
                                        owningGroup = validItems
                                    )
                                )
                            }
                        }
                        is MediaAlbumMeta.GroupedMediaItem.Single -> {
                            val itemMsg = entry.item
                            if (!itemMsg.deletedForEveryone &&
                                itemMsg.messageType == MessageType.IMAGE.name &&
                                itemMsg.mediaUrl.isNotBlank()
                            ) {
                                add(
                                    ChatPhotoEntry(
                                        message = itemMsg,
                                        albumId = null,
                                        albumCaption = "",
                                        owningGroup = listOf(itemMsg)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        val resolvedInitialIndex = remember(viewerKey, initialIndex) {
            when {
                viewerKey.startsWith("album:") -> {
                    val targetAlbumId = viewerKey.removePrefix("album:")
                    val albumIndices = allChatPhotoEntries.indices.filter {
                        allChatPhotoEntries[it].albumId == targetAlbumId
                    }
                    if (albumIndices.isEmpty()) 0
                    else albumIndices[initialIndex.coerceIn(0, albumIndices.lastIndex)]
                }
                viewerKey.startsWith("single:") -> {
                    val targetId = viewerKey.removePrefix("single:")
                    allChatPhotoEntries.indexOfFirst { it.message.id == targetId }.coerceAtLeast(0)
                }
                else -> initialIndex.coerceIn(0, (allChatPhotoEntries.size - 1).coerceAtLeast(0))
            }
        }

        if (allChatPhotoEntries.isEmpty()) {
            viewerAlbumState = null
        } else {
            val viewerItems = remember(allChatPhotoEntries, uid) {
                allChatPhotoEntries.map { entry ->
                    val itemMsg = entry.message
                    PhotoAlbumViewerItem(
                        id = itemMsg.id,
                        mediaUrl = itemMsg.mediaUrl,
                        mediaName = MediaAlbumMeta.displayLabel(itemMsg.mediaName, "Fotoğraf"),
                        caption = itemMsg.text.ifBlank { entry.albumCaption },
                        aspectRatio = MediaAlbumMeta.parse(itemMsg.mediaName)?.aspectRatio ?: 1f,
                        canDelete = itemMsg.senderId == uid && !itemMsg.deletedForEveryone
                    )
                }
            }
            PhotoAlbumFullscreenViewerDialog(
                photos = viewerItems,
                initialIndex = resolvedInitialIndex,
                albumCaption = "",
                isDownloading = isDownloadingMedia,
                onDismiss = { viewerAlbumState = null },
                onDeletePhoto = { viewerItem ->
                    val targetEntry = allChatPhotoEntries.firstOrNull { it.message.id == viewerItem.id }
                    if (targetEntry != null) {
                        chatViewModel.deleteAlbumPhoto(chatId, targetEntry.message, targetEntry.owningGroup)
                        if (allChatPhotoEntries.size <= 1) {
                            viewerAlbumState = null
                        }
                    }
                },
                onDownloadPhoto = { viewerItem ->
                    triggerGalleryDownload(viewerItem.mediaUrl, false, viewerItem.mediaName)
                },
                onForwardPhoto = { viewerItem ->
                    val targetEntry = allChatPhotoEntries.firstOrNull { it.message.id == viewerItem.id }
                    if (targetEntry != null && !targetEntry.message.deletedForEveryone) {
                        viewerAlbumState = null
                        forwardMessageTargets = listOf(targetEntry.message)
                    }
                }
            )
        }
    }

    previewVideoState?.let { (videoUrl, videoTitle, sourceMessage) ->
        InAppVideoPlayerDialog(
            videoUrl = videoUrl,
            videoTitle = videoTitle,
            onDismiss = { previewVideoState = null },
            onDownloadClick = { triggerGalleryDownload(videoUrl, true, videoTitle) },
            onForwardClick = if (sourceMessage != null && !sourceMessage.deletedForEveryone) {
                {
                    previewVideoState = null
                    forwardMessageTargets = listOf(sourceMessage)
                }
            } else null,
            onTrimAndSendClick = {
                val resolved = MediaUtils.resolvePlayableVideoUri(context, videoUrl)
                if (resolved != null) {
                    previewVideoState = null
                    trimmingVideoState = resolved to videoTitle
                } else {
                    Toast.makeText(context, "Video düzenleme için açılamadı.", Toast.LENGTH_SHORT).show()
                }
            },
            isDownloading = isDownloadingMedia
        )
    }

    trimmingVideoState?.let { (sourceUri, videoTitle) ->
        VideoTrimAndSendDialog(
            sourceUri = sourceUri,
            videoTitle = videoTitle,
            onDismiss = { trimmingVideoState = null },
            onSendTrimmed = { trimmedUri, caption ->
                trimmingVideoState = null
                sendVideoUriToChat(trimmedUri, caption)
            }
        )
    }

    if (showInAppCamera) {
        ChatInAppCameraDialog(
            onPhotoCaptured = { uri ->
                showInAppCamera = false
                if (addCameraPhotoToAlbum) {
                    addCameraPhotoToAlbum = false
                    if (selectedPhotoUris.size >= MediaAlbumMeta.MAX_ALBUM_PHOTOS) {
                        Toast.makeText(
                            context,
                            "En fazla ${MediaAlbumMeta.MAX_ALBUM_PHOTOS} fotoğraf seçebilirsiniz.",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (uri !in selectedPhotoUris) {
                        selectedPhotoUris = selectedPhotoUris + uri
                    }
                } else {
                    capturedCameraUri = uri
                }
            },
            onVideoCaptured = { uri ->
                showInAppCamera = false
                addCameraPhotoToAlbum = false
                sendVideoUriToChat(uri, "")
            },
            onSendGalleryItems = { items, caption ->
                showInAppCamera = false
                addCameraPhotoToAlbum = false
                val photoUris = items.filter { !it.isVideo }.map { it.uri }
                val videoItems = items.filter { it.isVideo }
                val targetRoom = currentRoomState
                val sender = currentProfileState
                if (photoUris.isNotEmpty() && targetRoom != null && sender != null) {
                    chatViewModel.sendPhotoAlbum(
                        chatRoom = targetRoom,
                        sender = sender,
                        uris = photoUris,
                        caption = caption,
                        context = context,
                        replyTo = replyTarget
                    )
                    replyTarget = null
                } else if (photoUris.isNotEmpty()) {
                    scope.launch {
                        photoUris.forEachIndexed { idx, uri ->
                            sendImageUriToChat(uri, if (idx == 0) caption else "")
                        }
                    }
                }
                if (videoItems.isNotEmpty()) {
                    scope.launch {
                        videoItems.forEachIndexed { index, item ->
                            val itemCaption = if (photoUris.isEmpty() && index == 0) caption else ""
                            sendVideoUriToChat(item.uri, itemCaption)
                        }
                    }
                }
            },
            onDismiss = {
                showInAppCamera = false
                addCameraPhotoToAlbum = false
            }
        )
    }

    capturedCameraUri?.let { photoUri ->
        ChatCameraCropDialog(
            photoUri = photoUri,
            onSend = { dataUrl, caption ->
                capturedCameraUri = null
                val targetRoom = currentRoomState
                val sender = currentProfileState
                if (targetRoom != null && sender != null) {
                    chatViewModel.sendMediaOrFileMessage(
                        chatRoom = targetRoom,
                        sender = sender,
                        type = MessageType.IMAGE,
                        caption = caption,
                        mediaUrl = dataUrl,
                        mediaName = "Kamera Fotoğrafı"
                    )
                } else {
                    Toast.makeText(context, "Sohbet hazır değil, lütfen tekrar deneyin.", Toast.LENGTH_SHORT).show()
                }
            },
            onRetake = {
                capturedCameraUri = null
                openCameraWithPermission()
            },
            onCancel = {
                capturedCameraUri = null
            }
        )
    }

    if (showBackgroundSheet) {
        ChatBackgroundPickerSheet(
            title = if (isGroupChat) "Grup Arka Planı" else "Sohbet Arka Planı",
            currentConfig = activeBgConfig,
            presetWallpaper = settings.chatWallpaper,
            onSelectColor = { primaryArgb, secondaryArgb ->
                scope.launch {
                    themePreferences.setChatBackgroundColor(chatId, primaryArgb, secondaryArgb)
                }
            },
            onSelectImageUri = { uri ->
                scope.launch {
                    themePreferences.saveChatBackgroundImage(chatId, uri)
                }
            },
            onUpdateOverlayDim = { dim ->
                scope.launch {
                    themePreferences.setChatBackgroundOverlayDim(chatId, dim)
                }
            },
            onResetDefault = {
                scope.launch {
                    themePreferences.resetChatBackground(chatId)
                }
            },
            onDismiss = { showBackgroundSheet = false }
        )
    }

    if (showSearchDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedSearchDateMillis ?: ChatMessageSearchHelper.localTodayUtcPickerMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showSearchDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedSearchDateMillis = pickerState.selectedDateMillis
                        showSearchDatePicker = false
                    },
                    modifier = Modifier.testTag("chat_search_date_confirm_button")
                ) {
                    Text("Seç")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSearchDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun SwipeToReplyMessageContainer(
    enabled: Boolean,
    onSwipeReply: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxOffsetPx = with(density) { 74.dp.toPx() }
    val triggerThresholdPx = with(density) { 48.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggeredThisSwipe by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        val progress = (offsetX.value / triggerThresholdPx).coerceIn(0f, 1f)
        if (offsetX.value > 4f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .alpha(progress)
                    .scale(0.65f + (0.35f * progress))
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    enabled = enabled,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(0f, maxOffsetPx)
                            offsetX.snapTo(next)
                            if (next >= triggerThresholdPx && !triggeredThisSwipe) {
                                triggeredThisSwipe = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                    onDragStopped = {
                        val shouldReply = offsetX.value >= triggerThresholdPx
                        triggeredThisSwipe = false
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                        if (shouldReply) {
                            onSwipeReply()
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    albumMessages: List<ChatMessage> = listOf(message),
    albumCaption: String = message.text,
    currentUid: String,
    isMine: Boolean,
    isGroup: Boolean,
    senderPhotoUrl: String?,
    senderDisplayName: String,
    senderUsername: String?,
    senderOnline: Boolean,
    isStarred: Boolean,
    isPlayingAudio: Boolean,
    isAudioActive: Boolean = false,
    audioPositionMs: Long = 0L,
    audioTotalDurationMs: Long = 0L,
    audioSpeed: Float = 1.0f,
    onSenderAvatarClick: () -> Unit,
    onPlayToggle: () -> Unit,
    onAudioSeekMs: (Long) -> Unit = {},
    onAudioCycleSpeed: () -> Unit = {},
    onVotePoll: (Int) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenAlbumPhoto: (Int) -> Unit = { onOpenImage(message.mediaUrl) },
    onOpenVideo: (String, String) -> Unit,
    onOpenMedia: (String) -> Unit,
    onOpenMap: (Double, Double, String) -> Unit,
    onStopLiveLocation: () -> Unit,
    onReactionsClick: () -> Unit,
    onOpenSharedPostAuthor: (String) -> Unit = {},
    onOpenInviteLink: (String) -> Unit = {},
    onCallBack: (() -> Unit)? = null,
    onOpenFile: () -> Unit = {},
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )
    val outgoingBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF2D5B99), Color(0xFF264E85))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFF2B6BD1), Color(0xFF215AB8))
        )
    }
    val incomingColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderStroke = if (isMine) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    } else {
        BorderStroke(
            0.9.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.48f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        )
    }
    val contentColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val baseBodySp = MaterialTheme.typography.bodyLarge.fontSize.let {
        if (it.isSp) it.value else 15f
    }
    val messageTextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = (baseBodySp + 2.4f).sp,
        lineHeight = (baseBodySp + 9.0f).sp,
        fontWeight = FontWeight.Normal
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            UserAvatar(
                photoUrl = senderPhotoUrl,
                displayName = senderDisplayName,
                size = 34.dp,
                isOnline = false,
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSenderAvatarClick)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            Surface(
                color = if (isMine) Color.Transparent else incomingColor,
                shape = bubbleShape,
                shadowElevation = if (isMine) 4.dp else 2.5.dp,
                border = borderStroke,
                modifier = Modifier
                    .widthIn(min = 104.dp, max = 300.dp)
                    .combinedClickable(
                        onClick = onTap,
                        onLongClick = onLongPress
                    )
            ) {
                Box(
                    modifier = if (isMine) {
                        Modifier.background(outgoingBrush)
                    } else {
                        Modifier
                    }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)) {
                        if (isGroup && !isMine) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 3.dp)
                            ) {
                                Text(
                                    text = senderDisplayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Turquoise,
                                    fontWeight = FontWeight.Bold
                                )
                                VerifiedAccountBadge(
                                    username = senderUsername,
                                    iconSize = 14.dp,
                                    forceDarkSurface = isDark
                                )
                            }
                        }
                        if (message.forwardedFrom.isNotBlank()) {
                            Surface(
                                color = if (isMine) Color.White.copy(alpha = 0.16f) else PrimaryBlue.copy(alpha = 0.11f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(bottom = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                        contentDescription = "İletildi",
                                        tint = if (isMine) Color.White.copy(alpha = 0.92f) else PrimaryBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "İletildi",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontStyle = FontStyle.Italic,
                                        color = if (isMine) Color.White.copy(alpha = 0.96f) else PrimaryBlue
                                    )
                                }
                            }
                        }
                        if (message.replyToText.isNotBlank()) {
                            Surface(
                                color = if (isMine) {
                                    Color.White.copy(alpha = 0.16f)
                                } else {
                                    PrimaryBlue.copy(alpha = 0.11f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .height(30.dp)
                                            .background(
                                                color = if (isMine) Turquoise else PrimaryBlue,
                                                shape = RoundedCornerShape(2.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = message.replyToSenderName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isMine) Color.White else PrimaryBlue
                                        )
                                        Text(
                                            text = message.replyToText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = contentColor.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (message.deletedForEveryone) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = contentColor.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Bu mesaj silindi",
                                    style = messageTextStyle,
                                    fontStyle = FontStyle.Italic,
                                    color = contentColor.copy(alpha = 0.78f)
                                )
                            }
                        } else {
                            when (message.messageType) {
                                MessageType.IMAGE.name -> {
                                    if (albumMessages.size > 1 || MediaAlbumMeta.isAlbum(message.mediaName)) {
                                        val viewerItems = remember(albumMessages, currentUid) {
                                            albumMessages.map { item ->
                                                PhotoAlbumViewerItem(
                                                    id = item.id,
                                                    mediaUrl = item.mediaUrl,
                                                    mediaName = MediaAlbumMeta.displayLabel(item.mediaName, "Fotoğraf"),
                                                    caption = item.text,
                                                    aspectRatio = MediaAlbumMeta.parse(item.mediaName)?.aspectRatio ?: 1f,
                                                    canDelete = item.senderId == currentUid && !item.deletedForEveryone
                                                )
                                            }
                                        }
                                        PhotoAlbumCollageGrid(
                                            photos = viewerItems,
                                            onOpenPhoto = onOpenAlbumPhoto,
                                            onLongClick = onLongPress,
                                            cornerRadius = 14.dp
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(215.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(contentColor.copy(alpha = 0.08f))
                                                .combinedClickable(
                                                    onClick = { onOpenAlbumPhoto(0) },
                                                    onLongClick = onLongPress
                                                )
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(message.mediaUrl)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = "Fotoğraf mesajı",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    if (albumCaption.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.GIF.name -> {
                                    val gifModel = remember(message.mediaUrl) {
                                        GifStudioUtils.toCoilGifModel(message.mediaUrl)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(215.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black.copy(alpha = 0.08f))
                                            .combinedClickable(
                                                onClick = { onOpenImage(message.mediaUrl) },
                                                onLongClick = onLongPress
                                            )
                                    ) {
                                        AsyncImage(
                                            model = gifModel,
                                            contentDescription = "GIF mesajı",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.62f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "GIF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.VIDEO.name -> {
                                    ChatVideoBubble(
                                        mediaUrl = message.mediaUrl,
                                        mediaName = message.mediaName,
                                        durationSec = message.mediaDurationSec,
                                        onClick = { onOpenVideo(message.mediaUrl, message.mediaName) },
                                        onLongClick = onLongPress
                                    )
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.AUDIO.name -> {
                                    ChatVoiceMessageBubble(
                                        messageId = message.id,
                                        durationSec = message.mediaDurationSec,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        isActive = isAudioActive,
                                        isPlaying = isPlayingAudio,
                                        positionMs = audioPositionMs,
                                        totalDurationMs = audioTotalDurationMs,
                                        speed = audioSpeed,
                                        onPlayToggle = onPlayToggle,
                                        onSeekMs = onAudioSeekMs,
                                        onCycleSpeed = onAudioCycleSpeed
                                    )
                                }
                                MessageType.FILE.name -> {
                                    Surface(
                                        color = contentColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = {
                                                    if (message.mediaUrl.isNotBlank()) onOpenFile()
                                                    else onTap()
                                                },
                                                onLongClick = onLongPress
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Description, contentDescription = null, tint = contentColor)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = message.mediaName.ifBlank { "Dosya" },
                                                    style = messageTextStyle,
                                                    color = contentColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "İndir / Aç",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = contentColor.copy(alpha = 0.75f),
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.Download,
                                                contentDescription = "İndir",
                                                tint = contentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                MessageType.POLL.name -> {
                                    PollMessageCard(
                                        message = message,
                                        currentUid = currentUid,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onVoteOption = onVotePoll
                                    )
                                }
                                MessageType.LOCATION.name -> {
                                    LocationMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onOpenMap = onOpenMap,
                                        onStopLiveLocation = onStopLiveLocation
                                    )
                                }
                                MessageType.STATUS_SHARE.name, MessageType.STATUS_REPLY.name -> {
                                    StatusPreviewMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor
                                    )
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.POST_SHARE.name -> {
                                    PostPreviewMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onOpenImage = onOpenImage,
                                        onOpenAuthor = {
                                            if (message.sharedPostAuthorUid.isNotBlank()) {
                                                onOpenSharedPostAuthor(message.sharedPostAuthorUid)
                                            }
                                        }
                                    )
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.PROFILE_SHARE.name -> {
                                    ProfilePreviewMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onOpenProfile = {
                                            if (message.sharedProfileUid.isNotBlank()) {
                                                onOpenSharedPostAuthor(message.sharedProfileUid)
                                            }
                                        }
                                    )
                                    if (message.text.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                                MessageType.CALL.name -> {
                                    CallLogMessageCard(
                                        message = message,
                                        isMine = isMine,
                                        contentColor = contentColor,
                                        onCallBack = onCallBack
                                    )
                                }
                            }

                            val displayMessageText = if (message.messageType == MessageType.IMAGE.name) {
                                albumCaption
                            } else {
                                message.text
                            }
                            if (displayMessageText.isNotBlank() &&
                                message.messageType != MessageType.POLL.name &&
                                message.messageType != MessageType.LOCATION.name &&
                                message.messageType != MessageType.CALL.name
                            ) {
                                val bubbleContext = LocalContext.current
                                val linkColor = when {
                                    isMine -> Color(0xFFCCFBF1)
                                    contentColor.luminance() > 0.5f -> Color(0xFF7DD3FC)
                                    else -> PrimaryBlue
                                }
                                val mentionColor = when {
                                    isMine -> Color(0xFFBFDBFE)
                                    contentColor.luminance() > 0.5f -> Color(0xFF93C5FD)
                                    else -> PrimaryBlue
                                }
                                val everyoneMentionColor = when {
                                    isMine -> Color.White
                                    contentColor.luminance() > 0.5f -> Turquoise
                                    else -> PurpleAccent
                                }
                                val linkedText = remember(displayMessageText, linkColor, mentionColor, everyoneMentionColor) {
                                    ChatLinkUtils.buildLinkedMessageText(
                                        text = displayMessageText,
                                        linkColor = linkColor,
                                        clickable = true,
                                        onOpenUrl = { url -> ChatLinkUtils.openUrlInBrowser(bubbleContext, url) },
                                        mentionColor = mentionColor,
                                        everyoneMentionColor = everyoneMentionColor,
                                        highlightMentions = true
                                    )
                                }
                                Text(
                                    text = linkedText,
                                    style = messageTextStyle,
                                    color = contentColor
                                )
                                val inviteLinks = remember(displayMessageText) {
                                    GroupInviteUtils.extractInviteLinksFromText(displayMessageText)
                                }
                                inviteLinks.firstOrNull()?.let { (_, inviteCode) ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        onClick = { onOpenInviteLink(inviteCode) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isMine) Color.White.copy(alpha = 0.16f) else PrimaryBlue.copy(alpha = 0.11f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isMine) Color.White.copy(alpha = 0.28f) else PrimaryBlue.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Group,
                                                contentDescription = null,
                                                tint = if (isMine) Color.White else PrimaryBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Grup Davet Bağlantısı",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = contentColor
                                                )
                                                Text(
                                                    text = "Önizlemek ve katılmak için dokunun",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = contentColor.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            if (com.example.core.util.ChatPinUtils.isMessagePinned(message)) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Sabitlendi",
                                    tint = if (isMine) Color.White.copy(alpha = 0.9f) else PrimaryBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (isStarred && !message.deletedForEveryone) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Yıldızlı",
                                    tint = if (isMine) Color.White else PrimaryBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (message.edited) {
                                Text(
                                    text = "düzenlendi • ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.78f)
                                )
                            }
                            Text(
                                text = DateFormatUtils.formatMessageTime(message.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.85f)
                            )
                            if (isMine) {
                                Spacer(modifier = Modifier.width(5.dp))
                                val isReadByOther = message.readByUids.any { it != message.senderId }
                                val isDeliveredToOther = isReadByOther || message.deliveredToUids.any { it != message.senderId }
                                Icon(
                                    imageVector = if (isDeliveredToOther) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                    contentDescription = when {
                                        isReadByOther -> "Okundu"
                                        isDeliveredToOther -> "İletildi"
                                        else -> "Gönderildi"
                                    },
                                    tint = if (isReadByOther) Turquoise else Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            val visibleReactions = remember(message.reactions) {
                com.example.core.util.ChatPinUtils.visibleReactions(message.reactions)
            }
            if (visibleReactions.isNotEmpty()) {
                val emojiGroups = remember(visibleReactions) {
                    val map = linkedMapOf<String, MutableList<String>>()
                    visibleReactions.forEach { (reactorUid, raw) ->
                        parseUserReactionEmojis(raw).forEach { emoji ->
                            map.getOrPut(emoji) { mutableListOf() }.add(reactorUid)
                        }
                    }
                    map
                }
                if (emojiGroups.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 5.dp, start = 4.dp, end = 4.dp)
                    ) {
                        emojiGroups.forEach { (emoji, reactorUids) ->
                            val reactedByMe = currentUid in reactorUids
                            Surface(
                                onClick = onReactionsClick,
                                shape = RoundedCornerShape(16.dp),
                                color = if (reactedByMe) {
                                    PrimaryBlue.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                border = BorderStroke(
                                    width = if (reactedByMe) 1.5.dp else 1.dp,
                                    color = if (reactedByMe) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shadowElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                    if (reactorUids.size > 1) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = reactorUids.size.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (reactedByMe) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isMine) {
            Spacer(modifier = Modifier.width(8.dp))
            UserAvatar(
                photoUrl = senderPhotoUrl,
                displayName = senderDisplayName,
                size = 30.dp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun GroupQuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentStart: Color,
    accentEnd: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val labelColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (enabled && !isDark) 2.dp else 0.dp,
        border = BorderStroke(
            1.dp,
            if (enabled) accentStart.copy(alpha = if (isDark) 0.36f else 0.22f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier.alpha(if (enabled) 1f else 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentStart.copy(alpha = if (enabled) (if (isDark) 0.16f else 0.09f) else 0.02f),
                            accentEnd.copy(alpha = if (enabled) (if (isDark) 0.05f else 0.02f) else 0f)
                        )
                    )
                )
                .padding(vertical = 13.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(
                        elevation = if (enabled) 5.dp else 0.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = accentStart.copy(alpha = 0.40f),
                        spotColor = accentStart.copy(alpha = 0.45f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accentStart, accentEnd)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.32f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.1.sp
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AttachmentOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    accentStart: Color,
    accentEnd: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = BorderStroke(
            1.dp,
            accentStart.copy(alpha = if (isDark) 0.34f else 0.22f)
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentStart.copy(alpha = if (isDark) 0.16f else 0.10f),
                            accentEnd.copy(alpha = if (isDark) 0.04f else 0.02f)
                        )
                    )
                )
                .padding(vertical = 15.dp, horizontal = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(
                        elevation = if (isDark) 0.dp else 6.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = accentStart.copy(alpha = 0.42f),
                        spotColor = accentStart.copy(alpha = 0.48f)
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accentStart, accentEnd)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun parseUserReactionEmojis(raw: String?): List<String> =
    raw.orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageReactionsSheet(
    message: ChatMessage,
    currentUid: String,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    memberSummaries: Map<String, Map<String, Any?>>,
    onToggleReaction: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedFilter by rememberSaveable(message.id) { mutableStateOf("ALL") }

    val userReactions = remember(message.reactions) {
        com.example.core.util.ChatPinUtils.visibleReactions(message.reactions).entries
            .map { (uid, raw) -> uid to parseUserReactionEmojis(raw) }
            .filter { it.second.isNotEmpty() }
            .sortedByDescending { it.first == currentUid }
    }
    val emojiCounts = remember(userReactions) {
        val counts = linkedMapOf<String, Int>()
        userReactions.forEach { (_, emojis) ->
            emojis.forEach { emoji ->
                counts[emoji] = (counts[emoji] ?: 0) + 1
            }
        }
        counts
    }
    val filteredUsers = remember(userReactions, selectedFilter) {
        if (selectedFilter == "ALL") userReactions
        else userReactions.filter { (_, emojis) -> selectedFilter in emojis }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.reactionsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
            }

            if (emojiCounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedFilter == "ALL"
                    Surface(
                        onClick = { selectedFilter = "ALL" },
                        shape = RoundedCornerShape(14.dp),
                        color = if (allSelected) PrimaryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (allSelected) 1.5.dp else 1.dp,
                            color = if (allSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = "${strings.all} (${emojiCounts.values.sum()})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (allSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }

                    emojiCounts.forEach { (emoji, count) ->
                        val selected = selectedFilter == emoji
                        Surface(
                            onClick = { selectedFilter = emoji },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PrimaryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (filteredUsers.isEmpty()) {
                Text(
                    text = strings.whoReactedEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(filteredUsers, key = { _, item -> item.first }) { _, (reactorUid, emojis) ->
                        val isMe = reactorUid == currentUid
                        val profile = if (isMe) {
                            myProfile
                        } else {
                            directoryProfiles.firstOrNull { it.uid == reactorUid }
                        }
                        val summary = memberSummaries[reactorUid]
                        val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: (summary?.get("displayName") as? String)?.takeIf { it.isNotBlank() }
                            ?: "Kullanıcı"
                        val username = profile?.username?.takeIf { it.isNotBlank() }
                            ?: (summary?.get("username") as? String)?.takeIf { it.isNotBlank() }
                        val photoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() }
                            ?: (summary?.get("photoUrl") as? String)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenProfile(reactorUid) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                photoUrl = photoUrl,
                                displayName = displayName,
                                size = 42.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isMe) "$displayName (${strings.tabProfile})" else displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    VerifiedAccountBadge(username = username, iconSize = 15.dp)
                                }
                                if (!username.isNullOrBlank()) {
                                    Text(
                                        text = "@$username",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                emojis.forEach { emoji ->
                                    Surface(
                                        onClick = {
                                            if (isMe) onToggleReaction(emoji)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isMe) {
                                            PrimaryBlue.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 20.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun StatusPreviewMessageCard(
    message: ChatMessage,
    isMine: Boolean,
    contentColor: Color
) {
    val context = LocalContext.current
    val isReply = message.messageType == MessageType.STATUS_REPLY.name
    val bgColor = remember(message.sharedStatusBgHex) {
        try {
            Color(message.sharedStatusBgHex.ifBlank { "#2878F0" }.toColorInt())
        } catch (_: Exception) {
            PrimaryBlue
        }
    }
    val statusTextColor = remember(message.sharedStatusTextColorHex) {
        try {
            Color(message.sharedStatusTextColorHex.ifBlank { "#FFFFFF" }.toColorInt())
        } catch (_: Exception) {
            Color.White
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoStories,
                contentDescription = null,
                tint = if (isMine) Color.White.copy(alpha = 0.9f) else PrimaryBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = buildString {
                    append(if (isReply) "Duruma yanıt" else "Paylaşılan durum")
                    val authorLabel = message.sharedStatusAuthorName.ifBlank { message.sharedStatusAuthorUsername }
                    if (authorLabel.isNotBlank()) {
                        append(" • ")
                        append(authorLabel)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Static non-playing visual preview card (oynatmasız önizleme)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            if (message.sharedStatusType == StatusType.IMAGE.name && message.sharedStatusMediaUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(message.sharedStatusMediaUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Durum önizlemesi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.30f))
                )
            } else if (message.sharedStatusType == StatusType.VIDEO.name) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.38f))
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message.sharedStatusText.ifBlank { "Video durum (önizleme)" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (message.sharedStatusType != StatusType.VIDEO.name && message.sharedStatusText.isNotBlank()) {
                Text(
                    text = message.sharedStatusText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (message.sharedStatusType == StatusType.IMAGE.name) Color.White else statusTextColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            if (message.sharedStatusPollQuestion.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Poll,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = message.sharedStatusPollQuestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (message.sharedStatusMusicTitle.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = message.sharedStatusMusicTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (message.sharedStatusText.isBlank() &&
                message.sharedStatusMediaUrl.isBlank() &&
                message.sharedStatusType != StatusType.VIDEO.name &&
                message.sharedStatusPollQuestion.isBlank()
            ) {
                Text(
                    text = "Durum Önizlemesi",
                    style = MaterialTheme.typography.labelMedium,
                    color = statusTextColor.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun PostPreviewMessageCard(
    message: ChatMessage,
    isMine: Boolean,
    contentColor: Color,
    onOpenImage: (String) -> Unit,
    onOpenAuthor: () -> Unit
) {
    val context = LocalContext.current
    val authorLabel = message.sharedPostAuthorName.ifBlank {
        message.sharedPostAuthorUsername.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "Kullanıcı"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = message.sharedPostAuthorUid.isNotBlank(), onClick = onOpenAuthor)
                .padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = if (isMine) Color.White.copy(alpha = 0.9f) else PrimaryBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Paylaşılan gönderi • $authorLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = {
                if (message.sharedPostImageUrl.isNotBlank()) {
                    onOpenImage(message.sharedPostImageUrl)
                } else {
                    onOpenAuthor()
                }
            },
            shape = RoundedCornerShape(14.dp),
            color = if (isMine) Color.Black.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(
                1.dp,
                if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                if (message.sharedPostImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(message.sharedPostImageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Paylaşılan gönderi görseli",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                    )
                }
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (message.sharedPostTitle.isNotBlank()) {
                        Text(
                            text = message.sharedPostTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (message.sharedPostDescription.isNotBlank()) {
                        Text(
                            text = message.sharedPostDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.84f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (message.sharedPostTitle.isBlank() && message.sharedPostDescription.isBlank()) {
                        Text(
                            text = "Profil gönderisi",
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                    }
                    if (message.sharedPostAuthorUid.isNotBlank()) {
                        Text(
                            text = "Profili görüntüle →",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMine) Color.White.copy(alpha = 0.9f) else PrimaryBlue,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clickable(onClick = onOpenAuthor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePreviewMessageCard(
    message: ChatMessage,
    isMine: Boolean,
    contentColor: Color,
    onOpenProfile: () -> Unit
) {
    val displayName = message.sharedProfileDisplayName.ifBlank {
        message.sharedProfileUsername.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "Kullanıcı"
    }
    val username = message.sharedProfileUsername.trim()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = if (isMine) Color.White.copy(alpha = 0.9f) else PrimaryBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Paylaşılan profil",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = { if (message.sharedProfileUid.isNotBlank()) onOpenProfile() },
            shape = RoundedCornerShape(14.dp),
            color = if (isMine) Color.Black.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(
                1.dp,
                if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shared_profile_card_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UserAvatar(
                        photoUrl = message.sharedProfilePhotoUrl.takeIf { it.isNotBlank() },
                        displayName = displayName,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (username.isNotBlank()) {
                                VerifiedAccountBadge(username = username, iconSize = 14.dp)
                            }
                        }
                        if (username.isNotBlank()) {
                            Text(
                                text = "@$username",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isMine) Color.White.copy(alpha = 0.85f) else PrimaryBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (message.sharedProfileBio.isNotBlank()) {
                    Text(
                        text = message.sharedProfileBio,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (message.sharedProfileUid.isNotBlank()) {
                    Text(
                        text = "Profili görüntüle →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMine) Color.White.copy(alpha = 0.92f) else PrimaryBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun CallLogMessageCard(
    message: ChatMessage,
    isMine: Boolean,
    contentColor: Color,
    onCallBack: (() -> Unit)?
) {
    val status = remember(message.mediaName) {
        runCatching { CallStatus.valueOf(message.mediaName) }.getOrNull()
    }
    val isMissedOrDeclined = status == CallStatus.MISSED ||
        status == CallStatus.REJECTED ||
        status == CallStatus.BUSY ||
        status == CallStatus.CANCELLED
    val isActiveOrRinging = status == CallStatus.RINGING || status == CallStatus.ACCEPTED

    val isVideo = message.mediaUrl.equals(CallMediaType.VIDEO.name, ignoreCase = true)
    val kindLabel = if (isVideo) "Görüntülü arama" else "Sesli arama"
    val kindLower = if (isVideo) "görüntülü arama" else "sesli arama"

    val callIcon = when {
        isVideo -> Icons.Rounded.Videocam
        isMissedOrDeclined && !isMine -> Icons.AutoMirrored.Rounded.CallMissed
        isMine -> Icons.AutoMirrored.Rounded.CallMade
        else -> Icons.AutoMirrored.Rounded.CallReceived
    }

    val iconTint = when {
        isMine -> Color.White
        isMissedOrDeclined -> ErrorRed
        isActiveOrRinging -> Turquoise
        isVideo -> PrimaryBlue
        else -> PrimaryBlue
    }
    val badgeBg = when {
        isMine -> Color.White.copy(alpha = 0.2f)
        isMissedOrDeclined -> ErrorRed.copy(alpha = 0.14f)
        isActiveOrRinging -> Turquoise.copy(alpha = 0.14f)
        isVideo -> PrimaryBlue.copy(alpha = 0.14f)
        else -> PrimaryBlue.copy(alpha = 0.12f)
    }

    val titleText = when (status) {
        CallStatus.RINGING -> if (isMine) "$kindLabel yapılıyor..." else "Gelen $kindLower"
        CallStatus.ACCEPTED -> "$kindLabel devam ediyor"
        CallStatus.MISSED -> if (isMine) "Cevapsız $kindLower" else "Cevapsız $kindLower"
        CallStatus.REJECTED -> if (isMine) "$kindLabel reddedildi" else "Reddedilen $kindLower"
        CallStatus.BUSY -> "Kullanıcı meşgul"
        CallStatus.CANCELLED -> if (isMine) "İptal edilen $kindLower" else "Cevapsız $kindLower"
        CallStatus.ENDED -> message.text.ifBlank { kindLabel }
        null -> message.text.ifBlank { kindLabel }
    }

    val subtitleText = when {
        message.mediaDurationSec > 0L -> formatCallDuration(message.mediaDurationSec)
        status == CallStatus.RINGING -> if (isMine) "Giden arama" else "Katılmak için dokun"
        isMissedOrDeclined -> "Geri aramak için dokun"
        isMine -> "Giden $kindLower"
        else -> "Gelen $kindLower"
    }

    Surface(
        onClick = { onCallBack?.invoke() },
        enabled = onCallBack != null,
        shape = RoundedCornerShape(14.dp),
        color = if (isMine) Color.Black.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            1.dp,
            if (isMine) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("call_log_card_${message.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = callIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isMine && isMissedOrDeclined) ErrorRed else contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onCallBack != null) {
                IconButton(
                    onClick = onCallBack,
                    modifier = Modifier.testTag("call_log_callback_${message.id}")
                ) {
                    Icon(
                        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        contentDescription = "Geri ara",
                        tint = if (isMine) Color.White else if (isVideo) PrimaryBlue else Turquoise,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForwardMessageSheet(
    messagesCount: Int,
    currentChatId: String,
    currentUserId: String,
    allChats: List<ChatRoom>,
    directoryProfiles: List<PublicProfile>,
    onForwardToChat: (ChatRoom) -> Unit,
    onForwardToUser: (PublicProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val writableChats = remember(allChats, currentChatId, currentUserId) {
        allChats.filter { room ->
            room.id != currentChatId &&
                currentUserId in room.memberUids &&
                !com.example.core.util.AppAndChatLockStore.isChatLocked(room.id) &&
                (room.chatType != ChatType.GROUP.name || !room.onlyAdminsCanMessage || currentUserId in room.adminUids)
        }
    }
    val existingDirectPartnerUids = remember(allChats, currentUserId) {
        allChats.filter { it.chatType == ChatType.DIRECT.name && currentUserId in it.memberUids }
            .mapNotNull { room -> room.memberUids.firstOrNull { it != currentUserId } }
            .toSet()
    }
    val selectableUsers = remember(directoryProfiles, currentUserId, existingDirectPartnerUids) {
        directoryProfiles.filter { profile ->
            profile.uid != currentUserId &&
                !profile.accountFrozen &&
                profile.uid !in existingDirectPartnerUids
        }
    }
    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase() }
    val filteredChats = remember(writableChats, normalizedQuery, currentUserId, directoryProfiles) {
        if (normalizedQuery.isEmpty()) {
            writableChats
        } else {
            writableChats.filter { room ->
                val title = resolveChatTitle(room, currentUserId, directoryProfiles).lowercase()
                title.contains(normalizedQuery)
            }
        }
    }
    val filteredUsers = remember(selectableUsers, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            selectableUsers
        } else {
            selectableUsers.filter { user ->
                user.displayName.lowercase().contains(normalizedQuery) ||
                    user.username.lowercase().contains(normalizedQuery)
            }
        }
    }
    val listState = rememberLazyListState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (messagesCount > 1) "$messagesCount Mesajı İlet" else "Mesajı İlet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onDismiss) {
                    Text("Kapat")
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Sohbet veya kişi ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("forward_sheet_search_field")
            )
            if (filteredChats.isEmpty() && filteredUsers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Eşleşen sohbet veya kişi bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .lazyListScrollbar(listState),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filteredChats.isNotEmpty()) {
                        item(key = "header_chats") {
                            Text(
                                text = "Sohbetler",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        itemsIndexed(filteredChats, key = { _, room -> "fwd_chat_${room.id}" }) { _, targetRoom ->
                            val isSelf = targetRoom.chatType == ChatType.DIRECT.name && targetRoom.memberUids == listOf(currentUserId)
                            val partnerUid = if (isSelf) null else targetRoom.memberUids.firstOrNull { it != currentUserId }
                            val partner = partnerUid?.let { id -> directoryProfiles.firstOrNull { it.uid == id } }
                            val title = resolveChatTitle(targetRoom, currentUserId, directoryProfiles)
                            val avatarUrl = when {
                                targetRoom.chatType == ChatType.GROUP.name -> targetRoom.groupPhotoUrl
                                isSelf -> targetRoom.groupPhotoUrl
                                else -> partner?.photoUrl.orEmpty()
                            }
                            Surface(
                                onClick = { onForwardToChat(targetRoom) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forward_chat_item_${targetRoom.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        photoUrl = avatarUrl,
                                        displayName = title,
                                        size = 40.dp,
                                        isOnline = false
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (partner != null) {
                                                VerifiedAccountBadge(username = partner.username, iconSize = 14.dp)
                                            }
                                        }
                                        Text(
                                            text = when {
                                                isSelf -> "Kendime mesaj"
                                                targetRoom.chatType == ChatType.GROUP.name -> "Grup • ${targetRoom.memberUids.size} üye"
                                                partner != null -> "@${partner.username}"
                                                else -> "Sohbet"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                        contentDescription = "İlet",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (filteredUsers.isNotEmpty()) {
                        item(key = "header_users") {
                            Text(
                                text = "Kullanıcılar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }
                        itemsIndexed(filteredUsers, key = { _, user -> "fwd_user_${user.uid}" }) { _, user ->
                            Surface(
                                onClick = { onForwardToUser(user) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forward_user_item_${user.uid}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        photoUrl = user.photoUrl,
                                        displayName = user.displayName.ifBlank { user.username },
                                        size = 40.dp,
                                        isOnline = false
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = user.displayName.ifBlank { user.username },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            VerifiedAccountBadge(username = user.username, iconSize = 14.dp)
                                        }
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                        contentDescription = "İlet",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


