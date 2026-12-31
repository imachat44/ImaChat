package com.example.features.channels

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.Channel
import com.example.core.model.ChannelMessage
import com.example.core.model.isOfficialImaChatChannel
import com.example.core.util.DateFormatUtils
import com.example.core.util.MediaAlbumMeta
import com.example.core.util.MediaUtils
import com.example.features.chat.ChatLinkUtils
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.PhotoAlbumCollageGrid
import com.example.ui.components.PhotoAlbumViewerItem
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CHANNEL_REACTION_EMOJIS_V2 = listOf("👍", "❤️", "🔥", "👏", "😂", "😮", "🎉", "🙏")

@Composable
internal fun ChannelSectionPillTabs(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        shape = RoundedCornerShape(18.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("channels_section_tabs")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ChannelPillTabItem(
                label = "Kanallar",
                icon = Icons.Rounded.Campaign,
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("channels_tab_channels")
            )
            ChannelPillTabItem(
                label = "Gönderiler",
                icon = Icons.Rounded.DynamicFeed,
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("channels_tab_posts")
            )
        }
    }
}

@Composable
private fun ChannelPillTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "channel_pill_tab_color"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.surface
        } else {
            Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "channel_pill_tab_bg"
    )
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.horizontalGradient(listOf(PrimaryBlue, Turquoise.copy(alpha = 0.92f)))
                    )
                } else {
                    Modifier.background(Color.Transparent)
                }
            )
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
                tint = if (selected) PrimaryBlue else contentColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ChannelCountBadge(
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
internal fun ChannelDateSeparatorPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
internal fun ChannelBroadcastIntroCard(
    channel: Channel,
    subscribersLabel: String,
    postsCount: Int,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isOfficial = channel.isOfficialImaChatChannel()

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    PrimaryBlue.copy(alpha = if (isOfficial) 0.45f else 0.24f),
                    Turquoise.copy(alpha = if (isOfficial) 0.42f else 0.20f)
                )
            )
        ),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PrimaryBlue.copy(alpha = if (isDark) 0.14f else 0.08f),
                            Turquoise.copy(alpha = if (isDark) 0.06f else 0.03f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.5.dp,
                            brush = Brush.linearGradient(listOf(PrimaryBlue, Turquoise)),
                            shape = CircleShape
                        )
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ChannelAvatar(channel = channel, size = 66.dp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    VerifiedAccountBadge(
                        username = if (isOfficial) "imachat" else null,
                        iconSize = 18.dp
                    )
                }

                if (channel.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = channel.description,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Turquoise.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = Turquoise,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${channel.subscribersCount} $subscribersLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Turquoise
                            )
                        }
                    }

                    if (postsCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PrimaryBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$postsCount paylaşım",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChannelMessageCard(
    message: ChannelMessage,
    albumMessages: List<ChannelMessage> = listOf(message),
    albumCaption: String = message.text,
    channel: Channel?,
    channelName: String,
    channelPhotoUrl: String?,
    isAdmin: Boolean,
    canEdit: Boolean,
    myReactions: Set<String>,
    onToggleReaction: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenAlbumPhoto: (Int) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isOfficial = channel?.isOfficialImaChatChannel() == true
    var showReactionPicker by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }

    val cardBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardBorder = if (isOfficial) {
        Brush.linearGradient(
            listOf(
                PrimaryBlue.copy(alpha = 0.36f),
                Turquoise.copy(alpha = 0.30f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Subtle brand broadcast accent strip
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            if (isOfficial) {
                                listOf(PrimaryBlue, Turquoise)
                            } else {
                                listOf(PrimaryBlue.copy(alpha = 0.72f), Turquoise.copy(alpha = 0.55f))
                            }
                        )
                    )
            )

            Column(modifier = Modifier.weight(1f)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(PrimaryBlue.copy(alpha = 0.7f), Turquoise.copy(alpha = 0.7f))
                                ),
                                shape = CircleShape
                            )
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ChannelAvatar(
                            channel = channel,
                            size = 34.dp,
                            overridePhotoUrl = channelPhotoUrl
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = channelName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            VerifiedAccountBadge(
                                username = if (isOfficial) "imachat" else null,
                                iconSize = 15.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (message.senderDisplayLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PrimaryBlue.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = message.senderDisplayLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = DateFormatUtils.formatMessageTime(message.createdAt),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (message.edited) {
                                Text(
                                    text = "• düzenlendi",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }

                    if (canEdit || isAdmin) {
                        Box {
                            IconButton(
                                onClick = { showActionsMenu = true },
                                modifier = Modifier.testTag("channel_message_more_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Seçenekler",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showActionsMenu,
                                onDismissRequest = { showActionsMenu = false }
                            ) {
                                if (albumCaption.isNotBlank()) {
                                    DropdownMenuItem(
                                        text = { Text("Metni Kopyala") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showActionsMenu = false
                                            copyTextToClipboard(context, albumCaption)
                                        }
                                    )
                                }
                                if (canEdit) {
                                    DropdownMenuItem(
                                        text = { Text("Düzenle") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showActionsMenu = false
                                            onEdit()
                                        },
                                        modifier = Modifier.testTag("edit_channel_message_${message.id}")
                                    )
                                }
                                if (isAdmin) {
                                    DropdownMenuItem(
                                        text = { Text("Sil", color = ErrorRed) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = ErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showActionsMenu = false
                                            onDelete()
                                        },
                                        modifier = Modifier.testTag("delete_channel_message_${message.id}")
                                    )
                                }
                            }
                        }
                    } else if (albumCaption.isNotBlank()) {
                        IconButton(
                            onClick = { copyTextToClipboard(context, albumCaption) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Metni kopyala",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Media section
                val isAlbumCard = albumMessages.size > 1 || MediaAlbumMeta.isAlbum(message.mediaName)
                if (isAlbumCard) {
                    val collageItems = remember(albumMessages) {
                        albumMessages.map { item ->
                            val info = MediaAlbumMeta.parse(item.mediaName)
                            PhotoAlbumViewerItem(
                                id = item.id,
                                mediaUrl = item.mediaUrl,
                                mediaName = MediaAlbumMeta.displayLabel(item.mediaName),
                                caption = item.text,
                                aspectRatio = info?.aspectRatio ?: 1f,
                                canDelete = isAdmin
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        PhotoAlbumCollageGrid(
                            photos = collageItems,
                            onOpenPhoto = onOpenAlbumPhoto,
                            cornerRadius = 16.dp
                        )
                        if (collageItems.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${collageItems.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else if (message.mediaUrl.isNotBlank()) {
                    val isImage = message.mediaUrl.startsWith("data:image", ignoreCase = true) ||
                        MediaAlbumMeta.isAlbum(message.mediaName) ||
                        message.mediaName.lowercase().let { n ->
                            n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") ||
                                n.endsWith(".gif") || n.endsWith(".webp")
                        } || message.mediaName.isBlank()

                    if (isImage && (message.mediaName.isBlank() || message.mediaUrl.startsWith("data:image"))) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { onOpenAlbumPhoto(0) }
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(message.mediaUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Kanal fotoğrafı",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 300.dp)
                            )
                        }
                    } else {
                        ChannelFileAttachmentCard(
                            mediaUrl = message.mediaUrl,
                            mediaName = message.mediaName,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Body text
                if (albumCaption.isNotBlank()) {
                    val linked = ChatLinkUtils.buildLinkedMessageText(
                        text = albumCaption,
                        linkColor = PrimaryBlue,
                        clickable = true,
                        onOpenUrl = { url -> ChatLinkUtils.openUrlInBrowser(context, url) }
                    )
                    Text(
                        text = linked,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 23.sp,
                            letterSpacing = 0.1.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Subtle divider above reaction footer
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                // Footer reactions
                val activeCounts = remember(message.reactionCounts) {
                    message.reactionCounts.entries
                        .filter { it.value > 0L }
                        .sortedByDescending { it.value }
                }
                val totalReactions = remember(activeCounts) {
                    activeCounts.sumOf { it.value }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            activeCounts.forEach { (emoji, count) ->
                                val isMine = emoji in myReactions
                                val pillBg by animateColorAsState(
                                    targetValue = if (isMine) {
                                        PrimaryBlue.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    label = "reaction_pill_bg"
                                )
                                Surface(
                                    onClick = { onToggleReaction(emoji) },
                                    shape = RoundedCornerShape(50),
                                    color = pillBg,
                                    border = BorderStroke(
                                        width = if (isMine) 1.5.dp else 1.dp,
                                        color = if (isMine) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(text = emoji, fontSize = 17.sp)
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMine) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { showReactionPicker = !showReactionPicker },
                                shape = RoundedCornerShape(50),
                                color = if (showReactionPicker) {
                                    PrimaryBlue.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (showReactionPicker) {
                                        PrimaryBlue.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    }
                                ),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddReaction,
                                        contentDescription = "Tepki ekle",
                                        tint = if (showReactionPicker) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (activeCounts.isEmpty()) {
                                        Text(
                                            text = "Tepki",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (showReactionPicker) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (totalReactions > 0L) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$totalReactions tepki",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showReactionPicker,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                CHANNEL_REACTION_EMOJIS_V2.forEach { emoji ->
                                    val selected = emoji in myReactions
                                    Surface(
                                        onClick = {
                                            onToggleReaction(emoji)
                                            showReactionPicker = false
                                        },
                                        shape = CircleShape,
                                        color = if (selected) {
                                            PrimaryBlue.copy(alpha = 0.20f)
                                        } else {
                                            Color.Transparent
                                        },
                                        border = if (selected) BorderStroke(1.5.dp, PrimaryBlue) else null,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emoji, fontSize = 21.sp)
                                        }
                                    }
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
private fun ChannelFileAttachmentCard(
    mediaUrl: String,
    mediaName: String,
    modifier: Modifier = Modifier
) {
    val fileContext = LocalContext.current
    val scopeFile = rememberCoroutineScope()
    val displayName = MediaAlbumMeta.displayLabel(mediaName, "Dosya")
    val extBadge = remember(displayName) { extractFileExtensionBadge(displayName) }

    Surface(
        onClick = {
            scopeFile.launch {
                val result = withContext(Dispatchers.IO) {
                    MediaUtils.downloadAndOpenChatFile(
                        fileContext,
                        mediaUrl,
                        mediaName.ifBlank { "dosya" }
                    )
                }
                result.onFailure { err ->
                    Toast.makeText(
                        fileContext,
                        err.message ?: "Dosya açılamadı.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.24f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(PrimaryBlue, Turquoise)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = extBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Dokunarak indir veya aç",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "İndir",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun extractFileExtensionBadge(fileName: String): String {
    val ext = fileName.substringAfterLast('.', missingDelimiterValue = "")
        .trim()
        .uppercase()
    return when {
        ext.isEmpty() || ext.length > 5 -> "DOSYA"
        else -> ext
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Kanal mesajı", text))
    Toast.makeText(context, "Metin kopyalandı.", Toast.LENGTH_SHORT).show()
}
