package com.example.features.chat

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MapsUgc
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.ChatType
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.model.effectiveLastMessageText
import com.example.core.util.AppAndChatLockStore
import com.example.core.util.ChatDraftStore
import com.example.core.util.DateFormatUtils
import com.example.core.util.MediaUtils
import com.example.core.util.MentionAndPresenceUtils
import com.example.features.status.StatusAuthorGroup
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ImaChatHeaderLogo
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.TonalActionIconButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.VerifyLockDialog
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.ConfigureFullscreenDialogWindow
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.components.lazyListScrollbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

private enum class ChatListFilter {
    ALL,
    UNREAD,
    GROUPS,
    ARCHIVED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    chatViewModel: ChatViewModel,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    activeStatusAuthorUids: Set<String> = emptySet(),
    partnerStatusGroups: Map<String, StatusAuthorGroup> = emptyMap(),
    unreadNotificationsCount: Int,
    onOpenChat: (String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenPartnerStatus: (String) -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenGroupInviteLink: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val strings = LocalAppStrings.current
    val chatsState by chatViewModel.chatsState.collectAsStateWithLifecycle()
    val drafts by ChatDraftStore.draftsFlow.collectAsStateWithLifecycle()
    val chatLockEnabled by AppAndChatLockStore.chatLockEnabledFlow.collectAsStateWithLifecycle()
    val chatLockType by AppAndChatLockStore.chatLockTypeFlow.collectAsStateWithLifecycle()
    val lockedChatIds by AppAndChatLockStore.lockedChatIdsFlow.collectAsStateWithLifecycle()
    val uid = chatViewModel.currentUserId

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(ChatListFilter.ALL) }
    var showNewChatSheet by rememberSaveable { mutableStateOf(false) }
    var showNewGroupSheet by rememberSaveable { mutableStateOf(false) }
    var showEditSelfChatSheet by rememberSaveable { mutableStateOf(false) }
    var showJoinByLinkDialog by rememberSaveable { mutableStateOf(false) }
    var showLockedVault by remember { mutableStateOf(false) }
    var showUnlockVaultDialog by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }

    val tryUnlockVaultFromSearch: () -> Boolean = {
        val candidate = searchQuery.trim()
        if (chatLockEnabled && candidate.isNotEmpty() && AppAndChatLockStore.verifyChatLock(context, candidate)) {
            searchQuery = ""
            keyboardController?.hide()
            showLockedVault = true
            true
        } else {
            false
        }
    }

    val todayKey = rememberTodaySpecialDayKey()
    val allRoomsListForHeader = (chatsState as? UiState.Success)?.data.orEmpty()
    val totalUnreadHeader = remember(allRoomsListForHeader, uid, lockedChatIds) {
        allRoomsListForHeader.sumOf { room ->
            if (room.id in lockedChatIds) return@sumOf 0L
            val isLeft = room.chatType == ChatType.GROUP.name &&
                uid !in room.memberUids &&
                uid in room.leftMemberUids
            if (isLeft || uid in room.archivedByUids) 0L else (room.unreadCounts[uid] ?: 0L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Very subtle neutral-tinted ambient top wash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PrimaryBlue.copy(alpha = 0.045f),
                            Turquoise.copy(alpha = 0.02f),
                            Color.Transparent
                        )
                    )
                )
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        LiveEditableSpot(
                            key = "appName",
                            colorRole = LiveColorRole.PRIMARY,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            LiveEditableSpot(
                                key = "appName",
                                colorRole = LiveColorRole.PRIMARY,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                ImaChatHeaderLogo()
                            }
                            if (totalUnreadHeader > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        Brush.horizontalGradient(
                                            listOf(
                                                PrimaryBlue.copy(alpha = 0.45f),
                                                Turquoise.copy(alpha = 0.45f)
                                            )
                                        )
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        PrimaryBlue.copy(alpha = 0.14f),
                                                        Turquoise.copy(alpha = 0.14f)
                                                    )
                                                )
                                            )
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Turquoise)
                                        )
                                        Text(
                                            text = "${totalUnreadHeader.coerceAtMost(99)} yeni",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrimaryBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            ImaChatHeaderLogo()
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    actions = {
                        TonalActionIconButton(
                            icon = Icons.Rounded.Link,
                            contentDescription = "Bağlantı ile Gruba Katıl",
                            tint = Color.White,
                            containerColor = Color.Transparent,
                            onClick = { showJoinByLinkDialog = true },
                            modifier = Modifier.testTag("join_group_link_button")
                        )
                        TonalActionIconButton(
                            icon = Icons.Rounded.GroupAdd,
                            contentDescription = strings.newGroupTitle,
                            tint = Color.White,
                            containerColor = Color.Transparent,
                            onClick = { showNewGroupSheet = true },
                            modifier = Modifier.testTag("new_group_button")
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .padding(end = 6.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onOpenNotifications
                                )
                                .testTag("notifications_bell_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                onClick = onOpenNotifications,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (unreadNotificationsCount > 0) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsNone
                                        },
                                        contentDescription = strings.notificationsTitle,
                                        tint = if (unreadNotificationsCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            IconButton(onClick = onOpenNotifications) {
                                Icon(
                                    imageVector = if (unreadNotificationsCount > 0) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsNone
                                    },
                                    contentDescription = strings.notificationsTitle,
                                    tint = if (unreadNotificationsCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (unreadNotificationsCount > 0) {
                                val badgeText = if (unreadNotificationsCount > 99) {
                                    "99+"
                                } else {
                                    unreadNotificationsCount.toString()
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = ErrorRed,
                                    contentColor = Color.White,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-1).dp)
                                        .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                        .offset(x = (-4).dp, y = 4.dp)
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .testTag("notifications_unread_badge")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                                fontSize = 10.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showHeaderMenu = true },
                                modifier = Modifier.testTag("chat_header_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Diğer seçenekler",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = showHeaderMenu,
                                onDismissRequest = { showHeaderMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.newGroupTitle) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.GroupAdd,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showHeaderMenu = false
                                        showNewGroupSheet = true
                                    },
                                    modifier = Modifier.testTag("new_group_button")
                                )
                                DropdownMenuItem(
                                    text = { Text("Bağlantı ile Gruba Katıl") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Link,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showHeaderMenu = false
                                        showJoinByLinkDialog = true
                                    },
                                    modifier = Modifier.testTag("join_group_link_button")
                                )
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                LiveEditableSpot(
                    key = "startNewChat",
                    colorRole = LiveColorRole.PRIMARY,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Surface(
                        onClick = { showNewChatSheet = true },
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("new_chat_fab")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MapsUgc,
                                contentDescription = strings.startNewChat,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                ChatSpecialDayBanner(
                    dayKey = todayKey,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp)
                )

                LiveEditableSpot(
                    key = "searchChatsHint",
                    colorRole = LiveColorRole.SURFACE_DARK,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchChatsHint) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlue.copy(alpha = 0.11f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("chat_search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (chatLockEnabled) {
                                IconButton(
                                    onClick = {
                                        if (!tryUnlockVaultFromSearch()) {
                                            keyboardController?.hide()
                                            showUnlockVaultDialog = true
                                        }
                                    },
                                    modifier = Modifier.testTag("chat_search_lock_vault_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Kilitli sohbetleri aç",
                                        tint = PrimaryBlue.copy(alpha = 0.8f),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (!tryUnlockVaultFromSearch()) {
                                keyboardController?.hide()
                            }
                        }
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        focusedBorderColor = PrimaryBlue.copy(alpha = 0.7f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = PrimaryBlue.copy(alpha = 0.45f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("chat_search_input")
                )
                }

                when (val state = chatsState) {
                    is UiState.Loading -> SkeletonListPlaceholder(count = 6)
                    is UiState.Error -> {
                        EmptyStateView(
                            icon = Icons.Rounded.Forum,
                            title = strings.noChatsTitle,
                            subtitle = state.message
                        )
                    }
                    is UiState.Success -> {
                        val allRooms = remember(state.data, lockedChatIds) {
                            state.data.filter { it.id !in lockedChatIds }
                        }
                        val archivedCount = remember(allRooms, uid) {
                            allRooms.count { uid in it.archivedByUids }
                        }
                        val unreadRoomsCount = remember(allRooms, uid) {
                            allRooms.count { room ->
                                val isLeft = room.chatType == ChatType.GROUP.name &&
                                    uid !in room.memberUids &&
                                    uid in room.leftMemberUids
                                !isLeft && uid !in room.archivedByUids && (room.unreadCounts[uid] ?: 0L) > 0L
                            }
                        }
                        val groupRoomsCount = remember(allRooms, uid) {
                            allRooms.count { room ->
                                uid !in room.archivedByUids && room.chatType == ChatType.GROUP.name
                            }
                        }
                        val effectiveFilter = if (selectedFilter == ChatListFilter.ARCHIVED && archivedCount == 0) {
                            ChatListFilter.ALL
                        } else {
                            selectedFilter
                        }

                        val visibleRooms = remember(allRooms, effectiveFilter, searchQuery, uid, directoryProfiles, strings.selfChatDefaultTitle) {
                            val trimmedQuery = searchQuery.trim()
                            allRooms.filter { room ->
                                val isArchived = uid in room.archivedByUids
                                val isLeft = room.chatType == ChatType.GROUP.name &&
                                    uid !in room.memberUids &&
                                    uid in room.leftMemberUids
                                val matchesFilter = when (effectiveFilter) {
                                    ChatListFilter.ALL -> !isArchived
                                    ChatListFilter.UNREAD -> !isArchived && !isLeft && (room.unreadCounts[uid] ?: 0L) > 0L
                                    ChatListFilter.GROUPS -> !isArchived && room.chatType == ChatType.GROUP.name
                                    ChatListFilter.ARCHIVED -> isArchived
                                }
                                val title = resolveChatTitle(room, uid, directoryProfiles, strings.selfChatDefaultTitle)
                                val effectivePreview = room.effectiveLastMessageText(uid)
                                val matchesSearch = trimmedQuery.isEmpty() ||
                                    title.contains(trimmedQuery, ignoreCase = true) ||
                                    effectivePreview.contains(trimmedQuery, ignoreCase = true)
                                matchesFilter && matchesSearch
                            }
                        }

                        // Sleek quick filter strip
                        // Clean quick filter strip
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                LiveEditableSpot(
                                    key = null,
                                    label = "Tümü Filtresi",
                                    group = "Sohbetler",
                                    colorRole = LiveColorRole.PRIMARY,
                                    shape = RoundedCornerShape(999.dp),
                                    showBadge = false
                                ) {
                                    ChatFilterPill(
                                        label = strings.all,
                                        selected = effectiveFilter == ChatListFilter.ALL,
                                        onClick = { selectedFilter = ChatListFilter.ALL },
                                        leadingIcon = Icons.Rounded.Forum
                                        onClick = { selectedFilter = ChatListFilter.ALL }
                                    )
                                }
                            }
                            item {
                                ChatFilterPill(
                                    label = if (unreadRoomsCount > 0) "Okunmamış ($unreadRoomsCount)" else "Okunmamış",
                                    selected = effectiveFilter == ChatListFilter.UNREAD,
                                    onClick = { selectedFilter = ChatListFilter.UNREAD },
                                    leadingIcon = Icons.Rounded.MarkChatUnread
                                    onClick = { selectedFilter = ChatListFilter.UNREAD }
                                )
                            }
                            item {
                                ChatFilterPill(
                                    label = if (groupRoomsCount > 0) "Gruplar ($groupRoomsCount)" else "Gruplar",
                                    selected = effectiveFilter == ChatListFilter.GROUPS,
                                    onClick = { selectedFilter = ChatListFilter.GROUPS },
                                    leadingIcon = Icons.Rounded.Groups
                                    onClick = { selectedFilter = ChatListFilter.GROUPS }
                                )
                            }
                            if (archivedCount > 0) {
                                item {
                                    LiveEditableSpot(
                                        key = "archived",
                                        colorRole = LiveColorRole.PRIMARY,
                                        shape = RoundedCornerShape(999.dp),
                                        showBadge = false
                                    ) {
                                        ChatFilterPill(
                                            label = "${strings.archived} ($archivedCount)",
                                            selected = effectiveFilter == ChatListFilter.ARCHIVED,
                                            onClick = { selectedFilter = ChatListFilter.ARCHIVED },
                                            leadingIcon = Icons.Rounded.Archive
                                            onClick = { selectedFilter = ChatListFilter.ARCHIVED }
                                        )
                                    }
                                }
                            }
                        }

                        val listState = rememberLazyListState()
                        val orderedRooms = remember(visibleRooms, uid) {
                            visibleRooms.sortedByDescending { uid in it.pinnedByUids }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .lazyListScrollbar(listState),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp)
                        ) {
                            if (visibleRooms.isEmpty()) {
                                item(key = "chat_empty_state") {
                                    EmptyStateView(
                                        icon = Icons.Rounded.Forum,
                                        title = when (effectiveFilter) {
                                            ChatListFilter.ARCHIVED -> strings.noArchivedTitle
                                            ChatListFilter.UNREAD -> "Okunmamış mesaj yok"
                                            ChatListFilter.GROUPS -> "Henüz grup sohbeti yok"
                                            ChatListFilter.ALL -> strings.noChatsTitle
                                        },
                                        subtitle = when (effectiveFilter) {
                                            ChatListFilter.ARCHIVED -> strings.noArchivedSubtitle
                                            ChatListFilter.UNREAD -> "Tüm mesajlarını okudun!"
                                            ChatListFilter.GROUPS -> "Yeni bir grup kurarak toplu sohbet başlatabilirsin."
                                            ChatListFilter.ALL -> strings.noChatsSubtitle
                                        },
                                        actionLabel = if (effectiveFilter == ChatListFilter.ALL) strings.startNewChat else null,
                                        onActionClick = if (effectiveFilter == ChatListFilter.ALL) {
                                            { showNewChatSheet = true }
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 36.dp)
                                    )
                                }
                            } else {
                                item(key = "unified_chats_top_spacer") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                item(key = "unified_chats_card") {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        shadowElevation = 1.dp,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            orderedRooms.forEachIndexed { index, room ->
                                                val otherUid = if (room.chatType == ChatType.DIRECT.name && room.memberUids != listOf(uid)) {
                                                    room.memberUids.firstOrNull { it != uid }
                                                } else null
                                                ChatRoomRow(
                                                    room = room,
                                                    currentUid = uid,
                                                    myProfile = myProfile,
                                                    directoryProfiles = directoryProfiles,
                                                    activeStatusAuthorUids = activeStatusAuthorUids,
                                                    partnerStatusGroup = otherUid?.let { partnerStatusGroups[it] },
                                                    onClick = { onOpenChat(room.id) },
                                                    onOpenUserProfile = onOpenUserProfile,
                                                    onOpenPartnerStatus = onOpenPartnerStatus,
                                                    onEditSelfChat = { showEditSelfChatSheet = true },
                                                    onTogglePin = { chatViewModel.togglePin(room) },
                                                    onToggleArchive = { chatViewModel.toggleArchive(room) },
                                                    onToggleMute = { chatViewModel.toggleMute(room) },
                                                    onDelete = { chatViewModel.hideChat(room.id) },
                                                    onRemoveLeftGroup = { chatViewModel.removeLeftGroupFromList(room) },
                                                    draftText = ChatDraftStore.getDraftFromMap(drafts, uid, room.id)
                                                )
                                                if (index < orderedRooms.lastIndex) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                        modifier = Modifier.padding(start = 86.dp, end = 16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                items(
                                    items = orderedRooms,
                                    key = { "room_${it.id}" }
                                ) { room ->
                                    val otherUid = if (room.chatType == ChatType.DIRECT.name && room.memberUids != listOf(uid)) {
                                        room.memberUids.firstOrNull { it != uid }
                                    } else null
                                    ChatRoomRow(
                                        room = room,
                                        currentUid = uid,
                                        myProfile = myProfile,
                                        directoryProfiles = directoryProfiles,
                                        activeStatusAuthorUids = activeStatusAuthorUids,
                                        partnerStatusGroup = otherUid?.let { partnerStatusGroups[it] },
                                        onClick = { onOpenChat(room.id) },
                                        onOpenUserProfile = onOpenUserProfile,
                                        onOpenPartnerStatus = onOpenPartnerStatus,
                                        onEditSelfChat = { showEditSelfChatSheet = true },
                                        onTogglePin = { chatViewModel.togglePin(room) },
                                        onToggleArchive = { chatViewModel.toggleArchive(room) },
                                        onToggleMute = { chatViewModel.toggleMute(room) },
                                        onDelete = { chatViewModel.hideChat(room.id) },
                                        onRemoveLeftGroup = { chatViewModel.removeLeftGroupFromList(room) },
                                        draftText = ChatDraftStore.getDraftFromMap(drafts, uid, room.id)
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(start = 82.dp, end = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val allRoomsList = (chatsState as? UiState.Success)?.data.orEmpty()
    val selfRoom = remember(allRoomsList, uid) {
        allRoomsList.firstOrNull { it.chatType == ChatType.DIRECT.name && it.memberUids == listOf(uid) }
    }
    val selfChatTitle = selfRoom?.groupName?.takeIf { it.isNotBlank() } ?: strings.selfChatDefaultTitle
    val selfChatPhotoUrl = selfRoom?.groupPhotoUrl?.takeIf { it.isNotBlank() } ?: myProfile?.photoUrl

    if (showNewChatSheet) {
        NewDirectChatSheet(
            currentUid = uid,
            myProfile = myProfile,
            selfChatTitle = selfChatTitle,
            selfChatPhotoUrl = selfChatPhotoUrl,
            profiles = directoryProfiles,
            onDismiss = { showNewChatSheet = false },
            onSelectSelfChat = {
                val me = myProfile ?: PublicProfile(
                    uid = uid,
                    username = "kullanici",
                    usernameLower = "kullanici",
                    displayName = "Kullanıcı",
                    onlineNow = true
                )
                showNewChatSheet = false
                chatViewModel.startSelfChat(me, strings.selfChatDefaultTitle) { chatId ->
                    onOpenChat(chatId)
                }
            },
            onEditSelfChat = {
                showEditSelfChatSheet = true
            },
            onSelectUser = { target ->
                val me = myProfile ?: PublicProfile(
                    uid = uid,
                    username = "kullanici",
                    usernameLower = "kullanici",
                    displayName = "Kullanıcı",
                    onlineNow = true
                )
                showNewChatSheet = false
                chatViewModel.startDirectChat(me, target) { chatId ->
                    onOpenChat(chatId)
                }
            }
        )
    }

    if (showEditSelfChatSheet) {
        EditSelfChatSheet(
            currentTitle = selfChatTitle,
            currentPhotoUrl = selfRoom?.groupPhotoUrl ?: myProfile?.photoUrl.orEmpty(),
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

    if (showNewGroupSheet) {
        NewGroupChatSheet(
            currentUid = uid,
            profiles = directoryProfiles,
            onDismiss = { showNewGroupSheet = false },
            onCreateGroup = { groupName, groupDescription, groupPhotoUrl, selectedMembers ->
                val me = myProfile ?: return@NewGroupChatSheet
                showNewGroupSheet = false
                chatViewModel.createGroupChat(
                    currentProfile = me,
                    groupName = groupName,
                    groupDescription = groupDescription,
                    groupPhotoUrl = groupPhotoUrl,
                    members = selectedMembers
                ) { chatId ->
                    onOpenChat(chatId)
                }
            }
        )
    }

    if (showJoinByLinkDialog) {
        JoinGroupByLinkDialog(
            onSubmit = { code ->
                showJoinByLinkDialog = false
                onOpenGroupInviteLink(code)
            },
            onDismiss = { showJoinByLinkDialog = false }
        )
    }

    if (showUnlockVaultDialog) {
        VerifyLockDialog(
            title = "Kilitli Sohbetler",
            subtitle = "Gizli sohbetleri görmek için sohbet kilidinizi doğrulayın.",
            lockType = chatLockType,
            isChatLock = true,
            onDismiss = { showUnlockVaultDialog = false },
            onVerified = {
                showUnlockVaultDialog = false
                searchQuery = ""
                showLockedVault = true
            },
            onForgotResetSuccess = {
                showUnlockVaultDialog = false
                searchQuery = ""
                AppAndChatLockStore.clearChatLock(context, unlockAllChats = true)
                Toast.makeText(
                    context,
                    "Hesap doğrulandı, sohbet kilidi sıfırlandı.",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    if (showLockedVault) {
        val lockedRooms = remember(allRoomsList, lockedChatIds) {
            allRoomsList.filter { it.id in lockedChatIds }
        }
        LockedChatsVaultDialog(
            lockedRooms = lockedRooms,
            currentUid = uid,
            myProfile = myProfile,
            directoryProfiles = directoryProfiles,
            activeStatusAuthorUids = activeStatusAuthorUids,
            partnerStatusGroups = partnerStatusGroups,
            drafts = drafts,
            onOpenChat = { roomId ->
                // Re-lock the vault immediately when entering so pressing back hides it again
                showLockedVault = false
                searchQuery = ""
                onOpenChat(roomId)
            },
            onUnlockRoom = { roomId ->
                AppAndChatLockStore.unlockChat(context, roomId)
                Toast.makeText(context, "Sohbet kilidi kaldırıldı.", Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                showLockedVault = false
                searchQuery = ""
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LockedChatsVaultDialog(
    lockedRooms: List<ChatRoom>,
    currentUid: String,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    activeStatusAuthorUids: Set<String>,
    partnerStatusGroups: Map<String, StatusAuthorGroup>,
    drafts: Map<String, String>,
    onOpenChat: (String) -> Unit,
    onUnlockRoom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullscreenDialogWindow()
        DialogImeBackHandler(onDismiss = onDismiss)

        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("locked_vault_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "Kilitli Sohbetler",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Geri döndüğünüzde otomatik yeniden kilitlenir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.testTag("locked_chats_vault_dialog")
        ) { innerPadding ->
            if (lockedRooms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.Lock,
                        title = "Henüz kilitli sohbet yok",
                        subtitle = "Bir sohbeti veya grubu kilitlemek için Sohbet/Grup Bilgileri ekranından 'Kilitle' seçeneğini kullanabilirsiniz."
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "vault_notice") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PrimaryBlue.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${lockedRooms.size} gizli sohbet. Bu sohbetlerden gelen bildirimler tamamen susturulur.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    items(lockedRooms, key = { it.id }) { room ->
                        val otherUid = if (room.chatType == ChatType.DIRECT.name && room.memberUids != listOf(currentUid)) {
                            room.memberUids.firstOrNull { it != currentUid }
                        } else null
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ChatRoomRow(
                                        room = room,
                                        currentUid = currentUid,
                                        myProfile = myProfile,
                                        directoryProfiles = directoryProfiles,
                                        activeStatusAuthorUids = activeStatusAuthorUids,
                                        partnerStatusGroup = otherUid?.let { partnerStatusGroups[it] },
                                        onClick = { onOpenChat(room.id) },
                                        onOpenUserProfile = {},
                                        onOpenPartnerStatus = {},
                                        onEditSelfChat = {},
                                        onTogglePin = {},
                                        onToggleArchive = {},
                                        onToggleMute = {},
                                        onDelete = {},
                                        onRemoveLeftGroup = {},
                                        draftText = ChatDraftStore.getDraftFromMap(drafts, currentUid, room.id)
                                    )
                                }
                                IconButton(
                                    onClick = { onUnlockRoom(room.id) },
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("locked_vault_unlock_${room.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LockOpen,
                                        contentDescription = "Kilidi kaldır",
                                        tint = PrimaryBlue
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

@Composable
private fun ChatFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = if (selected) 3.dp else 0.dp,
        border = if (selected) {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        },
        color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier
                .background(
                    if (selected) {
                        Brush.horizontalGradient(listOf(PrimaryBlue, Turquoise))
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                            )
                        )
                    }
                )
                .defaultMinSize(minHeight = 36.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
                .defaultMinSize(minHeight = 34.dp)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (selected) Color.White else PrimaryBlue.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRoomRow(
    room: ChatRoom,
    currentUid: String,
    myProfile: PublicProfile?,
    directoryProfiles: List<PublicProfile>,
    activeStatusAuthorUids: Set<String>,
    partnerStatusGroup: StatusAuthorGroup? = null,
    onClick: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenPartnerStatus: (String) -> Unit = {},
    onEditSelfChat: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleMute: () -> Unit,
    onDelete: () -> Unit,
    onRemoveLeftGroup: () -> Unit = {},
    draftText: String = ""
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }

    val isGroup = room.chatType == ChatType.GROUP.name
    val isLeftGroup = isGroup &&
        currentUid !in room.memberUids &&
        currentUid in room.leftMemberUids
    val isSelfChat = room.chatType == ChatType.DIRECT.name && room.memberUids == listOf(currentUid)
    val otherUid = if (isSelfChat) null else room.memberUids.firstOrNull { it != currentUid }
    val isMutualDirectChat = room.chatType == ChatType.DIRECT.name && !isSelfChat && otherUid != null
    val otherProfile = otherUid?.let { id -> directoryProfiles.firstOrNull { it.uid == id } }
    val title = resolveChatTitle(room, currentUid, directoryProfiles, strings.selfChatDefaultTitle)
    val photoUrl = when {
        isSelfChat -> room.groupPhotoUrl.ifBlank { myProfile?.photoUrl }
        isGroup -> room.groupPhotoUrl
        else -> otherProfile?.photoUrl ?: (room.memberSummaries[otherUid]?.get("photoUrl") as? String)
    }
    val otherUsername = if (isMutualDirectChat) {
        otherProfile?.username ?: (room.memberSummaries[otherUid]?.get("username") as? String)
    } else null
    val isOnline = isMutualDirectChat && MentionAndPresenceUtils.isProfileActiveNow(otherProfile)
    val effectivePartnerGroup = if (isMutualDirectChat) partnerStatusGroup else null
    val partnerHasUnseenStatus = effectivePartnerGroup?.hasUnseen == true ||
        (effectivePartnerGroup == null && isMutualDirectChat && otherUid in activeStatusAuthorUids)
    val partnerHasSeenStatus = effectivePartnerGroup != null && !effectivePartnerGroup.hasUnseen
    val isPinned = currentUid in room.pinnedByUids
    val isArchived = currentUid in room.archivedByUids
    val isMuted = currentUid in room.mutedByUids
    val unreadCount = if (isLeftGroup) 0L else (room.unreadCounts[currentUid] ?: 0L)
    val othersTyping = room.typingUids.any { it != currentUid }

    val onAvatarClick: (() -> Unit)? = when {
        isMutualDirectChat && effectivePartnerGroup != null -> {
            { onOpenPartnerStatus(otherUid) }
        }
        isMutualDirectChat -> {
            { onOpenUserProfile(otherUid) }
        }
        isSelfChat -> onEditSelfChat
        else -> null
    }
    val onAvatarOrNameClick: (() -> Unit)? = when {
        isMutualDirectChat -> { { onOpenUserProfile(otherUid) } }
        isSelfChat -> onEditSelfChat
        else -> null
    }

    Box {
        Surface(
            color = if (unreadCount > 0) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.035f)
            } else {
                Color.Transparent
            },
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMenu = true
                    }
                )
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.5.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(Brush.verticalGradient(listOf(PrimaryBlue, Turquoise)))
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Box(modifier = Modifier.size(58.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(52.dp)) {
                    UserAvatar(
                        photoUrl = photoUrl,
                        displayName = title,
                        size = 58.dp,
                        size = 52.dp,
                        isOnline = isOnline,
                        hasUnseenStory = partnerHasUnseenStatus,
                        hasSeenStory = partnerHasSeenStatus,
                        modifier = Modifier
                            .clip(CircleShape)
                            .then(
                                if (onAvatarClick != null) {
                                    Modifier.clickable(onClick = onAvatarClick)
                                } else Modifier
                            )
                            .testTag("chat_row_avatar_${room.id}")
                    )
                    if (isGroup) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(21.dp)
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                                .background(PrimaryBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    } else if (isSelfChat) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(21.dp)
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .background(MaterialTheme.colorScheme.background)
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Turquoise, PrimaryBlue))),
                                .background(Turquoise),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(
                                        if (onAvatarOrNameClick != null) {
                                            Modifier.clickable(onClick = onAvatarOrNameClick)
                                        } else Modifier
                                    )
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                                    .testTag("chat_row_name_${room.id}")
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                                    fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                VerifiedAccountBadge(
                                    username = otherUsername,
                                    iconSize = 16.dp
                                )
                            }
                            if (isPinned) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Sabitli sohbet",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Sabitli sohbet",
                                    tint = PrimaryBlue.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (isMuted) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = DateFormatUtils.formatChatListTime(room.lastMessageAt ?: room.updatedAt),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (unreadCount > 0) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val effectivePreview = room.effectiveLastMessageText(currentUid)
                        val cleanDraft = draftText.replace('\n', ' ').trim()
                        val showDraft = cleanDraft.isNotEmpty() && !isLeftGroup && !othersTyping
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (othersTyping && !isLeftGroup) {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Turquoise)
                                )
                            }
                            if (showDraft) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = ErrorRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append("Taslak: ")
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium
                                            )
                                        ) {
                                            append(cleanDraft)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Text(
                                    text = when {
                                        isLeftGroup -> "Gruptan ayrıldınız • Salt okunur"
                                        othersTyping -> strings.typing
                                        effectivePreview.isNotBlank() -> effectivePreview
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                    color = when {
                                        isLeftGroup -> MaterialTheme.colorScheme.onSurfaceVariant
                                        othersTyping -> Turquoise
                                        unreadCount > 0 -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = if (!isLeftGroup && (othersTyping || unreadCount > 0)) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                color = PrimaryBlue
                            ) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 23.dp, minHeight = 23.dp)
                                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                        .defaultMinSize(minWidth = 21.dp, minHeight = 21.dp)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unreadCount.coerceAtMost(99).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            if (isLeftGroup) {
                DropdownMenuItem(
                    text = { Text("Sohbeti Listeden Kaldır", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { showMenu = false; onRemoveLeftGroup() }
                )
            } else {
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Sabitlemeyi Kaldır" else "Sohbeti Sabitle") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                    onClick = { showMenu = false; onTogglePin() }
                )
                DropdownMenuItem(
                    text = { Text(if (isArchived) "Arşivden Çıkar" else strings.archived) },
                    leadingIcon = { Icon(if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, contentDescription = null) },
                    onClick = { showMenu = false; onToggleArchive() }
                )
                DropdownMenuItem(
                    text = { Text(if (isMuted) "Sesi Aç" else "Sessize Al") },
                    leadingIcon = { Icon(if (isMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.NotificationsOff, contentDescription = null) },
                    onClick = { showMenu = false; onToggleMute() }
                )
                DropdownMenuItem(
                    text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { showMenu = false; onDelete() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewDirectChatSheet(
    currentUid: String,
    myProfile: PublicProfile?,
    selfChatTitle: String,
    selfChatPhotoUrl: String?,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onSelectSelfChat: () -> Unit,
    onEditSelfChat: () -> Unit,
    onSelectUser: (PublicProfile) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val trimmedQuery = query.trim()
    val showSelfRow = trimmedQuery.isEmpty() ||
        selfChatTitle.contains(trimmedQuery, ignoreCase = true) ||
        strings.selfChatDefaultTitle.contains(trimmedQuery, ignoreCase = true)
    val candidates = profiles.filter {
        it.uid != currentUid && (
            trimmedQuery.isEmpty() ||
                it.username.contains(trimmedQuery, ignoreCase = true) ||
                it.displayName.contains(trimmedQuery, ignoreCase = true)
            )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MapsUgc,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.newChatTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Kişi seçerek hemen mesajlaşmaya başla",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchChatsHint) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PrimaryBlue.copy(alpha = 0.11f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.close,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            val sheetListState = rememberLazyListState()
            LazyColumn(
                state = sheetListState,
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .lazyListScrollbar(sheetListState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showSelfRow) {
                    item(key = "self_chat_top") {
                        Surface(
                            onClick = onSelectSelfChat,
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                Brush.horizontalGradient(
                                    listOf(PrimaryBlue.copy(alpha = 0.4f), Turquoise.copy(alpha = 0.4f))
                                )
                            ),
                            modifier = Modifier.testTag("new_chat_self_item")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                PrimaryBlue.copy(alpha = 0.12f),
                                                Turquoise.copy(alpha = 0.08f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(48.dp)) {
                                    UserAvatar(
                                        photoUrl = selfChatPhotoUrl,
                                        displayName = selfChatTitle,
                                        size = 48.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(1.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Turquoise, PrimaryBlue))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = selfChatTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryBlue
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = PrimaryBlue.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Sen",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryBlue,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = strings.selfChatSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onEditSelfChat,
                                    modifier = Modifier.testTag("edit_self_chat_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                            .border(1.dp, PrimaryBlue.copy(alpha = 0.28f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editSelfChat,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (candidates.isEmpty() && !showSelfRow) {
                    item {
                        Text(
                            text = strings.noChatsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(candidates, key = { it.uid }) { user ->
                        Surface(
                            onClick = { onSelectUser(user) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
                            border = BorderStroke(
                                0.8.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 44.dp,
                                    isOnline = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        VerifiedAccountBadge(username = user.username, iconSize = 15.dp)
                                    }
                                    Text(
                                        "@${user.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (user.privateAccount) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = strings.privateLabel,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue.copy(alpha = 0.11f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditSelfChatSheet(
    currentTitle: String,
    currentPhotoUrl: String,
    myDefaultPhotoUrl: String,
    onDismiss: () -> Unit,
    onSave: (title: String, photoUrl: String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable(currentTitle) { mutableStateOf(currentTitle) }
    var photoUrl by rememberSaveable(currentPhotoUrl) { mutableStateOf(currentPhotoUrl) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, maxDimension = 512)
                }
                if (compressed != null) {
                    photoUrl = compressed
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
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(Turquoise, PrimaryBlue))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.editSelfChat,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Kişisel not alanını özelleştir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(
                                2.dp,
                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise)),
                                CircleShape
                            )
                            .padding(2.dp)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            photoUrl = photoUrl,
                            displayName = title.ifBlank { strings.selfChatDefaultTitle },
                            size = 66.dp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = strings.photo,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it },
                        label = { Text(strings.selfChatNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("self_chat_title_input")
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        title = strings.selfChatDefaultTitle
                        photoUrl = myDefaultPhotoUrl
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(strings.resetToDefault)
                }
                Button(
                    onClick = { onSave(title.ifBlank { strings.selfChatDefaultTitle }, photoUrl) },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("self_chat_save_button")
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewGroupChatSheet(
    currentUid: String,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreateGroup: (String, String, String, List<PublicProfile>) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var groupName by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var groupPhotoUrl by remember { mutableStateOf("") }
    var memberQuery by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<PublicProfile>() }
    val candidates = remember(profiles, currentUid) { profiles.filter { it.uid != currentUid } }
    val filteredCandidates = remember(candidates, memberQuery) {
        val q = memberQuery.trim().lowercase()
        if (q.isEmpty()) candidates
        else candidates.filter {
            it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
        }
    }
    val sheetListState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, maxDimension = 512)
                }
                if (compressed != null) {
                    groupPhotoUrl = compressed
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
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.newGroupTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Arkadaşlarınla ortak bir sohbet alanı oluştur",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected.isNotEmpty()) {
                        PrimaryBlue.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    }
                ) {
                    Text(
                        text = "${selected.size} ${strings.membersSelected}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected.isNotEmpty()) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.size(66.dp)) {
                            Surface(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = CircleShape,
                                color = PrimaryBlue.copy(alpha = 0.10f),
                                border = BorderStroke(
                                    1.5.dp,
                                    Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                                ),
                                modifier = Modifier
                                    .size(64.dp)
                                    .testTag("new_group_photo_picker")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (groupPhotoUrl.isNotBlank()) {
                                        UserAvatar(
                                            photoUrl = groupPhotoUrl,
                                            displayName = groupName.ifBlank { "Grup" },
                                            size = 64.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AddAPhoto,
                                            contentDescription = strings.groupPhotoSelect,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                }
                            }
                            if (groupPhotoUrl.isNotBlank()) {
                                Surface(
                                    onClick = { groupPhotoUrl = "" },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedTextField(
                            value = groupName,
                            onValueChange = { groupName = it.take(80) },
                            label = { Text(strings.groupName) },
                            singleLine = true,
                            shape = RoundedCornerShape(15.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryBlue,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("new_group_name_input")
                        )
                    }
                    OutlinedTextField(
                        value = groupDescription,
                        onValueChange = { groupDescription = it.take(300) },
                        label = { Text(strings.groupDescriptionLabel) },
                        maxLines = 2,
                        shape = RoundedCornerShape(15.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_group_description_input")
                    )
                }
            }

            AnimatedVisibility(visible = selected.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(selected, key = { "sel_${it.uid}" }) { user ->
                        Surface(
                            onClick = { selected.removeAll { it.uid == user.uid } },
                            shape = RoundedCornerShape(50),
                            color = PrimaryBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.28f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 5.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UserAvatar(user.photoUrl, user.displayName, size = 24.dp)
                                Text(
                                    text = user.displayName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "${user.displayName} çıkar",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = memberQuery,
                onValueChange = { memberQuery = it },
                placeholder = { Text("Üye ara...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = if (memberQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { memberQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.cancel,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_group_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (filteredCandidates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (memberQuery.isBlank()) "Eklenebilecek kullanıcı bulunamadı." else "Aramayla eşleşen kişi bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = sheetListState,
                    modifier = Modifier
                        .height(220.dp)
                        .lazyListScrollbar(sheetListState),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCandidates, key = { it.uid }) { user ->
                        val isSelected = selected.any { it.uid == user.uid }
                        Surface(
                            onClick = {
                                if (isSelected) selected.removeAll { it.uid == user.uid } else selected.add(user)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                PrimaryBlue.copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.2.dp else 0.7.dp,
                                color = if (isSelected) {
                                    PrimaryBlue.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(user.photoUrl, user.displayName, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        VerifiedAccountBadge(username = user.username, iconSize = 15.dp)
                                    }
                                    Text(
                                        text = "@${user.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Seçildi",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .border(
                                                width = 1.6.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            val canCreateGroup = groupName.isNotBlank() && selected.isNotEmpty()
            Surface(
                onClick = {
                    if (canCreateGroup) {
                        onCreateGroup(groupName, groupDescription, groupPhotoUrl, selected.toList())
                    }
                },
                enabled = canCreateGroup,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = if (canCreateGroup) 4.dp else 0.dp,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_group_submit_button")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (canCreateGroup) {
                                Brush.horizontalGradient(listOf(PrimaryBlue, Turquoise))
                            } else {
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = null,
                            tint = if (canCreateGroup) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (selected.isNotEmpty()) "${strings.createGroup} (${selected.size})" else strings.createGroup,
                            color = if (canCreateGroup) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

fun resolveChatTitle(
    room: ChatRoom,
    currentUid: String,
    directoryProfiles: List<PublicProfile>,
    defaultSelfTitle: String = "Siz"
): String {
    if (room.chatType == ChatType.GROUP.name) {
        return room.groupName.ifBlank { "Grup Sohbeti" }
    }
    if (room.memberUids.size == 1 && room.memberUids.firstOrNull() == currentUid) {
        return room.groupName.ifBlank { defaultSelfTitle }
    }
    val otherUid = room.memberUids.firstOrNull { it != currentUid }
    val directoryMatch = otherUid?.let { id -> directoryProfiles.firstOrNull { it.uid == id } }
    if (directoryMatch != null) {
        return directoryMatch.displayName.ifBlank { directoryMatch.username }
    }
    val summaryName = room.memberSummaries[otherUid]?.get("displayName") as? String
    return summaryName?.ifBlank { null } ?: "Kullanıcı"
}
