package com.example.features.profile

import android.util.Size as AndroidSize
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.PrimaryBlue
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun QrCodeScannerDialog(
    onCodeScanned: (String) -> Unit,
    onEnterCodeManually: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val hasDeliveredResult = remember { AtomicBoolean(false) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            analysisExecutor.shutdown()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (cameraError == null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            setOnTouchListener { view, event ->
                                if (event.action == MotionEvent.ACTION_UP) {
                                    val camera = cameraRef
                                    if (camera != null) {
                                        val point = meteringPointFactory.createPoint(event.x, event.y)
                                        val action = FocusMeteringAction.Builder(point)
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()
                                        runCatching { camera.cameraControl.startFocusAndMetering(action) }
                                    }
                                    view.performClick()
                                }
                                true
                            }
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            try {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                val resolutionSelector = ResolutionSelector.Builder()
                                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            AndroidSize(1280, 960),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                        )
                                    )
                                    .build()
                                val imageAnalysis = ImageAnalysis.Builder()
                                    .setResolutionSelector(resolutionSelector)
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { analysis ->
                                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                            decodeQrFrame(
                                                imageProxy = imageProxy,
                                                reader = reader,
                                                hasDeliveredResult = hasDeliveredResult
                                            ) { decoded ->
                                                mainExecutor.execute { onCodeScanned(decoded) }
                                            }
                                        }
                                    }

                                provider.unbindAll()
                                val camera = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalysis
                                )
                                cameraRef = camera
                            } catch (e: Exception) {
                                cameraError = "Kamera açılamadı. Kodu elle girebilirsiniz."
                            }
                        }, mainExecutor)
                        previewView
                    }
                )
            }

            // Cutout overlay with clean blue corner brackets
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.62f))
                val frameSize = (minOf(size.width, size.height) * 0.66f).coerceIn(220f, 760f)
                val left = (size.width - frameSize) / 2f
                val top = (size.height - frameSize) / 2f - 40f

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(frameSize, frameSize),
                    cornerRadius = CornerRadius(32f, 32f),
                    blendMode = BlendMode.Clear
                )

                val stroke = 8f
                val cornerLen = frameSize * 0.14f
                val bracketColor = PrimaryBlue
                // Top-left
                drawLine(bracketColor, Offset(left, top + cornerLen), Offset(left, top + 20f), stroke, StrokeCap.Round)
                drawLine(bracketColor, Offset(left + 20f, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
                // Top-right
                drawLine(bracketColor, Offset(left + frameSize - cornerLen, top), Offset(left + frameSize - 20f, top), stroke, StrokeCap.Round)
                drawLine(bracketColor, Offset(left + frameSize, top + 20f), Offset(left + frameSize, top + cornerLen), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(bracketColor, Offset(left, top + frameSize - cornerLen), Offset(left, top + frameSize - 20f), stroke, StrokeCap.Round)
                drawLine(bracketColor, Offset(left + 20f, top + frameSize), Offset(left + cornerLen, top + frameSize), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(bracketColor, Offset(left + frameSize - cornerLen, top + frameSize), Offset(left + frameSize - 20f, top + frameSize), stroke, StrokeCap.Round)
                drawLine(bracketColor, Offset(left + frameSize, top + frameSize - cornerLen), Offset(left + frameSize, top + frameSize - 20f), stroke, StrokeCap.Round)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.25f),
                    topLeft = Offset(left, top),
                    size = Size(frameSize, frameSize),
                    cornerRadius = CornerRadius(32f, 32f),
                    style = Stroke(width = 2f)
                )
            }

            // Top controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("qr_scanner_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = Color.White
                        )
                    }
                }

                Text(
                    text = "QR Kodu Tara",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            runCatching { cameraRef?.cameraControl?.enableTorch(next) }
                        },
                        modifier = Modifier.testTag("qr_scanner_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Flaş",
                            tint = Color.White
                        )
                    }
                }
            }

            // Bottom instructions & manual fallback
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = cameraError ?: "İmaChat Web ekranında gösterilen QR kodu çerçevenin içine hizalayın.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onEnterCodeManually,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("qr_scanner_manual_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Bağlantı kodunu elle gir",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun tryDecodeSource(
    reader: MultiFormatReader,
    source: LuminanceSource
): String? {
    val hybrid = runCatching {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))?.text
    }.getOrNull()
    reader.reset()
    if (!hybrid.isNullOrBlank()) return hybrid.trim()

    val global = runCatching {
        reader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(source)))?.text
    }.getOrNull()
    reader.reset()
    if (!global.isNullOrBlank()) return global.trim()

    return null
}

private fun decodeQrFrame(
    imageProxy: ImageProxy,
    reader: MultiFormatReader,
    hasDeliveredResult: AtomicBoolean,
    onDecoded: (String) -> Unit
) {
    try {
        if (hasDeliveredResult.get()) return
        val yPlane = imageProxy.planes.firstOrNull() ?: return
        val buffer = yPlane.buffer
        buffer.rewind()
        val data = ByteArray(buffer.remaining())
        buffer.get(data)

        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride

        // Extract tight grayscale Y plane matching width x height
        val gray = if (pixelStride == 1 && rowStride == width && data.size >= width * height) {
            data
        } else {
            ByteArray(width * height).also { out ->
                for (row in 0 until height) {
                    val srcOffset = row * rowStride
                    val dstOffset = row * width
                    if (pixelStride == 1) {
                        val copyLen = minOf(width, data.size - srcOffset)
                        if (copyLen > 0) {
                            System.arraycopy(data, srcOffset, out, dstOffset, copyLen)
                        }
                    } else {
                        for (col in 0 until width) {
                            val idx = srcOffset + col * pixelStride
                            if (idx < data.size) {
                                out[dstOffset + col] = data[idx]
                            }
                        }
                    }
                }
            }
        }

        val source = PlanarYUVLuminanceSource(
            gray,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        val text = tryDecodeSource(reader, source)
            ?: tryDecodeSource(reader, source.invert())
            ?: return
        if (text.isNotEmpty() && hasDeliveredResult.compareAndSet(false, true)) {
            onDecoded(text)
        }
    } catch (_: Exception) {
        // No QR code found in this frame
    } finally {
        reader.reset()
        imageProxy.close()
    }
}
