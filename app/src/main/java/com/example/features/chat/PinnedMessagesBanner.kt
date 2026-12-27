package com.example.features.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.ChatMessage
import com.example.core.model.MessageType
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise

fun formatPinnedMessagePreview(message: ChatMessage): String {
    val cleanText = message.text.trim()
    if (cleanText.isNotEmpty()) return cleanText
    return when (message.messageType) {
        MessageType.IMAGE.name -> "Fotoğraf"
        MessageType.VIDEO.name -> "Video"
        MessageType.AUDIO.name -> "Sesli mesaj"
        MessageType.FILE.name -> message.mediaName.ifBlank { "Dosya" }
        MessageType.GIF.name -> "GIF"
        MessageType.POLL.name -> message.pollQuestion.ifBlank { "Anket" }
        MessageType.LOCATION.name -> message.locationTitle.ifBlank { "Konum" }
        MessageType.STATUS_SHARE.name, MessageType.STATUS_REPLY.name -> "Durum"
        MessageType.POST_SHARE.name -> message.sharedPostTitle.ifBlank { "Gönderi" }
        MessageType.PROFILE_SHARE.name -> message.sharedProfileDisplayName.ifBlank { "Profil" }
        else -> "Mesaj"
    }
}

@Composable
fun PinnedMessagesBanner(
    pinnedMessages: List<ChatMessage>,
    activeIndex: Int,
    canPin: Boolean,
    onBannerClick: (ChatMessage) -> Unit,
    onUnpinClick: (ChatMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pinnedMessages.isEmpty()) return
    val safeIndex = activeIndex.coerceIn(0, pinnedMessages.lastIndex)
    val current = pinnedMessages[safeIndex]

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(PrimaryBlue.copy(alpha = 0.35f), Turquoise.copy(alpha = 0.28f))
            )
        ),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("pinned_messages_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            PrimaryBlue.copy(alpha = 0.08f),
                            Turquoise.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )
                .heightIn(min = 52.dp)
                .clickable { onBannerClick(current) }
                .padding(start = 10.dp, end = if (canPin) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stacked indicator bars representing up to 3 pinned messages
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                val barCount = pinnedMessages.size
                val barHeight = when (barCount) {
                    1 -> 28.dp
                    2 -> 13.dp
                    else -> 8.dp
                }
                for (i in 0 until barCount) {
                    val isSelected = i == safeIndex
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(PrimaryBlue, Turquoise))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            PrimaryBlue.copy(alpha = 0.24f),
                                            PrimaryBlue.copy(alpha = 0.24f)
                                        )
                                    )
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Sabitlenen mesaj",
                    tint = Color.White,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(35f)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            AnimatedContent(
                targetState = Triple(current.id, safeIndex, pinnedMessages.size),
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "pinned_message_cycle",
                modifier = Modifier.weight(1f)
            ) { (_, idx, total) ->
                val msg = pinnedMessages.getOrNull(idx) ?: current
                val senderLabel = msg.senderName.trim().ifBlank { "Mesaj" }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (total > 1) {
                                "Sabitlenen Mesaj"
                            } else {
                                "Sabitlenen Mesaj"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue,
                            maxLines = 1
                        )
                        if (total > 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Turquoise.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${idx + 1}/$total",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "$senderLabel: ${formatPinnedMessagePreview(msg)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canPin) {
                IconButton(
                    onClick = { onUnpinClick(current) },
                    modifier = Modifier.testTag("unpin_banner_message_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Sabitlemeyi kaldır",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
