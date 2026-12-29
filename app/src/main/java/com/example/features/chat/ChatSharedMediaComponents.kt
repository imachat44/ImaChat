package com.example.features.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.ChatMessage
import com.example.core.model.MessageType
import com.example.core.util.GifStudioUtils
import com.example.core.util.MediaAlbumMeta
import com.example.ui.components.ConfigureFullscreenDialogWindow
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.lazyListScrollbar
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SharedDateGroup(
    val dateKey: String,
    val label: String,
    val sortTimeMs: Long,
    val messages: List<ChatMessage>
)

private val TURKISH_LOCALE = Locale("tr", "TR")

private fun formatTurkishDateGroup(timestampMs: Long): Pair<String, String> {
    if (timestampMs <= 0L) return "unknown" to "Tarihi Bilinmeyen"
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

    val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
    val label = when {
        cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "Bugün"
        cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "Dün"
        else -> SimpleDateFormat("d MMMM yyyy", TURKISH_LOCALE).format(Date(timestampMs))
    }
    return dayKey to label
}

private fun formatClock(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    return SimpleDateFormat("HH:mm", TURKISH_LOCALE).format(Date(timestampMs))
}

private fun groupMessagesByDateDesc(messages: List<ChatMessage>): List<SharedDateGroup> {
    val buckets = LinkedHashMap<String, MutableList<ChatMessage>>()
    val labels = HashMap<String, String>()
    val maxTime = HashMap<String, Long>()

    messages.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.forEach { msg ->
        val ms = msg.createdAt?.toDate()?.time ?: 0L
        val (key, label) = formatTurkishDateGroup(ms)
        buckets.getOrPut(key) { mutableListOf() }.add(msg)
        labels[key] = label
        if (ms > (maxTime[key] ?: -1L)) {
            maxTime[key] = ms
        }
    }

    return buckets.entries.map { (key, list) ->
        SharedDateGroup(
            dateKey = key,
            label = labels[key].orEmpty(),
            sortTimeMs = maxTime[key] ?: 0L,
            messages = list
        )
    }.sortedByDescending { it.sortTimeMs }
}

private fun extractPhotoUrl(msg: ChatMessage): String = when (msg.messageType) {
    MessageType.POST_SHARE.name -> msg.sharedPostImageUrl
    else -> msg.mediaUrl
}

fun extractSharedPhotos(allMessages: List<ChatMessage>): List<ChatMessage> =
    allMessages.filter { msg ->
        !msg.deletedForEveryone && when (msg.messageType) {
            MessageType.IMAGE.name, MessageType.GIF.name -> msg.mediaUrl.isNotBlank()
            MessageType.POST_SHARE.name -> msg.sharedPostImageUrl.isNotBlank()
            else -> false
        }
    }

fun extractSharedVideos(allMessages: List<ChatMessage>): List<ChatMessage> =
    allMessages.filter { msg ->
        !msg.deletedForEveryone &&
            msg.messageType == MessageType.VIDEO.name &&
            msg.mediaUrl.isNotBlank()
    }

fun extractSharedFiles(allMessages: List<ChatMessage>): List<ChatMessage> =
    allMessages.filter { msg ->
        !msg.deletedForEveryone &&
            (msg.messageType == MessageType.FILE.name || msg.messageType == MessageType.AUDIO.name) &&
            msg.mediaUrl.isNotBlank()
    }

private fun fileDisplayName(msg: ChatMessage): String {
    val clean = MediaAlbumMeta.displayLabel(msg.mediaName, "")
    return when {
        clean.isNotBlank() -> clean
        msg.messageType == MessageType.AUDIO.name -> "Ses Kaydı"
        else -> "Dosya"
    }
}

private fun fileExtensionBadge(name: String, isAudio: Boolean): String {
    if (isAudio) return "SES"
    val ext = name.substringAfterLast('.', "").uppercase(Locale.ROOT)
    return if (ext.isNotBlank() && ext.length <= 5) ext else "DOSYA"
}

private fun fileIconFor(name: String, isAudio: Boolean): ImageVector {
    if (isAudio) return Icons.Rounded.AudioFile
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return when (ext) {
        "pdf" -> Icons.Rounded.PictureAsPdf
        "zip", "rar", "7z", "tar", "gz" -> Icons.Rounded.FolderZip
        "doc", "docx", "txt", "rtf", "xls", "xlsx", "csv", "ppt", "pptx" -> Icons.Rounded.Description
        "mp3", "wav", "m4a", "ogg", "webm", "aac" -> Icons.Rounded.AudioFile
        else -> Icons.Rounded.InsertDriveFile
    }
}

/**
 * Compact preview card for Group Info and Direct Chat Details showing live counts
 * of shared photos, videos, and files along with the 4 most recent thumbnails.
 */
@Composable
fun ChatSharedMediaSummaryCard(
    photos: List<ChatMessage>,
    videos: List<ChatMessage>,
    files: List<ChatMessage>,
    onOpenTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCount = photos.size + videos.size + files.size
    val recentPhotos = remember(photos) {
        photos.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(4)
    }

    Surface(
        onClick = { onOpenTab(0) },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_shared_media_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Medya, Video ve Dosyalar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (totalCount == 0) {
                            "Henüz paylaşılan medya yok"
                        } else {
                            "${photos.size} fotoğraf • ${videos.size} video • ${files.size} dosya"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Tümünü gör",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SharedMediaMiniPill(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "Fotoğraf",
                    count = photos.size,
                    onClick = { onOpenTab(0) },
                    modifier = Modifier.weight(1f)
                )
                SharedMediaMiniPill(
                    icon = Icons.Rounded.VideoLibrary,
                    label = "Video",
                    count = videos.size,
                    onClick = { onOpenTab(1) },
                    modifier = Modifier.weight(1f)
                )
                SharedMediaMiniPill(
                    icon = Icons.Rounded.InsertDriveFile,
                    label = "Dosya",
                    count = files.size,
                    onClick = { onOpenTab(2) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (recentPhotos.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recentPhotos.forEach { msg ->
                        val url = extractPhotoUrl(msg)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onOpenTab(0) }
                        ) {
                            AsyncImage(
                                model = GifStudioUtils.toCoilGifModel(url),
                                contentDescription = "Paylaşılan fotoğraf",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    repeat((4 - recentPhotos.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedMediaMiniPill(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-screen adaptive Chat / Group Details and date-grouped Shared Media Gallery dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailsAndMediaDialog(
    title: String,
    subtitle: String,
    avatarUrl: String,
    isGroup: Boolean,
    isOnline: Boolean,
    verifiedUsername: String = "",
    description: String = "",
    initialTab: Int = 0,
    allMessages: List<ChatMessage>,
    onDismiss: () -> Unit,
    onOpenPhoto: (ChatMessage) -> Unit,
    onOpenVideo: (ChatMessage) -> Unit,
    onOpenFile: (ChatMessage) -> Unit,
    onDownloadFile: (ChatMessage) -> Unit,
    onOpenProfile: (() -> Unit)? = null,
    onOpenGroupMembers: (() -> Unit)? = null,
    onVoiceCall: (() -> Unit)? = null,
    onVideoCall: (() -> Unit)? = null,
    onSearchChat: (() -> Unit)? = null
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    val photos = remember(allMessages) { extractSharedPhotos(allMessages) }
    val videos = remember(allMessages) { extractSharedVideos(allMessages) }
    val files = remember(allMessages) { extractSharedFiles(allMessages) }

    val photoGroups = remember(photos) { groupMessagesByDateDesc(photos) }
    val videoGroups = remember(videos) { groupMessagesByDateDesc(videos) }
    val fileGroups = remember(files) { groupMessagesByDateDesc(files) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = nonDismissingDialogProperties(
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
                            modifier = Modifier.testTag("chat_details_back_button")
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
                                text = if (isGroup) "Grup Ayrıntıları ve Medya" else "Sohbet Ayrıntıları",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            modifier = Modifier.testTag("chat_details_media_dialog")
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 600.dp
                val photoColumns = if (isWide) 4 else 3
                val videoColumns = if (isWide) 3 else 2
                val listState = rememberLazyListState()

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .lazyListScrollbar(listState)
                ) {
                    // Header Summary Card
                    item(key = "details_header_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                PrimaryBlue.copy(alpha = 0.08f),
                                                Turquoise.copy(alpha = 0.04f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = 2.dp,
                                                color = if (isOnline) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape
                                            )
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        UserAvatar(
                                            photoUrl = avatarUrl,
                                            displayName = title,
                                            size = 62.dp,
                                            isOnline = isOnline
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (verifiedUsername.isNotBlank()) {
                                                VerifiedAccountBadge(username = verifiedUsername, iconSize = 17.dp)
                                            }
                                        }
                                        if (subtitle.isNotBlank()) {
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (description.isNotBlank()) {
                                            Text(
                                                text = description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Quick actions row
                                val hasAnyAction = onVoiceCall != null || onVideoCall != null ||
                                    onSearchChat != null || onOpenProfile != null || onOpenGroupMembers != null
                                if (hasAnyAction) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (onVoiceCall != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Call,
                                                label = "Sesli",
                                                onClick = onVoiceCall,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (onVideoCall != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Videocam,
                                                label = "Görüntülü",
                                                onClick = onVideoCall,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (onSearchChat != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Search,
                                                label = "Ara",
                                                onClick = onSearchChat,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (onOpenProfile != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Person,
                                                label = "Profil",
                                                onClick = onOpenProfile,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else if (onOpenGroupMembers != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Groups,
                                                label = "Üyeler",
                                                onClick = onOpenGroupMembers,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Segmented Tabs
                    item(key = "media_segmented_tabs") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    Triple(0, "Fotoğraf", photos.size),
                                    Triple(1, "Video", videos.size),
                                    Triple(2, "Dosya", files.size)
                                ).forEach { (idx, label, count) ->
                                    val selected = selectedTab == idx
                                    Surface(
                                        onClick = { selectedTab = idx },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) PrimaryBlue else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("shared_media_tab_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) {
                                                    Color.White.copy(alpha = 0.22f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ) {
                                                Text(
                                                    text = count.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Date-grouped content per tab
                    when (selectedTab) {
                        0 -> {
                            if (photoGroups.isEmpty()) {
                                item(key = "empty_photos") {
                                    SharedMediaEmptyCard(
                                        icon = Icons.Rounded.PhotoLibrary,
                                        title = "Henüz fotoğraf yok",
                                        subtitle = "Bu sohbette paylaşılan fotoğraflar tarihlerine göre burada toplanır."
                                    )
                                }
                            } else {
                                photoGroups.forEach { group ->
                                    item(key = "photo_header_${group.dateKey}") {
                                        SharedDateSectionHeader(
                                            label = group.label,
                                            count = group.messages.size
                                        )
                                    }
                                    val chunked = group.messages.chunked(photoColumns)
                                    items(
                                        items = chunked,
                                        key = { row -> "photo_row_${group.dateKey}_${row.first().id}" }
                                    ) { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowItems.forEach { msg ->
                                                val url = extractPhotoUrl(msg)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                                        .clickable { onOpenPhoto(msg) }
                                                        .testTag("shared_photo_item_${msg.id}")
                                                ) {
                                                    AsyncImage(
                                                        model = GifStudioUtils.toCoilGifModel(url),
                                                        contentDescription = "Paylaşılan fotoğraf",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    if (msg.messageType == MessageType.GIF.name) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = Color.Black.copy(alpha = 0.65f),
                                                            modifier = Modifier
                                                                .align(Alignment.TopStart)
                                                                .padding(5.dp)
                                                        ) {
                                                            Text(
                                                                text = "GIF",
                                                                color = Color.White,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            repeat((photoColumns - rowItems.size).coerceAtLeast(0)) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (videoGroups.isEmpty()) {
                                item(key = "empty_videos") {
                                    SharedMediaEmptyCard(
                                        icon = Icons.Rounded.VideoLibrary,
                                        title = "Henüz video yok",
                                        subtitle = "Bu sohbette paylaşılan videolar tarihlerine göre burada toplanır."
                                    )
                                }
                            } else {
                                videoGroups.forEach { group ->
                                    item(key = "video_header_${group.dateKey}") {
                                        SharedDateSectionHeader(
                                            label = group.label,
                                            count = group.messages.size
                                        )
                                    }
                                    val chunked = group.messages.chunked(videoColumns)
                                    items(
                                        items = chunked,
                                        key = { row -> "video_row_${group.dateKey}_${row.first().id}" }
                                    ) { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowItems.forEach { msg ->
                                                SharedVideoGridCard(
                                                    msg = msg,
                                                    onClick = { onOpenVideo(msg) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat((videoColumns - rowItems.size).coerceAtLeast(0)) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (fileGroups.isEmpty()) {
                                item(key = "empty_files") {
                                    SharedMediaEmptyCard(
                                        icon = Icons.Rounded.InsertDriveFile,
                                        title = "Henüz dosya yok",
                                        subtitle = "Bu sohbette paylaşılan belge ve ses dosyaları tarihlerine göre burada listelenir."
                                    )
                                }
                            } else {
                                fileGroups.forEach { group ->
                                    item(key = "file_header_${group.dateKey}") {
                                        SharedDateSectionHeader(
                                            label = group.label,
                                            count = group.messages.size
                                        )
                                    }
                                    items(
                                        items = group.messages,
                                        key = { "file_item_${it.id}" }
                                    ) { msg ->
                                        SharedFileRowCard(
                                            msg = msg,
                                            onOpen = { onOpenFile(msg) },
                                            onDownload = { onDownloadFile(msg) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsQuickChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.heightIn(min = 52.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PrimaryBlue,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SharedDateSectionHeader(
    label: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = PrimaryBlue.copy(alpha = 0.12f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = PrimaryBlue,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun SharedVideoGridCard(
    msg: ChatMessage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clock = remember(msg.createdAt) { formatClock(msg.createdAt?.toDate()?.time ?: 0L) }
    val title = MediaAlbumMeta.displayLabel(msg.mediaName, "Video")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0F172A),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .aspectRatio(16f / 11f)
            .testTag("shared_video_item_${msg.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(msg.mediaUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Oynat",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    msg.senderName.takeIf { it.isNotBlank() },
                    clock.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedFileRowCard(
    msg: ChatMessage,
    onOpen: () -> Unit,
    onDownload: () -> Unit
) {
    val isAudio = msg.messageType == MessageType.AUDIO.name
    val name = fileDisplayName(msg)
    val badge = fileExtensionBadge(name, isAudio)
    val icon = fileIconFor(name, isAudio)
    val clock = remember(msg.createdAt) { formatClock(msg.createdAt?.toDate()?.time ?: 0L) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shared_file_item_${msg.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Turquoise.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Turquoise,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    val meta = listOfNotNull(
                        msg.senderName.takeIf { it.isNotBlank() },
                        clock.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(
                onClick = onDownload,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "İndir",
                    tint = PrimaryBlue
                )
            }
        }
    }
}

@Composable
private fun SharedMediaEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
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
