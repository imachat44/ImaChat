package com.example.features.calls

import android.app.Activity
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.core.model.AudioRouteOption
import com.example.core.model.PublicProfile
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.delay
import org.webrtc.SurfaceViewRenderer

@Composable
fun ActiveGroupCallMiniBanner(
    state: ActiveGroupCallState,
    onExpand: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val call = state.call
    val isVideo = state.isVideo
    val bannerColors = if (isVideo) {
        listOf(Color(0xFF0E7490), Color(0xFF4338CA))
    } else {
        listOf(Color(0xFF047857), Color(0xFF0D9488))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(bannerColors))
            .clickable(onClick = onExpand)
            .testTag("active_group_call_mini_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CallLiveWaveIndicator(
                color = Color.White,
                active = state.phase == GroupCallPhase.CONNECTED
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = call?.groupName?.ifBlank { "Grup Araması" } ?: "Grup Araması",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (isVideo) "Görüntülü" else "Sesli"} • ${call?.joinedUids?.size ?: 1} kişi • ${formatCallDuration(state.durationSec)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onLeave,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("group_mini_banner_leave_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ErrorRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "Aramadan ayrıl",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class GroupCallParticipantTile(
    val uid: String,
    val displayName: String,
    val username: String,
    val photoUrl: String,
    val isLocal: Boolean,
    val isConnected: Boolean,
    val hasVideo: Boolean
)

@Composable
fun GroupCallOverlay(
    state: ActiveGroupCallState,
    currentUid: String,
    myProfile: PublicProfile?,
    addParticipantCandidates: List<PublicProfile>,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onLeave: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onStartScreenShare: ((Intent) -> Unit)? = null,
    onStopScreenShare: (() -> Unit)? = null,
    onToggleSpeakerQuick: () -> Unit,
    onSelectRoute: (AudioRouteOption) -> Unit,
    onMinimize: () -> Unit,
    onAddParticipants: (List<PublicProfile>) -> Unit,
    onAttachLocalRenderer: (SurfaceViewRenderer, Boolean) -> Unit,
    onDetachLocalRenderer: (SurfaceViewRenderer) -> Unit,
    onAttachRemoteRenderer: (String, SurfaceViewRenderer, Boolean) -> Unit,
    onDetachRemoteRenderer: (String, SurfaceViewRenderer) -> Unit
) {
    if (state.phase == GroupCallPhase.IDLE || state.isMinimized) return
    val context = LocalContext.current
    val call = state.call
    val isVideo = state.isVideo

    var showAudioRouteSheet by remember { mutableStateOf(false) }
    var showAddParticipantsSheet by remember { mutableStateOf(false) }
    var showScreenShareSheet by remember { mutableStateOf(false) }
    val annotationState = rememberScreenShareAnnotationState()
    var isLocalMain by remember(call?.id) { mutableStateOf(false) }
    var showPipControls by remember { mutableStateOf(false) }
    var pipInteractionTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.isScreenSharing) {
        if (!state.isScreenSharing) {
            annotationState.reset()
        }
    }

    val screenShareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            onStartScreenShare?.invoke(result.data!!)
        }
    }

    LaunchedEffect(showPipControls, pipInteractionTick) {
        if (showPipControls) {
            delay(3800L)
            showPipControls = false
        }
    }

    val activeTiles = remember(call, currentUid, myProfile, state.connectedPeerUids, state.remoteVideoActiveUids, state.isCameraOn, isVideo) {
        val list = mutableListOf<GroupCallParticipantTile>()
        val myName = myProfile?.displayName?.ifBlank { myProfile.username } ?: "Sen"
        list.add(
            GroupCallParticipantTile(
                uid = currentUid,
                displayName = "$myName (Sen)",
                username = myProfile?.username.orEmpty(),
                photoUrl = myProfile?.photoUrl.orEmpty(),
                isLocal = true,
                isConnected = true,
                hasVideo = isVideo && state.isCameraOn
            )
        )
        val joinedOthers = (call?.joinedUids ?: emptyList()).filter { it != currentUid }.distinct()
        joinedOthers.forEach { memberUid ->
            val summary = call?.memberSummaries?.get(memberUid)
            val dName = (summary?.get("displayName") as? String)?.ifBlank { null }
                ?: (summary?.get("username") as? String)?.ifBlank { null }
                ?: "Katılımcı"
            val uName = (summary?.get("username") as? String).orEmpty()
            val pUrl = (summary?.get("photoUrl") as? String).orEmpty()
            list.add(
                GroupCallParticipantTile(
                    uid = memberUid,
                    displayName = dName,
                    username = uName,
                    photoUrl = pUrl,
                    isLocal = false,
                    isConnected = memberUid in state.connectedPeerUids,
                    hasVideo = isVideo && memberUid in state.remoteVideoActiveUids
                )
            )
        }
        list
    }

    val invitedPendingCount = remember(call) {
        if (call == null) 0
        else call.participantUids.count { it !in call.joinedUids && it !in call.declinedUids }
    }

    val statusPillText = when (state.phase) {
        GroupCallPhase.INCOMING_RINGING -> if (isVideo) "Gelen Görüntülü Grup" else "Gelen Sesli Grup"
        GroupCallPhase.ENDED -> state.endReason ?: "Sonlandı"
        else -> "${activeTiles.size} kişi • ${formatCallDuration(state.durationSec)}"
    }

    Dialog(
        onDismissRequest = {
            if (state.phase != GroupCallPhase.INCOMING_RINGING && state.phase != GroupCallPhase.ENDED) {
                onMinimize()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                dialogWindow.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                WindowInsetsControllerCompat(dialogWindow, dialogView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }

        BackHandler {
            when (state.phase) {
                GroupCallPhase.INCOMING_RINGING -> onDecline()
                GroupCallPhase.ENDED -> {}
                else -> onMinimize()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF091221),
                            Color(0xFF102138),
                            Color(0xFF0B2F3E)
                        )
                    )
                )
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompactCallHeight = maxHeight < 520.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            WindowInsets.statusBars
                                .union(WindowInsets.navigationBars)
                                .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical))
                        )
                        .padding(
                            horizontal = 12.dp,
                            // Keep call actions clear of system navigation/gesture areas on
                            // short devices and OEMs with taller navigation bars.
                            vertical = if (isCompactCallHeight) 6.dp else 10.dp
                        ),
                        )
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (state.phase != GroupCallPhase.INCOMING_RINGING && state.phase != GroupCallPhase.ENDED) {
                        Surface(
                            onClick = onMinimize,
                            shape = CircleShape,
                            color = Color(0xFF0A1424).copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("group_call_minimize_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = "Aramayı küçült",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = call?.groupName?.ifBlank { "Grup Araması" } ?: "Grup Araması",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CallStatusPill(
                            isVideo = isVideo,
                            isConnected = state.phase == GroupCallPhase.CONNECTED,
                            title = statusPillText,
                            quality = state.connectionQuality,
                            rttMs = state.rttMs
                        )
                    }

                    if (state.phase != GroupCallPhase.INCOMING_RINGING && state.phase != GroupCallPhase.ENDED) {
                        Surface(
                            onClick = { showAddParticipantsSheet = true },
                            shape = CircleShape,
                            color = Color(0xFF0A1424).copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("group_call_add_participant_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = "Kişi ekle",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                if (state.isScreenSharing && onStopScreenShare != null && !annotationState.isDrawingEnabled && state.phase != GroupCallPhase.INCOMING_RINGING && state.phase != GroupCallPhase.ENDED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ScreenShareActivePill(
                            onStop = {
                                annotationState.reset()
                                onStopScreenShare()
                            },
                            isDrawingMode = false,
                            onToggleDrawing = { annotationState.toggleDrawing() }
                        )
                    }
                }

                // Body
                if (state.phase == GroupCallPhase.INCOMING_RINGING) {
                    val incomingAvatarFrame = if (isCompactCallHeight) 82.dp else 124.dp
                    val incomingAvatar = if (isCompactCallHeight) 72.dp else 110.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(2.dp, Turquoise.copy(alpha = 0.55f)),
                            modifier = Modifier.size(incomingAvatarFrame)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                UserAvatar(
                                    photoUrl = call?.groupPhotoUrl?.ifBlank { call.starterPhotoUrl }.orEmpty(),
                                    displayName = call?.groupName?.ifBlank { call.starterDisplayName } ?: "Grup",
                                    size = incomingAvatar
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(if (isCompactCallHeight) 10.dp else 18.dp))
                        Text(
                            text = call?.starterDisplayName?.ifBlank { "@${call.starterUsername}" } ?: "Grup Yöneticisi",
                            color = Color.White,
                            fontSize = if (isCompactCallHeight) 19.sp else 23.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(if (isCompactCallHeight) 3.dp else 6.dp))
                        Text(
                            text = if (isVideo) "seni görüntülü grup aramasına davet ediyor" else "seni sesli grup aramasına davet ediyor",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    if (activeTiles.size == 2) {
                        val localTile = activeTiles.firstOrNull { it.isLocal } ?: activeTiles.first()
                        val remoteTile = activeTiles.firstOrNull { !it.isLocal } ?: activeTiles.last()
                        val mainTile = if (isLocalMain) localTile else remoteTile
                        val pipTile = if (isLocalMain) remoteTile else localTile
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 8.dp)
                        ) {
                            val compactPip = maxWidth < 350.dp || maxHeight < 420.dp
                            val pipW = if (compactPip) 92.dp else 118.dp
                            val pipH = if (compactPip) 126.dp else 162.dp
                            GroupParticipantTileCard(
                                tile = mainTile,
                                isVideoCall = isVideo,
                                isPip = false,
                                avatarSize = if (compactPip) 76.dp else 96.dp,
                                onAttachLocalRenderer = onAttachLocalRenderer,
                                onDetachLocalRenderer = onDetachLocalRenderer,
                                onAttachRemoteRenderer = onAttachRemoteRenderer,
                                onDetachRemoteRenderer = onDetachRemoteRenderer,
                                modifier = Modifier.fillMaxSize()
                            )
                            DraggableCornerPip(
                                pipWidth = pipW,
                                pipHeight = pipH,
                                margin = 10.dp,
                                bottomExtraPadding = 12.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(enabled = isVideo) {
                                            showPipControls = !showPipControls
                                            pipInteractionTick++
                                        }
                                        .testTag("group_local_video_pip")
                                ) {
                                    GroupParticipantTileCard(
                                        tile = pipTile,
                                        isVideoCall = isVideo,
                                        isPip = true,
                                        avatarSize = 48.dp,
                                        onAttachLocalRenderer = onAttachLocalRenderer,
                                        onDetachLocalRenderer = onDetachLocalRenderer,
                                        onAttachRemoteRenderer = onAttachRemoteRenderer,
                                        onDetachRemoteRenderer = onDetachRemoteRenderer,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isVideo) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = showPipControls,
                                            enter = fadeIn(tween(160)),
                                            exit = fadeOut(tween(160)),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.56f))
                                                    .clickable { showPipControls = false },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        onClick = {
                                                            pipInteractionTick++
                                                            onSwitchCamera()
                                                        },
                                                        shape = CircleShape,
                                                        color = Color.White.copy(alpha = 0.22f),
                                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("group_pip_flip_camera_button")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Cameraswitch,
                                                                contentDescription = "Kamerayı çevir",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(21.dp)
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            isLocalMain = !isLocalMain
                                                            showPipControls = false
                                                        },
                                                        shape = CircleShape,
                                                        color = Color.White.copy(alpha = 0.22f),
                                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("group_pip_swap_view_button")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.SwapHoriz,
                                                                contentDescription = "Ekranı değiştir",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(21.dp)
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
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 10.dp)
                        ) {
                            val count = activeTiles.size
                            val isLandscape = maxWidth > maxHeight
                            val columns = if (isLandscape) {
                                when {
                                    count <= 1 -> 1
                                    count <= 3 -> count
                                    count <= 6 -> 3
                                    count <= 12 -> 4
                                    else -> 5
                                }
                            } else {
                                when {
                                    count <= 1 -> 1
                                    count <= 6 -> 2
                                    count <= 9 -> 3
                                    else -> 4
                                }
                            }
                            val rows = remember(activeTiles, columns) { activeTiles.chunked(columns) }
                            val avatarSize = when {
                                rows.size <= 1 -> 96.dp
                                rows.size == 2 -> 64.dp
                                rows.size == 3 -> 48.dp
                                else -> 38.dp
                            }
                            val gap = if (rows.size >= 4) 6.dp else 9.dp
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                rows.forEach { rowTiles ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(gap)
                                    ) {
                                        rowTiles.forEach { tile ->
                                            GroupParticipantTileCard(
                                                tile = tile,
                                                isVideoCall = isVideo,
                                                isPip = false,
                                                avatarSize = avatarSize,
                                                onAttachLocalRenderer = onAttachLocalRenderer,
                                                onDetachLocalRenderer = onDetachLocalRenderer,
                                                onAttachRemoteRenderer = onAttachRemoteRenderer,
                                                onDetachRemoteRenderer = onDetachRemoteRenderer,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (invitedPendingCount > 0 && state.phase != GroupCallPhase.ENDED) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = "$invitedPendingCount kişi daha çalıyor...",
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Controls
                when (state.phase) {
                    GroupCallPhase.INCOMING_RINGING -> {
                        val bottomPad = if (isCompactCallHeight) 4.dp else 14.dp
                        if (isVideo) {
                            IncomingVideoCallActionBar(
                                acceptLabel = "Görüntülü Katıl",
                                acceptCompactLabel = "Katıl",
                                rejectLabel = "Reddet",
                                isCompactHeight = isCompactCallHeight,
                                onAccept = onAccept,
                                onReject = onDecline,
                                acceptTestTag = "group_incoming_accept_button",
                                rejectTestTag = "group_incoming_reject_button",
                                modifier = Modifier.padding(bottom = bottomPad)
                            )
                        } else {
                            IncomingVoiceCallActionBar(
                                acceptLabel = "Katıl",
                                rejectLabel = "Reddet",
                                isCompactHeight = isCompactCallHeight,
                                onAccept = onAccept,
                                onReject = onDecline,
                                acceptTestTag = "group_incoming_accept_button",
                                rejectTestTag = "group_incoming_reject_button",
                                modifier = Modifier.padding(bottom = bottomPad)
                            )
                        }
                    }
                    GroupCallPhase.ENDED -> {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                    else -> {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val hasScreenShare = isVideo && onStartScreenShare != null && onStopScreenShare != null
                            val useTwoRowDock = isVideo && maxWidth < 396.dp
                            val isNarrow = maxWidth < 360.dp
                            val controlSize = if (isNarrow) 48.dp else 52.dp
                            val leaveSize = if (isNarrow) 52.dp else 56.dp

                            val muteBtn: @Composable () -> Unit = {
                                CallDockButton(
                                    icon = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    label = if (state.isMuted) "Kapalı" else "Mikrofon",
                                    active = state.isMuted,
                                    buttonSize = controlSize,
                                    onClick = onToggleMute,
                                    testTag = "group_call_mute_button"
                                )
                            }
                            val cameraBtn: @Composable () -> Unit = {
                                CallDockButton(
                                    icon = if (state.isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                    label = "Kamera",
                                    active = !state.isCameraOn,
                                    buttonSize = controlSize,
                                    onClick = onToggleCamera,
                                    testTag = "group_call_camera_toggle_button"
                                )
                            }
                            val flipBtn: @Composable () -> Unit = {
                                CallDockButton(
                                    icon = Icons.Rounded.Cameraswitch,
                                    label = "Çevir",
                                    buttonSize = controlSize,
                                    onClick = onSwitchCamera,
                                    testTag = "group_call_camera_switch_button"
                                )
                            }
                            val screenShareBtn: @Composable () -> Unit = {
                                CallDockButton(
                                    icon = if (state.isScreenSharing) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                                    label = if (state.isScreenSharing) "Durdur" else "Ekran",
                                    active = state.isScreenSharing,
                                    buttonSize = controlSize,
                                    onClick = {
                                        if (state.isScreenSharing) {
                                            onStopScreenShare?.invoke()
                                        } else {
                                            showScreenShareSheet = true
                                        }
                                    },
                                    testTag = "group_call_screen_share_button"
                                )
                            }
                            val speakerBtn: @Composable () -> Unit = {
                                CallDockButton(
                                    icon = callRouteIcon(state.currentRoute),
                                    label = state.currentRoute.label,
                                    active = state.currentRoute == AudioRouteOption.SPEAKER ||
                                        state.currentRoute == AudioRouteOption.BLUETOOTH,
                                    buttonSize = controlSize,
                                    onClick = {
                                        if (state.availableRoutes.size > 2) showAudioRouteSheet = true
                                        else onToggleSpeakerQuick()
                                    },
                                    testTag = "group_call_speaker_button"
                                )
                            }
                            val leaveBtn: @Composable () -> Unit = {
                                CallDockButton(
                                    icon = Icons.Rounded.CallEnd,
                                    label = "Ayrıl",
                                    destructive = true,
                                    buttonSize = leaveSize,
                                    onClick = onLeave,
                                    testTag = "group_call_leave_button"
                                )
                            }

                            if (useTwoRowDock) {
                                CallControlDockColumn(modifier = Modifier.widthIn(max = 460.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        muteBtn()
                                        cameraBtn()
                                        flipBtn()
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hasScreenShare) {
                                            screenShareBtn()
                                        }
                                        speakerBtn()
                                        leaveBtn()
                                    }
                                }
                            } else {
                                CallControlDock(modifier = Modifier.widthIn(max = 460.dp)) {
                                    muteBtn()
                                    if (isVideo) {
                                        cameraBtn()
                                        flipBtn()
                                        if (hasScreenShare) {
                                            screenShareBtn()
                                        }
                                    }
                                    speakerBtn()
                                    leaveBtn()
                                }
                            }
                        }
                    }
                }
                }
            }

            if (state.isScreenSharing && onStopScreenShare != null && state.phase != GroupCallPhase.INCOMING_RINGING && state.phase != GroupCallPhase.ENDED) {
                ScreenShareDrawingOverlay(
                    state = annotationState,
                    onStopScreenShare = onStopScreenShare
                )
            }
        }
    }

    if (showAudioRouteSheet) {
        CallAudioRouteSheet(
            availableRoutes = state.availableRoutes,
            currentRoute = state.currentRoute,
            onSelectRoute = onSelectRoute,
            onDismiss = { showAudioRouteSheet = false }
        )
    }

    if (showScreenShareSheet) {
        ScreenSharePickerSheet(
            onShareEntireScreen = {
                ScreenShareServiceController.createCaptureIntent(context, preferAppChoice = false)?.let {
                    screenShareLauncher.launch(it)
                }
            },
            onShareSelectedApp = {
                ScreenShareServiceController.createCaptureIntent(context, preferAppChoice = true)?.let {
                    screenShareLauncher.launch(it)
                }
            },
            onDismiss = { showScreenShareSheet = false }
        )
    }

    if (showAddParticipantsSheet) {
        AddCallParticipantsSheet(
            candidates = addParticipantCandidates,
            existingUids = (call?.participantUids ?: emptyList()).toSet() + currentUid,
            title = if (isVideo) "Görüntülü Aramaya Kişi Ekle" else "Grup Aramasına Kişi Ekle",
            onConfirm = { selected ->
                showAddParticipantsSheet = false
                onAddParticipants(selected)
            },
            onDismiss = { showAddParticipantsSheet = false }
        )
    }
}

@Composable
private fun GroupParticipantTileCard(
    tile: GroupCallParticipantTile,
    isVideoCall: Boolean,
    isPip: Boolean,
    avatarSize: Dp,
    onAttachLocalRenderer: (SurfaceViewRenderer, Boolean) -> Unit,
    onDetachLocalRenderer: (SurfaceViewRenderer) -> Unit,
    onAttachRemoteRenderer: (String, SurfaceViewRenderer, Boolean) -> Unit,
    onDetachRemoteRenderer: (String, SurfaceViewRenderer) -> Unit,
    modifier: Modifier = Modifier
) {
    val cornerRadius = 20.dp
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFF162235),
        border = BorderStroke(
            width = if (isPip || tile.isConnected) 1.5.dp else 1.dp,
            color = when {
                isPip -> Color.White.copy(alpha = 0.34f)
                tile.isConnected -> Turquoise.copy(alpha = 0.62f)
                else -> Color.White.copy(alpha = 0.14f)
            }
        ),
        shadowElevation = if (isPip) 10.dp else 2.dp,
        modifier = modifier.clip(RoundedCornerShape(cornerRadius))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isVideoCall) {
                key(tile.uid, isPip) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { r ->
                                r.visibility = if (tile.hasVideo) View.VISIBLE else View.INVISIBLE
                                if (tile.isLocal) onAttachLocalRenderer(r, isPip)
                                else onAttachRemoteRenderer(tile.uid, r, isPip)
                            }
                        },
                        update = { r ->
                            r.visibility = if (tile.hasVideo) View.VISIBLE else View.INVISIBLE
                        },
                        onRelease = { r ->
                            if (tile.isLocal) onDetachLocalRenderer(r)
                            else onDetachRemoteRenderer(tile.uid, r)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (!tile.hasVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A2940), Color(0xFF0E1A2B))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        UserAvatar(
                            photoUrl = tile.photoUrl,
                            displayName = tile.displayName,
                            size = avatarSize
                        )
                        if (isVideoCall) {
                            Spacer(modifier = Modifier.height(if (isPip) 4.dp else 6.dp))
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = "Kamera kapalı",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(if (avatarSize <= 40.dp) 13.dp else 16.dp)
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .padding(
                        horizontal = if (isPip || avatarSize <= 40.dp) 8.dp else 11.dp,
                        vertical = if (isPip || avatarSize <= 40.dp) 6.dp else 8.dp
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (tile.isConnected) Turquoise else Color(0xFF94A3B8))
                    )
                    Text(
                        text = if (tile.isLocal) "Sen" else tile.displayName,
                        color = Color.White,
                        style = if (avatarSize <= 40.dp) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isPip && !tile.isConnected && !tile.isLocal) {
                        Text(
                            text = "Bağlanıyor",
                            color = Turquoise,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCallParticipantsSheet(
    candidates: List<PublicProfile>,
    existingUids: Set<String>,
    title: String,
    onConfirm: (List<PublicProfile>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selectedUids = remember { mutableStateListOf<String>() }

    val available = remember(candidates, existingUids, query) {
        val q = query.trim().lowercase()
        candidates
            .filter { it.uid.isNotBlank() && it.uid !in existingUids && !it.accountFrozen }
            .filter {
                q.isEmpty() ||
                    it.displayName.lowercase().contains(q) ||
                    it.username.lowercase().contains(q)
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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Kişi ara (@kullanıcı veya ad)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_call_participants_search")
            )
            if (available.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Eklenebilecek kullanıcı bulunamadı.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(available, key = { it.uid }) { user ->
                        val isSelected = user.uid in selectedUids
                        Surface(
                            onClick = {
                                if (isSelected) selectedUids.remove(user.uid)
                                else selectedUids.add(user.uid)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_call_candidate_${user.uid}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName.ifBlank { user.username },
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName.ifBlank { "@${user.username}" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${user.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val chosen = available.filter { it.uid in selectedUids }
                    onConfirm(chosen)
                },
                enabled = selectedUids.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_call_participants_confirm_button")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedUids.isEmpty()) "Kişi Seçin" else "Aramaya Ekle (${selectedUids.size})"
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
