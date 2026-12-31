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
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val totalCount = photos.size + videos.size + files.size
    val recentPhotos = remember(photos) {
        photos.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(4)
    }
    val remainingPhotos = (photos.size - recentPhotos.size).coerceAtLeast(0)

    Surface(
        onClick = { onOpenTab(0) },
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_shared_media_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(PrimaryBlue, Turquoise)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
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
                            "Toplam $totalCount öğe paylaşıldı"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Tümünü gör",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SharedMediaMiniPill(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "Fotoğraf",
                    count = photos.size,
                    accent = Color(0xFF2563EB),
                    onClick = { onOpenTab(0) },
                    modifier = Modifier.weight(1f)
                )
                SharedMediaMiniPill(
                    icon = Icons.Rounded.VideoLibrary,
                    label = "Video",
                    count = videos.size,
                    accent = Color(0xFF0891B2),
                    onClick = { onOpenTab(1) },
                    modifier = Modifier.weight(1f)
                )
                SharedMediaMiniPill(
                    icon = Icons.Rounded.InsertDriveFile,
                    label = "Dosya",
                    count = files.size,
                    accent = Color(0xFFEA580C),
                    onClick = { onOpenTab(2) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (recentPhotos.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    recentPhotos.forEachIndexed { index, msg ->
                        val url = extractPhotoUrl(msg)
                        val showMoreOverlay = index == recentPhotos.lastIndex && remainingPhotos > 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(
                                    0.6.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onOpenTab(0) }
                        ) {
                            AsyncImage(
                                model = GifStudioUtils.toCoilGifModel(url),
                                contentDescription = "Paylaşılan fotoğraf",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (showMoreOverlay) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.52f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+$remainingPhotos",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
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
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = if (isDark) 0.14f else 0.08f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = if (isDark) 0.28f else 0.18f)),
        modifier = modifier.heightIn(min = 54.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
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
    onSearchChat: (() -> Unit)? = null,
    isChatLocked: Boolean = false,
    onToggleChatLock: (() -> Unit)? = null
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
                    // Sleek Centered Hero Profile / Group Card
                    item(key = "details_header_card") {
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = if (isDark) 0.dp else 2.dp,
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(
                                        PrimaryBlue.copy(alpha = if (isDark) 0.34f else 0.24f),
                                        Turquoise.copy(alpha = if (isDark) 0.26f else 0.18f),
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
                                    )
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    PrimaryBlue.copy(alpha = if (isDark) 0.22f else 0.12f),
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
                                                    Turquoise.copy(alpha = if (isDark) 0.15f else 0.09f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(size.width * 0.92f, size.height * 0.2f),
                                                radius = size.width * 0.42f
                                            ),
                                            center = Offset(size.width * 0.92f, size.height * 0.2f),
                                            radius = size.width * 0.42f
                                        )
                                    }
                                    .padding(horizontal = 18.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Centered Hero Avatar with Gradient Halo
                                Box(
                                    modifier = Modifier
                                        .size(94.dp)
                                        .shadow(
                                            elevation = if (isDark) 0.dp else 10.dp,
                                            shape = CircleShape,
                                            ambientColor = PrimaryBlue.copy(alpha = 0.30f),
                                            spotColor = PrimaryBlue.copy(alpha = 0.35f)
                                        )
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = 2.6.dp,
                                            brush = if (isOnline) {
                                                Brush.linearGradient(listOf(Color(0xFF10B981), Turquoise, PrimaryBlue))
                                            } else {
                                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                                            },
                                            shape = CircleShape
                                        )
                                        .padding(3.5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    UserAvatar(
                                        photoUrl = avatarUrl,
                                        displayName = title,
                                        size = 84.dp,
                                        isOnline = isOnline
                                    )
                                }

                                // Name + Verification + Status Pill
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (verifiedUsername.isNotBlank()) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            VerifiedAccountBadge(username = verifiedUsername, iconSize = 19.dp)
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (subtitle.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                                )
                                            ) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (!isGroup && isOnline) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color(0xFF10B981).copy(alpha = if (isDark) 0.20f else 0.13f),
                                                border = BorderStroke(0.8.dp, Color(0xFF10B981).copy(alpha = 0.32f))
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Circle,
                                                        contentDescription = null,
                                                        tint = Color(0xFF10B981),
                                                        modifier = Modifier.size(7.dp)
                                                    )
                                                    Text(
                                                        text = "Çevrimiçi",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF10B981)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Bio / Description snippet inside soft tinted box
                                if (description.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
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
                                                tint = PrimaryBlue.copy(alpha = 0.8f),
                                                modifier = Modifier
                                                    .padding(top = 1.dp)
                                                    .size(16.dp)
                                            )
                                            Text(
                                                text = description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 18.sp,
                                                maxLines = 4,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Quick actions row
                                val hasAnyAction = onVoiceCall != null || onVideoCall != null ||
                                    onSearchChat != null || onOpenProfile != null || onOpenGroupMembers != null
                                if (hasAnyAction) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (onVoiceCall != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Call,
                                                label = "Sesli",
                                                accentStart = Color(0xFF2563EB),
                                                accentEnd = Color(0xFF38BDF8),
                                                onClick = onVoiceCall,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (onVideoCall != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Videocam,
                                                label = "Görüntülü",
                                                accentStart = Color(0xFF0891B2),
                                                accentEnd = Color(0xFF22D3EE),
                                                onClick = onVideoCall,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (onSearchChat != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Search,
                                                label = "Ara",
                                                accentStart = Color(0xFFE11D48),
                                                accentEnd = Color(0xFFFB7185),
                                                onClick = onSearchChat,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (onOpenProfile != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Person,
                                                label = "Profil",
                                                accentStart = Color(0xFFEA580C),
                                                accentEnd = Color(0xFFFB923C),
                                                onClick = onOpenProfile,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else if (onOpenGroupMembers != null) {
                                            DetailsQuickChip(
                                                icon = Icons.Rounded.Groups,
                                                label = "Üyeler",
                                                accentStart = Color(0xFFEA580C),
                                                accentEnd = Color(0xFFFB923C),
                                                onClick = onOpenGroupMembers,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (onToggleChatLock != null) {
                        item(key = "details_chat_lock_card") {
                            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                            val lockAccent = if (isChatLocked) Color(0xFF10B981) else PrimaryBlue
                            Surface(
                                onClick = onToggleChatLock,
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = if (isDark) 0.dp else 1.dp,
                                border = BorderStroke(
                                    1.dp,
                                    lockAccent.copy(alpha = if (isDark) 0.34f else 0.24f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_details_toggle_lock_row")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(lockAccent.copy(alpha = if (isDark) 0.20f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isChatLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = lockAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isChatLocked) {
                                                if (isGroup) "Grup Kilidini Kaldır" else "Sohbet Kilidini Kaldır"
                                            } else {
                                                if (isGroup) "Grubu Kilitle" else "Sohbeti Kilitle"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isChatLocked) {
                                                "Kilitli sohbetlerden çıkar ve normal listede göster"
                                            } else {
                                                "Listeden gizle, bildirimleri sustur ve şifreyle aç"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Segmented Tabs with Icons & Count Badges
                    item(key = "media_segmented_tabs") {
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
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
                                    Triple(0, "Fotoğraf", photos.size to Icons.Rounded.PhotoLibrary),
                                    Triple(1, "Video", videos.size to Icons.Rounded.VideoLibrary),
                                    Triple(2, "Dosya", files.size to Icons.Rounded.InsertDriveFile)
                                ).forEach { (idx, label, countAndIcon) ->
                                    val (count, tabIcon) = countAndIcon
                                    val selected = selectedTab == idx
                                    Surface(
                                        onClick = { selectedTab = idx },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) PrimaryBlue else Color.Transparent,
                                        shadowElevation = if (selected && !isDark) 3.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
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
                                            Icon(
                                                imageVector = tabIcon,
                                                contentDescription = null,
                                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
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
                                                    Color.White.copy(alpha = 0.24f)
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
    accentStart: Color,
    accentEnd: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        border = BorderStroke(
            1.dp,
            accentStart.copy(alpha = if (isDark) 0.36f else 0.22f)
        ),
        modifier = modifier.heightIn(min = 68.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentStart.copy(alpha = if (isDark) 0.16f else 0.09f),
                            accentEnd.copy(alpha = if (isDark) 0.05f else 0.02f)
                        )
                    )
                )
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = accentStart.copy(alpha = 0.38f),
                        spotColor = accentStart.copy(alpha = 0.42f)
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(accentStart, accentEnd)))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.32f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.1.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isAudio = msg.messageType == MessageType.AUDIO.name
    val name = fileDisplayName(msg)
    val badge = fileExtensionBadge(name, isAudio)
    val icon = fileIconFor(name, isAudio)
    val clock = remember(msg.createdAt) { formatClock(msg.createdAt?.toDate()?.time ?: 0L) }
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val fileAccent = when {
        isAudio -> Color(0xFF0891B2)
        ext == "pdf" -> Color(0xFFE11D48)
        ext in setOf("zip", "rar", "7z", "tar", "gz") -> Color(0xFFD97706)
        ext in setOf("xls", "xlsx", "csv") -> Color(0xFF059669)
        else -> PrimaryBlue
    }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
        ),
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
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(fileAccent.copy(alpha = if (isDark) 0.20f else 0.12f))
                    .border(0.8.dp, fileAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fileAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                        color = fileAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fileAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue.copy(alpha = if (isDark) 0.18f else 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "İndir",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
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
