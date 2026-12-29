package com.example.features.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.CallInvite
import com.example.core.model.CallMediaType
import com.example.core.model.ChannelInvite
import com.example.core.model.GroupVoiceCall
import com.example.core.model.OFFICIAL_IMACHAT_CHANNEL_ID
import com.example.core.util.InviteLinkUtils
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise

fun copyInviteLinkToClipboard(context: Context, label: String, url: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, url))
    Toast.makeText(context, "Bağlantı panoya kopyalandı", Toast.LENGTH_SHORT).show()
}

fun shareInviteLink(context: Context, chooserTitle: String, shareText: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }.onFailure {
        Toast.makeText(context, "Paylaşım ekranı açılamadı", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun CallInvitePreviewDialog(
    invite: CallInvite?,
    isLoading: Boolean,
    isJoining: Boolean,
    errorMessage: String?,
    onConfirmJoin: () -> Unit,
    onDismiss: () -> Unit
) {
    val isVideo = invite?.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
    AlertDialog(
        onDismissRequest = { if (!isJoining) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        icon = if (isLoading || errorMessage != null || invite == null) {
            {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (errorMessage != null || (!isLoading && invite == null)) {
                                Brush.linearGradient(listOf(ErrorRed.copy(alpha = 0.9f), ErrorRed.copy(alpha = 0.7f)))
                            } else {
                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            errorMessage != null || (!isLoading && invite == null) -> Icons.Rounded.ErrorOutline
                            isVideo -> Icons.Rounded.Videocam
                            else -> Icons.Rounded.Call
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        } else null,
        title = {
            Text(
                text = when {
                    isLoading -> "Arama Kontrol Ediliyor"
                    errorMessage != null || invite == null -> "Arama Bağlantısı"
                    else -> "Aramaya Katıl"
                },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = PrimaryBlue)
                        Text(
                            text = "Arama bilgileri yükleniyor...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                errorMessage != null || invite == null -> {
                    Text(
                        text = errorMessage ?: "Arama bağlantısı geçersiz veya sona ermiş.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatar(
                                photoUrl = invite.hostPhotoUrl.takeIf { it.isNotBlank() },
                                displayName = invite.hostDisplayName.ifBlank { invite.hostUsername.ifBlank { "İmaChat" } },
                                size = 70.dp
                            )
                        }
                        Text(
                            text = invite.title.ifBlank { "İmaChat Araması" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val hostLabel = invite.hostDisplayName.ifBlank {
                            invite.hostUsername.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                        }
                        if (hostLabel.isNotBlank()) {
                            Text(
                                text = "Oluşturan: $hostLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        val badgeColor = if (isVideo) PrimaryBlue else Turquoise
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = badgeColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isVideo) "Görüntülü Arama" else "Sesli Arama",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isLoading && errorMessage == null && invite != null) {
                Button(
                    onClick = onConfirmJoin,
                    enabled = !isJoining,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isVideo) PrimaryBlue else Turquoise),
                    modifier = Modifier.testTag("call_invite_join_button")
                ) {
                    if (isJoining) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Aramaya Katıl", fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("call_invite_close_button")
                ) {
                    Text("Kapat")
                }
            }
        },
        dismissButton = {
            if (!isLoading && errorMessage == null && invite != null) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isJoining,
                    modifier = Modifier.testTag("call_invite_cancel_button")
                ) {
                    Text("Vazgeç")
                }
            }
        }
    )
}

@Composable
fun ChannelInvitePreviewDialog(
    invite: ChannelInvite?,
    isLoading: Boolean,
    isJoining: Boolean,
    errorMessage: String?,
    alreadyJoined: Boolean,
    onOpenChannel: () -> Unit,
    onConfirmJoin: () -> Unit,
    onDismiss: () -> Unit
) {
    val isOfficial = invite?.channelId == OFFICIAL_IMACHAT_CHANNEL_ID
    AlertDialog(
        onDismissRequest = { if (!isJoining) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        icon = if (isLoading || errorMessage != null || invite == null) {
            {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (errorMessage != null || (!isLoading && invite == null)) {
                                Brush.linearGradient(listOf(ErrorRed.copy(alpha = 0.9f), ErrorRed.copy(alpha = 0.7f)))
                            } else {
                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (errorMessage != null || (!isLoading && invite == null)) {
                            Icons.Rounded.ErrorOutline
                        } else {
                            Icons.Rounded.Campaign
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        } else null,
        title = {
            Text(
                text = when {
                    isLoading -> "Kanal Kontrol Ediliyor"
                    errorMessage != null || invite == null -> "Kanal Bağlantısı"
                    alreadyJoined -> "Kanalı Aç"
                    else -> "Kanala Katıl"
                },
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = PrimaryBlue)
                        Text(
                            text = "Kanal bilgileri yükleniyor...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                errorMessage != null || invite == null -> {
                    Text(
                        text = errorMessage ?: "Kanal bağlantısı geçersiz veya iptal edilmiş.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatar(
                                photoUrl = invite.channelPhotoUrl.takeIf { it.isNotBlank() },
                                displayName = invite.channelName.ifBlank { "Kanal" },
                                size = 70.dp
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = invite.channelName.ifBlank { "İmaChat Kanalı" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            VerifiedAccountBadge(
                                username = if (isOfficial) "imachat" else null,
                                iconSize = 16.dp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Turquoise.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.28f))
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
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${invite.subscribersCount.coerceAtLeast(0)} abone",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Turquoise
                                )
                            }
                        }
                        if (invite.channelDescription.isNotBlank()) {
                            Text(
                                text = invite.channelDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isLoading && errorMessage == null && invite != null) {
                Button(
                    onClick = if (alreadyJoined) onOpenChannel else onConfirmJoin,
                    enabled = !isJoining,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.testTag(
                        if (alreadyJoined) "channel_invite_open_button" else "channel_invite_join_button"
                    )
                ) {
                    if (isJoining) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (alreadyJoined) "Kanalı Aç" else "Kanala Katıl",
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("channel_invite_close_button")
                ) {
                    Text("Kapat")
                }
            }
        },
        dismissButton = {
            if (!isLoading && errorMessage == null && invite != null) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isJoining,
                    modifier = Modifier.testTag("channel_invite_cancel_button")
                ) {
                    Text("Vazgeç")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCallLinkSheet(
    onCreateLink: (
        title: String,
        mediaType: CallMediaType,
        onCreated: (CallInvite, GroupVoiceCall) -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onJoinCreatedCall: (CallInvite) -> Unit,
    onRevokeInvite: (inviteCode: String, onDone: () -> Unit) -> Unit,
    onLookupCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedMedia by remember { mutableStateOf(CallMediaType.AUDIO) }
    var titleInput by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var createdInvite by remember { mutableStateOf<CallInvite?>(null) }
    var joinCodeInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0) },
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arama Bağlantısı",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Bağlantıyı paylaşın, dileyenler tek tıkla katılsın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("call_link_sheet_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            val activeInvite = createdInvite
            if (activeInvite == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CallTypeChoiceCard(
                        title = "Sesli Arama",
                        icon = Icons.Rounded.Call,
                        selected = selectedMedia == CallMediaType.AUDIO,
                        accent = Turquoise,
                        onClick = { selectedMedia = CallMediaType.AUDIO },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_link_type_audio")
                    )
                    CallTypeChoiceCard(
                        title = "Görüntülü",
                        icon = Icons.Rounded.Videocam,
                        selected = selectedMedia == CallMediaType.VIDEO,
                        accent = PrimaryBlue,
                        onClick = { selectedMedia = CallMediaType.VIDEO },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_link_type_video")
                    )
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { if (it.length <= 80) titleInput = it },
                    label = { Text("Arama başlığı (isteğe bağlı)") },
                    placeholder = {
                        Text(
                            if (selectedMedia == CallMediaType.VIDEO) "Görüntülü toplantı" else "Sesli sohbet"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_link_title_input")
                )

                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed
                    )
                }

                Button(
                    onClick = {
                        errorText = null
                        isCreating = true
                        onCreateLink(
                            titleInput,
                            selectedMedia,
                            { invite, _ ->
                                isCreating = false
                                createdInvite = invite
                            },
                            { msg ->
                                isCreating = false
                                errorText = msg
                            }
                        )
                    },
                    enabled = !isCreating,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("call_link_create_button")
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Bağlantı Oluştur", fontWeight = FontWeight.Bold)
                }
            } else {
                val url = remember(activeInvite.inviteCode) {
                    InviteLinkUtils.buildCallUrl(activeInvite.inviteCode)
                }
                val isVideo = activeInvite.mediaType.equals(CallMediaType.VIDEO.name, ignoreCase = true)
                val accent = if (isVideo) PrimaryBlue else Turquoise
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = activeInvite.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copyInviteLinkToClipboard(context, "İmaChat Arama Bağlantısı", url)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("call_link_copy_button")
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Bağlantıyı kopyala",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kopyala", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val kind = if (isVideo) "görüntülü" else "sesli"
                                    shareInviteLink(
                                        context,
                                        "Arama bağlantısını paylaş",
                                        "İmaChat $kind aramasına katıl: ${activeInvite.title}\n$url"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("call_link_share_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Bağlantıyı paylaş",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paylaş", maxLines = 1)
                            }
                        }
                        Button(
                            onClick = {
                                onJoinCreatedCall(activeInvite)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("call_link_join_now_button")
                        ) {
                            Icon(
                                imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Aramaya Katıl", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = {
                                onRevokeInvite(activeInvite.inviteCode) {
                                    createdInvite = null
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("call_link_revoke_button")
                        ) {
                            Text("Bağlantıyı İptal Et")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Text(
                text = "Bağlantı veya kod ile katıl",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            val extractedCode = remember(joinCodeInput) {
                InviteLinkUtils.extractRawCodeOrFromUrl(joinCodeInput, "call")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = joinCodeInput,
                    onValueChange = { joinCodeInput = it.take(240) },
                    placeholder = { Text("https://.../call/... veya kod") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_link_join_code_input")
                )
                Button(
                    onClick = {
                        val code = extractedCode ?: return@Button
                        onDismiss()
                        onLookupCode(code)
                    },
                    enabled = extractedCode != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("call_link_join_code_submit")
                ) {
                    Text("Aç", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CallTypeChoiceCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ChannelInviteLinkCard(
    channelName: String,
    inviteCode: String,
    canManage: Boolean,
    isBusy: Boolean,
    onCreateLink: () -> Unit,
    onResetLink: () -> Unit
) {
    val context = LocalContext.current
    val url = remember(inviteCode) {
        if (inviteCode.isNotBlank()) InviteLinkUtils.buildChannelUrl(inviteCode) else ""
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PrimaryBlue.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kanal Bağlantısı",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Uygulama yüklüyse doğrudan kanalı açar, değilse indirme ekranını gösterir.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (url.isBlank()) {
                if (canManage) {
                    Button(
                        onClick = onCreateLink,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("channel_create_invite_link_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Bağlantı Oluştur", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            copyInviteLinkToClipboard(context, "İmaChat Kanal Bağlantısı", url)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("channel_copy_invite_link_button")
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Bağlantıyı kopyala",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kopyala", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            shareInviteLink(
                                context,
                                "Kanal bağlantısını paylaş",
                                "İmaChat'te \"$channelName\" kanalına katıl:\n$url"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("channel_share_invite_link_button")
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Bağlantıyı paylaş",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paylaş", maxLines = 1)
                    }
                }
                if (canManage) {
                    TextButton(
                        onClick = onResetLink,
                        enabled = !isBusy,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("channel_reset_invite_link_button")
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Bağlantıyı yenile",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bağlantıyı Yenile")
                    }
                }
            }
        }
    }
}
