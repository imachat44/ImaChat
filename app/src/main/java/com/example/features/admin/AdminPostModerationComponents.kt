package com.example.features.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.ProfilePost
import com.example.core.model.hasModerationWarning
import com.example.core.model.isModerationActive
import com.example.core.model.isModerationRestricted
import com.example.core.util.DateFormatUtils
import com.example.core.util.PostMetaUtils
import com.example.core.util.PostVideoUtils
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.PrimaryBlue

enum class PostModerationAction(val label: String) {
    WARN("Uyarı Ver"),
    RESTRICT("Erişim Engeli"),
    DELETE("Kaldır (Sil)")
}

private val WarningAmber = Color(0xFFD97706)

@Composable
fun PostModerationStatusPill(
    post: ProfilePost,
    modifier: Modifier = Modifier
) {
    val isRestricted = post.isModerationRestricted()
    val isWarned = post.hasModerationWarning()
    if (!isRestricted && !isWarned) return

    val untilMs = post.moderatedUntil?.toDate()?.time ?: 0L
    val isUnlimited = post.moderationDurationLabel == "Sınırsız" || untilMs <= 0L
    val tint = if (isRestricted) ErrorRed else WarningAmber
    val icon = if (isRestricted) Icons.Rounded.Block else Icons.Rounded.WarningAmber
    val text = when {
        isRestricted && isUnlimited -> "@imachat Erişim Engeli: Sınırsız"
        isRestricted -> "@imachat Erişim Engeli: ${post.moderationDurationLabel} (Bitiş: ${DateFormatUtils.formatFullDateTime(post.moderatedUntil)})"
        else -> "@imachat Uyarısı"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier.testTag("post_moderation_pill_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
            if (post.moderationReason.isNotBlank()) {
                Text(
                    text = "Sebep: ${post.moderationReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPostModerationCard(
    post: ProfilePost,
    isBusy: Boolean,
    onWarnClick: () -> Unit,
    onRestrictClick: () -> Unit,
    onClearModerationClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isRestricted = post.isModerationRestricted()
    val isWarned = post.hasModerationWarning()
    val hasMod = isRestricted || isWarned
    val cleanDesc = remember(post.description) { PostMetaUtils.cleanDescription(post.description) }
    val videoCount = remember(post.imageUrls) { post.imageUrls.count { PostVideoUtils.isVideoMediaUrl(it) } }
    val photoCount = (post.imageUrls.size - videoCount).coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isRestricted -> ErrorRed.copy(alpha = 0.5f)
                isWarned -> WarningAmber.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    photoUrl = post.authorPhotoUrl,
                    displayName = post.authorDisplayName.ifBlank { post.authorUsername },
                    size = 42.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorDisplayName.ifBlank { post.authorUsername },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        VerifiedAccountBadge(username = post.authorUsername, iconSize = 14.dp)
                    }
                    Text(
                        text = buildString {
                            append("@${post.authorUsername}")
                            append(" • ")
                            append(DateFormatUtils.formatChatListTime(post.createdAt))
                            if (!post.visibilityPublic) append(" • Gizli")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (post.title.isNotBlank()) {
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (cleanDesc.isNotBlank()) {
                Text(
                    text = cleanDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = buildString {
                    if (photoCount > 0) append("$photoCount fotoğraf")
                    if (photoCount > 0 && videoCount > 0) append(" • ")
                    if (videoCount > 0) append("$videoCount video")
                    append(" • ${post.likesCount} beğeni • ${post.commentsCount} yorum")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (hasMod) {
                PostModerationStatusPill(post = post)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onWarnClick,
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_warn_post_${post.id}")
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Uyarı Ver", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onRestrictClick,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_restrict_post_${post.id}")
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRestricted) "Engeli Güncelle" else "Erişim Engeli",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (hasMod) {
                    OutlinedButton(
                        onClick = onClearModerationClick,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OnlineGreen),
                        border = BorderStroke(1.dp, OnlineGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("admin_clear_post_mod_${post.id}")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kısıtlamayı Kaldır", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onDeleteClick,
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_delete_post_${post.id}")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kaldır", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostModerationDialog(
    post: ProfilePost,
    initialAction: PostModerationAction = PostModerationAction.WARN,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmWarn: (reason: String) -> Unit,
    onConfirmRestrict: (days: Int, label: String, reason: String) -> Unit,
    onConfirmDelete: (reason: String) -> Unit,
    onClearModeration: () -> Unit
) {
    var selectedAction by remember(post.id, initialAction) { mutableStateOf(initialAction) }
    var selectedDays by remember(post.id) { mutableIntStateOf(1) }
    var reason by remember(post.id, initialAction) {
        mutableStateOf(
            when (initialAction) {
                PostModerationAction.WARN -> "Gönderiniz topluluk kuralları kapsamında uyarıldı."
                PostModerationAction.RESTRICT -> "Topluluk kuralları ihlali nedeniyle erişime kapatıldı."
                PostModerationAction.DELETE -> "Topluluk kurallarının ağır ihlali nedeniyle kaldırıldı."
            }
        )
    }
    val selectedDuration = ADMIN_SUSPENSION_DURATIONS.first { it.days == selectedDays }
    val hasActiveMod = post.isModerationActive()
    val accentColor = when (selectedAction) {
        PostModerationAction.WARN -> WarningAmber
        PostModerationAction.RESTRICT -> WarningAmber
        PostModerationAction.DELETE -> ErrorRed
    }
    val postTitle = post.title.trim().ifBlank {
        PostMetaUtils.cleanDescription(post.description).trim().take(50)
    }.ifBlank { "Gönderi" }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = nonDismissingDialogProperties(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = accentColor
                )
                Text(
                    text = "@imachat Gönderi Müdahalesi",
                    fontWeight = FontWeight.Bold,
                    color = if (selectedAction == PostModerationAction.DELETE) ErrorRed else MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DialogImeBackHandler(onDismiss = { if (!isBusy) onDismiss() })
                Text(
                    text = "@${post.authorUsername} • \"$postTitle\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (hasActiveMod) {
                    PostModerationStatusPill(post = post)
                    OutlinedButton(
                        onClick = onClearModeration,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OnlineGreen),
                        border = BorderStroke(1.dp, OnlineGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_mod_clear_button")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mevcut Uyarı / Engeli Kaldır")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PostModerationAction.entries.forEach { action ->
                        val chipColor = if (action == PostModerationAction.DELETE) ErrorRed else WarningAmber
                        FilterChip(
                            selected = selectedAction == action,
                            onClick = {
                                selectedAction = action
                                reason = when (action) {
                                    PostModerationAction.WARN -> "Gönderiniz topluluk kuralları kapsamında uyarıldı."
                                    PostModerationAction.RESTRICT -> "Topluluk kuralları ihlali nedeniyle erişime kapatıldı."
                                    PostModerationAction.DELETE -> "Topluluk kurallarının ağır ihlali nedeniyle kaldırıldı."
                                }
                            },
                            label = { Text(action.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipColor.copy(alpha = 0.16f),
                                selectedLabelColor = chipColor
                            ),
                            modifier = Modifier.testTag("post_mod_action_${action.name.lowercase()}")
                        )
                    }
                }

                if (selectedAction == PostModerationAction.RESTRICT) {
                    Text(
                        text = "Erişim engeli süresi:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ADMIN_SUSPENSION_DURATIONS.forEach { option ->
                            FilterChip(
                                selected = selectedDays == option.days,
                                onClick = { selectedDays = option.days },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WarningAmber.copy(alpha = 0.18f),
                                    selectedLabelColor = WarningAmber
                                ),
                                modifier = Modifier.testTag("post_restrict_duration_${option.days}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = {
                        Text(
                            when (selectedAction) {
                                PostModerationAction.WARN -> "Uyarı Mesajı / Sebep"
                                PostModerationAction.RESTRICT -> "Erişim Engeli Sebebi"
                                PostModerationAction.DELETE -> "Kaldırma Gerekçesi"
                            }
                        )
                    },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_mod_reason_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PrimaryBlue.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkChatUnread,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Bu müdahale @${post.authorUsername} kullanıcısına @imachat hesabından mesaj olarak gönderilecektir.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryBlue
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (selectedAction) {
                        PostModerationAction.WARN -> onConfirmWarn(reason)
                        PostModerationAction.RESTRICT -> onConfirmRestrict(selectedDuration.days, selectedDuration.label, reason)
                        PostModerationAction.DELETE -> onConfirmDelete(reason)
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.testTag("confirm_post_moderation_button")
            ) {
                Text(
                    text = when (selectedAction) {
                        PostModerationAction.WARN -> "Uyarı Gönder"
                        PostModerationAction.RESTRICT -> "${selectedDuration.label} Engelle"
                        PostModerationAction.DELETE -> "Gönderiyi Kaldır"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("İptal")
            }
        }
    )
}
