package com.example.features.calls

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AppShortcut
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

data class ScreenShareStroke(
    val color: Color,
    val widthDp: Float,
    val points: List<Offset> // Normalized 0f..1f coordinates
)

private val ScreenShareInkPalette = listOf(
    Color(0xFFEF4444), // Red
    Color(0xFFFACC15), // Yellow
    Color(0xFF2DD4BF), // Turquoise
    Color(0xFF3B82F6), // Blue
    Color(0xFFFFFFFF)  // White
)

private val ScreenShareStrokeWidths = listOf(4f, 8f, 13f)

@Composable
fun rememberScreenShareAnnotationState(): ScreenShareAnnotationState {
    return remember { ScreenShareAnnotationState() }
}

class ScreenShareAnnotationState {
    var isDrawingEnabled by mutableStateOf(false)
    var selectedColor by mutableStateOf(ScreenShareInkPalette.first())
    var strokeWidthDp by mutableFloatStateOf(ScreenShareStrokeWidths[1])
    val strokes = mutableStateListOf<ScreenShareStroke>()
    var activeStrokePoints by mutableStateOf<List<Offset>>(emptyList())

    val hasAnnotations: Boolean
        get() = strokes.isNotEmpty() || activeStrokePoints.isNotEmpty()

    fun toggleDrawing() {
        isDrawingEnabled = !isDrawingEnabled
    }

    fun cycleStrokeWidth() {
        val idx = ScreenShareStrokeWidths.indexOfFirst { it == strokeWidthDp }.coerceAtLeast(0)
        strokeWidthDp = ScreenShareStrokeWidths[(idx + 1) % ScreenShareStrokeWidths.size]
    }

    fun undo() {
        if (strokes.isNotEmpty()) {
            strokes.removeAt(strokes.lastIndex)
        }
    }

    fun clear() {
        strokes.clear()
        activeStrokePoints = emptyList()
    }

    fun reset() {
        isDrawingEnabled = false
        clear()
    }
}

@Composable
fun ScreenShareActivePill(
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    isDrawingMode: Boolean = false,
    onToggleDrawing: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF064E3B).copy(alpha = 0.90f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDrawingMode) Color(0xFFFACC15).copy(alpha = 0.85f) else Turquoise.copy(alpha = 0.72f)
        ),
        shadowElevation = 8.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(max = 420.dp)
            .testTag("screen_share_active_pill")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isDrawingMode) Color(0xFFFACC15) else Turquoise)
            )
            Text(
                text = if (isDrawingMode) "Çizim açık" else "Paylaşılıyor",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .weight(1f, fill = false)
            )

            if (onToggleDrawing != null) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleDrawing)
                        .padding(horizontal = 2.dp)
                        .testTag("screen_share_draw_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDrawingMode) Turquoise else Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isDrawingMode) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.2f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brush,
                                contentDescription = if (isDrawingMode) "Çizim modunu kapat" else "Ekranda çiz",
                                tint = if (isDrawingMode) Color(0xFF042F2E) else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Çiz",
                                color = if (isDrawingMode) Color(0xFF042F2E) else Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 2.dp)
                    .testTag("screen_share_stop_button"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ErrorRed
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Ekran paylaşımını kapat",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Kapat",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenShareDrawingOverlay(
    state: ScreenShareAnnotationState,
    onStopScreenShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier = modifier.fillMaxSize()) {
        // Rendered strokes (always visible during share, touch-intercepting only in drawing mode)
        val drawModifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .then(
                if (state.isDrawingEnabled) {
                    Modifier
                        .background(Color.Black.copy(alpha = 0.08f))
                        .pointerInput(state.selectedColor, state.strokeWidthDp, canvasSize) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    if (canvasSize.width > 0 && canvasSize.height > 0) {
                                        val norm = Offset(
                                            (start.x / canvasSize.width).coerceIn(0f, 1f),
                                            (start.y / canvasSize.height).coerceIn(0f, 1f)
                                        )
                                        state.activeStrokePoints = listOf(norm)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (canvasSize.width > 0 && canvasSize.height > 0) {
                                        val norm = Offset(
                                            (change.position.x / canvasSize.width).coerceIn(0f, 1f),
                                            (change.position.y / canvasSize.height).coerceIn(0f, 1f)
                                        )
                                        state.activeStrokePoints = state.activeStrokePoints + norm
                                    }
                                },
                                onDragEnd = {
                                    if (state.activeStrokePoints.isNotEmpty()) {
                                        state.strokes.add(
                                            ScreenShareStroke(
                                                color = state.selectedColor,
                                                widthDp = state.strokeWidthDp,
                                                points = state.activeStrokePoints
                                            )
                                        )
                                        state.activeStrokePoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    state.activeStrokePoints = emptyList()
                                }
                            )
                        }
                } else {
                    Modifier
                }
            )

        Canvas(modifier = drawModifier.testTag("screen_share_drawing_canvas")) {
            fun drawNormalizedStroke(color: Color, widthDp: Float, pts: List<Offset>) {
                if (pts.isEmpty()) return
                val strokePx = widthDp.dp.toPx()
                if (pts.size == 1) {
                    drawCircle(
                        color = color,
                        radius = strokePx / 2f,
                        center = Offset(pts[0].x * size.width, pts[0].y * size.height)
                    )
                    return
                }
                val path = Path().apply {
                    moveTo(pts[0].x * size.width, pts[0].y * size.height)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val curr = pts[i]
                        val midX = (prev.x + curr.x) / 2f * size.width
                        val midY = (prev.y + curr.y) / 2f * size.height
                        quadraticTo(
                            prev.x * size.width,
                            prev.y * size.height,
                            midX,
                            midY
                        )
                    }
                    val last = pts.last()
                    lineTo(last.x * size.width, last.y * size.height)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            state.strokes.forEach { stroke ->
                drawNormalizedStroke(stroke.color, stroke.widthDp, stroke.points)
            }
            if (state.activeStrokePoints.isNotEmpty()) {
                drawNormalizedStroke(
                    state.selectedColor,
                    state.strokeWidthDp,
                    state.activeStrokePoints
                )
            }
        }

        // Top floating close + draw mode pill while drawing so stop is always 1 tap away
        AnimatedVisibility(
            visible = state.isDrawingEnabled,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp, start = 12.dp, end = 12.dp)
        ) {
            ScreenShareActivePill(
                isDrawingMode = true,
                onToggleDrawing = { state.isDrawingEnabled = false },
                onStop = {
                    state.reset()
                    onStopScreenShare()
                }
            )
        }

        // Bottom floating drawing toolbar when drawing mode is active
        AnimatedVisibility(
            visible = state.isDrawingEnabled,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0A1424).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .testTag("screen_share_drawing_toolbar")
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ScreenShareInkPalette.forEach { inkColor ->
                        val selected = state.selectedColor == inkColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { state.selectedColor = inkColor },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 28.dp else 22.dp)
                                    .clip(CircleShape)
                                    .background(inkColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Turquoise else Color.White.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    // Stroke thickness cycle button
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { state.cycleStrokeWidth() }
                            .testTag("screen_share_stroke_width_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val dotSize = when (state.strokeWidthDp) {
                            ScreenShareStrokeWidths[0] -> 7.dp
                            ScreenShareStrokeWidths[1] -> 12.dp
                            else -> 17.dp
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(state.selectedColor)
                            )
                        }
                    }

                    IconButton(
                        onClick = { state.undo() },
                        enabled = state.strokes.isNotEmpty(),
                        modifier = Modifier.testTag("screen_share_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Geri al",
                            tint = if (state.strokes.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.32f)
                        )
                    }

                    IconButton(
                        onClick = { state.clear() },
                        enabled = state.hasAnnotations,
                        modifier = Modifier.testTag("screen_share_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Çizimleri temizle",
                            tint = if (state.hasAnnotations) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.32f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { state.isDrawingEnabled = false }
                            .padding(horizontal = 4.dp)
                            .testTag("screen_share_draw_done_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PrimaryBlue
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Çizimi bitir",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Bitti",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenSharePickerSheet(
    onShareEntireScreen: () -> Unit,
    onShareSelectedApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val supportsAppPicker = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenShare,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Ekran Paylaşımı",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Karşı tarafa ne göstermek istediğinizi seçin",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ScreenShareOptionCard(
                icon = Icons.Rounded.AppShortcut,
                accentColors = listOf(PrimaryBlue, PurpleAccent),
                title = "Belirli Bir Uygulamayı Göster",
                subtitle = if (supportsAppPicker) {
                    "Sistem seçicisinden bir uygulama seçin; diğer bildirim ve ekranlarınız gizli kalır."
                } else {
                    "Paylaşım başladıktan sonra açtığınız uygulama karşı tarafa canlı olarak gösterilir."
                },
                onClick = {
                    onDismiss()
                    onShareSelectedApp()
                },
                testTag = "screen_share_option_app"
            )

            ScreenShareOptionCard(
                icon = Icons.Rounded.ScreenShare,
                accentColors = listOf(Turquoise, PrimaryBlue),
                title = "Tüm Cihaz Ekranını Paylaş",
                subtitle = "Bulunduğunuz ekranı ve geçtiğiniz tüm uygulamaları canlı olarak paylaşın.",
                onClick = {
                    onDismiss()
                    onShareEntireScreen()
                },
                testTag = "screen_share_option_entire"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = Turquoise,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Paylaşım sırasında ekrandaki Kapat ve Çiz tuşlarını kullanabilirsiniz. Paylaşım bitince kameranız otomatik geri açılır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenShareOptionCard(
    icon: ImageVector,
    accentColors: List<Color>,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(accentColors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
