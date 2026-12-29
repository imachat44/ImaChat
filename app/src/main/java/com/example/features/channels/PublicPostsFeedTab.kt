package com.example.features.channels

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.ChatRoom
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.isModerationRestricted
import com.example.core.util.PostMetaUtils
import com.example.core.util.PostShareLinkUtils
import com.example.core.util.PublicPostsFeedUtils
import com.example.features.profile.PostCommentsSheet
import com.example.features.profile.PostComposerSheet
import com.example.features.profile.PostControlsSheet
import com.example.features.profile.PostLikesSheet
import com.example.features.profile.PostPhotoViewerDialog
import com.example.features.profile.PostShareSheet
import com.example.features.profile.ProfilePostCard
import com.example.features.profile.ProfileViewModel
import com.example.ui.components.EmptyStateView
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.ErrorRed
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicPostsFeedTab(
    profileViewModel: ProfileViewModel,
    searchQuery: String,
    autoPlayVideos: Boolean,
    availableChats: List<ChatRoom>,
    directoryProfiles: List<PublicProfile>,
    onSharePostToChat: (ChatRoom, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit,
    onSharePostToUser: (PublicProfile, ProfilePost, String, (Boolean, String?) -> Unit) -> Unit,
    onAddPostToStory: ((ProfilePost) -> Unit)?,
    onInspectUserProfile: (String) -> Unit,
    isOfficialImaChat: Boolean = false,
    onModeratePost: ((ProfilePost) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val currentUid = profileViewModel.currentUserId
    val allPublicPosts by profileViewModel.publicPostsFeed.collectAsStateWithLifecycle()
    val feedOrderIds by profileViewModel.publicFeedOrderIds.collectAsStateWithLifecycle()
    val scrollToTopTick by profileViewModel.publicFeedScrollToTopTick.collectAsStateWithLifecycle()
    val isRefreshing by profileViewModel.isRefreshingPublicFeed.collectAsStateWithLifecycle()
    val savedPostIds by profileViewModel.savedPostIds.collectAsStateWithLifecycle()
    val blockedUsers by profileViewModel.blockedUsers.collectAsStateWithLifecycle()
    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val profilesByUid = remember(directoryProfiles) { directoryProfiles.associateBy { it.uid } }

    val trimmedQuery = searchQuery.trim()
    val filteredPosts = remember(allPublicPosts, profilesByUid, blockedUids, trimmedQuery, isOfficialImaChat, currentUid) {
        allPublicPosts.filter { post ->
            if (!post.visibilityPublic || post.authorUid in blockedUids) return@filter false
            if (!isOfficialImaChat && post.authorUid != currentUid && post.isModerationRestricted()) {
                return@filter false
            }
            val authorProfile = profilesByUid[post.authorUid]
            if (authorProfile != null && (authorProfile.privateAccount || authorProfile.accountFrozen)) {
                return@filter false
            }
            if (trimmedQuery.isEmpty()) {
                true
            } else {
                val cleanDesc = PostMetaUtils.cleanDescription(post.description)
                post.authorDisplayName.contains(trimmedQuery, ignoreCase = true) ||
                    post.authorUsername.contains(trimmedQuery, ignoreCase = true) ||
                    post.title.contains(trimmedQuery, ignoreCase = true) ||
                    cleanDesc.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }
    val feedPosts = remember(filteredPosts, feedOrderIds) {
        PublicPostsFeedUtils.applyOrder(filteredPosts, feedOrderIds)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0) {
            listState.animateScrollToItem(0)
        }
    }
    val visiblePostIds by remember(feedPosts) {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }
        }
    }
    LaunchedEffect(visiblePostIds) {
        if (visiblePostIds.isNotEmpty()) {
            profileViewModel.markPublicPostsSeen(visiblePostIds)
        }
    }
    val focusedPostId by remember(feedPosts) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) return@derivedStateOf null
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val best = visibleItems.minByOrNull { info ->
                abs((info.offset + info.size / 2) - viewportCenter)
            }
            best?.key as? String
        }
    }

    var viewerPost by remember { mutableStateOf<ProfilePost?>(null) }
    var viewerInitialPage by remember { mutableIntStateOf(0) }
    var likesSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var commentsSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var shareSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var controlsSheetPost by remember { mutableStateOf<ProfilePost?>(null) }
    var editingPost by remember { mutableStateOf<ProfilePost?>(null) }
    var deleteCandidate by remember { mutableStateOf<ProfilePost?>(null) }
    var sendingShareTargetKey by remember { mutableStateOf<String?>(null) }
    var shareErrorMessage by remember { mutableStateOf<String?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { profileViewModel.refreshPublicPostsFeed() },
        modifier = modifier
            .fillMaxSize()
            .testTag("public_posts_pull_to_refresh")
    ) {
        if (feedPosts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.DynamicFeed,
                    title = "Henüz herkese açık gönderi yok",
                    subtitle = if (trimmedQuery.isNotEmpty()) {
                        "\"$trimmedQuery\" aramasıyla eşleşen gönderi bulunamadı."
                    } else {
                        "Açık hesapların paylaştığı gönderiler ve videolar burada alt alta sıralanır."
                    }
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .lazyListScrollbar(listState)
                    .testTag("public_posts_feed_list"),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(feedPosts, key = { it.id }) { post ->
                val isOwner = post.authorUid == currentUid
                val likes by remember(post.id) {
                    profileViewModel.observePostLikes(post.id)
                }.collectAsStateWithLifecycle(emptyList())
                val isLiked = likes.any { it.likerUid == currentUid }
                val isSaved = post.id in savedPostIds

                ProfilePostCard(
                    post = post,
                    isOwner = isOwner,
                    isLiked = isLiked,
                    isSaved = isSaved,
                    directoryProfiles = directoryProfiles,
                    autoPlayVideos = autoPlayVideos,
                    isMediaVisible = focusedPostId == post.id,
                    onPhotoClick = { pageIndex ->
                        viewerPost = post
                        viewerInitialPage = pageIndex
                    },
                    onAuthorClick = {
                        if (post.authorUid.isNotBlank() && post.authorUid != currentUid) {
                            onInspectUserProfile(post.authorUid)
                        }
                    },
                    onLikeClick = { profileViewModel.togglePostLike(post) },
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
                    onSaveClick = { profileViewModel.toggleSavePost(post) },
                    onTogglePinClick = if (isOwner) {
                        { profileViewModel.togglePostPin(post) }
                    } else null,
                    onTaggedUserClick = { handle ->
                        val target = directoryProfiles.firstOrNull {
                            it.username.equals(handle, ignoreCase = true)
                        }
                        if (target != null && target.uid != currentUid) {
                            onInspectUserProfile(target.uid)
                        }
                    },
                    onControlsClick = { controlsSheetPost = post },
                    onEditClick = { editingPost = post },
                    onDeleteClick = { deleteCandidate = post },
                    onModerateClick = if (!isOwner && onModeratePost != null) {
                        { onModeratePost(post) }
                    } else null
                )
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
        val livePost = feedPosts.firstOrNull { it.id == targetPost.id } ?: targetPost
        val likes by remember(livePost.id) {
            profileViewModel.observePostLikes(livePost.id)
        }.collectAsStateWithLifecycle(emptyList())
        PostLikesSheet(
            likes = likes,
            onUserClick = { uid ->
                likesSheetPost = null
                if (uid != currentUid) {
                    onInspectUserProfile(uid)
                }
            },
            onDismiss = { likesSheetPost = null }
        )
    }

    commentsSheetPost?.let { targetPost ->
        val livePost = feedPosts.firstOrNull { it.id == targetPost.id } ?: targetPost
        val comments by remember(livePost.id) {
            profileViewModel.observePostComments(livePost.id)
        }.collectAsStateWithLifecycle(emptyList())
        PostCommentsSheet(
            post = livePost,
            isOwner = livePost.authorUid == currentUid,
            currentUserId = currentUid,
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
                if (uid != currentUid) {
                    onInspectUserProfile(uid)
                }
            },
            onDismiss = { commentsSheetPost = null }
        )
    }

    shareSheetPost?.let { targetPost ->
        val livePost = feedPosts.firstOrNull { it.id == targetPost.id } ?: targetPost
        PostShareSheet(
            post = livePost,
            currentUserId = currentUid,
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
        val livePost = feedPosts.firstOrNull { it.id == targetPost.id } ?: targetPost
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

    editingPost?.let { post ->
        PostComposerSheet(
            initialImages = post.imageUrls,
            editingPost = post,
            candidateProfiles = directoryProfiles,
            onDismiss = { editingPost = null },
            onSave = { title, desc, imgs, hideLikes, hideComments, hideShares, allowComments, allowShare ->
                profileViewModel.updatePost(
                    postId = post.id,
                    title = title,
                    description = desc,
                    imageUrls = imgs,
                    hideLikeCount = hideLikes,
                    hideCommentCount = hideComments,
                    hideShareCount = hideShares,
                    allowComments = allowComments,
                    allowShare = allowShare
                ) {
                    editingPost = null
                }
            },
            onDeleteExisting = { postId ->
                profileViewModel.deletePost(postId)
                editingPost = null
            }
        )
    }

    deleteCandidate?.let { post ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.deletePost) },
            text = { Text(strings.deletePostConfirm, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileViewModel.deletePost(post.id)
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
