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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.delay
import org.webrtc.SurfaceViewRenderer

@Composable
fun ActiveCallMiniBanner(
    state: ActiveCallState,
    onExpand: () -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bannerColors = if (state.isVideo) {
        listOf(Color(0xFF0E7490), Color(0xFF4338CA))
    } else {
        listOf(Color(0xFF047857), Color(0xFF0D9488))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(bannerColors))
            .clickable(onClick = onExpand)
            .testTag("active_call_mini_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPaddingSafe()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CallLiveWaveIndicator(
                color = Color.White,
                active = state.phase == CallPhase.CONNECTED
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.peerDisplayName.ifBlank { "@${state.peerUsername}" },
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.phase == CallPhase.CONNECTED) {
                        val label = when {
                            state.isScreenSharing -> "Ekran paylaşılıyor"
                            state.isVideo -> "Görüntülü"
                            else -> "Sesli"
                        }
                        "$label • ${formatCallDuration(state.durationSec)} • Geri dönmek için dokun"
                    } else {
                        state.statusText
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onHangUp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_banner_hangup_button")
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
                        contentDescription = "Aramayı sonlandır",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.statusBarsPaddingSafe(): Modifier =
    this.windowInsetsPadding(WindowInsets.statusBars)

@Composable
fun VoiceCallOverlay(
    state: ActiveCallState,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onHangUp: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeakerQuick: () -> Unit,
    onSelectRoute: (AudioRouteOption) -> Unit,
    onMinimize: () -> Unit,
    onToggleCamera: () -> Unit = {},
    onSwitchCamera: () -> Unit = {},
    onStartScreenShare: ((Intent) -> Unit)? = null,
    onStopScreenShare: (() -> Unit)? = null,
    onAttachLocalRenderer: (SurfaceViewRenderer, Boolean) -> Unit = { _, _ -> },
    onAttachRemoteRenderer: (SurfaceViewRenderer, Boolean) -> Unit = { _, _ -> },
    onDetachLocalRenderer: (SurfaceViewRenderer) -> Unit = {},
    onDetachRemoteRenderer: (SurfaceViewRenderer) -> Unit = {},
    addParticipantCandidates: List<PublicProfile> = emptyList(),
    onAddParticipants: ((List<PublicProfile>) -> Unit)? = null,
    pendingInviteStatus: String? = null,
    onCancelPendingInvite: (() -> Unit)? = null
) {
    if (state.phase == CallPhase.IDLE || state.isMinimized) return

    val context = LocalContext.current
    var showAudioRouteSheet by remember { mutableStateOf(false) }
    var showAddParticipantsSheet by remember { mutableStateOf(false) }
    var showScreenShareSheet by remember { mutableStateOf(false) }
    val annotationState = rememberScreenShareAnnotationState()
    var isLocalMain by remember(state.call?.id) { mutableStateOf(false) }
    var showPipControls by remember { mutableStateOf(false) }
    var pipInteractionTick by remember { mutableIntStateOf(0) }
    var chromeVisible by remember(state.call?.id) { mutableStateOf(true) }
    var chromeInteractionTick by remember { mutableIntStateOf(0) }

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

    val isVideo = state.isVideo
    val isConnected = state.phase == CallPhase.CONNECTED
    val canShowLocal = isVideo && state.isCameraOn && state.phase != CallPhase.INCOMING_RINGING && state.phase != CallPhase.ENDED
    val canShowRemote = isVideo && (state.phase == CallPhase.CONNECTED || state.phase == CallPhase.CONNECTING) && state.hasRemoteVideo
    val showRemoteInMain = !isLocalMain && canShowRemote
    val showLocalInMain = isLocalMain && canShowLocal
    val showMainVideoFeed = showRemoteInMain || showLocalInMain
    val showPip = isVideo && state.phase != CallPhase.INCOMING_RINGING && state.phase != CallPhase.ENDED

    LaunchedEffect(showPipControls, pipInteractionTick) {
        if (showPipControls) {
            delay(3800L)
            showPipControls = false
        }
    }

    LaunchedEffect(showMainVideoFeed, isConnected, chromeVisible, chromeInteractionTick, showAudioRouteSheet, showAddParticipantsSheet) {
        if (showMainVideoFeed && isConnected && chromeVisible && !showAudioRouteSheet && !showAddParticipantsSheet) {
            delay(4800L)
            chromeVisible = false
        } else if (!showMainVideoFeed) {
            chromeVisible = true
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.54f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )
    val outerPulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_pulse_scale"
    )
    val outerPulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_pulse_alpha"
    )

    val isPulsing = state.phase == CallPhase.INCOMING_RINGING ||
        state.phase == CallPhase.OUTGOING_RINGING ||
        state.phase == CallPhase.CONNECTING ||
        state.phase == CallPhase.CONNECTED

    val subtitleText = when (state.phase) {
        CallPhase.CONNECTED -> {
            if (state.connectionQuality == CallConnectionQuality.RECONNECTING) {
                "Yeniden bağlanıyor..."
            } else {
                formatCallDuration(state.durationSec)
            }
        }
        CallPhase.ENDED -> state.endReason ?: "Arama sonlandırıldı"
        else -> state.statusText
    }

    val topPillTitle = when {
        state.phase == CallPhase.CONNECTED && state.connectionQuality == CallConnectionQuality.RECONNECTING -> "Yeniden bağlanıyor..."
        state.phase == CallPhase.CONNECTED -> "${formatCallDuration(state.durationSec)} • ${if (isVideo) "HD Görüntülü" else "HD Sesli"}"
        isVideo -> "Görüntülü Arama"
        else -> "Sesli Arama"
    }

    Dialog(
        onDismissRequest = {
            if (state.phase == CallPhase.CONNECTED || state.phase == CallPhase.CONNECTING || state.phase == CallPhase.OUTGOING_RINGING) {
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
                CallPhase.INCOMING_RINGING -> onReject()
                CallPhase.ENDED -> {}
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
                .clickable(
                    enabled = showMainVideoFeed && isConnected,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    chromeVisible = !chromeVisible
                    chromeInteractionTick++
                }
        ) {
            if (isVideo) {
                val mainSlotKey = if (isLocalMain) "main_local" else "main_remote"
                key(mainSlotKey) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { renderer ->
                                renderer.visibility = if (showMainVideoFeed) View.VISIBLE else View.INVISIBLE
                                if (isLocalMain) onAttachLocalRenderer(renderer, false)
                                else onAttachRemoteRenderer(renderer, false)
                            }
                        },
                        update = { renderer ->
                            renderer.visibility = if (showMainVideoFeed) View.VISIBLE else View.INVISIBLE
                        },
                        onRelease = { renderer ->
                            if (isLocalMain) onDetachLocalRenderer(renderer)
                            else onDetachRemoteRenderer(renderer)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!showMainVideoFeed) {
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
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = if (chromeVisible) 0.44f else 0.14f),
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.Black.copy(alpha = if (chromeVisible) 0.62f else 0.18f)
                                    )
                                )
                            )
                    )
                }
            } else {
                // Soft ambient radial glow for voice calls
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    (if (isConnected) Turquoise else PrimaryBlue).copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                radius = 780f
                            )
                        )
                )
            }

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
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                // Top Bar (auto-hides smoothly on active video calls)
                AnimatedVisibility(
                    visible = chromeVisible || !showMainVideoFeed,
                    enter = fadeIn(tween(200)) + slideInVertically { -it / 2 },
                    exit = fadeOut(tween(200)) + slideOutVertically { -it / 2 }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (state.phase != CallPhase.INCOMING_RINGING && state.phase != CallPhase.ENDED) {
                            Surface(
                                onClick = onMinimize,
                                shape = CircleShape,
                                color = Color(0xFF0A1424).copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("call_minimize_button")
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

                        CallStatusPill(
                            isVideo = isVideo,
                            isConnected = isConnected,
                            title = topPillTitle,
                            quality = state.connectionQuality,
                            rttMs = state.rttMs,
                            modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp)
                        )

                        if (onAddParticipants != null &&
                            state.phase != CallPhase.INCOMING_RINGING &&
                            state.phase != CallPhase.ENDED
                        ) {
                            Surface(
                                onClick = { showAddParticipantsSheet = true },
                                shape = CircleShape,
                                color = Color(0xFF0A1424).copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("call_add_participant_button")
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
                }

                // Center Stage (Avatar + Identity for Voice/Waiting OR Floating Draggable PiP for Video)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isShortStage = maxHeight < 420.dp
                    val isNarrowStage = maxWidth < 350.dp
                    val ringOuterSize = if (isShortStage) 156.dp else 220.dp
                    val ringPulseSize = if (isShortStage) 96.dp else 134.dp
                    val avatarFrameSize = if (isShortStage) 108.dp else 146.dp
                    val avatarSize = if (isShortStage) 96.dp else 132.dp
                    val pipW = if (isNarrowStage || isShortStage) 92.dp else 118.dp
                    val pipH = if (isNarrowStage || isShortStage) 126.dp else 162.dp
                    if (!pendingInviteStatus.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0A1424).copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (state.isScreenSharing && onStopScreenShare != null && !annotationState.isDrawingEnabled) 60.dp else 8.dp)
                                .testTag("pending_invite_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF60A5FA), CircleShape)
                                )
                                Text(
                                    text = pendingInviteStatus,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 200.dp)
                                )
                                if (onCancelPendingInvite != null) {
                                    IconButton(
                                        onClick = onCancelPendingInvite,
                                        modifier = Modifier.testTag("cancel_pending_invite_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Daveti iptal et",
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (state.isScreenSharing && onStopScreenShare != null && !annotationState.isDrawingEnabled) {
                        ScreenShareActivePill(
                            onStop = {
                                annotationState.reset()
                                onStopScreenShare()
                            },
                            isDrawingMode = false,
                            onToggleDrawing = { annotationState.toggleDrawing() },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        )
                    }
                    if (showMainVideoFeed) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = chromeVisible,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(bottom = 14.dp, start = 4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF0A1424).copy(alpha = 0.58f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isLocalMain) "Sen" else state.peerDisplayName.ifBlank { "@${state.peerUsername}" },
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (state.isMuted && isLocalMain) {
                                        Icon(
                                            imageVector = Icons.Rounded.MicOff,
                                            contentDescription = "Mikrofon kapalı",
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isShortStage) 10.dp else 16.dp),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(ringOuterSize)
                            ) {
                                if (isPulsing) {
                                    Box(
                                        modifier = Modifier
                                            .size(ringPulseSize)
                                            .scale(outerPulseScale)
                                            .alpha(outerPulseAlpha)
                                            .clip(CircleShape)
                                            .background(if (isConnected) Turquoise else PrimaryBlue)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(ringPulseSize)
                                            .scale(pulseScale)
                                            .alpha(pulseAlpha)
                                            .clip(CircleShape)
                                            .background(if (isConnected) Turquoise else PrimaryBlue)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(
                                        width = 2.dp,
                                        color = if (isConnected) Turquoise.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier.size(avatarFrameSize)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        UserAvatar(
                                            photoUrl = state.peerPhotoUrl,
                                            displayName = state.peerDisplayName.ifBlank { state.peerUsername },
                                            size = avatarSize
                                        )
                                    }
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = state.peerDisplayName.ifBlank { "@${state.peerUsername}" },
                                        color = Color.White,
                                        fontSize = if (isShortStage) 22.sp else 27.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VerifiedAccountBadge(
                                        username = state.peerUsername.takeIf { it.isNotBlank() },
                                        iconSize = if (isShortStage) 19.dp else 22.dp,
                                        forceDarkSurface = true
                                    )
                                }
                                if (state.peerUsername.isNotBlank()) {
                                    Text(
                                        text = "@${state.peerUsername}",
                                        color = Color.White.copy(alpha = 0.68f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isConnected) {
                                            CallLiveWaveIndicator(color = Turquoise, active = !state.isMuted)
                                        }
                                        Text(
                                            text = subtitleText,
                                            color = when (state.phase) {
                                                CallPhase.CONNECTED -> if (state.connectionQuality == CallConnectionQuality.RECONNECTING) Color(0xFFFCA5A5) else Turquoise
                                                CallPhase.ENDED -> Color(0xFFFCA5A5)
                                                else -> Color.White.copy(alpha = 0.92f)
                                            },
                                            style = if (isConnected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showPip) {
                        val pipShowsLocal = !isLocalMain
                        val pipVideoVisible = if (pipShowsLocal) state.isCameraOn else canShowRemote
                        DraggableCornerPip(
                            pipWidth = pipW,
                            pipHeight = pipH,
                            margin = 6.dp,
                            bottomExtraPadding = 12.dp
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF0F172A),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.34f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        showPipControls = !showPipControls
                                        pipInteractionTick++
                                    }
                                    .testTag("local_video_pip")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val pipSlotKey = if (pipShowsLocal) "pip_local" else "pip_remote"
                                    key(pipSlotKey) {
                                        AndroidView(
                                            factory = { ctx ->
                                                SurfaceViewRenderer(ctx).also { renderer ->
                                                    renderer.visibility = if (pipVideoVisible) View.VISIBLE else View.INVISIBLE
                                                    if (pipShowsLocal) onAttachLocalRenderer(renderer, true)
                                                    else onAttachRemoteRenderer(renderer, true)
                                                }
                                            },
                                            update = { renderer ->
                                                renderer.visibility = if (pipVideoVisible) View.VISIBLE else View.INVISIBLE
                                            },
                                            onRelease = { renderer ->
                                                if (pipShowsLocal) onDetachLocalRenderer(renderer)
                                                else onDetachRemoteRenderer(renderer)
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    if (!pipVideoVisible) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0xFF1E293B)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (pipShowsLocal) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VideocamOff,
                                                    contentDescription = "Kamera kapalı",
                                                    tint = Color.White.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            } else {
                                                UserAvatar(
                                                    photoUrl = state.peerPhotoUrl,
                                                    displayName = state.peerDisplayName.ifBlank { state.peerUsername },
                                                    size = 50.dp
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                                )
                                            )
                                            .padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (pipShowsLocal) "Sen" else state.peerDisplayName.ifBlank { "@${state.peerUsername}" },
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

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
                                                        .testTag("pip_flip_camera_button")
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
                                                        .testTag("pip_swap_view_button")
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
                }

                // Bottom Control Dock
                when (state.phase) {
                    CallPhase.INCOMING_RINGING -> {
                        val bottomPad = if (isCompactCallHeight) 4.dp else 14.dp
                        if (isVideo) {
                            IncomingVideoCallActionBar(
                                acceptLabel = "Görüntülü Yanıtla",
                                acceptCompactLabel = "Yanıtla",
                                rejectLabel = "Reddet",
                                isCompactHeight = isCompactCallHeight,
                                onAccept = onAccept,
                                onReject = onReject,
                                acceptTestTag = "incoming_call_accept_button",
                                rejectTestTag = "incoming_call_reject_button",
                                modifier = Modifier.padding(bottom = bottomPad)
                            )
                        } else {
                            IncomingVoiceCallActionBar(
                                acceptLabel = "Yanıtla",
                                rejectLabel = "Reddet",
                                isCompactHeight = isCompactCallHeight,
                                onAccept = onAccept,
                                onReject = onReject,
                                acceptTestTag = "incoming_call_accept_button",
                                rejectTestTag = "incoming_call_reject_button",
                                modifier = Modifier.padding(bottom = bottomPad)
                            )
                        }
                    }

                    CallPhase.ENDED -> {
                        Spacer(modifier = Modifier.height(82.dp))
                    }

                    else -> {
                        AnimatedVisibility(
                            visible = chromeVisible || !showMainVideoFeed,
                            enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
                            exit = fadeOut(tween(200)) + slideOutVertically { it / 2 }
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val hasScreenShare = isVideo && onStartScreenShare != null && onStopScreenShare != null
                                val useTwoRowDock = isVideo && maxWidth < 396.dp
                                val compact = maxWidth < 360.dp
                                val btnSize = if (compact) 48.dp else 52.dp
                                val hangupSize = if (compact) 52.dp else 56.dp

                                val muteBtn: @Composable () -> Unit = {
                                    CallDockButton(
                                        icon = if (state.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        label = if (state.isMuted) "Kapalı" else "Mikrofon",
                                        active = state.isMuted,
                                        buttonSize = btnSize,
                                        onClick = {
                                            chromeInteractionTick++
                                            onToggleMute()
                                        },
                                        testTag = "call_mute_toggle_button"
                                    )
                                }
                                val cameraBtn: @Composable () -> Unit = {
                                    CallDockButton(
                                        icon = if (state.isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                        label = if (state.isCameraOn) "Kamera" else "Kapalı",
                                        active = !state.isCameraOn,
                                        buttonSize = btnSize,
                                        onClick = {
                                            chromeInteractionTick++
                                            onToggleCamera()
                                        },
                                        testTag = "call_camera_toggle_button"
                                    )
                                }
                                val flipBtn: @Composable () -> Unit = {
                                    CallDockButton(
                                        icon = Icons.Rounded.Cameraswitch,
                                        label = "Çevir",
                                        buttonSize = btnSize,
                                        onClick = {
                                            chromeInteractionTick++
                                            onSwitchCamera()
                                        },
                                        testTag = "call_camera_switch_button"
                                    )
                                }
                                val screenShareBtn: @Composable () -> Unit = {
                                    CallDockButton(
                                        icon = if (state.isScreenSharing) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                                        label = if (state.isScreenSharing) "Durdur" else "Ekran",
                                        active = state.isScreenSharing,
                                        buttonSize = btnSize,
                                        onClick = {
                                            chromeInteractionTick++
                                            if (state.isScreenSharing) {
                                                onStopScreenShare?.invoke()
                                            } else {
                                                showScreenShareSheet = true
                                            }
                                        },
                                        testTag = "call_screen_share_button"
                                    )
                                }
                                val speakerBtn: @Composable () -> Unit = {
                                    CallDockButton(
                                        icon = callRouteIcon(state.currentRoute),
                                        label = state.currentRoute.label,
                                        active = state.currentRoute == AudioRouteOption.SPEAKER ||
                                            state.currentRoute == AudioRouteOption.BLUETOOTH,
                                        buttonSize = btnSize,
                                        onClick = {
                                            chromeInteractionTick++
                                            if (state.availableRoutes.size > 2) showAudioRouteSheet = true
                                            else onToggleSpeakerQuick()
                                        },
                                        testTag = "call_speaker_toggle_button"
                                    )
                                }
                                val hangupBtn: @Composable () -> Unit = {
                                    CallDockButton(
                                        icon = Icons.Rounded.CallEnd,
                                        label = "Kapat",
                                        destructive = true,
                                        buttonSize = hangupSize,
                                        onClick = onHangUp,
                                        testTag = "call_hangup_button"
                                    )
                                }

                                if (useTwoRowDock) {
                                    CallControlDockColumn(
                                        modifier = Modifier.widthIn(max = 460.dp)
                                    ) {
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
                                            hangupBtn()
                                        }
                                    }
                                } else {
                                    CallControlDock(
                                        modifier = Modifier.widthIn(max = 460.dp)
                                    ) {
                                        muteBtn()
                                        if (isVideo) {
                                            cameraBtn()
                                            flipBtn()
                                            if (hasScreenShare) {
                                                screenShareBtn()
                                            }
                                        }
                                        speakerBtn()
                                        hangupBtn()
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }

            if (state.isScreenSharing && onStopScreenShare != null) {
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

    if (showAddParticipantsSheet && onAddParticipants != null) {
        AddCallParticipantsSheet(
            candidates = addParticipantCandidates,
            existingUids = setOfNotNull(state.peerUid.takeIf { it.isNotBlank() }),
            title = if (isVideo) "Görüntülü Aramaya Kişi Ekle" else "Aramaya Kişi Ekle",
            onConfirm = { selected ->
                showAddParticipantsSheet = false
                onAddParticipants(selected)
            },
            onDismiss = { showAddParticipantsSheet = false }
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
}
