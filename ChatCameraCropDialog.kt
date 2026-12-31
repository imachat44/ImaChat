package com.example.features.chat

import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.util.MediaUtils
import androidx.compose.ui.unit.max
import com.example.ui.components.ConfigureFullscreenDialogWindow
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.components.rememberDialogSafeInsets
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private enum class CameraCropAspect(val label: String, val ratio: Float?) {
    FREE("Serbest", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f)
}

private enum class DragTarget {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE
}

@Composable
fun ChatCameraCropDialog(
    photoUri: Uri,
    onSend: (dataUrl: String, caption: String) -> Unit,
    onRetake: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(photoUri) { mutableStateOf<Bitmap?>(null) }
    var workingBitmap by remember(photoUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(photoUri) { mutableStateOf(true) }
    var isSending by remember(photoUri) { mutableStateOf(false) }
    var caption by remember(photoUri) { mutableStateOf("") }
    var isCropMode by remember(photoUri) { mutableStateOf(false) }
    var selectedAspect by remember(photoUri) { mutableStateOf(CameraCropAspect.FREE) }

    var cropLeft by remember(photoUri) { mutableFloatStateOf(0.06f) }
    var cropTop by remember(photoUri) { mutableFloatStateOf(0.06f) }
    var cropRight by remember(photoUri) { mutableFloatStateOf(0.94f) }
    var cropBottom by remember(photoUri) { mutableFloatStateOf(0.94f) }

    LaunchedEffect(photoUri) {
        isLoading = true
        val decoded = withContext(Dispatchers.IO) {
            MediaUtils.decodeOrientedBitmap(context, photoUri, maxDimension = 1440)
        }
        sourceBitmap = decoded
        workingBitmap = decoded
        isLoading = false
    }

    fun applyAspectRatio(aspect: CameraCropAspect, bmp: Bitmap?) {
        selectedAspect = aspect
        val ratio = aspect.ratio
        if (ratio == null || bmp == null || bmp.height <= 0) {
            cropLeft = 0.06f
            cropTop = 0.06f
            cropRight = 0.94f
            cropBottom = 0.94f
            return
        }
        val imgRatio = bmp.width.toFloat() / bmp.height.toFloat()
        val normRatio = ratio / imgRatio
        var normW = 0.86f
        var normH = normW / normRatio
        if (normH > 0.86f) {
            normH = 0.86f
            normW = normH * normRatio
        }
        val halfW = (normW / 2f).coerceIn(0.12f, 0.48f)
        val halfH = (normH / 2f).coerceIn(0.12f, 0.48f)
        cropLeft = 0.5f - halfW
        cropRight = 0.5f + halfW
        cropTop = 0.5f - halfH
        cropBottom = 0.5f + halfH
    }

    fun rotateWorkingBitmap90() {
        val bmp = workingBitmap ?: return
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        workingBitmap = rotated
        sourceBitmap = rotated
        applyAspectRatio(selectedAspect, rotated)
    }

    fun cropBitmapWithCurrentRect(bmp: Bitmap): Bitmap {
        val x = (cropLeft * bmp.width).toInt().coerceIn(0, (bmp.width - 2).coerceAtLeast(0))
        val y = (cropTop * bmp.height).toInt().coerceIn(0, (bmp.height - 2).coerceAtLeast(0))
        val rightPx = (cropRight * bmp.width).toInt().coerceIn(x + 1, bmp.width)
        val bottomPx = (cropBottom * bmp.height).toInt().coerceIn(y + 1, bmp.height)
        val w = (rightPx - x).coerceAtLeast(1)
        val h = (bottomPx - y).coerceAtLeast(1)
        return Bitmap.createBitmap(bmp, x, y, w, h)
    }

    Dialog(
        onDismissRequest = { if (!isSending) onCancel() },
        properties = nonDismissingDialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullscreenDialogWindow(
            lightStatusBars = false,
            lightNavigationBars = false,
            adjustResize = true
        )
        DialogImeBackHandler(onDismiss = { if (!isSending) onCancel() })
        val safeInsets = rememberDialogSafeInsets()
        val effectiveBottomPadding = max(safeInsets.bottom, safeInsets.imeBottom)
        Surface(
            color = Color(0xFF0A0F1A),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = safeInsets.top,
                        bottom = effectiveBottomPadding,
                        start = safeInsets.left,
                        end = safeInsets.right
                    )
            ) {
                // Top action bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (!isSending) onCancel() },
                        modifier = Modifier.testTag("chat_camera_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "İptal",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = if (isCropMode) "Fotoğrafı Kırp" else "Fotoğraf Önizleme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (workingBitmap !== sourceBitmap && sourceBitmap != null) {
                            IconButton(
                                onClick = {
                                    workingBitmap = sourceBitmap
                                    applyAspectRatio(CameraCropAspect.FREE, sourceBitmap)
                                },
                                modifier = Modifier.testTag("chat_camera_reset_crop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Kırpmayı sıfırla",
                                    tint = Turquoise
                                )
                            }
                        }
                        IconButton(
                            onClick = { if (!isSending) rotateWorkingBitmap90() },
                            modifier = Modifier.testTag("chat_camera_rotate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RotateRight,
                                contentDescription = "Döndür",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                isCropMode = !isCropMode
                                if (isCropMode) {
                                    applyAspectRatio(selectedAspect, workingBitmap)
                                }
                            },
                            modifier = Modifier.testTag("chat_camera_crop_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Crop,
                                contentDescription = "Kırp",
                                tint = if (isCropMode) Turquoise else Color.White
                            )
                        }
                    }
                }

                // Preview & interactive crop frame
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val activeBmp = workingBitmap
                    when {
                        isLoading -> {
                            CircularProgressIndicator(color = Turquoise)
                        }
                        activeBmp == null -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Çekilen fotoğraf yüklenemedi.",
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(onClick = onRetake) {
                                    Text("Tekrar Çek", color = Color.White)
                                }
                            }
                        }
                        else -> {
                            val imgAspect = (activeBmp.width.toFloat() / activeBmp.height.coerceAtLeast(1).toFloat())
                                .coerceIn(0.35f, 2.5f)
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(imgAspect)
                                        .clip(RoundedCornerShape(16.dp))
                                ) {
                                    Image(
                                        bitmap = activeBmp.asImageBitmap(),
                                        contentDescription = "Çekilen fotoğraf",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isCropMode) {
                                        var dragTarget by remember { mutableStateOf(DragTarget.NONE) }
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .pointerInput(activeBmp, selectedAspect) {
                                                    detectDragGestures(
                                                        onDragStart = { startOffset ->
                                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                                            val nx = startOffset.x / w
                                                            val ny = startOffset.y / h
                                                            val hitThreshold = 0.09f
                                                            dragTarget = when {
                                                                abs(nx - cropLeft) < hitThreshold && abs(ny - cropTop) < hitThreshold ->
                                                                    DragTarget.TOP_LEFT
                                                                abs(nx - cropRight) < hitThreshold && abs(ny - cropTop) < hitThreshold ->
                                                                    DragTarget.TOP_RIGHT
                                                                abs(nx - cropLeft) < hitThreshold && abs(ny - cropBottom) < hitThreshold ->
                                                                    DragTarget.BOTTOM_LEFT
                                                                abs(nx - cropRight) < hitThreshold && abs(ny - cropBottom) < hitThreshold ->
                                                                    DragTarget.BOTTOM_RIGHT
                                                                nx in cropLeft..cropRight && ny in cropTop..cropBottom ->
                                                                    DragTarget.MOVE
                                                                else -> DragTarget.NONE
                                                            }
                                                        },
                                                        onDragEnd = { dragTarget = DragTarget.NONE },
                                                        onDragCancel = { dragTarget = DragTarget.NONE },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                                            val dx = dragAmount.x / w
                                                            val dy = dragAmount.y / h
                                                            val minSpan = 0.16f
                                                            when (dragTarget) {
                                                                DragTarget.MOVE -> {
                                                                    val spanX = cropRight - cropLeft
                                                                    val spanY = cropBottom - cropTop
                                                                    val nextLeft = (cropLeft + dx).coerceIn(0f, 1f - spanX)
                                                                    val nextTop = (cropTop + dy).coerceIn(0f, 1f - spanY)
                                                                    cropLeft = nextLeft
                                                                    cropRight = nextLeft + spanX
                                                                    cropTop = nextTop
                                                                    cropBottom = nextTop + spanY
                                                                }
                                                                DragTarget.TOP_LEFT -> {
                                                                    cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minSpan)
                                                                    cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minSpan)
                                                                }
                                                                DragTarget.TOP_RIGHT -> {
                                                                    cropRight = (cropRight + dx).coerceIn(cropLeft + minSpan, 1f)
                                                                    cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minSpan)
                                                                }
                                                                DragTarget.BOTTOM_LEFT -> {
                                                                    cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minSpan)
                                                                    cropBottom = (cropBottom + dy).coerceIn(cropTop + minSpan, 1f)
                                                                }
                                                                DragTarget.BOTTOM_RIGHT -> {
                                                                    cropRight = (cropRight + dx).coerceIn(cropLeft + minSpan, 1f)
                                                                    cropBottom = (cropBottom + dy).coerceIn(cropTop + minSpan, 1f)
                                                                }
                                                                DragTarget.NONE -> Unit
                                                            }
                                                        }
                                                    )
                                                }
                                        ) {
                                            val l = cropLeft * size.width
                                            val t = cropTop * size.height
                                            val r = cropRight * size.width
                                            val b = cropBottom * size.height
                                            val overlay = Color.Black.copy(alpha = 0.56f)

                                            // Dim outside crop area
                                            drawRect(overlay, Offset.Zero, Size(size.width, t))
                                            drawRect(overlay, Offset(0f, b), Size(size.width, (size.height - b).coerceAtLeast(0f)))
                                            drawRect(overlay, Offset(0f, t), Size(l, (b - t).coerceAtLeast(0f)))
                                            drawRect(overlay, Offset(r, t), Size((size.width - r).coerceAtLeast(0f), (b - t).coerceAtLeast(0f)))

                                            // Crop border & rule-of-thirds grid
                                            val cropW = (r - l).coerceAtLeast(1f)
                                            val cropH = (b - t).coerceAtLeast(1f)
                                            drawRect(
                                                color = Color.White,
                                                topLeft = Offset(l, t),
                                                size = Size(cropW, cropH),
                                                style = Stroke(width = 2.dp.toPx())
                                            )
                                            for (i in 1..2) {
                                                val gx = l + cropW * (i / 3f)
                                                val gy = t + cropH * (i / 3f)
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.35f),
                                                    start = Offset(gx, t),
                                                    end = Offset(gx, b),
                                                    strokeWidth = 1.dp.toPx()
                                                )
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.35f),
                                                    start = Offset(l, gy),
                                                    end = Offset(r, gy),
                                                    strokeWidth = 1.dp.toPx()
                                                )
                                            }
                                            // Corner handles
                                            val handleRadius = 8.dp.toPx()
                                            listOf(
                                                Offset(l, t),
                                                Offset(r, t),
                                                Offset(l, b),
                                                Offset(r, b)
                                            ).forEach { corner ->
                                                drawCircle(color = Turquoise, radius = handleRadius, center = corner)
                                                drawCircle(
                                                    color = Color.White,
                                                    radius = handleRadius,
                                                    center = corner,
                                                    style = Stroke(width = 2.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Aspect ratio selector & Apply Crop button when crop mode is active
                if (isCropMode && workingBitmap != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CameraCropAspect.entries.forEach { aspect ->
                                FilterChip(
                                    selected = selectedAspect == aspect,
                                    onClick = { applyAspectRatio(aspect, workingBitmap) },
                                    label = { Text(aspect.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Turquoise.copy(alpha = 0.22f),
                                        selectedLabelColor = Turquoise,
                                        labelColor = Color.White.copy(alpha = 0.85f)
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isCropMode = false },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Kırpmadan Çık",
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    val cur = workingBitmap ?: return@Button
                                    workingBitmap = cropBitmapWithCurrentRect(cur)
                                    isCropMode = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Turquoise),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("chat_camera_apply_crop_button")
                            ) {
                                Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Kırpmayı Uygula",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0A0F1A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Bottom caption + action bar
                Surface(
                    color = Color(0xFF121A2B),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            placeholder = { Text("Açıklama ekle...", color = Color.White.copy(alpha = 0.55f)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Turquoise,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (!isSending) onRetake() },
                                enabled = !isSending,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("chat_camera_retake_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tekrar Çek",
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    val cur = workingBitmap ?: return@Button
                                    isSending = true
                                    scope.launch {
                                        val finalBitmap = if (isCropMode) {
                                            cropBitmapWithCurrentRect(cur)
                                        } else {
                                            cur
                                        }
                                        val encoded = withContext(Dispatchers.IO) {
                                            MediaUtils.compressBitmapToDataUrl(finalBitmap)
                                        }
                                        if (finalBitmap !== cur && finalBitmap !== sourceBitmap) {
                                            runCatching { finalBitmap.recycle() }
                                        }
                                        isSending = false
                                        if (encoded != null) {
                                            onSend(encoded, caption.trim())
                                        } else {
                                            Toast.makeText(context, "Fotoğraf hazırlanamadı.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                enabled = workingBitmap != null && !isSending,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("chat_camera_send_button")
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Gönder", fontWeight = FontWeight.Bold)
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
