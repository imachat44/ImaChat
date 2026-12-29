package com.example.features.channels

import androidx.core.net.toUri

import android.net.Uri
import java.io.File
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import com.example.features.chat.ChatLinkUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.Channel
import com.example.core.model.ChannelMessage
import com.example.core.model.ChannelSenderMode
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.model.isModerationRestricted
import com.example.core.model.isOfficialImaChatChannel
import com.example.core.model.safeEnum
import com.example.features.admin.ChannelModerationPill
import com.example.core.util.DateFormatUtils
import com.example.core.util.InviteLinkUtils
import com.example.core.util.MediaUtils
import com.example.features.common.ChannelInviteLinkCard
import com.example.features.common.shareInviteLink
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.EmptyStateView
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.material.icons.rounded.PhotoCamera
import com.example.core.util.MediaAlbumMeta
import com.example.ui.components.DialogImeBackHandler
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
import com.example.ui.components.isOfficialVerifiedUsername
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelDetailScreen(
    channelId: String,
    channelViewModel: ChannelViewModel,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val uid = channelViewModel.currentUserId

    LaunchedEffect(channelId) {
        channelViewModel.openChannel(channelId)
    }

    ImeAwareBackHandler(onBack = onBack)

    val channel by channelViewModel.activeChannel.collectAsStateWithLifecycle()
    val messagesState by channelViewModel.activeMessages.collectAsStateWithLifecycle()
    val subscriptions by channelViewModel.subscriptions.collectAsStateWithLifecycle()

    val isJoined = remember(subscriptions, channelId) {
        subscriptions.any { it.channelId == channelId }
    }
    val isAdmin = channel?.let { uid in it.adminUids } == true
    val isOwner = channel?.ownerUid == uid
    val isOfficialImaChat = isOfficialVerifiedUsername(myProfile?.username)
    val canDeleteChannel = isOwner || isOfficialImaChat
    val isRestricted = channel?.isModerationRestricted() == true

    var hadLoadedChannel by remember(channelId) { mutableStateOf(false) }
    LaunchedEffect(channel) {
        if (channel != null) {
            hadLoadedChannel = true
        } else if (hadLoadedChannel) {
            onBack()
        }
    }

    var inputText by rememberSaveable { mutableStateOf("") }
    var selectedPhotoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingCameraOutputUri by remember { mutableStateOf<Uri?>(null) }
    var pendingFileUrl by rememberSaveable { mutableStateOf("") }
    var pendingFileName by rememberSaveable { mutableStateOf("") }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var isUpdatingInviteLink by remember { mutableStateOf(false) }
    var viewerAlbumState by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var editingMessage by remember { mutableStateOf<ChannelMessage?>(null) }
    var pendingDeleteAlbumConfirm by remember { mutableStateOf<List<ChannelMessage>?>(null) }

    val pendingAlbumUploadsAll by channelViewModel.pendingAlbumUploads.collectAsStateWithLifecycle()
    val channelPendingUploads = remember(pendingAlbumUploadsAll, channelId) {
        pendingAlbumUploadsAll.filter { it.targetId == channelId }
    }

    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val groupedItems = remember(messages) {
        MediaAlbumMeta.groupItems(
            items = messages,
            idProvider = { it.id },
            mediaNameProvider = { it.mediaName },
            isEligibleForAlbum = { msg ->
                msg.mediaUrl.isNotBlank() && MediaAlbumMeta.isAlbum(msg.mediaName)
            },
            groupOwnerProvider = { it.senderUid },
            captionProvider = { it.text },
            timestampProvider = { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        )
    }

    LaunchedEffect(groupedItems.size, channelPendingUploads.size) {
        val total = groupedItems.size + channelPendingUploads.size
        if (total > 0) {
            val offset = if (channel != null) 1 else 0
            listState.animateScrollToItem((total + offset - 1).coerceAtLeast(0))
        }
    }

    val scope = rememberCoroutineScope()
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MediaAlbumMeta.MAX_ALBUM_PHOTOS)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            pendingFileUrl = ""
            pendingFileName = ""
            val combined = (selectedPhotoUris + uris).distinct().take(MediaAlbumMeta.MAX_ALBUM_PHOTOS)
            if (selectedPhotoUris.size + uris.size > MediaAlbumMeta.MAX_ALBUM_PHOTOS) {
                Toast.makeText(
                    context,
                    "Tek seferde en fazla ${MediaAlbumMeta.MAX_ALBUM_PHOTOS} fotoğraf gönderebilirsiniz.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            selectedPhotoUris = combined
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val outUri = pendingCameraOutputUri
        pendingCameraOutputUri = null
        if (success && outUri != null) {
            pendingFileUrl = ""
            pendingFileName = ""
            if (selectedPhotoUris.size >= MediaAlbumMeta.MAX_ALBUM_PHOTOS) {
                Toast.makeText(
                    context,
                    "Tek seferde en fazla ${MediaAlbumMeta.MAX_ALBUM_PHOTOS} fotoğraf gönderebilirsiniz.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                selectedPhotoUris = selectedPhotoUris + outUri
            }
        }
    }

    val launchChannelCamera: () -> Unit = {
        runCatching {
            val file = File(context.cacheDir, "channel_cam_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraOutputUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Kamera başlatılamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchChannelCamera()
        } else {
            Toast.makeText(context, "Kamera izni gerekli.", Toast.LENGTH_SHORT).show()
        }
    }

    val openCameraWithPermission: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) launchChannelCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                val copied = MediaUtils.copyMediaToAppCache(context, uri, "doc") ?: return@withContext null
                val (fileUriStr, name) = copied
                val pathStr = fileUriStr.toUri().path
                val file = pathStr?.let { File(it) }
                if (file == null || !file.exists()) return@withContext null
                val mime = context.contentResolver.getType(uri) ?: MediaUtils.guessMimeFromName(name)
                val dataUrl = MediaUtils.encodeFileToDataUrl(file, mime)
                if (dataUrl == null) "TOO_LARGE" to name else dataUrl to name
            }
            when {
                prepared == null -> Toast.makeText(context, "Dosya yüklenemedi.", Toast.LENGTH_SHORT).show()
                prepared.first == "TOO_LARGE" -> Toast.makeText(
                    context,
                    "Dosya çok büyük. Lütfen 650 KB altındaki dosyaları gönderin.",
                    Toast.LENGTH_LONG
                ).show()
                else -> {
                    selectedPhotoUris = emptyList()
                    pendingFileUrl = prepared.first
                    pendingFileName = prepared.second
                }
            }
        }
    }

    val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("channel_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showSettingsSheet = true }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.8.dp,
                                        brush = Brush.linearGradient(listOf(PrimaryBlue, Turquoise)),
                                        shape = CircleShape
                                    )
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ChannelAvatar(
                                    channel = channel,
                                    size = 38.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = channel?.name ?: strings.channelsTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VerifiedAccountBadge(
                                        username = if (channel?.isOfficialImaChatChannel() == true) "imachat" else null,
                                        iconSize = 16.dp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = null,
                                        tint = Turquoise,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${channel?.subscribersCount ?: 0} ${strings.subscribersLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Turquoise
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        val activeCh = channel
                        if (activeCh != null && !isJoined && !isOwner && !isRestricted) {
                            Button(
                                onClick = { channelViewModel.joinChannel(activeCh) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(strings.joinChannel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (activeCh != null && !isRestricted && (isAdmin || activeCh.inviteCode.isNotBlank())) {
                            TonalActionIconButton(
                                icon = Icons.Rounded.Share,
                                contentDescription = "Kanal bağlantısını paylaş",
                                onClick = {
                                    val existing = activeCh.inviteCode.trim()
                                    if (existing.length in 8..32) {
                                        val url = InviteLinkUtils.buildChannelUrl(existing)
                                        shareInviteLink(
                                            context,
                                            "Kanal bağlantısını paylaş",
                                            "İmaChat'te \"${activeCh.name}\" kanalına katıl:\n$url"
                                        )
                                    } else if (isAdmin && !isUpdatingInviteLink) {
                                        isUpdatingInviteLink = true
                                        channelViewModel.createOrGetChannelInvite(
                                            channel = activeCh,
                                            onResult = { inv ->
                                                isUpdatingInviteLink = false
                                                val url = InviteLinkUtils.buildChannelUrl(inv.inviteCode)
                                                shareInviteLink(
                                                    context,
                                                    "Kanal bağlantısını paylaş",
                                                    "İmaChat'te \"${activeCh.name}\" kanalına katıl:\n$url"
                                                )
                                            },
                                            onError = { err ->
                                                isUpdatingInviteLink = false
                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("channel_share_topbar_button")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        TonalActionIconButton(
                            icon = if (isAdmin) Icons.Rounded.Tune else Icons.Rounded.Info,
                            contentDescription = strings.settingsTitle,
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("channel_settings_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val activeChForNotice = channel
            if (activeChForNotice != null && isRestricted) {
                Surface(
                    color = ErrorRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ChannelModerationPill(channel = activeChForNotice)
                        if (activeChForNotice.moderationReason.isNotBlank()) {
                            Text(
                                text = "Sebep: ${activeChForNotice.moderationReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRed
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                PrimaryBlue.copy(alpha = if (isDarkBg) 0.06f else 0.045f),
                                Color.Transparent,
                                Turquoise.copy(alpha = if (isDarkBg) 0.04f else 0.03f)
                            )
                        )
                    )
            ) {
                when (val state = messagesState) {
                    is UiState.Loading -> SkeletonListPlaceholder(count = 5)
                    is UiState.Error -> EmptyStateView(
                        icon = Icons.Rounded.Campaign,
                        title = strings.channelsTitle,
                        subtitle = state.message
                    )
                    is UiState.Success -> {
                        if (groupedItems.isEmpty() && channelPendingUploads.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                channel?.let { ch ->
                                    ChannelBroadcastIntroCard(
                                        channel = ch,
                                        subscribersLabel = strings.subscribersLabel,
                                        postsCount = 0
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = PrimaryBlue.copy(alpha = 0.09f),
                                    border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isAdmin) {
                                                "İlk kanal paylaşımınızı aşağıdan gönderebilirsiniz."
                                            } else {
                                                strings.channelOnlyAdminsPost
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .lazyListScrollbar(listState),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                channel?.let { ch ->
                                    item(key = "channel_intro_header") {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            ChannelBroadcastIntroCard(
                                                channel = ch,
                                                subscribersLabel = strings.subscribersLabel,
                                                postsCount = groupedItems.size
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                                border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.18f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.VisibilityOff,
                                                        contentDescription = null,
                                                        tint = PrimaryBlue,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = strings.channelPrivacyNotice,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                items(groupedItems.size, key = { groupedItems[it].stableKey }) { index ->
                                    val entry = groupedItems[index]
                                    val currentTs = when (entry) {
                                        is MediaAlbumMeta.GroupedMediaItem.Single -> entry.item.createdAt
                                        is MediaAlbumMeta.GroupedMediaItem.Album -> entry.items.firstOrNull()?.createdAt
                                    }
                                    val prevTs = if (index > 0) {
                                        when (val prev = groupedItems[index - 1]) {
                                            is MediaAlbumMeta.GroupedMediaItem.Single -> prev.item.createdAt
                                            is MediaAlbumMeta.GroupedMediaItem.Album -> prev.items.firstOrNull()?.createdAt
                                        }
                                    } else null
                                    val currentDateLabel = DateFormatUtils.formatDateSeparator(currentTs)
                                    val prevDateLabel = if (index > 0) DateFormatUtils.formatDateSeparator(prevTs) else ""
                                    val showDatePill = currentDateLabel.isNotBlank() && currentDateLabel != prevDateLabel

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (showDatePill) {
                                            ChannelDateSeparatorPill(label = currentDateLabel)
                                        }
                                        when (entry) {
                                            is MediaAlbumMeta.GroupedMediaItem.Single -> {
                                                val msg = entry.item
                                                val myReactions by remember(channelId, msg.id) {
                                                    channelViewModel.observeMyReactions(channelId, msg.id)
                                                }.collectAsStateWithLifecycle(initialValue = emptySet())

                                                ChannelMessageCard(
                                                    message = msg,
                                                    albumMessages = listOf(msg),
                                                    albumCaption = msg.text,
                                                    channel = channel,
                                                    channelName = channel?.name ?: "",
                                                    channelPhotoUrl = channel?.photoUrl,
                                                    isAdmin = isAdmin,
                                                    canEdit = isAdmin && !isRestricted,
                                                    myReactions = myReactions,
                                                    onToggleReaction = { emoji ->
                                                        channelViewModel.toggleReaction(channelId, msg.id, emoji)
                                                    },
                                                    onEdit = { editingMessage = msg },
                                                    onDelete = {
                                                        channelViewModel.deleteMessage(channelId, msg.id)
                                                    },
                                                    onOpenAlbumPhoto = { _ ->
                                                        viewerAlbumState = "single:${msg.id}" to 0
                                                    }
                                                )
                                            }
                                            is MediaAlbumMeta.GroupedMediaItem.Album -> {
                                                val primaryMsg = entry.items.first()
                                                val myReactions by remember(channelId, primaryMsg.id) {
                                                    channelViewModel.observeMyReactions(channelId, primaryMsg.id)
                                                }.collectAsStateWithLifecycle(initialValue = emptySet())

                                                ChannelMessageCard(
                                                    message = primaryMsg,
                                                    albumMessages = entry.items,
                                                    albumCaption = entry.caption,
                                                    channel = channel,
                                                    channelName = channel?.name ?: "",
                                                    channelPhotoUrl = channel?.photoUrl,
                                                    isAdmin = isAdmin,
                                                    canEdit = isAdmin && !isRestricted,
                                                    myReactions = myReactions,
                                                    onToggleReaction = { emoji ->
                                                        channelViewModel.toggleReaction(channelId, primaryMsg.id, emoji)
                                                    },
                                                    onEdit = {
                                                        editingMessage = entry.items.firstOrNull { it.text.isNotBlank() } ?: primaryMsg
                                                    },
                                                    onDelete = {
                                                        if (entry.items.size > 1) {
                                                            pendingDeleteAlbumConfirm = entry.items
                                                        } else {
                                                            channelViewModel.deleteMessage(channelId, primaryMsg.id)
                                                        }
                                                    },
                                                    onOpenAlbumPhoto = { photoIdx ->
                                                        viewerAlbumState = "album:${entry.albumId}" to photoIdx
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                items(channelPendingUploads, key = { "pending_${it.albumId}" }) { upload ->
                                    PhotoAlbumUploadBubble(
                                        upload = upload,
                                        alignEnd = true,
                                        onRetryFailed = {
                                            val activeCh = channel
                                            if (activeCh != null && myProfile != null) {
                                                channelViewModel.retryFailedAlbumUpload(
                                                    albumId = upload.albumId,
                                                    channel = activeCh,
                                                    senderProfile = myProfile,
                                                    context = context
                                                )
                                            }
                                        },
                                        onDismiss = {
                                            channelViewModel.dismissPendingAlbumUpload(upload.albumId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin && channel != null && myProfile != null && !isRestricted) {
                val activeCh = channel!!
                val senderMode = safeEnum(activeCh.senderDisplayMode, ChannelSenderMode.HIDDEN)
                val activeSenderHint = when (senderMode) {
                    ChannelSenderMode.HIDDEN -> strings.senderModeHidden
                    ChannelSenderMode.CUSTOM -> activeCh.customSenderName.ifBlank { strings.senderModeCustom }
                    ChannelSenderMode.ADMIN_NAME -> myProfile.displayName.ifBlank { myProfile.username }
                }

                AnimatedVisibility(visible = selectedPhotoUris.isNotEmpty()) {
                    PhotoAlbumSelectionBar(
                        selectedUris = selectedPhotoUris,
                        onRemoveAt = { removeIdx ->
                            selectedPhotoUris = selectedPhotoUris.filterIndexed { i, _ -> i != removeIdx }
                        },
                        onAddMore = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenCamera = openCameraWithPermission,
                        onClearAll = { selectedPhotoUris = emptyList() }
                    )
                }

                AnimatedVisibility(visible = pendingFileName.isNotBlank() && selectedPhotoUris.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = PrimaryBlue)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = pendingFileName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                pendingFileUrl = ""
                                pendingFileName = ""
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close)
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PrimaryBlue.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.22f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${strings.senderModeLabel}: $activeSenderHint",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryBlue
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 10.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("channel_attach_photos_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = strings.photo, tint = PrimaryBlue)
                            }
                            IconButton(
                                onClick = openCameraWithPermission,
                                modifier = Modifier.testTag("channel_camera_button")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Kamera", tint = PrimaryBlue)
                            }
                            IconButton(
                                onClick = {
                                    filePicker.launch(arrayOf("*/*"))
                                },
                                modifier = Modifier.testTag("channel_attach_file_button")
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = "Dosya", tint = Turquoise)
                            }
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        if (selectedPhotoUris.isNotEmpty()) "Açıklama ekle..."
                                        else "Duyuru veya mesaj yaz..."
                                    )
                                },
                                maxLines = 4,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (isDarkBg) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    unfocusedContainerColor = if (isDarkBg) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    focusedBorderColor = PrimaryBlue.copy(alpha = 0.7f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("channel_message_input")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = {
                                    when {
                                        selectedPhotoUris.isNotEmpty() -> {
                                            channelViewModel.sendPhotoAlbum(
                                                channel = activeCh,
                                                senderProfile = myProfile,
                                                uris = selectedPhotoUris,
                                                caption = inputText,
                                                context = context
                                            )
                                            inputText = ""
                                            selectedPhotoUris = emptyList()
                                        }
                                        inputText.isNotBlank() || pendingFileUrl.isNotBlank() -> {
                                            channelViewModel.sendMessage(
                                                channel = activeCh,
                                                senderProfile = myProfile,
                                                text = inputText,
                                                mediaUrl = pendingFileUrl,
                                                mediaName = pendingFileName
                                            )
                                            inputText = ""
                                            pendingFileUrl = ""
                                            pendingFileName = ""
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("channel_send_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = strings.send,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isRestricted) {
                                ErrorRed.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isRestricted) ErrorRed.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = if (isRestricted) ErrorRed else PrimaryBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRestricted) {
                                        "Bu kanal @imachat tarafından kısıtlandığı için şu anda yeni paylaşım yapılamaz."
                                    } else {
                                        strings.channelOnlyAdminsPost
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isRestricted) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet && channel != null) {
        ChannelSettingsSheet(
            channel = channel!!,
            isAdmin = isAdmin && !isRestricted,
            isOwner = isOwner,
            canDeleteChannel = canDeleteChannel,
            isJoined = isJoined,
            myProfile = myProfile,
            directoryProfiles = directoryProfiles,
            onDismiss = { showSettingsSheet = false },
            onSaveSettings = { name, desc, photo, showSug, mode, alias ->
                channelViewModel.updateChannelSettings(channel!!, name, desc, photo, showSug, mode, alias)
                showSettingsSheet = false
            },
            onAddAdmin = { profile ->
                channelViewModel.addAdmin(channel!!, profile)
            },
            onRemoveAdmin = { targetUid ->
                channelViewModel.removeAdmin(channel!!, targetUid)
            },
            onJoin = {
                channelViewModel.joinChannel(channel!!)
            },
            onLeave = {
                channelViewModel.leaveChannel(channel!!)
                showSettingsSheet = false
            },
            onDeleteChannel = {
                channelViewModel.deleteChannel(
                    channel = channel!!,
                    isOfficialImaChat = isOfficialImaChat,
                    onDeleted = {
                        showSettingsSheet = false
                        onBack()
                    }
                )
            },
            isUpdatingInviteLink = isUpdatingInviteLink,
            onCreateInviteLink = {
                val activeCh = channel ?: return@ChannelSettingsSheet
                isUpdatingInviteLink = true
                channelViewModel.createOrGetChannelInvite(
                    channel = activeCh,
                    onResult = { isUpdatingInviteLink = false },
                    onError = { err ->
                        isUpdatingInviteLink = false
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                )
            },
            onResetInviteLink = {
                val activeCh = channel ?: return@ChannelSettingsSheet
                isUpdatingInviteLink = true
                channelViewModel.resetChannelInvite(
                    channel = activeCh,
                    onResult = { isUpdatingInviteLink = false },
                    onError = { err ->
                        isUpdatingInviteLink = false
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }

    viewerAlbumState?.let { (viewerKey, initialIndex) ->
        val canDeleteInChannel = (isAdmin || isOwner || isOfficialImaChat)
        val liveAlbumMessages = remember(groupedItems, messages, viewerKey) {
            when {
                viewerKey.startsWith("album:") -> {
                    val albId = viewerKey.removePrefix("album:")
                    groupedItems.filterIsInstance<MediaAlbumMeta.GroupedMediaItem.Album<ChannelMessage>>()
                        .firstOrNull { it.albumId == albId }
                        ?.items
                        .orEmpty()
                }
                viewerKey.startsWith("single:") -> {
                    val msgId = viewerKey.removePrefix("single:")
                    messages.filter { it.id == msgId }
                }
                else -> emptyList()
            }
        }
        val viewerCaption = remember(liveAlbumMessages) {
            liveAlbumMessages.firstOrNull { it.text.isNotBlank() }?.text.orEmpty()
        }
        val viewerPhotos = remember(liveAlbumMessages, canDeleteInChannel) {
            liveAlbumMessages.map { msg ->
                val info = MediaAlbumMeta.parse(msg.mediaName)
                PhotoAlbumViewerItem(
                    id = msg.id,
                    mediaUrl = msg.mediaUrl,
                    mediaName = MediaAlbumMeta.displayLabel(msg.mediaName),
                    caption = msg.text,
                    aspectRatio = info?.aspectRatio ?: 1f,
                    canDelete = canDeleteInChannel
                )
            }
        }

        if (viewerPhotos.isEmpty()) {
            LaunchedEffect(Unit) { viewerAlbumState = null }
        } else {
            PhotoAlbumFullscreenViewerDialog(
                photos = viewerPhotos,
                initialIndex = initialIndex,
                albumCaption = viewerCaption,
                onDismiss = { viewerAlbumState = null },
                onDeletePhoto = { item ->
                    val activeCh = channel
                    val targetMsg = liveAlbumMessages.firstOrNull { it.id == item.id }
                    if (activeCh != null && targetMsg != null) {
                        if (liveAlbumMessages.size > 1) {
                            channelViewModel.deleteAlbumPhoto(activeCh, targetMsg, liveAlbumMessages)
                        } else {
                            channelViewModel.deleteMessage(activeCh.id, targetMsg.id)
                            viewerAlbumState = null
                        }
                    }
                },
                onDownloadPhoto = { item ->
                    scope.launch {
                        val res = withContext(Dispatchers.IO) {
                            MediaUtils.saveChatMediaToGallery(
                                context = context,
                                mediaUrl = item.mediaUrl,
                                isVideo = false,
                                suggestedName = item.mediaName
                            )
                        }
                        Toast.makeText(
                            context,
                            res.fold(
                                onSuccess = { "Fotoğraf galeriye kaydedildi." },
                                onFailure = { it.message ?: "Fotoğraf indirilemedi." }
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    }

    pendingDeleteAlbumConfirm?.let { albumToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAlbumConfirm = null },
            title = { Text("Fotoğraf Grubunu Sil", fontWeight = FontWeight.Bold, color = ErrorRed) },
            text = {
                Text(
                    "Bu gruptaki ${albumToDelete.size} fotoğrafın tamamını silmek istediğinize emin misiniz? Tek tek silmek için fotoğrafı büyütüp silme simgesine dokunabilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteAlbumConfirm = null
                        albumToDelete.forEach { m ->
                            channelViewModel.deleteMessage(channelId, m.id)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Tümünü Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAlbumConfirm = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    val messageToEdit = editingMessage
    val activeChForEdit = channel
    if (messageToEdit != null && activeChForEdit != null) {
        var editedText by rememberSaveable(messageToEdit.id) { mutableStateOf(messageToEdit.text) }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            properties = nonDismissingDialogProperties(),
            title = { Text("Kanal Mesajını Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogImeBackHandler(onDismiss = { editingMessage = null })
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        label = { Text("Mesaj metni") },
                        minLines = 2,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_channel_message_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        channelViewModel.editMessage(activeChForEdit, messageToEdit, editedText)
                        editingMessage = null
                    },
                    enabled = editedText.trim().isNotEmpty() || messageToEdit.mediaUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.testTag("save_edited_channel_message_button")
                ) {
                    Text(strings.save, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelSettingsSheet(
    channel: Channel,
    isAdmin: Boolean,
    isOwner: Boolean,
    canDeleteChannel: Boolean,
    isJoined: Boolean,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onSaveSettings: (
        name: String,
        description: String,
        photoUrl: String,
        showInSuggestions: Boolean,
        senderMode: ChannelSenderMode,
        customSenderName: String
    ) -> Unit,
    onAddAdmin: (PublicProfile) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onDeleteChannel: () -> Unit,
    isUpdatingInviteLink: Boolean = false,
    onCreateInviteLink: () -> Unit = {},
    onResetInviteLink: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var name by rememberSaveable(channel.id) { mutableStateOf(channel.name) }
    var description by rememberSaveable(channel.id) { mutableStateOf(channel.description) }
    var photoUrl by rememberSaveable(channel.id) { mutableStateOf(channel.photoUrl) }
    var showInSuggestions by rememberSaveable(channel.id) { mutableStateOf(channel.showInSuggestions) }
    var senderMode by rememberSaveable(channel.id) {
        mutableStateOf(safeEnum(channel.senderDisplayMode, ChannelSenderMode.HIDDEN))
    }
    var customAlias by rememberSaveable(channel.id) { mutableStateOf(channel.customSenderName) }
    var adminSearch by rememberSaveable { mutableStateOf("") }
    var focusedField by remember { mutableStateOf(0) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { picked ->
            scope.launch {
                val dataUrl = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, picked, maxDimension = 512)
                }
                if (dataUrl != null) {
                    photoUrl = dataUrl
                } else {
                    Toast.makeText(context, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            if (isAdmin) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${channel.name} • ${strings.settingsTitle}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    VerifiedAccountBadge(
                        username = if (channel.isOfficialImaChatChannel()) "imachat" else null,
                        iconSize = 18.dp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ChannelAvatar(
                            channel = channel,
                            overridePhotoUrl = photoUrl,
                            size = 64.dp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = strings.photo,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text(strings.channelName) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { if (it.isFocused) focusedField = 0 }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 400) description = it },
                    label = { Text(strings.channelDescription) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) focusedField = 1 }
                )

                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.showInSuggestionsLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.showInSuggestionsSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showInSuggestions,
                            onCheckedChange = { showInSuggestions = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.senderModeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SenderModeOptionRow(
                        title = strings.senderModeHidden,
                        selected = senderMode == ChannelSenderMode.HIDDEN,
                        onClick = { senderMode = ChannelSenderMode.HIDDEN }
                    )
                    SenderModeOptionRow(
                        title = strings.senderModeCustom,
                        selected = senderMode == ChannelSenderMode.CUSTOM,
                        onClick = { senderMode = ChannelSenderMode.CUSTOM }
                    )
                    SenderModeOptionRow(
                        title = strings.senderModeAdminName,
                        selected = senderMode == ChannelSenderMode.ADMIN_NAME,
                        onClick = { senderMode = ChannelSenderMode.ADMIN_NAME }
                    )
                }

                if (senderMode == ChannelSenderMode.CUSTOM) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customAlias,
                        onValueChange = { if (it.length <= 60) customAlias = it },
                        label = { Text(strings.customChannelAliasLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { if (it.isFocused) focusedField = 2 }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onSaveSettings(
                            name,
                            description,
                            photoUrl,
                            showInSuggestions,
                            senderMode,
                            if (senderMode == ChannelSenderMode.CUSTOM) {
                                customAlias.ifBlank { name.trim() }
                            } else ""
                        )
                    },
                    enabled = name.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(14.dp))
                ChannelInviteLinkCard(
                    channelName = channel.name,
                    inviteCode = channel.inviteCode,
                    canManage = isAdmin,
                    isBusy = isUpdatingInviteLink,
                    onCreateLink = onCreateInviteLink,
                    onResetLink = onResetInviteLink
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.channelAdmins,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                val allKnownProfiles = remember(directoryProfiles, myProfile) {
                    buildList {
                        myProfile?.let { add(it) }
                        addAll(directoryProfiles)
                    }.associateBy { it.uid }
                }

                channel.adminUids.forEach { adminUid ->
                    val adminProfile = allKnownProfiles[adminUid]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            photoUrl = adminProfile?.photoUrl,
                            displayName = adminProfile?.displayName ?: "Yönetici",
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = adminProfile?.displayName ?: adminUid.take(8),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                VerifiedAccountBadge(username = adminProfile?.username, iconSize = 15.dp)
                            }
                            if (!adminProfile?.username.isNullOrBlank()) {
                                Text(
                                    text = "@${adminProfile.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (adminUid == channel.ownerUid) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PrimaryBlue.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = strings.adminBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            TextButton(onClick = { onRemoveAdmin(adminUid) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonRemove,
                                    contentDescription = strings.removeAdmin,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.addAdmin,
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = adminSearch,
                    onValueChange = { adminSearch = it },
                    placeholder = { Text(strings.searchUsers) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) focusedField = 3 }
                )
                Spacer(modifier = Modifier.height(8.dp))

                val candidateAdmins = remember(directoryProfiles, channel.adminUids, adminSearch) {
                    val trimmedSearch = adminSearch.trim()
                    directoryProfiles
                        .filter { it.uid !in channel.adminUids }
                        .filter {
                            trimmedSearch.isEmpty() ||
                                it.displayName.contains(trimmedSearch, ignoreCase = true) ||
                                it.username.contains(trimmedSearch, ignoreCase = true)
                        }
                        .take(5)
                }
                candidateAdmins.forEach { candidate ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAddAdmin(candidate) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            photoUrl = candidate.photoUrl,
                            displayName = candidate.displayName,
                            size = 36.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(candidate.displayName, style = MaterialTheme.typography.bodyMedium)
                                VerifiedAccountBadge(username = candidate.username, iconSize = 14.dp)
                            }
                            Text(
                                text = "@${candidate.username}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.PersonAdd, contentDescription = strings.addAdmin, tint = PrimaryBlue)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChannelAvatar(
                        channel = channel,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            VerifiedAccountBadge(
                                username = if (channel.isOfficialImaChatChannel()) "imachat" else null,
                                iconSize = 18.dp
                            )
                        }
                        Text(
                            text = "${channel.subscribersCount} ${strings.subscribersLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Turquoise
                        )
                    }
                }
                if (channel.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = channel.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PrimaryBlue.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = PrimaryBlue
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.channelPrivacyNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (channel.inviteCode.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    ChannelInviteLinkCard(
                        channelName = channel.name,
                        inviteCode = channel.inviteCode,
                        canManage = false,
                        isBusy = false,
                        onCreateLink = {},
                        onResetLink = {}
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                if (isJoined) {
                    OutlinedButton(
                        onClick = onLeave,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.leaveChannel)
                    }
                } else {
                    Button(
                        onClick = onJoin,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.joinChannel, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isAdmin && isJoined && !isOwner) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onLeave,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.leaveChannel)
                }
            }

            if (canDeleteChannel) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_channel_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kanalı Sil", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Kanalı Sil", fontWeight = FontWeight.Bold, color = ErrorRed) },
            text = {
                Text(
                    "\"${channel.name}\" kanalı ve tüm gönderileri kalıcı olarak silinecektir. Bu işlem geri alınamaz.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteChannel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("confirm_delete_channel_button")
                ) {
                    Text("Kanalı Sil", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
