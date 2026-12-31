package com.example.features.calls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.model.AudioRouteOption
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class CallConnectionQuality(val label: String, val bars: Int) {
    UNKNOWN("Bağlanıyor", 0),
    EXCELLENT("Mükemmel", 3),
    GOOD("İyi", 3),
    FAIR("Orta", 2),
    POOR("Zayıf", 1),
    RECONNECTING("Yeniden bağlanıyor", 0)
}

internal fun callRouteIcon(route: AudioRouteOption): ImageVector = when (route) {
    AudioRouteOption.EARPIECE -> Icons.Rounded.Hearing
    AudioRouteOption.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
    AudioRouteOption.WIRED_HEADSET -> Icons.Rounded.Headset
    AudioRouteOption.BLUETOOTH -> Icons.Rounded.BluetoothAudio
}

internal fun callRouteSubtitle(route: AudioRouteOption): String = when (route) {
    AudioRouteOption.EARPIECE -> "Özel görüşme için telefon ahizesi"
    AudioRouteOption.SPEAKER -> "Cihazın dış hoparlörü"
    AudioRouteOption.WIRED_HEADSET -> "Bağlı kablolu kulaklık"
    AudioRouteOption.BLUETOOTH -> "Kablosuz Bluetooth ses cihazı"
}

internal fun connectionQualityColor(quality: CallConnectionQuality): Color = when (quality) {
    CallConnectionQuality.EXCELLENT, CallConnectionQuality.GOOD -> Turquoise
    CallConnectionQuality.FAIR -> PrimaryBlue
    CallConnectionQuality.POOR, CallConnectionQuality.RECONNECTING -> ErrorRed
    CallConnectionQuality.UNKNOWN -> Color.White.copy(alpha = 0.65f)
}

@Composable
fun CallStatusPill(
    isVideo: Boolean,
    isConnected: Boolean,
    title: String,
    quality: CallConnectionQuality = CallConnectionQuality.UNKNOWN,
    rttMs: Int? = null,
    modifier: Modifier = Modifier
) {
    val dotTransition = rememberInfiniteTransition(label = "status_dot")
    val dotAlpha by dotTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "status_dot_alpha"
    )
    val accent = if (isConnected) connectionQualityColor(quality) else Turquoise

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF0A1424).copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(if (quality == CallConnectionQuality.RECONNECTING) dotAlpha else 1f)
                        .clip(CircleShape)
                        .background(accent)
                )
            } else {
                Icon(
                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isConnected && quality != CallConnectionQuality.UNKNOWN) {
                ConnectionSignalBars(
                    quality = quality,
                    rttMs = rttMs
                )
            }
        }
    }
}

@Composable
fun ConnectionSignalBars(
    quality: CallConnectionQuality,
    rttMs: Int? = null,
    modifier: Modifier = Modifier
) {
    val activeColor = connectionQualityColor(quality)
    val inactiveColor = Color.White.copy(alpha = 0.25f)
    val description = if (rttMs != null && rttMs > 0) {
        "Bağlantı kalitesi: ${quality.label}, ${rttMs} milisaniye"
    } else {
        "Bağlantı kalitesi: ${quality.label}"
    }
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.semantics { contentDescription = description }
    ) {
        listOf(5.dp, 8.dp, 11.dp).forEachIndexed { idx, h ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (idx < quality.bars) activeColor else inactiveColor)
            )
        }
        if (rttMs != null && rttMs > 0) {
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "${rttMs}ms",
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CallLiveWaveIndicator(
    color: Color = Turquoise,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "call_wave")
    val b1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(560), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        modifier = modifier.height(16.dp)
    ) {
        listOf(b1, b2, b3).forEach { factor ->
            val h = if (active) (4f + 12f * factor).dp else 4.dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun CallControlDock(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color(0xFF0A1424).copy(alpha = 0.68f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun CallControlDockColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF0A1424).copy(alpha = 0.68f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}

/**
 * Dedicated incoming VOICE call action bar.
 * Adapts automatically across ultra-narrow phones, standard portrait phones,
 * short/landscape/split-screen windows, foldables, and tablets.
 */
@Composable
fun IncomingVoiceCallActionBar(
    acceptLabel: String,
    rejectLabel: String = "Reddet",
    isCompactHeight: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    acceptTestTag: String,
    rejectTestTag: String,
    modifier: Modifier = Modifier
) {
    IncomingCallAdaptiveBar(
        isVideo = false,
        acceptLabel = acceptLabel,
        acceptCompactLabel = acceptLabel,
        rejectLabel = rejectLabel,
        acceptIcon = androidx.compose.material.icons.Icons.Rounded.Call,
        rejectIcon = androidx.compose.material.icons.Icons.Rounded.CallEnd,
        acceptContainerColor = Color(0xFF10B981),
        cardColor = Color(0xFF0A1628).copy(alpha = 0.78f),
        borderColor = Color(0xFF34D399).copy(alpha = 0.24f),
        isCompactHeight = isCompactHeight,
        onAccept = onAccept,
        onReject = onReject,
        acceptTestTag = acceptTestTag,
        rejectTestTag = rejectTestTag,
        modifier = modifier
    )
}

/**
 * Dedicated incoming VIDEO call action bar.
 * Uses a distinct darker translucent video-call frame and adapts smoothly to
 * every screen width, height, orientation, and font scale.
 */
@Composable
fun IncomingVideoCallActionBar(
    acceptLabel: String,
    acceptCompactLabel: String = "Aç",
    rejectLabel: String = "Reddet",
    isCompactHeight: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    acceptTestTag: String,
    rejectTestTag: String,
    modifier: Modifier = Modifier
) {
    IncomingCallAdaptiveBar(
        isVideo = true,
        acceptLabel = acceptLabel,
        acceptCompactLabel = acceptCompactLabel,
        rejectLabel = rejectLabel,
        acceptIcon = Icons.Rounded.Videocam,
        rejectIcon = androidx.compose.material.icons.Icons.Rounded.CallEnd,
        acceptContainerColor = Color(0xFF0EA5E9),
        cardColor = Color.Black.copy(alpha = 0.68f),
        borderColor = Turquoise.copy(alpha = 0.34f),
        isCompactHeight = isCompactHeight,
        onAccept = onAccept,
        onReject = onReject,
        acceptTestTag = acceptTestTag,
        rejectTestTag = rejectTestTag,
        modifier = modifier
    )
}

@Composable
private fun IncomingCallAdaptiveBar(
    isVideo: Boolean,
    acceptLabel: String,
    acceptCompactLabel: String,
    rejectLabel: String,
    acceptIcon: ImageVector,
    rejectIcon: ImageVector,
    acceptContainerColor: Color,
    cardColor: Color,
    borderColor: Color,
    isCompactHeight: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    acceptTestTag: String,
    rejectTestTag: String,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "incoming_answer_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "incoming_answer_alpha"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availableWidth = maxWidth
        val useHorizontalPills = isCompactHeight || availableWidth < 260.dp
        val isUltraNarrow = availableWidth < 320.dp
        val isNarrow = availableWidth < 360.dp
        val isWide = availableWidth >= 600.dp

        val maxCardWidth = when {
            isWide -> 440.dp
            useHorizontalPills -> 460.dp
            else -> 380.dp
        }
        val effectiveAcceptLabel = when {
            isUltraNarrow || (isVideo && isNarrow) -> acceptCompactLabel
            else -> acceptLabel
        }

        Surface(
            shape = RoundedCornerShape(if (useHorizontalPills) 24.dp else 32.dp),
            color = cardColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxCardWidth)
        ) {
            if (useHorizontalPills) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isUltraNarrow) 8.dp else 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isUltraNarrow) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IncomingCallPillButton(
                        icon = rejectIcon,
                        label = rejectLabel,
                        containerColor = ErrorRed,
                        onClick = onReject,
                        testTag = rejectTestTag,
                        modifier = Modifier.weight(1f)
                    )
                    IncomingCallPillButton(
                        icon = acceptIcon,
                        label = effectiveAcceptLabel,
                        containerColor = acceptContainerColor,
                        onClick = onAccept,
                        testTag = acceptTestTag,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                val circleSize = when {
                    isUltraNarrow -> 50.dp
                    isNarrow -> 56.dp
                    isWide -> 68.dp
                    else -> 62.dp
                }
                val glowSize = circleSize + if (isNarrow) 8.dp else 12.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isUltraNarrow) 8.dp else 16.dp,
                            vertical = if (isNarrow) 12.dp else 14.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CallDockButton(
                            icon = rejectIcon,
                            label = rejectLabel,
                            destructive = true,
                            buttonSize = circleSize,
                            onClick = onReject,
                            testTag = rejectTestTag
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(glowSize)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(glowSize)
                                        .clip(CircleShape)
                                        .background(acceptContainerColor.copy(alpha = pulseAlpha))
                                )
                                IncomingCallCircleButton(
                                    icon = acceptIcon,
                                    contentDescription = acceptLabel,
                                    containerColor = acceptContainerColor,
                                    buttonSize = circleSize,
                                    onClick = onAccept,
                                    testTag = acceptTestTag
                                )
                            }
                            Text(
                                text = effectiveAcceptLabel,
                                color = Color.White.copy(alpha = 0.96f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingCallCircleButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    buttonSize: Dp,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "incoming_circle_scale"
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        interactionSource = interactionSource,
        shadowElevation = 4.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(buttonSize)
            .scale(scale)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(buttonSize * 0.44f)
            )
        }
    }
}

@Composable
private fun IncomingCallPillButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "incoming_pill_scale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        interactionSource = interactionSource,
        shadowElevation = 3.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .scale(scale)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CallDockButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    destructive: Boolean = false,
    confirmGreen: Boolean = false,
    buttonSize: Dp = 52.dp,
    showLabel: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_btn_scale"
    )
    val bgColor = when {
        destructive -> ErrorRed
        confirmGreen -> Color(0xFF10B981)
        active -> Color.White
        else -> Color.White.copy(alpha = 0.15f)
    }
    val fgColor = when {
        destructive || confirmGreen -> Color.White
        active -> Color(0xFF0F172A)
        else -> Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = bgColor,
            interactionSource = interactionSource,
            border = if (!destructive && !confirmGreen && !active) {
                BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            } else null,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(buttonSize)
                .scale(scale)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fgColor,
                    modifier = Modifier.size(buttonSize * 0.44f)
                )
            }
        }
        if (showLabel) {
            Text(
                text = label,
                color = Color.White.copy(alpha = if (destructive || confirmGreen) 0.95f else 0.82f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active || destructive || confirmGreen) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class PipCorner {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END
}

@Composable
fun DraggableCornerPip(
    pipWidth: Dp = 116.dp,
    pipHeight: Dp = 160.dp,
    margin: Dp = 12.dp,
    bottomExtraPadding: Dp = 12.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val scope = rememberCoroutineScope()

        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        val pipWpx = with(density) { pipWidth.toPx() }
        val pipHpx = with(density) { pipHeight.toPx() }
        val marginPx = with(density) { margin.toPx() }
        val bottomPadPx = with(density) { bottomExtraPadding.toPx() }

        val leftX = marginPx
        val rightX = (maxWpx - pipWpx - marginPx).coerceAtLeast(leftX)
        val topY = marginPx
        val bottomY = (maxHpx - pipHpx - bottomPadPx).coerceAtLeast(topY)

        fun cornerOffset(corner: PipCorner): Offset = when (corner) {
            PipCorner.TOP_START -> Offset(leftX, topY)
            PipCorner.TOP_END -> Offset(rightX, topY)
            PipCorner.BOTTOM_START -> Offset(leftX, bottomY)
            PipCorner.BOTTOM_END -> Offset(rightX, bottomY)
        }

        var dockedCorner by remember { mutableStateOf(PipCorner.BOTTOM_END) }
        val animatedOffset = remember { Animatable(cornerOffset(PipCorner.BOTTOM_END), Offset.VectorConverter) }

        LaunchedEffect(leftX, rightX, topY, bottomY, dockedCorner) {
            val target = cornerOffset(dockedCorner)
            if (!animatedOffset.isRunning) {
                animatedOffset.snapTo(target)
            } else {
                animatedOffset.animateTo(
                    target,
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        animatedOffset.value.x.roundToInt(),
                        animatedOffset.value.y.roundToInt()
                    )
                }
                .size(width = pipWidth, height = pipHeight)
                .pointerInput(leftX, rightX, topY, bottomY) {
                    detectDragGestures(
                        onDragEnd = {
                            val cur = animatedOffset.value
                            val centerX = cur.x + pipWpx / 2f
                            val centerY = cur.y + pipHpx / 2f
                            val isRight = centerX >= maxWpx / 2f
                            val isBottom = centerY >= maxHpx / 2f
                            val nextCorner = when {
                                !isRight && !isBottom -> PipCorner.TOP_START
                                isRight && !isBottom -> PipCorner.TOP_END
                                !isRight && isBottom -> PipCorner.BOTTOM_START
                                else -> PipCorner.BOTTOM_END
                            }
                            dockedCorner = nextCorner
                            scope.launch {
                                animatedOffset.animateTo(
                                    cornerOffset(nextCorner),
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                animatedOffset.animateTo(
                                    cornerOffset(dockedCorner),
                                    spring(stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nextX = (animatedOffset.value.x + dragAmount.x).coerceIn(leftX, rightX)
                            val nextY = (animatedOffset.value.y + dragAmount.y).coerceIn(topY, bottomY)
                            scope.launch {
                                animatedOffset.snapTo(Offset(nextX, nextY))
                            }
                        }
                    )
                },
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallAudioRouteSheet(
    availableRoutes: List<AudioRouteOption>,
    currentRoute: AudioRouteOption,
    onSelectRoute: (AudioRouteOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Ses Çıkışı",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Görüşme sesinin nereden çalınacağını seçin",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            availableRoutes.forEach { route ->
                val selected = route == currentRoute
                Surface(
                    onClick = {
                        onSelectRoute(route)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = if (selected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_route_${route.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = callRouteIcon(route),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = route.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = callRouteSubtitle(route),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Seçili",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
