package com.example.features.channels

import android.net.Uri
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.Channel
import com.example.core.model.ChannelSenderMode
import com.example.core.model.ChatRoom
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.model.isModerationRestricted
import com.example.core.model.isOfficialImaChatChannel
import com.example.core.util.DateFormatUtils
import com.example.core.util.MediaUtils
import com.example.features.profile.PostComposerSheet
import com.example.features.profile.ProfileViewModel
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GradientIconBadge
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.TonalActionIconButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelsScreen(
    channelViewModel: ChannelViewModel,
    isOfficialImaChat: Boolean = false,
    onOpenChannel: (String) -> Unit,
    profileViewModel: ProfileViewModel? = null,
    autoPlayPostVideos: Boolean = true,
    availableChats: List<ChatRoom> = emptyList(),
    directoryProfiles: List<PublicProfile> = emptyList(),
    selectedSectionTabOverride: Int? = null,
    onSelectSectionTab: ((Int) -> Unit)? = null,
    showChannelsSection: Boolean = true,
    showPostsSection: Boolean = true,
    onSharePostToChat: (ChatRoom, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onSharePostToUser: (PublicProfile, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onAddPostToStory: ((ProfilePost) -> Unit)? = null,
    onInspectUserProfile: (String) -> Unit = {},
    onModeratePost: ((ProfilePost) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val uid = channelViewModel.currentUserId
    val myChannelsState by channelViewModel.myChannelsState.collectAsStateWithLifecycle()
    val suggestedChannels by channelViewModel.suggestedChannels.collectAsStateWithLifecycle()
    val subscriptions by channelViewModel.subscriptions.collectAsStateWithLifecycle()

    val joinedIds = remember(subscriptions) {
        subscriptions.map { it.channelId }.toSet()
    }

    var localSelectedSectionTab by rememberSaveable { mutableIntStateOf(0) }
    val rawSelectedSectionTab = selectedSectionTabOverride ?: localSelectedSectionTab
    val selectedSectionTab = when {
        showChannelsSection && showPostsSection -> rawSelectedSectionTab.coerceIn(0, 1)
        showPostsSection && !showChannelsSection -> 1
        else -> 0
    }
    val postsOnlyMode = showPostsSection && !showChannelsSection
    val setSelectedSectionTab: (Int) -> Unit = { newTab ->
        localSelectedSectionTab = newTab
        onSelectSectionTab?.invoke(newTab)
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var showPostComposer by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteChannel by remember { mutableStateOf<Channel?>(null) }

    val listState = rememberLazyListState()

    val myChannels = (myChannelsState as? UiState.Success)?.data.orEmpty()
    val trimmedQuery = searchQuery.trim()
    val filteredMyChannels = remember(myChannels, trimmedQuery) {
        if (trimmedQuery.isEmpty()) myChannels
        else myChannels.filter {
            it.name.contains(trimmedQuery, ignoreCase = true) ||
                it.description.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val myChannelIds = remember(myChannels, joinedIds) {
        myChannels.map { it.id }.toSet() + joinedIds
    }
    val filteredSuggested = remember(suggestedChannels, myChannelIds, trimmedQuery) {
        suggestedChannels.filter { ch ->
            val matchesQuery = trimmedQuery.isEmpty() ||
                ch.name.contains(trimmedQuery, ignoreCase = true) ||
                ch.description.contains(trimmedQuery, ignoreCase = true)
            matchesQuery && (trimmedQuery.isNotEmpty() || ch.id !in myChannelIds)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientIconBadge(
                            icon = if (postsOnlyMode) Icons.Rounded.DynamicFeed else Icons.Rounded.Campaign,
                            gradientColors = listOf(PrimaryBlue, Turquoise),
                            size = 34.dp,
                            iconSize = 20.dp,
                            cornerRadius = 10.dp,
                            contentDescription = if (postsOnlyMode) "Gönderiler" else strings.channelsTitle
                    if (postsOnlyMode) {
                        Text(
                            text = "Gönderiler",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        if (postsOnlyMode) {
                    } else {
                        LiveEditableSpot(
                            key = "channelsTitle",
                            colorRole = LiveColorRole.PRIMARY,
                            shape = RoundedCornerShape(8.dp),
                            showBadge = false
                        ) {
                            Text(
                                text = strings.channelsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            LiveEditableSpot(
                                key = "channelsTitle",
                                colorRole = LiveColorRole.PRIMARY,
                                shape = RoundedCornerShape(8.dp),
                                showBadge = false
                            ) {
                                Text(
                                    text = strings.channelsTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (selectedSectionTab == 0) {
                        TonalActionIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = strings.createChannel,
                            onClick = { showCreateSheet = true },
                            modifier = Modifier.testTag("create_channel_top_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (selectedSectionTab == 0) {
                FloatingActionButton(
                    onClick = { showCreateSheet = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("create_channel_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = strings.createChannel)
                }
            } else if (selectedSectionTab == 1 && profileViewModel != null) {
                FloatingActionButton(
                    onClick = { showPostComposer = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("create_post_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Gönderi ekle")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (showChannelsSection && showPostsSection) {
                ChannelSectionPillTabs(
                    selectedTab = selectedSectionTab,
                    onSelectTab = setSelectedSectionTab
                )
            }

            val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.5f
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (selectedSectionTab == 1) "Gönderi veya kullanıcı ara..." else "Kanal ara...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = PrimaryBlue.copy(alpha = 0.85f)
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (isDarkBg) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = if (isDarkBg) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = PrimaryBlue.copy(alpha = 0.65f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedBorderColor = PrimaryBlue.copy(alpha = 0.45f),
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            if (selectedSectionTab == 1 && profileViewModel != null) {
                PublicPostsFeedTab(
                    profileViewModel = profileViewModel,
                    searchQuery = searchQuery,
                    autoPlayVideos = autoPlayPostVideos,
                    availableChats = availableChats,
                    directoryProfiles = directoryProfiles,
                    onSharePostToChat = onSharePostToChat,
                    onSharePostToUser = onSharePostToUser,
                    onAddPostToStory = onAddPostToStory,
                    onInspectUserProfile = onInspectUserProfile,
                    isOfficialImaChat = isOfficialImaChat,
                    onModeratePost = onModeratePost,
                    modifier = Modifier.weight(1f)
                )
            } else when (val state = myChannelsState) {
                is UiState.Loading -> {
                    SkeletonListPlaceholder(count = 5)
                }

                is UiState.Error -> {
                    EmptyStateView(
                        icon = Icons.Rounded.Campaign,
                        title = strings.channelsTitle,
                        subtitle = state.message
                    )
                }

                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .lazyListScrollbar(listState),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 72.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                        contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(PrimaryBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = strings.myChannels,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ChannelCountBadge(
                                    count = filteredMyChannels.size,
                                    accentColor = PrimaryBlue
                                )
                            }
                            Text(
                                text = "${strings.myChannels} · ${filteredMyChannels.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        if (filteredMyChannels.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isDarkBg) {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        Brush.linearGradient(
                                            listOf(
                                                PrimaryBlue.copy(alpha = 0.25f),
                                                Turquoise.copy(alpha = 0.22f)
                                            )
                                        )
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 24.dp),
                                            .padding(horizontal = 20.dp, vertical = 22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        GradientIconBadge(
                                            icon = Icons.Rounded.Campaign,
                                            gradientColors = listOf(PrimaryBlue, Turquoise),
                                            size = 52.dp,
                                            iconSize = 26.dp,
                                            cornerRadius = 16.dp
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = strings.noChannelsJoined,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = { showCreateSheet = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.createChannel, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredMyChannels, key = { "my_${it.id}" }) { channel ->
                                val canDelete = channel.ownerUid == uid || isOfficialImaChat
                                FollowedChannelCard(
                                    channel = channel,
                                    isAdmin = uid in channel.adminUids,
                                    canDelete = canDelete,
                                    subscribersLabel = strings.subscribersLabel,
                                    adminBadgeText = strings.adminBadge,
                                    onClick = { onOpenChannel(channel.id) },
                                    onDeleteClick = { pendingDeleteChannel = channel }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(start = 80.dp, end = 16.dp)
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Turquoise.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Explore,
                                        contentDescription = null,
                                        tint = Turquoise,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = strings.suggestedChannels,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ChannelCountBadge(
                                    count = filteredSuggested.size,
                                    accentColor = Turquoise
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "${strings.suggestedChannels} · ${filteredSuggested.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        if (filteredSuggested.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isDarkBg) {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.noSuggestedChannels,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                                Text(
                                    text = strings.noSuggestedChannels,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        } else {
                            items(filteredSuggested, key = { "sug_${it.id}" }) { channel ->
                                val isJoined = channel.id in joinedIds || uid in channel.adminUids
                                val canDelete = channel.ownerUid == uid || isOfficialImaChat
                                SuggestedChannelCard(
                                    channel = channel,
                                    isJoined = isJoined,
                                    canDelete = canDelete,
                                    joinText = strings.joinChannel,
                                    joinedText = strings.joinedChannel,
                                    subscribersLabel = strings.subscribersLabel,
                                    onOpen = { onOpenChannel(channel.id) },
                                    onJoinToggle = {
                                        if (isJoined) {
                                            onOpenChannel(channel.id)
                                        } else {
                                            channelViewModel.joinChannel(channel)
                                        }
                                    },
                                    onDeleteClick = { pendingDeleteChannel = channel }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(start = 80.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateChannelSheet(
            onDismiss = { showCreateSheet = false },
            onCreate = { name, description, photoUrl, showInSuggestions, senderMode, customSenderName ->
                channelViewModel.createChannel(
                    name = name,
                    description = description,
                    photoUrl = photoUrl,
                    showInSuggestions = showInSuggestions,
                    senderMode = senderMode,
                    customSenderName = customSenderName
                ) { createdId ->
                    showCreateSheet = false
                    onOpenChannel(createdId)
                }
            }
        )
    }

    if (showPostComposer && profileViewModel != null) {
        PostComposerSheet(
            initialImages = emptyList(),
            editingPost = null,
            candidateProfiles = directoryProfiles.filter {
                it.uid != profileViewModel.currentUserId && !it.accountFrozen
            },
            onDismiss = { showPostComposer = false },
            onSave = { title, description, images, hideLikes, hideComments, hideShares, allowComments, allowShare ->
                profileViewModel.createPost(
                    title = title,
                    description = description,
                    imageUrls = images,
                    hideLikeCount = hideLikes,
                    hideCommentCount = hideComments,
                    hideShareCount = hideShares,
                    allowComments = allowComments,
                    allowShare = allowShare
                ) {
                    showPostComposer = false
                }
            }
        )
    }

    pendingDeleteChannel?.let { targetChannel ->
        AlertDialog(
            onDismissRequest = { pendingDeleteChannel = null },
            title = { Text("Kanalı Sil", fontWeight = FontWeight.Bold, color = ErrorRed) },
            text = {
                Text(
                    "\"${targetChannel.name}\" kanalı ve tüm gönderileri kalıcı olarak silinecektir. Bu işlem geri alınamaz.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        channelViewModel.deleteChannel(
                            channel = targetChannel,
                            isOfficialImaChat = isOfficialImaChat
                        )
                        pendingDeleteChannel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("confirm_delete_channel_from_list_button")
                ) {
                    Text("Kanalı Sil", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteChannel = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun FollowedChannelCard(
    channel: Channel,
    isAdmin: Boolean,
    canDelete: Boolean,
    subscribersLabel: String,
    adminBadgeText: String,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isOfficial = channel.isOfficialImaChatChannel()
    var showMenu by remember { mutableStateOf(false) }
    val timeLabel = DateFormatUtils.formatChatListTime(channel.lastMessageAt ?: channel.createdAt)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                if (isOfficial || isAdmin) {
                    listOf(
                        PrimaryBlue.copy(alpha = if (isOfficial) 0.42f else 0.28f),
                        Turquoise.copy(alpha = if (isOfficial) 0.36f else 0.22f)
                    )
                } else {
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }
            )
        ),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_card_${channel.id}")
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("channel_card_${channel.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isOfficial) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                listOf(
                                    PrimaryBlue.copy(alpha = if (isDark) 0.12f else 0.06f),
                                    Turquoise.copy(alpha = if (isDark) 0.08f else 0.04f),
                                    Color.Transparent
                                )
                            )
                        )
                    } else Modifier
                )
        ) {
        ChannelAvatar(
            channel = channel,
            size = 50.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isOfficial || isAdmin) 2.dp else 1.dp,
                            brush = if (isOfficial || isAdmin) {
                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.outlineVariant,
                                        MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                            },
                            shape = CircleShape
                        )
                        .padding(2.5.dp),
                    contentAlignment = Alignment.Center
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ChannelAvatar(
                        channel = channel,
                        size = 51.dp
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        VerifiedAccountBadge(
                            username = if (isOfficial) "imachat" else null,
                            iconSize = 16.dp
                    VerifiedAccountBadge(
                        username = if (isOfficial) "imachat" else null,
                        iconSize = 16.dp
                    )
                    if (!channel.showInSuggestions) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        if (isAdmin) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PrimaryBlue.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = adminBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (!channel.showInSuggestions) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                if (timeLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

                    Spacer(modifier = Modifier.height(4.dp))
            Spacer(modifier = Modifier.height(2.dp))

                    if (channel.isModerationRestricted()) {
                        Text(
                            text = if (channel.moderationStatus == "CLOSED") {
                                "@imachat tarafından kapatıldı"
                            } else {
                                "Erişim Engelli (${channel.moderationDurationLabel})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorRed,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
            if (channel.isModerationRestricted()) {
                Text(
                    text = if (channel.moderationStatus == "CLOSED") {
                        "@imachat tarafından kapatıldı"
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (channel.lastMessageText.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = PrimaryBlue.copy(alpha = 0.72f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = channel.lastMessageText.ifBlank {
                                    channel.description.ifBlank { "${channel.subscribersCount} $subscribersLabel" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Turquoise.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = Turquoise,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${channel.subscribersCount} $subscribersLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = Turquoise,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        "Erişim Engelli (${channel.moderationDurationLabel})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val preview = channel.lastMessageText.ifBlank { channel.description }
                val meta = buildString {
                    append("${channel.subscribersCount} $subscribersLabel")
                    if (isAdmin) append(" · $adminBadgeText")
                }
                Text(
                    text = if (preview.isNotBlank()) preview else meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (preview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

                        val timeLabel = DateFormatUtils.formatChatListTime(channel.lastMessageAt ?: channel.createdAt)
                        if (timeLabel.isNotBlank()) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        if (canDelete) {
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("channel_delete_${channel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Kanal seçenekleri",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Kanalı sil", color = ErrorRed) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = ErrorRed
                            )
                        },
                        onClick = {
                            showMenu = false
                            onDeleteClick()
                        }
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("channel_delete_${channel.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Kanalı sil",
                            tint = ErrorRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestedChannelCard(
    channel: Channel,
    isJoined: Boolean,
    canDelete: Boolean,
    joinText: String,
    joinedText: String,
    subscribersLabel: String,
    onOpen: () -> Unit,
    onJoinToggle: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isOfficial = channel.isOfficialImaChatChannel()
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Turquoise.copy(alpha = 0.28f),
                    PrimaryBlue.copy(alpha = 0.20f)
                )
            )
        ),
        shadowElevation = if (isDark) 0.dp else 1.5.dp,
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("suggested_channel_${channel.id}")
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("suggested_channel_${channel.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle discovery gradient accent line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Turquoise.copy(alpha = 0.8f), PrimaryBlue.copy(alpha = 0.8f))
                        )
                    )
        ChannelAvatar(
            channel = channel,
            size = 50.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                VerifiedAccountBadge(
                    username = if (isOfficial) "imachat" else null,
                    iconSize = 16.dp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = channel.description.ifBlank { "${channel.subscribersCount} $subscribersLabel" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (channel.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${channel.subscribersCount} $subscribersLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
        Spacer(modifier = Modifier.width(8.dp))

        if (isJoined) {
            OutlinedButton(
                onClick = onOpen,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 40.dp)
            ) {
                Box(
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    joinedText,
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryBlue
                )
            }
        } else {
            Button(
                onClick = onJoinToggle,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 40.dp)
            ) {
                Text(
                    joinText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (canDelete) {
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(listOf(Turquoise, PrimaryBlue)),
                            shape = CircleShape
                        )
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                        .size(48.dp)
                        .testTag("suggested_channel_delete_${channel.id}")
                ) {
                    ChannelAvatar(
                        channel = channel,
                        size = 50.dp
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Kanal seçenekleri",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        VerifiedAccountBadge(
                            username = if (isOfficial) "imachat" else null,
                            iconSize = 16.dp
                        )
                    }
                    if (channel.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = channel.description,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Turquoise.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Kanalı sil", color = ErrorRed) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = Turquoise,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${channel.subscribersCount} $subscribersLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Turquoise,
                                fontWeight = FontWeight.SemiBold
                                tint = ErrorRed
                            )
                        },
                        onClick = {
                            showMenu = false
                            onDeleteClick()
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isJoined) {
                    OutlinedButton(
                        onClick = onOpen,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Turquoise,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(joinedText, style = MaterialTheme.typography.labelMedium, color = Turquoise)
                    }
                } else {
                    Button(
                        onClick = onJoinToggle,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Text(joinText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("suggested_channel_delete_${channel.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Kanalı sil",
                            tint = ErrorRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateChannelSheet(
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        description: String,
        photoUrl: String,
        showInSuggestions: Boolean,
        senderMode: ChannelSenderMode,
        customSenderName: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var photoDataUrl by rememberSaveable { mutableStateOf("") }
    var showInSuggestions by rememberSaveable { mutableStateOf(true) }
    var senderMode by rememberSaveable { mutableStateOf(ChannelSenderMode.HIDDEN) }
    var customSenderName by rememberSaveable { mutableStateOf("") }
    var focusedField by remember { mutableStateOf(0) }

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
                    photoDataUrl = dataUrl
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientIconBadge(
                    icon = Icons.Rounded.Campaign,
                    gradientColors = listOf(PrimaryBlue, Turquoise),
                    size = 40.dp,
                    iconSize = 22.dp,
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = strings.createChannel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(PrimaryBlue.copy(alpha = 0.2f), Turquoise.copy(alpha = 0.2f))
                            )
                        )
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoDataUrl.isNotBlank()) {
                        UserAvatar(
                            photoUrl = photoDataUrl,
                            displayName = name.ifBlank { "K" },
                            size = 68.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = strings.photo,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text(strings.channelName) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { if (it.isFocused) focusedField = 0 }
                        .testTag("channel_name_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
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
                    .testTag("channel_description_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = showInSuggestions,
                        onCheckedChange = { showInSuggestions = it },
                        modifier = Modifier.testTag("channel_suggestions_switch")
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
                    value = customSenderName,
                    onValueChange = { if (it.length <= 60) customSenderName = it },
                    label = { Text(strings.customChannelAliasLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) focusedField = 2 }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    onCreate(
                        name,
                        description,
                        photoDataUrl,
                        showInSuggestions,
                        senderMode,
                        if (senderMode == ChannelSenderMode.CUSTOM) {
                            customSenderName.ifBlank { name.trim() }
                        } else ""
                    )
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("channel_create_submit_button")
            ) {
                Text(strings.createChannel, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
internal fun SenderModeOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            PrimaryBlue.copy(alpha = 0.13f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
