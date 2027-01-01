package com.example.features.profile

import android.widget.Toast
import androidx.compose.foundation.text.ClickableText
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import com.example.features.chat.ChatLinkUtils
import com.example.ui.theme.PrimaryBlue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.FollowRelation
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.UiState
import com.example.core.model.UserAccount
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.core.util.BirthdayUtils
import com.example.core.util.MediaUtils
import com.example.core.util.ProfileLinksUtils
import com.example.core.util.ProfilePhotoUtils
import com.example.features.status.StatusAuthorGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.BirthdayCelebrationAvatarFrame
import com.example.ui.components.BirthdayCelebrationBanner
import com.example.ui.components.BirthdayConfettiRainOverlay
import com.example.ui.components.BirthdayDateChip
import com.example.ui.components.BirthdayEditorSection
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ImeAwareBackHandler
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.ProfilePhotoViewerDialog
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.TonalActionIconButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.components.isOfficialVerifiedUsername
import com.example.ui.components.lazyListScrollbar
import com.example.ui.components.rememberIsBirthdayToday
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

private enum class ProfileSubScreen {
    MAIN, EDIT, FOLLOW_LISTS, DEVICES
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileViewModel: ProfileViewModel,
    availableChats: List<ChatRoom> = emptyList(),
    onSharePostToChat: (ChatRoom, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onSharePostToUser: (PublicProfile, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onShareProfileToChat: (ChatRoom, PublicProfile, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onShareProfileToUser: (PublicProfile, PublicProfile, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onStartChatWithUser: (PublicProfile) -> Unit,
    onCallUser: ((PublicProfile) -> Unit)? = null,
    onChangeUsernameClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdminPanel: (() -> Unit)? = null,
    onOpenAccountSwitcher: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    autoPlayPostVideos: Boolean = true,
    isOfficialImaChat: Boolean = false,
    onModeratePost: ((ProfilePost) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val accountState by profileViewModel.myAccountState.collectAsStateWithLifecycle()
    val directory by profileViewModel.directoryProfiles.collectAsStateWithLifecycle()
    val followers by profileViewModel.myFollowers.collectAsStateWithLifecycle()
    val following by profileViewModel.myFollowing.collectAsStateWithLifecycle()
    val incomingRequests by profileViewModel.incomingRequests.collectAsStateWithLifecycle()
    val outgoingRequests by profileViewModel.outgoingRequests.collectAsStateWithLifecycle()
    val myPosts by profileViewModel.observePostsForUser(
        targetUid = profileViewModel.currentUserId,
        targetPrivate = false,
        isFollowing = true
    ).collectAsStateWithLifecycle(emptyList())

    val profileContext = LocalContext.current
    val profileScope = rememberCoroutineScope()

    var subScreen by rememberSaveable { mutableStateOf(ProfileSubScreen.MAIN) }
    var followListInitialTab by rememberSaveable { mutableStateOf(0) }
    var inspectedUserUid by rememberSaveable { mutableStateOf<String?>(null) }
    var showOwnerRequestsSheet by rememberSaveable { mutableStateOf(false) }
    var showPostComposer by remember { mutableStateOf(false) }
    var draftPostImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var editingPost by remember { mutableStateOf<ProfilePost?>(null) }
    var showOwnEnlargedPhoto by rememberSaveable { mutableStateOf(false) }
    var showOwnProfileShareSheet by remember { mutableStateOf(false) }
    var ownProfileShareTargetKey by remember { mutableStateOf<String?>(null) }
    var ownProfileShareError by remember { mutableStateOf<String?>(null) }
    var showOwnMoreMenu by remember { mutableStateOf(false) }

    val postGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            profileScope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    uris.take(6).mapNotNull { uri ->
                        MediaUtils.compressImageUriToDataUrl(
                            context = profileContext,
                            uri = uri,
                            maxDimension = 640,
                            quality = 70,
                            maxBytes = 75_000
                        )
                    }
                }
                if (encoded.isNotEmpty()) {
                    draftPostImages = encoded
                    editingPost = null
                    showPostComposer = true
                } else {
                    Toast.makeText(profileContext, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (inspectedUserUid != null) {
        val inspectedProfileState by profileViewModel
            .observePublicProfileState(inspectedUserUid!!)
            .collectAsStateWithLifecycle(UiState.Loading)
        when (val st = inspectedProfileState) {
            is UiState.Loading -> {
                SkeletonListPlaceholder(count = 4, modifier = Modifier.fillMaxSize())
                return
            }
            is UiState.Success -> {
                val target = st.data
                if (target != null && !target.accountFrozen) {
                    OtherUserProfileScreen(
                        target = target,
                        profileViewModel = profileViewModel,
                        isFollowing = following.any { it.targetUid == target.uid },
                        isRequested = outgoingRequests.any { it.toUid == target.uid },
                        myFollowingUids = following.map { it.targetUid }.toSet(),
                        availableChats = availableChats,
                        onSharePostToChat = onSharePostToChat,
                        onSharePostToUser = onSharePostToUser,
                        onShareProfileToChat = onShareProfileToChat,
                        onShareProfileToUser = onShareProfileToUser,
                        onInspectUserProfile = { nextUid -> inspectedUserUid = nextUid },
                        onBack = { inspectedUserUid = null },
                        onMessageClick = {
                            inspectedUserUid = null
                            onStartChatWithUser(target)
                        },
                        onCallClick = onCallUser?.let { cb -> { cb(target) } },
                        autoPlayPostVideos = autoPlayPostVideos,
                        isBlockedByMe = profileViewModel.blockedUsers.collectAsStateWithLifecycle().value.any { it.blockedUid == target.uid },
                        onUnblockUser = { profileViewModel.unblockUser(target.uid) },
                        isOfficialImaChat = isOfficialImaChat,
                        onModeratePost = onModeratePost
                    )
                } else {
                    UserNotFoundProfileScreen(onBack = { inspectedUserUid = null })
                }
                return
            }
            is UiState.Error -> {
                UserNotFoundProfileScreen(onBack = { inspectedUserUid = null })
                return
            }
        }
    }

    when (subScreen) {
        ProfileSubScreen.EDIT -> {
            val account = (accountState as? UiState.Success)?.data
            if (account != null) {
                EditProfileScreen(
                    account = account,
                    onBack = { subScreen = ProfileSubScreen.MAIN },
                    onChangeUsernameClick = onChangeUsernameClick,
                    onSave = { name, bio, website, encodedBirthday, isPrivate, photoUrl, photoUrls, coverUrl ->
                        profileViewModel.updateProfile(
                            displayName = name,
                            bio = bio,
                            website = website,
                            city = encodedBirthday,
                            birthDate = encodedBirthday,
                            privateAccount = isPrivate,
                            photoUrl = photoUrl,
                            photoUrls = photoUrls,
                            coverUrl = coverUrl
                        ) { subScreen = ProfileSubScreen.MAIN }
                    }
                )
                return
            }
        }
        ProfileSubScreen.FOLLOW_LISTS -> {
            FollowListsScreen(
                initialTab = followListInitialTab,
                profileViewModel = profileViewModel,
                onBack = { subScreen = ProfileSubScreen.MAIN },
                onUserClick = { uid -> inspectedUserUid = uid }
            )
            return
        }
        ProfileSubScreen.DEVICES -> {
            LinkedDevicesScreen(
                onBack = { subScreen = ProfileSubScreen.MAIN }
            )
            return
        }
        ProfileSubScreen.MAIN -> Unit
    }

    if (onBack != null) {
        ImeAwareBackHandler { onBack() }
    }

    val ownAccountForBirthday = (accountState as? UiState.Success)?.data
    val myBirthday = remember(ownAccountForBirthday?.birthDate, ownAccountForBirthday?.city) {
        if (ownAccountForBirthday != null) {
            BirthdayUtils.resolve(ownAccountForBirthday.birthDate, ownAccountForBirthday.city)
        } else {
            null
        }
    }
    val isMyBirthdayToday = rememberIsBirthdayToday(myBirthday)

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0),
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        postGalleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("profile_add_post_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = strings.sharePost
                    )
                }
            }
        ) { innerPadding ->
            when (val state = accountState) {
                is UiState.Loading -> SkeletonListPlaceholder(count = 4, modifier = Modifier.padding(innerPadding))
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Rounded.PersonSearch,
                    title = strings.profileTitle,
                    subtitle = state.message,
                    modifier = Modifier.padding(innerPadding)
                )
                is UiState.Success -> {
                    val account = state.data
                    if (account == null) {
                        SkeletonListPlaceholder(count = 3, modifier = Modifier.padding(innerPadding))
                        return@Scaffold
                    }
                    val scrollState = rememberScrollState()
                    val ownPhotosCount = remember(account.photoUrl, account.photoUrls) {
                        ProfilePhotoUtils.normalizeProfilePhotos(account.photoUrl, account.photoUrls).size
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .verticalScrollbar(scrollState)
                            .verticalScroll(scrollState)
                    ) {
                        ProfileHeroBanner(
                            coverUrl = account.coverUrl,
                            coverContentDescription = "Kapak fotoğrafı",
                            leadingOverlay = {
                                if (onBack != null) {
                                    ProfileOverlayIconButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = strings.back,
                                        onClick = onBack,
                                        modifier = Modifier.testTag("own_profile_back_button")
                                    )
                                } else {
                                    LiveEditableSpot(
                                        key = "profileTitle",
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        ProfileOverlayHandlePill(text = strings.profileTitle)
                                    }
                                }
                            },
                            trailingOverlay = {
                                ProfileOverlayIconButton(
                                    icon = Icons.Rounded.PersonAdd,
                                    contentDescription = strings.requests,
                                    badgeCount = incomingRequests.size,
                                    onClick = { showOwnerRequestsSheet = true },
                                    modifier = Modifier.testTag("profile_owner_requests_button")
                                )
                                Box {
                                    ProfileOverlayIconButton(
                                        icon = Icons.Rounded.MoreVert,
                                        contentDescription = "Diğer seçenekler",
                                        onClick = { showOwnMoreMenu = true },
                                        modifier = Modifier.testTag("profile_more_menu_button")
                                    )
                                    DropdownMenu(
                                        expanded = showOwnMoreMenu,
                                        onDismissRequest = { showOwnMoreMenu = false },
                                        modifier = Modifier.testTag("profile_more_dropdown_menu")
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Cihazlar") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Devices, contentDescription = null)
                                            },
                                            onClick = {
                                                showOwnMoreMenu = false
                                                subScreen = ProfileSubScreen.DEVICES
                                            },
                                            modifier = Modifier.testTag("profile_menu_devices_item")
                                        )
                                        if (onOpenAccountSwitcher != null) {
                                            DropdownMenuItem(
                                                text = { Text("Hesap Değiştir") },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                                },
                                                onClick = {
                                                    showOwnMoreMenu = false
                                                    onOpenAccountSwitcher()
                                                },
                                                modifier = Modifier.testTag("profile_menu_switch_account_item")
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Profili Paylaş") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Share, contentDescription = null)
                                            },
                                            onClick = {
                                                showOwnMoreMenu = false
                                                ownProfileShareError = null
                                                showOwnProfileShareSheet = true
                                            },
                                            modifier = Modifier.testTag("profile_menu_share_item")
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.settingsTitle) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.SettingsSuggest, contentDescription = null)
                                            },
                                            onClick = {
                                                showOwnMoreMenu = false
                                                onOpenSettings()
                                            },
                                            modifier = Modifier.testTag("profile_menu_settings_item")
                                        )
                                        if (onOpenAdminPanel != null && isOfficialVerifiedUsername(account.username)) {
                                            DropdownMenuItem(
                                                text = { Text("@imachat Yönetim", color = PrimaryBlue, fontWeight = FontWeight.SemiBold) },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = PrimaryBlue)
                                                },
                                                onClick = {
                                                    showOwnMoreMenu = false
                                                    onOpenAdminPanel()
                                                },
                                                modifier = Modifier.testTag("profile_menu_admin_item")
                                            )
                                        }
                                    }
                                }
                            },
                            avatarContent = {
                                BirthdayCelebrationAvatarFrame(
                                    birthday = myBirthday,
                                    avatarSize = 108.dp,
                                    isActive = isMyBirthdayToday,
                                    modifier = Modifier.padding(
                                        start = if (isMyBirthdayToday) 10.dp else 18.dp
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(108.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.background)
                                            .then(
                                                if (!isMyBirthdayToday) {
                                                    Modifier.border(
                                                        width = 3.dp,
                                                        brush = Brush.linearGradient(listOf(PrimaryBlue, Turquoise)),
                                                        shape = CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { showOwnEnlargedPhoto = true }
                                            .padding(4.dp)
                                            .testTag("own_profile_avatar_zoom_button")
                                    ) {
                                        UserAvatar(
                                            photoUrl = account.photoUrl,
                                            displayName = account.displayName,
                                            size = 100.dp
                                        )
                                        if (ownPhotosCount > 1) {
                                            Surface(
                                                shape = CircleShape,
                                                color = PrimaryBlue,
                                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(26.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = ownPhotosCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            seamTrailingContent = {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (account.privateAccount) {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    } else {
                                        PrimaryBlue.copy(alpha = 0.12f)
                                    },
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (account.privateAccount) {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                        } else {
                                            PrimaryBlue.copy(alpha = 0.30f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 20.dp, bottom = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (account.privateAccount) Icons.Rounded.Lock else Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = if (account.privateAccount) MaterialTheme.colorScheme.onSurfaceVariant else PrimaryBlue,
                                            modifier = Modifier.size(13.5.dp)
                                        )
                                        Text(
                                            text = if (account.privateAccount) strings.privateLabel else strings.publicLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (account.privateAccount) MaterialTheme.colorScheme.onSurfaceVariant else PrimaryBlue
                                        )
                                    }
                                }
                            }
                        )

                        if (showOwnEnlargedPhoto) {
                            ProfilePhotoViewerDialog(
                                photoUrl = account.photoUrl,
                                displayName = account.displayName,
                                username = account.username,
                                photoUrls = account.photoUrls,
                                onDismiss = { showOwnEnlargedPhoto = false }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = account.displayName,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                VerifiedAccountBadge(
                                    username = account.username,
                                    iconSize = 22.dp
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileUsernameChip(
                                    username = account.username,
                                    showSwitcherChevron = onOpenAccountSwitcher != null,
                                    onClick = onOpenAccountSwitcher
                                )
                                if (myBirthday != null && myBirthday.showOnProfile) {
                                    BirthdayDateChip(
                                        birthday = myBirthday,
                                        isBirthdayToday = isMyBirthdayToday
                                    )
                                }
                            }

                            if (account.bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val bioContext = LocalContext.current
                                val linkedBio = ChatLinkUtils.buildLinkedMessageText(
                                    text = account.bio,
                                    linkColor = PrimaryBlue,
                                    clickable = true,
                                    onOpenUrl = { url -> ChatLinkUtils.openUrlInBrowser(bioContext, url) }
                                )
                                LiveEditableSpot(
                                    key = null,
                                    label = "Biyografi Kartı",
                                    group = "Profil",
                                    colorRole = LiveColorRole.SURFACE_DARK,
                                    shape = RoundedCornerShape(16.dp),
                                    showBadge = false
                                ) {
                                    ProfileEditorialBioCard(text = linkedBio)
                                }
                            }

                            if (isMyBirthdayToday && myBirthday != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                BirthdayCelebrationBanner(
                                    displayName = account.displayName,
                                    birthday = myBirthday,
                                    isOwnProfile = true
                                )
                            }

                            if (account.website.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                ProfileLinksSection(rawWebsite = account.website)
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            ProfileStatsStrip(
                                items = listOf(
                                    ProfileStatItem(
                                        count = myPosts.size,
                                        label = strings.postsTitle,
                                        accentColor = Color.White,
                                        icon = Icons.Rounded.Collections,
                                        liveEditKey = "postsTitle",
                                        onClick = {}
                                    ),
                                    ProfileStatItem(
                                        count = maxOf(account.followersCount.toInt(), followers.size),
                                        label = strings.followers,
                                        accentColor = Color.White,
                                        icon = Icons.Rounded.Group,
                                        liveEditKey = "followers",
                                        onClick = { followListInitialTab = 0; subScreen = ProfileSubScreen.FOLLOW_LISTS }
                                    ),
                                    ProfileStatItem(
                                        count = maxOf(account.followingCount.toInt(), following.size),
                                        label = strings.following,
                                        accentColor = Color.White,
                                        icon = Icons.Rounded.PeopleOutline,
                                        liveEditKey = "following",
                                        onClick = { followListInitialTab = 1; subScreen = ProfileSubScreen.FOLLOW_LISTS }
                                    )
                                )
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiveEditableSpot(
                                    key = "editProfile",
                                    colorRole = LiveColorRole.PRIMARY,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ProfilePrimaryGradientButton(
                                        text = strings.editProfile,
                                        icon = Icons.Rounded.Edit,
                                        onClick = { subScreen = ProfileSubScreen.EDIT },
                                        gradientColors = listOf(PrimaryBlue, Color(0xFF199ED6)),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                LiveEditableSpot(
                                    key = null,
                                    label = "Paylaş Butonu",
                                    group = "Profil",
                                    colorRole = LiveColorRole.SURFACE_DARK,
                                    shape = RoundedCornerShape(18.dp),
                                    showBadge = false
                                ) {
                                    Surface(
                                        onClick = {
                                            ownProfileShareError = null
                                            showOwnProfileShareSheet = true
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        ),
                                        tonalElevation = 1.dp,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .testTag("profile_share_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = "Paylaş",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (onOpenAdminPanel != null && isOfficialVerifiedUsername(account.username)) {
                                Spacer(modifier = Modifier.height(14.dp))
                                LiveEditableSpot(
                                    key = null,
                                    label = "Yönetim Merkezi",
                                    group = "Profil",
                                    colorRole = LiveColorRole.PRIMARY,
                                    shape = RoundedCornerShape(18.dp),
                                    showBadge = false
                                ) {
                                    Surface(
                                        onClick = onOpenAdminPanel,
                                        shape = RoundedCornerShape(18.dp),
                                        color = PrimaryBlue.copy(alpha = 0.10f),
                                        border = BorderStroke(0.9.dp, PrimaryBlue.copy(alpha = 0.34f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_imachat_admin_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(PrimaryBlue.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                                    contentDescription = null,
                                                    tint = PrimaryBlue,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "@imachat Yönetim Merkezi",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PrimaryBlue,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    VerifiedAccountBadge(username = account.username, iconSize = 15.dp)
                                                }
                                                Text(
                                                    text = "Bakım, moderasyon ve canlı görünüm",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = PrimaryBlue
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(22.dp))
                        }

                        ProfilePostsSection(
                            posts = myPosts,
                            isOwner = true,
                            isPrivateLocked = false,
                            profileViewModel = profileViewModel,
                            availableChats = availableChats,
                            directoryProfiles = directory,
                            onSharePostToChat = onSharePostToChat,
                            onSharePostToUser = onSharePostToUser,
                            onInspectUserProfile = { targetUid -> inspectedUserUid = targetUid },
                            onAddPostClick = {
                                editingPost = null
                                draftPostImages = emptyList()
                                showPostComposer = true
                            },
                            onEditPost = { post ->
                                editingPost = post
                                draftPostImages = post.imageUrls
                                showPostComposer = true
                            },
                            onDeletePost = { post ->
                                profileViewModel.deletePost(post.id)
                            },
                            autoPlayVideos = autoPlayPostVideos,
                            isOfficialImaChat = isOfficialImaChat,
                            onModeratePost = null
                        )
                        Spacer(modifier = Modifier.height(92.dp))
                    }
                }
            }
        }
        BirthdayConfettiRainOverlay(
            isActive = isMyBirthdayToday,
            triggerKey = ownAccountForBirthday?.uid ?: profileViewModel.currentUserId,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (showPostComposer) {
        PostComposerSheet(
            initialImages = draftPostImages,
            editingPost = editingPost,
            candidateProfiles = directory.filter { it.uid != profileViewModel.currentUserId && !it.accountFrozen },
            onDismiss = {
                showPostComposer = false
                editingPost = null
                draftPostImages = emptyList()
            },
            onSave = { title, description, images, hideLikes, hideComments, hideShares, allowComments, allowShare ->
                val currentEdit = editingPost
                if (currentEdit != null) {
                    profileViewModel.updatePost(
                        postId = currentEdit.id,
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
                        editingPost = null
                        draftPostImages = emptyList()
                    }
                } else {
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
                        draftPostImages = emptyList()
                    }
                }
            },
            onDeleteExisting = { postId ->
                profileViewModel.deletePost(postId) {
                    showPostComposer = false
                    editingPost = null
                    draftPostImages = emptyList()
                }
            }
        )
    }

    if (showOwnProfileShareSheet) {
        val ownAccount = (accountState as? UiState.Success)?.data
        if (ownAccount != null) {
            val ownPublic = remember(ownAccount) {
                PublicProfile(
                    uid = ownAccount.uid.ifBlank { profileViewModel.currentUserId },
                    username = ownAccount.username,
                    usernameLower = ownAccount.username.lowercase(),
                    displayName = ownAccount.displayName.ifBlank { ownAccount.username },
                    bio = ownAccount.bio,
                    photoUrl = ownAccount.photoUrl,
                    coverUrl = ownAccount.coverUrl,
                    website = ownAccount.website,
                    privateAccount = ownAccount.privateAccount,
                    allowMessageWithoutFollow = ownAccount.allowMessageWithoutFollow,
                    onlineNow = ownAccount.onlineNow
                )
            }
            ProfileShareSheet(
                profile = ownPublic,
                currentUserId = profileViewModel.currentUserId,
                chats = availableChats,
                directoryProfiles = directory,
                sendingTargetKey = ownProfileShareTargetKey,
                errorMessage = ownProfileShareError,
                onShareToChat = { room, note ->
                    ownProfileShareError = null
                    ownProfileShareTargetKey = "chat_${room.id}"
                    onShareProfileToChat(room, ownPublic, note) { ok, err ->
                        ownProfileShareTargetKey = null
                        if (ok) {
                            showOwnProfileShareSheet = false
                        } else {
                            ownProfileShareError = err ?: "Profil paylaşılamadı."
                        }
                    }
                },
                onShareToUser = { user, note ->
                    ownProfileShareError = null
                    ownProfileShareTargetKey = "user_${user.uid}"
                    onShareProfileToUser(user, ownPublic, note) { ok, err ->
                        ownProfileShareTargetKey = null
                        if (ok) {
                            showOwnProfileShareSheet = false
                        } else {
                            ownProfileShareError = err ?: "Profil paylaşılamadı."
                        }
                    }
                },
                onDismiss = {
                    if (ownProfileShareTargetKey == null) {
                        ownProfileShareError = null
                        showOwnProfileShareSheet = false
                    }
                }
            )
        }
    }

    if (showOwnerRequestsSheet) {
        var respondingRequestIds by remember { mutableStateOf(setOf<String>()) }
        var sheetStatusMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showOwnerRequestsSheet = false },
            properties = nonDismissingModalSheetProperties()
        ) {
            ModalSheetImeBackHandler(onDismiss = { showOwnerRequestsSheet = false })
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.requests} (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                sheetStatusMessage?.let { (message, isError) ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isError) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        } else {
                            Turquoise.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isError) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                            } else {
                                Turquoise.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isError) MaterialTheme.colorScheme.error else Turquoise,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (incomingRequests.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Lock,
                        title = strings.requests,
                        subtitle = "-",
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    val reqListState = rememberLazyListState()
                    LazyColumn(
                        state = reqListState,
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .lazyListScrollbar(reqListState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = incomingRequests,
                            key = { it.id.ifBlank { "${it.fromUid}_${it.toUid}" } }
                        ) { req ->
                            val reqKey = req.id.ifBlank { "${req.fromUid}_${req.toUid}" }
                            val isBusy = reqKey in respondingRequestIds

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = req.fromUid.isNotBlank()) {
                                            showOwnerRequestsSheet = false
                                            inspectedUserUid = req.fromUid
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        UserAvatar(
                                            photoUrl = req.fromPhotoUrl,
                                            displayName = req.fromDisplayName.ifBlank { req.fromUsername },
                                            size = 44.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = req.fromDisplayName.ifBlank { req.fromUsername },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                VerifiedAccountBadge(username = req.fromUsername, iconSize = 15.dp)
                                            }
                                            if (req.fromUsername.isNotBlank()) {
                                                Text(
                                                    text = "@${req.fromUsername}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    if (isBusy) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = PrimaryBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    if (reqKey !in respondingRequestIds) {
                                                        respondingRequestIds = respondingRequestIds + reqKey
                                                        sheetStatusMessage = null
                                                        profileViewModel.respondToRequest(req, true) { ok ->
                                                            respondingRequestIds = respondingRequestIds - reqKey
                                                            sheetStatusMessage = if (ok) {
                                                                "Takip isteği onaylandı." to false
                                                            } else {
                                                                val errText = profileViewModel.feedback.value
                                                                    ?: "İstek onaylanamadı."
                                                                errText to true
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("accept_follow_request_${req.fromUid}")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(PrimaryBlue.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Kabul et",
                                                        tint = PrimaryBlue,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (reqKey !in respondingRequestIds) {
                                                        respondingRequestIds = respondingRequestIds + reqKey
                                                        sheetStatusMessage = null
                                                        profileViewModel.respondToRequest(req, false) { ok ->
                                                            respondingRequestIds = respondingRequestIds - reqKey
                                                            sheetStatusMessage = if (ok) {
                                                                "Takip isteği reddedildi." to false
                                                            } else {
                                                                val errText = profileViewModel.feedback.value
                                                                    ?: "İstek reddedilemedi."
                                                                errText to true
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("reject_follow_request_${req.fromUid}")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Reddet",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(19.dp)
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
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatColumn(count: Int, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PrimaryBlue
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileScreen(
    account: UserAccount,
    onBack: () -> Unit,
    onChangeUsernameClick: () -> Unit,
    onSave: (String, String, String, String, Boolean, String?, List<String>, String?) -> Unit
) {
    ImeAwareBackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var displayName by remember { mutableStateOf(account.displayName) }
    var bio by remember { mutableStateOf(account.bio) }
    var profileLinks by remember(account.uid, account.website) {
        mutableStateOf(ProfileLinksUtils.parseLinks(account.website))
    }
    var draftLinkLabel by remember { mutableStateOf("") }
    var draftLinkUrl by remember { mutableStateOf("") }
    var birthdayInfo by remember(account.uid, account.birthDate, account.city) {
        mutableStateOf(BirthdayUtils.resolve(account.birthDate, account.city))
    }
    var privateAccount by remember { mutableStateOf(account.privateAccount) }
    var profilePhotos by remember(account.uid, account.photoUrl, account.photoUrls) {
        mutableStateOf(ProfilePhotoUtils.normalizeProfilePhotos(account.photoUrl, account.photoUrls))
    }
    var mainPhotoUrl by remember(account.uid, account.photoUrl, account.photoUrls) {
        mutableStateOf(
            ProfilePhotoUtils.normalizeProfilePhotos(account.photoUrl, account.photoUrls).firstOrNull().orEmpty()
        )
    }
    var pendingPhotoSlotIndex by remember { mutableStateOf<Int?>(null) }
    var viewerStartIndex by remember { mutableIntStateOf(0) }
    var newCoverUrl by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val slotTarget = pendingPhotoSlotIndex
        pendingPhotoSlotIndex = null
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(
                        context = context,
                        uri = uri,
                        maxDimension = 512,
                        quality = 70,
                        maxBytes = 140_000
                    )
                }
                if (compressed != null) {
                    val (updatedList, updatedMain) = ProfilePhotoUtils.addOrReplacePhoto(
                        currentPhotos = profilePhotos,
                        currentMainPhotoUrl = mainPhotoUrl,
                        newPhotoUrl = compressed,
                        replaceIndex = slotTarget
                    )
                    profilePhotos = updatedList
                    mainPhotoUrl = updatedMain
                } else {
                    Toast.makeText(context, "Profil fotoğrafı yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, 960)
                }
                if (compressed != null) {
                    newCoverUrl = compressed
                } else {
                    Toast.makeText(context, "Kapak fotoğrafı yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = { Text(strings.editProfile) },
                actions = {
                    TextButton(onClick = {
                        val pendingUrl = ProfileLinksUtils.normalizeOpenUrl(draftLinkUrl)
                        val finalLinks = if (
                            pendingUrl != null &&
                            profileLinks.none { it.url.equals(pendingUrl, ignoreCase = true) }
                        ) {
                            profileLinks + com.example.core.util.ProfileLinkItem(
                                label = draftLinkLabel.trim().take(24),
                                url = pendingUrl
                            )
                        } else {
                            profileLinks
                        }
                        val serializedWebsite = ProfileLinksUtils.serializeLinks(finalLinks)
                        val encodedBirthday = BirthdayUtils.encode(birthdayInfo)
                        onSave(displayName, bio, serializedWebsite, encodedBirthday, privateAccount, mainPhotoUrl, profilePhotos, newCoverUrl)
                    }) {
                        Text(strings.save, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .heightIn(min = 165.dp, max = 235.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                    .clickable {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                val cover = newCoverUrl ?: account.coverUrl
                if (cover.isNotBlank()) {
                    AsyncImage(model = cover, contentDescription = "Kapak", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Surface(color = Color.Black.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kapak Fotoğrafını Değiştir", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            var showEditAvatarPreview by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        UserAvatar(
                            photoUrl = mainPhotoUrl,
                            displayName = displayName,
                            size = 62.dp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    viewerStartIndex = 0
                                    showEditAvatarPreview = true
                                }
                                .testTag("edit_profile_avatar_zoom_button")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Profil Fotoğrafları (${profilePhotos.size}/${ProfilePhotoUtils.MAX_PROFILE_PHOTOS})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "En fazla 3 fotoğraf ekleyebilirsiniz. Bir tanesi ana profil fotoğrafınız olur.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (profilePhotos.size < ProfilePhotoUtils.MAX_PROFILE_PHOTOS) {
                            OutlinedButton(
                                onClick = {
                                    pendingPhotoSlotIndex = null
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_profile_add_photo_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ekle")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (slot in 0 until ProfilePhotoUtils.MAX_PROFILE_PHOTOS) {
                            val photo = profilePhotos.getOrNull(slot)
                            val isMain = photo != null && (photo == mainPhotoUrl || (mainPhotoUrl.isBlank() && slot == 0))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isMain) 2.dp else 1.dp,
                                    color = if (isMain) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(142.dp)
                                    .testTag("profile_photo_slot_$slot")
                            ) {
                                if (photo != null) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .clickable {
                                                    viewerStartIndex = slot
                                                    showEditAvatarPreview = true
                                                }
                                        ) {
                                            AsyncImage(
                                                model = photo,
                                                contentDescription = "Profil fotoğrafı ${slot + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isMain) {
                                                Surface(
                                                    color = PrimaryBlue,
                                                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                                                    modifier = Modifier.align(Alignment.TopStart)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Star,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                        Text(
                                                            text = "Ana",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    val (updatedList, updatedMain) = ProfilePhotoUtils.removePhotoAt(
                                                        currentPhotos = profilePhotos,
                                                        currentMainPhotoUrl = mainPhotoUrl,
                                                        index = slot
                                                    )
                                                    profilePhotos = updatedList
                                                    mainPhotoUrl = updatedMain
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .testTag("profile_photo_remove_$slot")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.6f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Fotoğrafı kaldır",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isMain) {
                                                Surface(
                                                    onClick = {
                                                        pendingPhotoSlotIndex = slot
                                                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = PrimaryBlue.copy(alpha = 0.12f),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp)
                                                        .minimumInteractiveComponentSize()
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "Değiştir",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = PrimaryBlue,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            } else {
                                                Surface(
                                                    onClick = {
                                                        val (reordered, promoted) = ProfilePhotoUtils.setMainPhotoAt(
                                                            currentPhotos = profilePhotos,
                                                            index = slot
                                                        )
                                                        profilePhotos = reordered
                                                        mainPhotoUrl = promoted
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = PrimaryBlue.copy(alpha = 0.14f),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("profile_photo_set_main_$slot")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "Ana Yap",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = PrimaryBlue,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable {
                                                pendingPhotoSlotIndex = null
                                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                                contentDescription = "Fotoğraf ekle",
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Text(
                                                text = "Foto ${slot + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (showEditAvatarPreview) {
                ProfilePhotoViewerDialog(
                    photoUrl = mainPhotoUrl,
                    displayName = displayName.ifBlank { account.displayName },
                    username = account.username,
                    photoUrls = profilePhotos,
                    initialIndex = viewerStartIndex,
                    onDismiss = { showEditAvatarPreview = false }
                )
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Görünen isim") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                onClick = onChangeUsernameClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.username, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("@${account.username}", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(strings.edit, color = PrimaryBlue, style = MaterialTheme.typography.labelLarge)
                }
            }
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Biyografi") },
                maxLines = 3,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Default),
                modifier = Modifier.fillMaxWidth()
            )
            ProfileLinksEditorSection(
                links = profileLinks,
                draftLabel = draftLinkLabel,
                draftUrl = draftLinkUrl,
                onDraftLabelChange = { draftLinkLabel = it },
                onDraftUrlChange = { draftLinkUrl = it },
                onLinksChange = { profileLinks = it }
            )
            BirthdayEditorSection(
                birthday = birthdayInfo,
                onBirthdayChange = { birthdayInfo = it }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gizli Hesap", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Gizli hesaplarda takip istekleri onay gerektirir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FollowListsScreen(
    initialTab: Int,
    profileViewModel: ProfileViewModel,
    onBack: () -> Unit,
    onUserClick: (String) -> Unit
) {
    ImeAwareBackHandler { onBack() }
    val strings = LocalAppStrings.current
    var tab by rememberSaveable { mutableStateOf(initialTab.coerceIn(0, 1)) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val followers by profileViewModel.myFollowers.collectAsStateWithLifecycle()
    val following by profileViewModel.myFollowing.collectAsStateWithLifecycle()
    val directory by profileViewModel.directoryProfiles.collectAsStateWithLifecycle()
    val directoryMap = remember(directory) { directory.associateBy { it.uid } }
    val activeDirectoryUids = remember(directory) {
        directory.filter { !it.accountFrozen }.map { it.uid }.toSet()
    }
    val visibleFollowers = remember(followers, directory, activeDirectoryUids) {
        if (directory.isEmpty()) followers else followers.filter { it.followerUid in activeDirectoryUids }
    }
    val visibleFollowing = remember(following, directory, activeDirectoryUids) {
        if (directory.isEmpty()) following else following.filter { it.targetUid in activeDirectoryUids }
    }
    val followingUidSet = remember(visibleFollowing) { visibleFollowing.map { it.targetUid }.toSet() }
    val followerUidSet = remember(visibleFollowers) { visibleFollowers.map { it.followerUid }.toSet() }

    val filteredFollowers = remember(visibleFollowers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) visibleFollowers
        else visibleFollowers.filter {
            it.followerDisplayName.lowercase().contains(q) ||
                it.followerUsername.lowercase().contains(q)
        }
    }
    val filteredFollowing = remember(visibleFollowing, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) visibleFollowing
        else visibleFollowing.filter {
            it.targetDisplayName.lowercase().contains(q) ||
                it.targetUsername.lowercase().contains(q)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("follow_lists_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = strings.connections,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${visibleFollowers.size} ${strings.followers.lowercase()} • ${visibleFollowing.size} ${strings.following.lowercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                FollowSegmentedTabs(
                    selectedTab = tab,
                    followersLabel = strings.followers,
                    followersCount = visibleFollowers.size,
                    followingLabel = strings.following,
                    followingCount = visibleFollowing.size,
                    onSelectTab = { tab = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                FollowSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = if (tab == 0) "Takipçilerde ara..." else "Takip edilenlerde ara..."
                )
                Spacer(modifier = Modifier.height(12.dp))

                when (tab) {
                    0 -> {
                        if (filteredFollowers.isEmpty()) {
                            FollowEmptyCard(
                                icon = if (searchQuery.isNotBlank()) Icons.Rounded.PersonSearch else Icons.Rounded.PersonAdd,
                                title = if (searchQuery.isNotBlank()) "Sonuç bulunamadı" else strings.followers,
                                subtitle = if (searchQuery.isNotBlank()) {
                                    "\"$searchQuery\" ile eşleşen takipçi bulunamadı."
                                } else {
                                    "Sizi takip eden kişiler burada şık bir liste halinde görünecek."
                                }
                            )
                        } else {
                            val listState = rememberLazyListState()
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(bottom = 24.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .lazyListScrollbar(listState),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredFollowers, key = { it.id }) { rel ->
                                    val profile = directoryMap[rel.followerUid]
                                    val isMutual = rel.followerUid in followingUidSet
                                    FollowUserCard(
                                        photoUrl = profile?.photoUrl?.ifBlank { rel.followerPhotoUrl } ?: rel.followerPhotoUrl,
                                        displayName = (profile?.displayName?.ifBlank { rel.followerDisplayName } ?: rel.followerDisplayName)
                                            .ifBlank { rel.followerUsername },
                                        username = rel.followerUsername,
                                        bio = profile?.bio.orEmpty(),
                                        isOnline = profile?.onlineNow == true,
                                        relationBadge = if (isMutual) "Takipleşiyorsunuz" else null,
                                        onClick = { onUserClick(rel.followerUid) },
                                        trailingContent = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        if (filteredFollowing.isEmpty()) {
                            FollowEmptyCard(
                                icon = Icons.Rounded.PersonSearch,
                                title = if (searchQuery.isNotBlank()) "Sonuç bulunamadı" else strings.following,
                                subtitle = if (searchQuery.isNotBlank()) {
                                    "\"$searchQuery\" ile eşleşen takip edilen hesap bulunamadı."
                                } else {
                                    "Takip ettiğiniz hesaplar burada görünecek."
                                }
                            )
                        } else {
                            val listState = rememberLazyListState()
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(bottom = 24.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .lazyListScrollbar(listState),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredFollowing, key = { it.id }) { rel ->
                                    val profile = directoryMap[rel.targetUid]
                                    val followsMeBack = rel.targetUid in followerUidSet
                                    FollowUserCard(
                                        photoUrl = profile?.photoUrl?.ifBlank { rel.targetPhotoUrl } ?: rel.targetPhotoUrl,
                                        displayName = (profile?.displayName?.ifBlank { rel.targetDisplayName } ?: rel.targetDisplayName)
                                            .ifBlank { rel.targetUsername },
                                        username = rel.targetUsername,
                                        bio = profile?.bio.orEmpty(),
                                        isOnline = profile?.onlineNow == true,
                                        relationBadge = if (followsMeBack) "Seni takip ediyor" else null,
                                        onClick = { onUserClick(rel.targetUid) },
                                        trailingContent = {
                                            OutlinedButton(
                                                onClick = { profileViewModel.unfollow(rel.targetUid) },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 40.dp)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("follow_list_unfollow_${rel.targetUid}")
                                            ) {
                                                Text(
                                                    text = strings.unfollow,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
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
private fun FollowSegmentedTabs(
    selectedTab: Int,
    followersLabel: String,
    followersCount: Int,
    followingLabel: String,
    followingCount: Int,
    onSelectTab: (Int) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val trackBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.52f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val thumbBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = trackBg,
        border = BorderStroke(0.75.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple(0, followersLabel, followersCount),
                Triple(1, followingLabel, followingCount)
            ).forEach { (index, label, count) ->
                val selected = selectedTab == index
                Surface(
                    onClick = { onSelectTab(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) thumbBg else Color.Transparent,
                    border = if (selected) BorderStroke(0.75.dp, borderColor) else null,
                    shadowElevation = if (selected && !isDark) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(if (index == 0) "follow_tab_followers" else "follow_tab_following")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                PrimaryBlue.copy(alpha = if (isDark) 0.22f else 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            }
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Temizle",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else null,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("follow_list_search_input")
    )
}

@Composable
private fun FollowUserCard(
    photoUrl: String,
    displayName: String,
    username: String,
    bio: String = "",
    isOnline: Boolean = false,
    relationBadge: String? = null,
    onClick: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        color = if (isOnline) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                UserAvatar(
                    photoUrl = photoUrl,
                    displayName = displayName,
                    size = 46.dp,
                    isOnline = isOnline
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    VerifiedAccountBadge(username = username, iconSize = 15.dp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "@$username",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!relationBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PrimaryBlue.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = relationBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = PrimaryBlue,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (bio.isNotBlank()) {
                    Text(
                        text = bio.replace('\n', ' ').trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            }
        }
    }
}

@Composable
private fun FollowEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserNotFoundProfileScreen(
    onBack: () -> Unit
) {
    ImeAwareBackHandler { onBack() }
    val strings = LocalAppStrings.current
    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("user_not_found_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = { Text(strings.profileTitle) }
            )
        },
        modifier = Modifier.testTag("user_not_found_screen")
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOff,
                            contentDescription = "Kullanıcı bulunamadı",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "Kullanıcı bulunamadı",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Bu hesap kapatılmış, dondurulmuş veya kalıcı olarak silinmiş olabilir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onBack,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.back)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherUserProfileScreen(
    target: PublicProfile,
    profileViewModel: ProfileViewModel,
    isFollowing: Boolean,
    isRequested: Boolean,
    myFollowingUids: Set<String>,
    authorStatusGroup: StatusAuthorGroup? = null,
    availableChats: List<ChatRoom> = emptyList(),
    onSharePostToChat: (ChatRoom, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onSharePostToUser: (PublicProfile, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onShareProfileToChat: (ChatRoom, PublicProfile, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onShareProfileToUser: (PublicProfile, PublicProfile, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onOpenStatusGroup: ((StatusAuthorGroup) -> Unit)? = null,
    onInspectUserProfile: (String) -> Unit = {},
    onBack: () -> Unit,
    onMessageClick: () -> Unit,
    onCallClick: (() -> Unit)? = null,
    autoPlayPostVideos: Boolean = true,
    isBlockedByMe: Boolean = false,
    onUnblockUser: (() -> Unit)? = null,
    isOfficialImaChat: Boolean = false,
    onModeratePost: ((ProfilePost) -> Unit)? = null
) {
    if (target.accountFrozen) {
        UserNotFoundProfileScreen(onBack = onBack)
        return
    }

    ImeAwareBackHandler { onBack() }
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val directory by profileViewModel.directoryProfiles.collectAsStateWithLifecycle()
    val targetFollowers by profileViewModel.observeOtherFollowers(target.uid, target.privateAccount)
        .collectAsStateWithLifecycle(emptyList())
    val targetFollowing by profileViewModel.observeOtherFollowing(target.uid)
        .collectAsStateWithLifecycle(emptyList())
    val incomingRequests by profileViewModel.incomingRequests.collectAsStateWithLifecycle()
    val pendingIncomingRequest = remember(incomingRequests, target.uid) {
        incomingRequests.firstOrNull { it.fromUid == target.uid }
    }
    var isRespondingToIncomingRequest by remember(target.uid) { mutableStateOf(false) }
    LaunchedEffect(pendingIncomingRequest?.id) {
        isRespondingToIncomingRequest = false
    }

    val activeDirectoryUids = remember(directory) {
        directory.filter { !it.accountFrozen }.map { it.uid }.toSet()
    }
    val visibleTargetFollowers = remember(targetFollowers, directory, activeDirectoryUids) {
        if (directory.isEmpty()) targetFollowers else targetFollowers.filter { it.followerUid in activeDirectoryUids }
    }
    val visibleTargetFollowing = remember(targetFollowing, directory, activeDirectoryUids) {
        if (directory.isEmpty()) targetFollowing else targetFollowing.filter { it.targetUid in activeDirectoryUids }
    }

    val isTargetOfficialAccount = isOfficialVerifiedUsername(target.username)
    val targetBirthday = remember(target.city) { BirthdayUtils.parse(target.city) }
    val isTargetBirthdayToday = rememberIsBirthdayToday(targetBirthday)
    val canViewPosts = !target.privateAccount || isFollowing
    val canInspectFollowLists = !isTargetOfficialAccount && !target.privateAccount && isFollowing
    val targetPosts by profileViewModel.observePostsForUser(
        targetUid = target.uid,
        targetPrivate = target.privateAccount,
        isFollowing = isFollowing
    ).collectAsStateWithLifecycle(emptyList())
    val mutualFollowersCount = visibleTargetFollowers.count { it.followerUid in myFollowingUids }

    var showReportDialog by remember { mutableStateOf(false) }
    var showMoreActionsMenu by remember { mutableStateOf(false) }
    var showFollowListSheet by remember { mutableStateOf(false) }
    var followListSheetTab by remember { mutableIntStateOf(0) }
    var showOtherEnlargedPhoto by rememberSaveable { mutableStateOf(false) }
    var showOtherAvatarMenu by remember { mutableStateOf(false) }
    var showOtherProfileShareSheet by remember { mutableStateOf(false) }
    var otherProfileShareTargetKey by remember { mutableStateOf<String?>(null) }
    var otherProfileShareError by remember { mutableStateOf<String?>(null) }

    val openFollowListsSheet: (Int) -> Unit = { initialTab ->
        when {
            isTargetOfficialAccount -> profileViewModel.showFeedback(
                "@imachat resmi hesabının takipçi ve takip edilen bilgileri yalnızca hesap sahibi tarafından görüntülenebilir."
            )
            target.privateAccount -> profileViewModel.showFeedback(
                "Gizli hesapların takipçi ve takip edilen listesi görüntülenemez."
            )
            !isFollowing -> profileViewModel.showFeedback(
                "Takipçileri ve takip edilenleri görmek için bu hesabı takip edin."
            )
            else -> {
                followListSheetTab = initialTab
                showFollowListSheet = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScrollbar(scrollState)
                    .verticalScroll(scrollState)
            ) {
                val hasTargetStoryRing = authorStatusGroup != null
                val otherRingPadding = 3.dp

                ProfileHeroBanner(
                    coverUrl = target.coverUrl,
                    coverContentDescription = "Kapak",
                    leadingOverlay = {
                        ProfileOverlayIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            onClick = onBack,
                            modifier = Modifier.testTag("other_profile_back_button")
                        )
                    },
                    titleOverlay = {
                        ProfileOverlayHandlePill(
                            text = "@${target.username}",
                            trailingContent = {
                                VerifiedAccountBadge(username = target.username, iconSize = 16.dp)
                            }
                        )
                    },
                    trailingOverlay = {
                        ProfileOverlayIconButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = "Profili Paylaş",
                            onClick = {
                                otherProfileShareError = null
                                showOtherProfileShareSheet = true
                            },
                            modifier = Modifier.testTag("other_profile_share_button")
                        )
                        Box {
                            ProfileOverlayIconButton(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Diğer seçenekler",
                                onClick = { showMoreActionsMenu = true },
                                modifier = Modifier.testTag("other_profile_more_button")
                            )
                            DropdownMenu(
                                expanded = showMoreActionsMenu,
                                onDismissRequest = { showMoreActionsMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Profili Paylaş") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        otherProfileShareError = null
                                        showOtherProfileShareSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.report) },
                                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                    onClick = {
                                        showMoreActionsMenu = false
                                        showReportDialog = true
                                    }
                                )
                                if (isBlockedByMe && onUnblockUser != null) {
                                    DropdownMenuItem(
                                        text = { Text("Engeli Kaldır", color = PrimaryBlue) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = PrimaryBlue)
                                        },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            onUnblockUser()
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(strings.block, color = ErrorRed) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Block, contentDescription = null, tint = ErrorRed)
                                        },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            profileViewModel.blockUser(target)
                                            onBack()
                                        }
                                    )
                                }
                            }
                        }
                    },
                    avatarContent = {
                        Box(
                            modifier = Modifier.padding(
                                start = if (isTargetBirthdayToday) 10.dp else 18.dp
                            )
                        ) {
                            BirthdayCelebrationAvatarFrame(
                                birthday = targetBirthday,
                                avatarSize = 86.dp + otherRingPadding * 2 + if (hasTargetStoryRing) 6.dp else 0.dp,
                                isActive = isTargetBirthdayToday
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(otherRingPadding)
                                ) {
                                    UserAvatar(
                                        photoUrl = target.photoUrl,
                                        displayName = target.displayName,
                                        size = 86.dp,
                                        isOnline = target.onlineNow,
                                        hasUnseenStory = authorStatusGroup?.hasUnseen == true,
                                        hasSeenStory = authorStatusGroup != null && !authorStatusGroup.hasUnseen,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                if (authorStatusGroup != null && onOpenStatusGroup != null) {
                                                    showOtherAvatarMenu = true
                                                } else {
                                                    showOtherEnlargedPhoto = true
                                                }
                                            }
                                            .testTag("other_profile_avatar_status_ring")
                                    )
                                }
                            }
                            if (authorStatusGroup != null && onOpenStatusGroup != null) {
                                DropdownMenu(
                                    expanded = showOtherAvatarMenu,
                                    onDismissRequest = { showOtherAvatarMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Profil Fotoğrafını Büyüt") },
                                        onClick = {
                                            showOtherAvatarMenu = false
                                            showOtherEnlargedPhoto = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Durumları Görüntüle (${authorStatusGroup.stories.size})") },
                                        onClick = {
                                            showOtherAvatarMenu = false
                                            onOpenStatusGroup(authorStatusGroup)
                                        }
                                    )
                                }
                            }
                        }
                    },
                    seamTrailingContent = {
                        if (authorStatusGroup != null && onOpenStatusGroup != null) {
                            Surface(
                                onClick = { onOpenStatusGroup(authorStatusGroup) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (authorStatusGroup.hasUnseen) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (authorStatusGroup.hasUnseen) PrimaryBlue.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 20.dp, bottom = 8.dp)
                                    .testTag("other_profile_view_status_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = "Durumları görüntüle",
                                        tint = if (authorStatusGroup.hasUnseen) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${authorStatusGroup.stories.size} aktif durum",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (authorStatusGroup.hasUnseen) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (target.privateAccount) MaterialTheme.colorScheme.surfaceContainerHigh else Turquoise.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (target.privateAccount) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f) else Turquoise.copy(alpha = 0.36f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 20.dp, bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (target.privateAccount) Icons.Rounded.Lock else Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = if (target.privateAccount) MaterialTheme.colorScheme.onSurfaceVariant else Turquoise,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (target.privateAccount) strings.privateLabel else strings.publicLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (target.privateAccount) MaterialTheme.colorScheme.onSurfaceVariant else Turquoise
                                    )
                                }
                            }
                        }
                    }
                )

                if (showOtherEnlargedPhoto) {
                    ProfilePhotoViewerDialog(
                        photoUrl = target.photoUrl,
                        displayName = target.displayName,
                        username = target.username,
                        photoUrls = target.photoUrls,
                        onDismiss = { showOtherEnlargedPhoto = false }
                    )
                }

                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = target.displayName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 24.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        VerifiedAccountBadge(
                            username = target.username,
                            iconSize = 22.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isBlockedByMe) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("other_profile_blocked_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                if (onUnblockUser != null) {
                                    TextButton(
                                        onClick = onUnblockUser,
                                        modifier = Modifier.testTag("other_profile_unblock_button")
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileUsernameChip(username = target.username)
                        if (target.onlineNow) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(OnlineGreen)
                                    )
                                    Text(
                                        text = "Çevrimiçi",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (targetBirthday != null && targetBirthday.showOnProfile) {
                            BirthdayDateChip(
                                birthday = targetBirthday,
                                isBirthdayToday = isTargetBirthdayToday
                            )
                        }
                    }

                    if (target.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val bioContext = LocalContext.current
                        val linkedBio = ChatLinkUtils.buildLinkedMessageText(
                            text = target.bio,
                            linkColor = PrimaryBlue,
                            clickable = true,
                            onOpenUrl = { url -> ChatLinkUtils.openUrlInBrowser(bioContext, url) }
                        )
                        LiveEditableSpot(
                            key = null,
                            label = "Biyografi Kartı",
                            group = "Profil",
                            colorRole = LiveColorRole.SURFACE_DARK,
                            shape = RoundedCornerShape(16.dp),
                            showBadge = false
                        ) {
                            ProfileEditorialBioCard(text = linkedBio)
                        }
                    }

                    if (isTargetBirthdayToday && targetBirthday != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        BirthdayCelebrationBanner(
                            displayName = target.displayName,
                            birthday = targetBirthday,
                            isOwnProfile = false,
                            onCelebrateClick = onMessageClick
                        )
                    }

                    if (target.website.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ProfileLinksSection(rawWebsite = target.website)
                    }

                    if (!isTargetOfficialAccount) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val statsItems = buildList {
                            if (canViewPosts) {
                                add(
                                    ProfileStatItem(
                                        count = targetPosts.size,
                                        label = strings.postsTitle,
                                        accentColor = Color.White,
                                        icon = Icons.Rounded.Collections,
                                        onClick = {}
                                    )
                                )
                            }
                            add(
                                ProfileStatItem(
                                    count = if (canInspectFollowLists) visibleTargetFollowers.size else target.followersCount.toInt(),
                                    label = strings.followers,
                                    accentColor = Color.White,
                                    icon = Icons.Rounded.Group,
                                    liveEditKey = "followers",
                                    onClick = { openFollowListsSheet(0) }
                                )
                            )
                            add(
                                ProfileStatItem(
                                    count = if (canInspectFollowLists) visibleTargetFollowing.size else target.followingCount.toInt(),
                                    label = strings.following,
                                    accentColor = Color.White,
                                    icon = Icons.Rounded.PeopleOutline,
                                    liveEditKey = "following",
                                    onClick = { openFollowListsSheet(1) }
                                )
                            )
                            add(
                                ProfileStatItem(
                                    count = mutualFollowersCount,
                                    label = "Ortak",
                                    accentColor = Color.White,
                                    icon = Icons.Rounded.Handshake,
                                    onClick = { openFollowListsSheet(0) }
                                )
                            )
                        }
                        ProfileStatsStrip(items = statsItems)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (pendingIncomingRequest != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PrimaryBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .testTag("other_profile_incoming_request_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryBlue.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            tint = PrimaryBlue,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${target.displayName.ifBlank { "@${target.username}" }} seni takip etmek istiyor",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Takip isteğini onaylayabilir veya reddedebilirsin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (!isRespondingToIncomingRequest) {
                                                isRespondingToIncomingRequest = true
                                                profileViewModel.respondToRequest(pendingIncomingRequest, true) { ok ->
                                                    if (!ok) isRespondingToIncomingRequest = false
                                                }
                                            }
                                        },
                                        enabled = !isRespondingToIncomingRequest,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PrimaryBlue,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("other_profile_accept_request_button")
                                    ) {
                                        if (isRespondingToIncomingRequest) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Onayla", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (!isRespondingToIncomingRequest) {
                                                isRespondingToIncomingRequest = true
                                                profileViewModel.respondToRequest(pendingIncomingRequest, false) { ok ->
                                                    if (!ok) isRespondingToIncomingRequest = false
                                                }
                                            }
                                        },
                                        enabled = !isRespondingToIncomingRequest,
                                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("other_profile_reject_request_button")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reddet", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val followLabel = when {
                            isFollowing -> strings.unfollow
                            isRequested -> strings.requestedBtn
                            target.privateAccount -> strings.sendFollowRequest
                            else -> strings.follow
                        }
                        if (!isFollowing && !isRequested) {
                            ProfilePrimaryGradientButton(
                                text = followLabel,
                                icon = Icons.Rounded.PersonAdd,
                                onClick = { profileViewModel.followOrRequest(target) },
                                gradientColors = listOf(PrimaryBlue, Color(0xFF199ED6)),
                                modifier = Modifier.weight(1f)
                            )
                            ProfileSecondaryTonalButton(
                                text = strings.sendMessage,
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                onClick = onMessageClick,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            ProfileSecondaryTonalButton(
                                text = followLabel,
                                icon = if (isFollowing) Icons.Rounded.Check else Icons.Rounded.HourglassTop,
                                onClick = {
                                    if (isFollowing) profileViewModel.unfollow(target.uid)
                                    else profileViewModel.followOrRequest(target)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ProfilePrimaryGradientButton(
                                text = strings.sendMessage,
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                onClick = onMessageClick,
                                gradientColors = listOf(PrimaryBlue, Color(0xFF199ED6)),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (onCallClick != null) {
                            ProfileIconSquircleButton(
                                icon = Icons.Rounded.Call,
                                contentDescription = "Sesli Ara",
                                onClick = onCallClick,
                                tint = Turquoise,
                                containerColor = Turquoise.copy(alpha = 0.14f),
                                borderColor = Turquoise.copy(alpha = 0.42f),
                                modifier = Modifier.testTag("other_profile_call_button")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                ProfilePostsSection(
                    posts = if (canViewPosts) targetPosts else emptyList(),
                    isOwner = false,
                    isPrivateLocked = !canViewPosts,
                    profileViewModel = profileViewModel,
                    availableChats = availableChats,
                    directoryProfiles = directory,
                    onSharePostToChat = onSharePostToChat,
                    onSharePostToUser = onSharePostToUser,
                    onInspectUserProfile = onInspectUserProfile,
                    onAddPostClick = {},
                    onEditPost = {},
                    onDeletePost = {},
                    autoPlayVideos = autoPlayPostVideos,
                    isOfficialImaChat = isOfficialImaChat,
                    onModeratePost = onModeratePost
                )
                Spacer(modifier = Modifier.height(36.dp))
            }
        }
        BirthdayConfettiRainOverlay(
            isActive = isTargetBirthdayToday,
            triggerKey = target.uid,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (showFollowListSheet && canInspectFollowLists) {
        OtherUserFollowListsSheet(
            targetUsername = target.username,
            initialTab = followListSheetTab,
            followers = visibleTargetFollowers,
            following = visibleTargetFollowing,
            onSelectUser = { selectedUid ->
                showFollowListSheet = false
                if (selectedUid != profileViewModel.currentUserId) {
                    onInspectUserProfile(selectedUid)
                }
            },
            onDismiss = { showFollowListSheet = false }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Spam") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            properties = nonDismissingDialogProperties(),
            title = { Text(strings.report) },
            text = {
                Column {
                    DialogImeBackHandler(onDismiss = { showReportDialog = false })
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(strings.report) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    profileViewModel.report(target.uid, "USER", reason, "")
                    showReportDialog = false
                }) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showOtherProfileShareSheet) {
        ProfileShareSheet(
            profile = target,
            currentUserId = profileViewModel.currentUserId,
            chats = availableChats,
            directoryProfiles = directory,
            sendingTargetKey = otherProfileShareTargetKey,
            errorMessage = otherProfileShareError,
            onShareToChat = { room, note ->
                otherProfileShareError = null
                otherProfileShareTargetKey = "chat_${room.id}"
                onShareProfileToChat(room, target, note) { ok, err ->
                    otherProfileShareTargetKey = null
                    if (ok) {
                        showOtherProfileShareSheet = false
                    } else {
                        otherProfileShareError = err ?: "Profil paylaşılamadı."
                    }
                }
            },
            onShareToUser = { user, note ->
                otherProfileShareError = null
                otherProfileShareTargetKey = "user_${user.uid}"
                onShareProfileToUser(user, target, note) { ok, err ->
                    otherProfileShareTargetKey = null
                    if (ok) {
                        showOtherProfileShareSheet = false
                    } else {
                        otherProfileShareError = err ?: "Profil paylaşılamadı."
                    }
                }
            },
            onDismiss = {
                if (otherProfileShareTargetKey == null) {
                    otherProfileShareError = null
                    showOtherProfileShareSheet = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OtherUserFollowListsSheet(
    targetUsername: String,
    initialTab: Int,
    followers: List<FollowRelation>,
    following: List<FollowRelation>,
    onSelectUser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredFollowers = remember(followers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) followers
        else followers.filter {
            it.followerDisplayName.lowercase().contains(q) ||
                it.followerUsername.lowercase().contains(q)
        }
    }
    val filteredFollowing = remember(following, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) following
        else following.filter {
            it.targetDisplayName.lowercase().contains(q) ||
                it.targetUsername.lowercase().contains(q)
        }
    }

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
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.connections,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@$targetUsername",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            FollowSegmentedTabs(
                selectedTab = selectedTab,
                followersLabel = strings.followers,
                followersCount = followers.size,
                followingLabel = strings.following,
                followingCount = following.size,
                onSelectTab = { selectedTab = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            FollowSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = if (selectedTab == 0) "Takipçilerde ara..." else "Takip edilenlerde ara..."
            )
            Spacer(modifier = Modifier.height(12.dp))
            val listState = rememberLazyListState()
            if (selectedTab == 0) {
                if (filteredFollowers.isEmpty()) {
                    FollowEmptyCard(
                        icon = if (searchQuery.isNotBlank()) Icons.Rounded.PersonSearch else Icons.Rounded.PersonAdd,
                        title = if (searchQuery.isNotBlank()) "Sonuç bulunamadı" else strings.followers,
                        subtitle = if (searchQuery.isNotBlank()) {
                            "\"$searchQuery\" ile eşleşen takipçi bulunamadı."
                        } else {
                            "Henüz aktif takipçi yok."
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .lazyListScrollbar(listState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredFollowers, key = { it.id }) { rel ->
                            FollowUserCard(
                                photoUrl = rel.followerPhotoUrl,
                                displayName = rel.followerDisplayName.ifBlank { rel.followerUsername },
                                username = rel.followerUsername,
                                onClick = { onSelectUser(rel.followerUid) },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            } else {
                if (filteredFollowing.isEmpty()) {
                    FollowEmptyCard(
                        icon = Icons.Rounded.PersonSearch,
                        title = if (searchQuery.isNotBlank()) "Sonuç bulunamadı" else strings.following,
                        subtitle = if (searchQuery.isNotBlank()) {
                            "\"$searchQuery\" ile eşleşen takip edilen hesap bulunamadı."
                        } else {
                            "Henüz takip edilen aktif hesap yok."
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .lazyListScrollbar(listState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredFollowing, key = { it.id }) { rel ->
                            FollowUserCard(
                                photoUrl = rel.targetPhotoUrl,
                                displayName = rel.targetDisplayName.ifBlank { rel.targetUsername },
                                username = rel.targetUsername,
                                onClick = { onSelectUser(rel.targetUid) },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
