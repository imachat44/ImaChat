package com.example.features.profile

import androidx.core.net.toUri

import android.content.Intent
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import android.widget.Toast
import java.io.File
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.isModerationActive
import com.example.core.model.isModerationRestricted
import com.example.core.util.DateFormatUtils
import com.example.core.util.MediaUtils
import com.example.core.util.MentionAndPresenceUtils
import com.example.core.util.PostMetaUtils
import com.example.core.util.PostShareLinkUtils
import com.example.core.util.PostVideoUtils
import com.example.features.admin.PostModerationStatusPill
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfilePostsSection(
    posts: List<ProfilePost>,
    isOwner: Boolean,
    isPrivateLocked: Boolean,
    profileViewModel: ProfileViewModel,
    availableChats: List<ChatRoom> = emptyList(),
    directoryProfiles: List<PublicProfile> = emptyList(),
    onSharePostToChat: (ChatRoom, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onSharePostToUser: (PublicProfile, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Paylaşım yapılamadı.") },
    onAddPostToStory: ((ProfilePost) -> Unit)? = null,
    onInspectUserProfile: (String) -> Unit = {},
    onAddPostClick: () -> Unit,
    onEditPost: (ProfilePost) -> Unit,
    onDeletePost: (ProfilePost) -> Unit,
    autoPlayVideos: Boolean = true,
    isOfficialImaChat: Boolean = false,
    onModeratePost: ((ProfilePost) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val savedPostIds by profileViewModel.savedPostIds.collectAsStateWithLifecycle()
    val blockedUsers by profileViewModel.blockedUsers.collectAsStateWithLifecycle()
    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val visiblePosts = remember(posts, isOwner, isOfficialImaChat) {
        if (isOwner || isOfficialImaChat) posts
        else posts.filterNot { it.isModerationRestricted() }
    }

    var selectedDetailPostId by remember { mutableStateOf<String?>(null) }
    var viewerPost by remember { mutableStateOf<ProfilePost?>(null) }
    var viewerInitialPage by remember { mutableStateOf(0) }
    var deleteCandidate by remember { mutableStateOf<ProfilePost?>(null) }
    var likesSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var commentsSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var shareSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var sendingShareTargetKey by remember { mutableStateOf<String?>(null) }
    var shareErrorMessage by remember { mutableStateOf<String?>(null) }
    var controlsSheetPost by remember { mutableStateOf<ProfilePost?>(null) }

    var viewMode by remember { mutableStateOf(ProfilePostsViewMode.GRID) }
    var selectedFilter by remember { mutableStateOf(ProfilePostsFilter.ALL) }

    val sortedAllPosts = remember(visiblePosts) {
        visiblePosts.sortedWith(
            compareByDescending<ProfilePost> {
                PostMetaUtils.parsePostMeta(it.description).isPinned
            }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
        )
    }
    val photoCount = remember(sortedAllPosts) {
        sortedAllPosts.count { p -> p.imageUrls.any { !PostVideoUtils.isVideoMediaUrl(it) } }
    }
    val videoCount = remember(sortedAllPosts) {
        sortedAllPosts.count { p -> p.imageUrls.any { PostVideoUtils.isVideoMediaUrl(it) } }
    }
    val pinnedCount = remember(sortedAllPosts) {
        sortedAllPosts.count { p -> PostMetaUtils.parsePostMeta(p.description).isPinned }
    }
    val filteredPosts = remember(sortedAllPosts, selectedFilter) {
        when (selectedFilter) {
            ProfilePostsFilter.ALL -> sortedAllPosts
            ProfilePostsFilter.PHOTO -> sortedAllPosts.filter { p ->
                p.imageUrls.any { !PostVideoUtils.isVideoMediaUrl(it) }
            }
            ProfilePostsFilter.VIDEO -> sortedAllPosts.filter { p ->
                p.imageUrls.any { PostVideoUtils.isVideoMediaUrl(it) }
            }
            ProfilePostsFilter.PINNED -> sortedAllPosts.filter { p ->
                PostMetaUtils.parsePostMeta(p.description).isPinned
            }
        }
    }

    val headerSubtitle = when {
        isPrivateLocked -> "Yalnızca onaylı takipçiler görebilir"
        visiblePosts.isEmpty() -> if (isOwner) "Anılarını ve paylaşımlarını ekle" else "Henüz paylaşım yapılmadı"
        videoCount > 0 && photoCount > 0 -> "$photoCount fotoğraf • $videoCount video"
        videoCount > 0 -> "$videoCount video paylaşımı"
        photoCount > 0 -> "$photoCount fotoğraf paylaşımı"
        else -> "${visiblePosts.size} paylaşım"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ProfilePostsHeaderCard(
            title = strings.postsTitle,
            subtitle = headerSubtitle,
            count = visiblePosts.size,
            showCount = !isPrivateLocked,
            isOwner = isOwner,
            shareLabel = strings.sharePost,
            onShareClick = onAddPostClick
        )

        if (!isPrivateLocked && visiblePosts.isNotEmpty()) {
            ProfilePostsToolbar(
                viewMode = viewMode,
                selectedFilter = selectedFilter,
                allCount = sortedAllPosts.size,
                photoCount = photoCount,
                videoCount = videoCount,
                pinnedCount = pinnedCount,
                onViewModeChange = { viewMode = it },
                onFilterChange = { selectedFilter = it }
            )
        }

        if (isPrivateLocked) {
            ProfilePostsStatusCard(
                icon = Icons.Rounded.Lock,
                title = strings.privateAccountBanner,
                subtitle = strings.privatePostsHidden
            )
        } else if (visiblePosts.isEmpty()) {
            ProfilePostsStatusCard(
                icon = Icons.Rounded.PhotoLibrary,
                title = strings.noPostsTitle,
                subtitle = if (isOwner) strings.noPostsSubtitle else strings.otherNoPostsSubtitle,
                actionLabel = if (isOwner) strings.sharePost else null,
                onActionClick = if (isOwner) onAddPostClick else null
            )
        } else if (filteredPosts.isEmpty()) {
            ProfilePostsStatusCard(
                icon = Icons.Rounded.Collections,
                title = "Bu filtrede gönderi yok",
                subtitle = "Diğer paylaşımları görmek için tüm gönderilere dönebilirsiniz.",
                actionLabel = "Tümünü Göster",
                onActionClick = { selectedFilter = ProfilePostsFilter.ALL }
            )
        } else if (viewMode == ProfilePostsViewMode.GRID) {
            val postRows = remember(filteredPosts) { filteredPosts.chunked(3) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_posts_grid"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                postRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { post ->
                            ProfilePostGridTile(
                                post = post,
                                onClick = { selectedDetailPostId = post.id },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_posts_feed"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                filteredPosts.forEach { post ->
                    key(post.id) {
                        ProfileFeedPostItem(
                            post = post,
                            isOwner = isOwner,
                            isSaved = post.id in savedPostIds,
                            profileViewModel = profileViewModel,
                            autoPlayVideos = autoPlayVideos,
                            directoryProfiles = directoryProfiles,
                            onPhotoClick = { pageIndex ->
                                viewerPost = post
                                viewerInitialPage = pageIndex
                            },
                            onLikesCountClick = {
                                if (isOwner || !post.hideLikeCount) {
                                    likesSheetPost = post
                                }
                            },
                            onCommentClick = { commentsSheetPost = post },
                            onShareClick = {
                                if (post.allowShare || isOwner) {
                                    sendingShareTargetKey = null
                                    shareErrorMessage = null
                                    shareSheetPost = post
                                } else {
                                    profileViewModel.showFeedback("Bu gönderide paylaşım kapatılmış.")
                                }
                            },
                            onAddToStoryClick = if (onAddPostToStory != null) {
                                {
                                    if (post.allowShare || isOwner) {
                                        onAddPostToStory(post)
                                    } else {
                                        profileViewModel.showFeedback("Bu gönderide paylaşım kapatılmış.")
                                    }
                                }
                            } else null,
                            onTaggedUserClick = { handle ->
                                val target = directoryProfiles.firstOrNull {
                                    it.username.equals(handle, ignoreCase = true)
                                }
                                if (target != null && target.uid != profileViewModel.currentUserId) {
                                    onInspectUserProfile(target.uid)
                                }
                            },
                            onControlsClick = { controlsSheetPost = post },
                            onEditClick = { onEditPost(post) },
                            onDeleteClick = { deleteCandidate = post },
                            onModerateClick = if (!isOwner && onModeratePost != null) {
                                { onModeratePost(post) }
                            } else null
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }

    val activeDetailPost = selectedDetailPostId?.let { id -> visiblePosts.firstOrNull { it.id == id } }
    if (activeDetailPost != null) {
        val likes by remember(activeDetailPost.id) {
            profileViewModel.observePostLikes(activeDetailPost.id)
        }.collectAsStateWithLifecycle(emptyList())
        val isLiked = likes.any { it.likerUid == profileViewModel.currentUserId }
        val isSaved = activeDetailPost.id in savedPostIds
        val detailScrollState = rememberScrollState()
        val isDarkDialog = MaterialTheme.colorScheme.background.luminance() < 0.5f

        Dialog(
            onDismissRequest = { selectedDetailPostId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (isDarkDialog) Color(0xFF0E1117) else Color(0xFFF8FAFC),
                border = BorderStroke(
                    1.dp,
                    if (isDarkDialog) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
                ),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 24.dp)
                    .testTag("profile_post_detail_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            .align(Alignment.CenterHorizontally)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Gönderi",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            activeDetailPost.authorUsername.takeIf { it.isNotBlank() }?.let { uname ->
                                Text(
                                    text = "@$uname",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            onClick = { selectedDetailPostId = null },
                            shape = CircleShape,
                            color = if (isDarkDialog) Color.White.copy(alpha = 0.1f) else Color(0xFFE2E8F0).copy(alpha = 0.7f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_post_detail_close")
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.close,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(detailScrollState)
                            .padding(12.dp)
                    ) {
                        ProfilePostCard(
                            post = activeDetailPost,
                            isOwner = isOwner,
                            isLiked = isLiked,
                            isSaved = isSaved,
                            autoPlayVideos = autoPlayVideos,
                            isMediaVisible = true,
                            directoryProfiles = directoryProfiles,
                            onPhotoClick = { pageIndex ->
                                viewerPost = activeDetailPost
                                viewerInitialPage = pageIndex
                            },
                            onLikeClick = { profileViewModel.togglePostLike(activeDetailPost) },
                            onLikesCountClick = {
                                if (isOwner || !activeDetailPost.hideLikeCount) {
                                    likesSheetPost = activeDetailPost
                                }
                            },
                            onCommentClick = { commentsSheetPost = activeDetailPost },
                            onShareClick = {
                                if (activeDetailPost.allowShare || isOwner) {
                                    sendingShareTargetKey = null
                                    shareErrorMessage = null
                                    shareSheetPost = activeDetailPost
                                } else {
                                    profileViewModel.showFeedback("Bu gönderide paylaşım kapatılmış.")
                                }
                            },
                            onAddToStoryClick = if (onAddPostToStory != null) {
                                {
                                    if (activeDetailPost.allowShare || isOwner) {
                                        selectedDetailPostId = null
                                        onAddPostToStory(activeDetailPost)
                                    } else {
                                        profileViewModel.showFeedback("Bu gönderide paylaşım kapatılmış.")
                                    }
                                }
                            } else null,
                            onSaveClick = { profileViewModel.toggleSavePost(activeDetailPost) },
                            onTogglePinClick = if (isOwner) {
                                { profileViewModel.togglePostPin(activeDetailPost) }
                            } else null,
                            onTaggedUserClick = { handle ->
                                val target = directoryProfiles.firstOrNull {
                                    it.username.equals(handle, ignoreCase = true)
                                }
                                if (target != null && target.uid != profileViewModel.currentUserId) {
                                    selectedDetailPostId = null
                                    onInspectUserProfile(target.uid)
                                }
                            },
                            onControlsClick = { controlsSheetPost = activeDetailPost },
                            onEditClick = {
                                selectedDetailPostId = null
                                onEditPost(activeDetailPost)
                            },
                            onDeleteClick = {
                                deleteCandidate = activeDetailPost
                            },
                            onModerateClick = if (!isOwner && onModeratePost != null) {
                                { onModeratePost(activeDetailPost) }
                            } else null
                        )
                    }
                }
            }
        }
    }

    viewerPost?.let { post ->
        PostPhotoViewerDialog(
            post = post,
            initialPage = viewerInitialPage,
            onDismiss = { viewerPost = null }
        )
    }

    likesSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        val likes by remember(livePost.id) {
            profileViewModel.observePostLikes(livePost.id)
        }.collectAsStateWithLifecycle(emptyList())
        PostLikesSheet(
            likes = likes,
            onUserClick = { uid ->
                likesSheetPost = null
                if (uid != profileViewModel.currentUserId) {
                    onInspectUserProfile(uid)
                }
            },
            onDismiss = { likesSheetPost = null }
        )
    }

    commentsSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        val comments by remember(livePost.id) {
            profileViewModel.observePostComments(livePost.id)
        }.collectAsStateWithLifecycle(emptyList())
        PostCommentsSheet(
            post = livePost,
            isOwner = isOwner,
            currentUserId = profileViewModel.currentUserId,
            comments = comments,
            onSendComment = { text ->
                profileViewModel.addPostComment(livePost, text)
            },
            onDeleteComment = { commentId ->
                profileViewModel.deletePostComment(livePost.id, commentId)
            },
            onTogglePinComment = { commentId ->
                profileViewModel.toggleCommentPin(livePost, commentId)
            },
            onUserClick = { uid ->
                commentsSheetPost = null
                if (uid != profileViewModel.currentUserId) {
                    onInspectUserProfile(uid)
                }
            },
            onDismiss = { commentsSheetPost = null }
        )
    }

    shareSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        PostShareSheet(
            post = livePost,
            currentUserId = profileViewModel.currentUserId,
            chats = availableChats,
            directoryProfiles = directoryProfiles,
            blockedUids = blockedUids,
            sendingTargetKey = sendingShareTargetKey,
            errorMessage = shareErrorMessage,
            onShareToChat = { room, note ->
                sendingShareTargetKey = "chat_${room.id}"
                shareErrorMessage = null
                onSharePostToChat(room, livePost, note) { ok, err ->
                    sendingShareTargetKey = null
                    if (ok) {
                        profileViewModel.recordPostShare(livePost.id)
                        shareSheetPost = null
                    } else {
                        shareErrorMessage = err ?: "Gönderi paylaşılamadı."
                    }
                }
            },
            onShareToUser = { user, note ->
                sendingShareTargetKey = "user_${user.uid}"
                shareErrorMessage = null
                onSharePostToUser(user, livePost, note) { ok, err ->
                    sendingShareTargetKey = null
                    if (ok) {
                        profileViewModel.recordPostShare(livePost.id)
                        shareSheetPost = null
                    } else {
                        shareErrorMessage = err ?: "Gönderi paylaşılamadı."
                    }
                }
            },
            onShareToStory = if (onAddPostToStory != null) {
                {
                    shareSheetPost = null
                    onAddPostToStory(livePost)
                }
            } else null,
            onSystemShare = {
                val postUrl = PostShareLinkUtils.buildPostUrl(livePost.id)
                if (postUrl.isNotBlank()) {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, postUrl)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Gönderi Bağlantısını Paylaş"))
                        profileViewModel.recordPostShare(livePost.id)
                    }
                }
                shareSheetPost = null
            },
            onDismiss = {
                sendingShareTargetKey = null
                shareErrorMessage = null
                shareSheetPost = null
            }
        )
    }

    controlsSheetPost?.let { targetPost ->
        val livePost = posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        PostControlsSheet(
            post = livePost,
            onSaveControls = { hideLikes, hideComments, hideShares, allowComments, allowShare ->
                profileViewModel.updatePostControls(
                    postId = livePost.id,
                    hideLikeCount = hideLikes,
                    hideCommentCount = hideComments,
                    hideShareCount = hideShares,
                    allowComments = allowComments,
                    allowShare = allowShare
                ) {
                    controlsSheetPost = null
                }
            },
            onDismiss = { controlsSheetPost = null }
        )
    }

    deleteCandidate?.let { post ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.deletePost) },
            text = { Text(strings.deletePostConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePost(post)
                        deleteCandidate = null
                    }
                ) {
                    Text(strings.delete, color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun ProfileFeedPostItem(
    post: ProfilePost,
    isOwner: Boolean,
    isSaved: Boolean,
    profileViewModel: ProfileViewModel,
    autoPlayVideos: Boolean,
    directoryProfiles: List<PublicProfile>,
    onPhotoClick: (Int) -> Unit,
    onLikesCountClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToStoryClick: (() -> Unit)?,
    onTaggedUserClick: (String) -> Unit,
    onControlsClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onModerateClick: (() -> Unit)?
) {
    val likes by remember(post.id) {
        profileViewModel.observePostLikes(post.id)
    }.collectAsStateWithLifecycle(emptyList())
    val isLiked = likes.any { it.likerUid == profileViewModel.currentUserId }
    ProfilePostCard(
        post = post,
        isOwner = isOwner,
        isLiked = isLiked,
        isSaved = isSaved,
        directoryProfiles = directoryProfiles,
        autoPlayVideos = autoPlayVideos,
        isMediaVisible = true,
        onPhotoClick = onPhotoClick,
        onLikeClick = { profileViewModel.togglePostLike(post) },
        onLikesCountClick = onLikesCountClick,
        onCommentClick = onCommentClick,
        onShareClick = onShareClick,
        onAddToStoryClick = onAddToStoryClick,
        onSaveClick = { profileViewModel.toggleSavePost(post) },
        onTogglePinClick = if (isOwner) {
            { profileViewModel.togglePostPin(post) }
        } else null,
        onTaggedUserClick = onTaggedUserClick,
        onControlsClick = onControlsClick,
        onEditClick = onEditClick,
        onDeleteClick = onDeleteClick,
        onModerateClick = onModerateClick
    )
}

@Composable
private fun ProfilePostGridTile(
    post: ProfilePost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val photos = post.imageUrls
    val hasPhoto = photos.isNotEmpty()
    val meta = remember(post.description) { PostMetaUtils.parsePostMeta(post.description) }
    val taggedHandles = remember(meta, post.title) {
        PostMetaUtils.resolveAllTaggedHandles(meta, post.title, meta.cleanDescription)
    }
    val fallbackPalette = remember(post.id) {
        when (kotlin.math.abs(post.id.hashCode()) % 3) {
            0 -> listOf(Color(0xFF0B1F3A), Color(0xFF134E6F))
            1 -> listOf(Color(0xFF0F2942), PrimaryBlue)
            else -> listOf(Color(0xFF112233), Color(0xFF0E7490))
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (meta.isPinned) 1.2.dp else 0.7.dp,
            color = if (meta.isPinned) PrimaryBlue.copy(alpha = 0.65f)
            else Color.White.copy(alpha = 0.12f)
        ),
        shadowElevation = 2.dp,
        modifier = modifier
            .aspectRatio(0.80f)
            .testTag("profile_post_grid_item_${post.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (hasPhoto) {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    } else {
                        Brush.linearGradient(fallbackPalette)
                    }
                )
        ) {
            if (hasPhoto) {
                val firstMedia = photos.first()
                val firstIsVideo = PostVideoUtils.isVideoMediaUrl(firstMedia)
                if (firstIsVideo) {
                    PostVideoThumbnail(
                        videoUrl = firstMedia,
                        contentDescription = post.title.ifBlank { "Video" },
                        modifier = Modifier.fillMaxSize(),
                        showBadge = true
                    )
                } else {
                    AsyncImage(
                        model = firstMedia,
                        contentDescription = post.title.ifBlank { strings.photo },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                val showLikes = !post.hideLikeCount && post.likesCount > 0
                val showComments = !post.hideCommentCount && post.commentsCount > 0
                if (post.title.isNotBlank() || showLikes || showComments) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.80f)
                                    )
                                )
                            )
                            .padding(
                                start = 8.dp,
                                end = if (taggedHandles.isNotEmpty()) 34.dp else 8.dp,
                                top = 22.dp,
                                bottom = 7.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (post.title.isNotBlank()) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    letterSpacing = (-0.1).sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showLikes || showComments) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (showLikes) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = post.likesCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.94f)
                                        )
                                    }
                                }
                                if (showComments) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = post.commentsCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (photos.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = "Çoklu fotoğraf",
                                tint = Color.White,
                                modifier = Modifier.size(10.5.dp)
                            )
                            Text(
                                text = photos.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Turquoise.copy(alpha = 0.24f), Color.Transparent),
                                    center = Offset(size.width * 0.85f, size.height * 0.16f),
                                    radius = size.width * 0.65f
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.16f),
                                radius = size.width * 0.65f
                            )
                        }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = post.title.ifBlank { meta.cleanDescription.ifBlank { "Gönderi" } },
                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Turquoise.copy(alpha = 0.85f))
                    )
                }
            }

            if (meta.isPinned) {
                Surface(
                    shape = CircleShape,
                    color = PrimaryBlue,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(22.dp)
                        .testTag("profile_post_grid_pin_${post.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Sabitli gönderi",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            if (taggedHandles.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .testTag("profile_post_grid_tags_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = "Etiketlenen kişiler",
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = taggedHandles.size.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePostCard(
    post: ProfilePost,
    isOwner: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    directoryProfiles: List<PublicProfile> = emptyList(),
    onPhotoClick: (Int) -> Unit,
    onAuthorClick: (() -> Unit)? = null,
    onLikeClick: () -> Unit,
    onLikesCountClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToStoryClick: (() -> Unit)? = null,
    onSaveClick: () -> Unit,
    onTogglePinClick: (() -> Unit)? = null,
    onTaggedUserClick: (String) -> Unit = {},
    onControlsClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onModerateClick: (() -> Unit)? = null,
    autoPlayVideos: Boolean = true,
    isMediaVisible: Boolean = true
) {
    val strings = LocalAppStrings.current
    val photos = post.imageUrls
    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    val postMeta = remember(post.description) { PostMetaUtils.parsePostMeta(post.description) }
    val taggedHandles = remember(postMeta, post.title) {
        PostMetaUtils.resolveAllTaggedHandles(postMeta, post.title, postMeta.cleanDescription)
    }

    val isDarkCard = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showHeartOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartOverlay) {
        if (showHeartOverlay) {
            delay(700L)
            showHeartOverlay = false
        }
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDarkCard) Color(0xFF151921) else Color.White
        ),
        border = BorderStroke(
            width = if (postMeta.isPinned) 1.25.dp else 0.9.dp,
            color = when {
                postMeta.isPinned -> PrimaryBlue.copy(alpha = 0.55f)
                isDarkCard -> Color.White.copy(alpha = 0.09f)
                else -> Color(0xFFE2E8F0)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkCard) 0.dp else 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .then(if (onAuthorClick != null) Modifier.clickable(onClick = onAuthorClick) else Modifier)
                        .padding(end = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (postMeta.isPinned || post.authorUsername.equals("imachat", ignoreCase = true)) {
                                    Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    )
                                }
                            )
                            .padding(1.8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            photoUrl = post.authorPhotoUrl,
                            displayName = post.authorDisplayName,
                            size = 40.dp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = post.authorDisplayName.ifBlank { post.authorUsername },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VerifiedAccountBadge(username = post.authorUsername, iconSize = 15.dp)
                        }
                        val metaLine = buildString {
                            if (post.authorUsername.isNotBlank()) {
                                append("@${post.authorUsername}")
                                append(" • ")
                            }
                            append(DateFormatUtils.formatChatListTime(post.createdAt))
                        }
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isOwner) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onTogglePinClick != null) {
                            IconButton(
                                onClick = onTogglePinClick,
                                modifier = Modifier.testTag("pin_post_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (postMeta.isPinned) "Sabitlemeyi kaldır" else "Profilde sabitle",
                                    tint = if (postMeta.isPinned) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onControlsClick,
                            modifier = Modifier.testTag("controls_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Gönderi ayarları",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.testTag("edit_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.editPost,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.testTag("delete_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deletePost,
                                tint = ErrorRed.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else if (onModerateClick != null) {
                    IconButton(
                        onClick = onModerateClick,
                        modifier = Modifier.testTag("moderate_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = "Gönderi moderasyonu",
                            tint = if (post.isModerationRestricted()) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (post.isModerationActive()) {
                PostModerationStatusPill(
                    post = post,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                )
            }

            if (postMeta.isPinned) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PrimaryBlue.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, PrimaryBlue.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                        .testTag("pinned_post_badge_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Sabitli gönderi",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                    }
                }
            }

            // Single photo/video, swipeable carousel, or editorial text card
            if (photos.isNotEmpty()) {
                val singleIsVideo = photos.size == 1 && PostVideoUtils.isVideoMediaUrl(photos.first())
                if (singleIsVideo) {
                    PostVideoPlayer(
                        videoUrl = photos.first(),
                        postId = post.id,
                        autoPlayEnabled = autoPlayVideos,
                        isVisibleInViewport = isMediaVisible,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .height(312.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                0.7.dp,
                                if (isDarkCard) Color.White.copy(alpha = 0.1f) else Color(0xFFE2E8F0),
                                RoundedCornerShape(20.dp)
                            )
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val mediaUrl = photos[page]
                            if (PostVideoUtils.isVideoMediaUrl(mediaUrl)) {
                                PostVideoPlayer(
                                    videoUrl = mediaUrl,
                                    postId = "${post.id}_$page",
                                    autoPlayEnabled = autoPlayVideos,
                                    isVisibleInViewport = isMediaVisible && pagerState.currentPage == page,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = mediaUrl,
                                    contentDescription = post.title.ifBlank { strings.photo },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(post.id, page, isLiked) {
                                            detectTapGestures(
                                                onTap = { onPhotoClick(page) },
                                                onDoubleTap = {
                                                    showHeartOverlay = true
                                                    if (!isLiked) onLikeClick()
                                                }
                                            )
                                        }
                                )
                            }
                        }
                        if (photos.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${photos.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showHeartOverlay,
                            enter = fadeIn(tween(120)) + scaleIn(
                                initialScale = 0.55f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                            ),
                            exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.2f),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.size(86.dp)
                            )
                        }
                    }
                }

                if (photos.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(photos.size) { index ->
                            val active = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (active) 20.dp else 6.dp,
                                animationSpec = tween(200),
                                label = "post_pager_dot_w"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.5.dp)
                                    .width(dotWidth)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (active) PrimaryBlue
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    )
                            )
                        }
                    }
                }

                if (post.title.isNotBlank() || postMeta.cleanDescription.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (post.title.isNotBlank()) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = (-0.2).sp),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (postMeta.cleanDescription.isNotBlank()) {
                            Text(
                                text = postMeta.cleanDescription,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (post.title.isNotBlank() || postMeta.cleanDescription.isNotBlank()) {
                EditorialTextPostBanner(
                    title = post.title,
                    body = postMeta.cleanDescription,
                    seed = post.id.hashCode(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (taggedHandles.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                        .testTag("post_tagged_users_${post.id}"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    taggedHandles.forEach { handle ->
                        val resolvedProfile = directoryProfiles.firstOrNull {
                            it.username.equals(handle, ignoreCase = true)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Turquoise.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, Turquoise.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTaggedUserClick(handle) }
                                .testTag("post_tagged_chip_${handle}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AlternateEmail,
                                    contentDescription = null,
                                    tint = Turquoise,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = resolvedProfile?.username?.ifBlank { handle } ?: handle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Turquoise,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!post.allowComments || !post.allowShare) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!post.allowComments) {
                        PostLockBadge(text = "Yorumlar kapalı")
                    }
                    if (!post.allowShare) {
                        PostLockBadge(text = "Paylaşım kapalı")
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Interactive Action Bar: Like, Comment, Share, Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Like
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLiked) Color(0xFFEF4444).copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = if (post.hideLikeCount && !isOwner) 0.dp else 8.dp)
                        ) {
                            IconButton(
                                onClick = onLikeClick,
                                modifier = Modifier.testTag("like_post_${post.id}")
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Beğen",
                                    tint = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            val likeText = when {
                                post.hideLikeCount && !isOwner -> null
                                post.hideLikeCount && isOwner -> "Gizli (${post.likesCount})"
                                else -> "${post.likesCount}"
                            }
                            if (likeText != null) {
                                Text(
                                    text = likeText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clickable(onClick = onLikesCountClick)
                                        .padding(horizontal = 2.dp, vertical = 8.dp)
                                        .testTag("like_count_post_${post.id}")
                                )
                            }
                        }
                    }

                    // Comment
                    Surface(
                        onClick = onCommentClick,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("comment_post_${post.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Yorumlar",
                                tint = if (post.allowComments) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(19.dp)
                            )
                            val commentText = when {
                                post.hideCommentCount && !isOwner -> null
                                post.hideCommentCount && isOwner -> "Gizli (${post.commentsCount})"
                                else -> "${post.commentsCount}"
                            }
                            if (commentText != null) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = commentText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Share
                    val shareAllowed = post.allowShare || isOwner
                    Surface(
                        onClick = onShareClick,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .alpha(if (shareAllowed) 1f else 0.45f)
                            .testTag("share_post_${post.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Paylaş",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            val shareText = when {
                                !shareAllowed -> null
                                post.hideShareCount && !isOwner -> null
                                post.hideShareCount && isOwner -> "Gizli (${post.sharesCount})"
                                else -> "${post.sharesCount}"
                            }
                            if (shareText != null) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = shareText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Add to Story
                    if (onAddToStoryClick != null) {
                        IconButton(
                            onClick = onAddToStoryClick,
                            modifier = Modifier
                                .alpha(if (shareAllowed) 1f else 0.45f)
                                .testTag("add_post_to_story_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "Hikayeye ekle",
                                tint = Turquoise,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Save Bookmark
                Surface(
                    shape = CircleShape,
                    color = if (isSaved) PrimaryBlue.copy(alpha = 0.14f) else Color.Transparent
                ) {
                    IconButton(
                        onClick = onSaveClick,
                        modifier = Modifier.testTag("save_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isSaved) "Kaydedilenlerden çıkar" else "Kaydet",
                            tint = if (isSaved) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostLockBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostComposerSheet(
    initialImages: List<String>,
    editingPost: ProfilePost? = null,
    candidateProfiles: List<PublicProfile> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        images: List<String>,
        hideLikeCount: Boolean,
        hideCommentCount: Boolean,
        hideShareCount: Boolean,
        allowComments: Boolean,
        allowShare: Boolean
    ) -> Unit,
    onDeleteExisting: ((String) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()

    val initialMeta = remember(editingPost?.id, editingPost?.description) {
        PostMetaUtils.parsePostMeta(editingPost?.description.orEmpty())
    }

    val images = remember(editingPost?.id, initialImages) {
        mutableStateListOf<String>().apply {
            addAll((editingPost?.imageUrls ?: initialImages).take(6))
        }
    }
    var title by remember(editingPost?.id) { mutableStateOf(editingPost?.title ?: "") }
    var description by remember(editingPost?.id) { mutableStateOf(initialMeta.cleanDescription) }
    var isPinned by remember(editingPost?.id) { mutableStateOf(initialMeta.isPinned) }
    val taggedHandles = remember(editingPost?.id) {
        mutableStateListOf<String>().apply {
            addAll(initialMeta.taggedUsernames)
        }
    }
    var showTagPicker by remember { mutableStateOf(false) }
    var hideLikeCount by remember(editingPost?.id) { mutableStateOf(editingPost?.hideLikeCount ?: false) }
    var hideCommentCount by remember(editingPost?.id) { mutableStateOf(editingPost?.hideCommentCount ?: false) }
    var hideShareCount by remember(editingPost?.id) { mutableStateOf(editingPost?.hideShareCount ?: false) }
    var allowComments by remember(editingPost?.id) { mutableStateOf(editingPost?.allowComments ?: true) }
    var allowShare by remember(editingPost?.id) { mutableStateOf(editingPost?.allowShare ?: true) }
    var isProcessingImages by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val activeMentionQuery = remember(description) {
        MentionAndPresenceUtils.findActiveMentionQuery(description)
    }
    val mentionSuggestions = remember(activeMentionQuery, candidateProfiles) {
        val q = activeMentionQuery ?: return@remember emptyList()
        val normQ = MentionAndPresenceUtils.normalizeUsername(q.query)
        candidateProfiles
            .asSequence()
            .filter { it.username.isNotBlank() && !it.accountFrozen }
            .filter {
                normQ.isEmpty() ||
                    MentionAndPresenceUtils.normalizeUsername(it.username).contains(normQ) ||
                    it.displayName.lowercase().contains(normQ)
            }
            .distinctBy { MentionAndPresenceUtils.normalizeUsername(it.username) }
            .take(6)
            .toList()
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (6 - images.size).coerceAtLeast(0)
            val targets = uris.take(remainingSlots)
            if (targets.isNotEmpty()) {
                isProcessingImages = true
                scope.launch {
                    val encodedList = withContext(Dispatchers.IO) {
                        targets.mapNotNull { uri ->
                            MediaUtils.compressImageUriToDataUrl(
                                context = context,
                                uri = uri,
                                maxDimension = 640,
                                quality = 70,
                                maxBytes = 75_000
                            )
                        }
                    }
                    images.addAll(encodedList)
                    isProcessingImages = false
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && images.size < 6) {
            isProcessingImages = true
            scope.launch {
                val (mediaUrl, isLocalOnly) = withContext(Dispatchers.IO) {
                    val copied = MediaUtils.copyMediaToAppCache(context, uri, "post_video")
                    val cachedUri = copied?.first
                    if (cachedUri == null) {
                        return@withContext null to false
                    }
                    val path = cachedUri.toUri().path
                    val file = path?.let { File(it) }
                    val dataUrl = file?.let { MediaUtils.encodeVideoFileToDataUrlIfSmall(it, maxBytes = 420_000) }
                    if (dataUrl != null) {
                        dataUrl to false
                    } else {
                        cachedUri to true
                    }
                }
                if (mediaUrl != null) {
                    images.add(mediaUrl)
                    if (isLocalOnly) {
                        Toast.makeText(
                            context,
                            "Video eklendi. Boyutu büyük olduğu için yalnızca bu cihazda oynatılır; tüm kullanıcılarda görünmesi için daha kısa/küçük video seçin.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    Toast.makeText(context, "Video eklenemedi.", Toast.LENGTH_SHORT).show()
                }
                isProcessingImages = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        properties = nonDismissingModalSheetProperties(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (editingPost != null) strings.editPost else strings.sharePost,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${images.size}/6 ${strings.photo}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                itemsIndexed(images) { index, imgUrl ->
                    Box(
                        modifier = Modifier
                            .size(width = 132.dp, height = 160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (PostVideoUtils.isVideoMediaUrl(imgUrl)) {
                            PostVideoThumbnail(
                                videoUrl = imgUrl,
                                contentDescription = "Video ${index + 1}",
                                modifier = Modifier.fillMaxSize(),
                                showBadge = true
                            )
                        } else {
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = "${strings.photo} ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                if (index in images.indices) {
                                    images.removeAt(index)
                                }
                            },
                            shape = CircleShape,
                            color = ErrorRed.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .testTag("remove_post_photo_$index")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.delete,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (images.size > 1) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val item = images.removeAt(index)
                                            images.add(index - 1, item)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < images.lastIndex) {
                                            val item = images.removeAt(index)
                                            images.add(index + 1, item)
                                        }
                                    },
                                    enabled = index < images.lastIndex,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (images.size < 6) {
                    item {
                        Surface(
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = PrimaryBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.5.dp, PrimaryBlue.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(width = 120.dp, height = 160.dp)
                                .testTag("post_add_more_photos_button")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (isProcessingImages) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = strings.addMorePhotos,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (images.isEmpty()) strings.selectPhotosFromGallery else strings.addMorePhotos,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryBlue,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            enabled = !isProcessingImages,
                            shape = RoundedCornerShape(16.dp),
                            color = Turquoise.copy(alpha = 0.08f),
                            border = BorderStroke(1.5.dp, Turquoise.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .size(width = 120.dp, height = 160.dp)
                                .testTag("post_add_video_button")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (isProcessingImages) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = "Video Ekle",
                                        tint = Turquoise,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Video Ekle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Turquoise,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 140) title = it },
                label = { Text(strings.postTitleLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 820) description = it },
                label = { Text(strings.postDescriptionLabel) },
                placeholder = { Text("Açıklama yaz veya @kullanıcıadı ile etiketle") },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_description_input")
            )

            if (activeMentionQuery != null && mentionSuggestions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_mention_suggestions")
                ) {
                    items(mentionSuggestions, key = { it.uid }) { user ->
                        val handle = MentionAndPresenceUtils.normalizeUsername(user.username)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PrimaryBlue.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    description = MentionAndPresenceUtils.applyMentionSuggestion(
                                        text = description,
                                        query = activeMentionQuery,
                                        insertHandle = user.username
                                    ).take(820)
                                    if (handle.isNotEmpty() && handle !in taggedHandles && taggedHandles.size < PostMetaUtils.MAX_TAGGED_USERS) {
                                        taggedHandles.add(handle)
                                    }
                                }
                                .testTag("post_mention_option_$handle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 22.dp
                                )
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                            }
                        }
                    }
                }
            }

            // Kişi Etiketle card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                tint = Turquoise,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Kişi Etiketle",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (taggedHandles.isEmpty()) "Gönderiye kişi ekle"
                                    else "${taggedHandles.size}/${PostMetaUtils.MAX_TAGGED_USERS} kişi etiketlendi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = { showTagPicker = true },
                            enabled = candidateProfiles.isNotEmpty(),
                            modifier = Modifier.testTag("post_tag_people_button")
                        ) {
                            Text(if (taggedHandles.isEmpty()) "Seç" else "Düzenle")
                        }
                    }

                    if (taggedHandles.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            taggedHandles.forEach { handle ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Turquoise.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, Turquoise.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { taggedHandles.remove(handle) }
                                        .testTag("post_remove_tag_$handle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "@$handle",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Turquoise
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Etiketi kaldır",
                                            tint = Turquoise,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Profilde Sabitle switch card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isPinned) PrimaryBlue.copy(alpha = 0.09f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isPinned) PrimaryBlue.copy(alpha = 0.38f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isPinned = !isPinned }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Profilde Sabitle",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Profil ızgarasında en üstte görünür",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        modifier = Modifier.testTag("post_pin_switch")
                    )
                }
            }

            PostControlsCard(
                hideLikeCount = hideLikeCount,
                hideCommentCount = hideCommentCount,
                hideShareCount = hideShareCount,
                allowComments = allowComments,
                allowShare = allowShare,
                onHideLikeCountChange = { hideLikeCount = it },
                onHideCommentCountChange = { hideCommentCount = it },
                onHideShareCountChange = { hideShareCount = it },
                onAllowCommentsChange = { allowComments = it },
                onAllowShareChange = { allowShare = it }
            )

            Button(
                onClick = {
                    val encodedDescription = PostMetaUtils.encodePostDescription(
                        cleanDescription = description,
                        isPinned = isPinned,
                        taggedUsernames = taggedHandles.toList(),
                        pinnedCommentIds = initialMeta.pinnedCommentIds
                    )
                    onSave(
                        title,
                        encodedDescription,
                        images.toList(),
                        hideLikeCount,
                        hideCommentCount,
                        hideShareCount,
                        allowComments,
                        allowShare
                    )
                },
                enabled = images.isNotEmpty() && !isProcessingImages,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("post_save_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editingPost != null) strings.save else strings.publish,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (editingPost != null && onDeleteExisting != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_editor_delete_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.deletePost, color = ErrorRed)
                }
            }
        }
    }

    if (showDeleteConfirm && editingPost != null && onDeleteExisting != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deletePost) },
            text = { Text(strings.deletePostConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteExisting(editingPost.id)
                    }
                ) {
                    Text(strings.delete, color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showTagPicker) {
        PostTagUsersSheet(
            candidateProfiles = candidateProfiles,
            selectedHandles = taggedHandles.toSet(),
            onToggleHandle = { handle ->
                if (handle in taggedHandles) {
                    taggedHandles.remove(handle)
                } else if (taggedHandles.size < PostMetaUtils.MAX_TAGGED_USERS) {
                    taggedHandles.add(handle)
                }
            },
            onDismiss = { showTagPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostTagUsersSheet(
    candidateProfiles: List<PublicProfile>,
    selectedHandles: Set<String>,
    onToggleHandle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(candidateProfiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        candidateProfiles
            .filter { it.username.isNotBlank() && !it.accountFrozen }
            .filter {
                q.isEmpty() ||
                    it.username.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q)
            }
            .distinctBy { MentionAndPresenceUtils.normalizeUsername(it.username) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        properties = nonDismissingModalSheetProperties(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Kişi Etiketle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedHandles.size}/${PostMetaUtils.MAX_TAGGED_USERS} kişi seçili",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("post_tag_picker_done")
                ) {
                    Text("Tamam", fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Kullanıcı ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_tag_picker_search")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.uid }) { user ->
                    val handle = MentionAndPresenceUtils.normalizeUsername(user.username)
                    val isSelected = handle in selectedHandles
                    val canSelect = isSelected || selectedHandles.size < PostMetaUtils.MAX_TAGGED_USERS
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) PrimaryBlue.copy(alpha = 0.10f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = canSelect) { onToggleHandle(handle) }
                            .testTag("post_tag_picker_user_$handle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 38.dp
                                )
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.displayName.ifBlank { user.username },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Seçili",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

