package com.example.features.chat

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.ViewGroup
import androidx.core.net.toUri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.max
import com.example.ui.components.ConfigureFullscreenDialogWindow
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.components.rememberDialogSafeInsets
import com.example.ui.theme.PrimaryBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private enum class CameraCaptureMode {
    PHOTO,
    VIDEO
}

private enum class CameraFlashState(val label: String) {
    OFF("Kapalı"),
    AUTO("Oto"),
    ON("Açık")
}

@Composable
fun ChatInAppCameraDialog(
    onPhotoCaptured: (Uri) -> Unit,
    onVideoCaptured: (Uri) -> Unit,
    onSendGalleryItems: (List<LocalGalleryItem>, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var captureMode by remember { mutableStateOf(CameraCaptureMode.PHOTO) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashState by remember { mutableStateOf(CameraFlashState.OFF) }
    var flipRotationTarget by remember { mutableFloatStateOf(0f) }
    val flipRotation by animateFloatAsState(
        targetValue = flipRotationTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "camera_flip_rotation"
    )

    var isCapturingPhoto by remember { mutableStateOf(false) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecordingVideo by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var cameraUnavailableMessage by remember { mutableStateOf<String?>(null) }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureUseCase by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var isSingleUseCaseFallback by remember { mutableStateOf(false) }
    var focusIndicatorOffset by remember { mutableStateOf<Offset?>(null) }

    // Gallery state
    var galleryItems by remember { mutableStateOf<List<LocalGalleryItem>>(emptyList()) }
    val selectedGalleryIds = remember { mutableStateListOf<String>() }
    var galleryFilter by remember { mutableStateOf(CameraGalleryFilter.ALL) }
    var galleryCaption by remember { mutableStateOf("") }
    var isGalleryExpanded by remember { mutableStateOf(false) }
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }
    var isSendingSelection by remember { mutableStateOf(false) }

    // Load accessible media (in-app captures + previously picked + owned MediaStore items)
    fun refreshGalleryItems() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                CameraRecentMediaStore.loadAccessibleMedia(context)
            }
            galleryItems = loaded
        }
    }

    LaunchedEffect(Unit) {
        refreshGalleryItems()
    }

    // Recording timer
    LaunchedEffect(isRecordingVideo) {
        if (isRecordingVideo) {
            recordingSeconds = 0L
            while (isRecordingVideo) {
                delay(1000L)
                recordingSeconds += 1L
            }
        } else {
            recordingSeconds = 0L
        }
    }

    // Focus ring fade timer
    LaunchedEffect(focusIndicatorOffset) {
        if (focusIndicatorOffset != null) {
            delay(900L)
            focusIndicatorOffset = null
        }
    }

    // Optional audio permission for video recording
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // No-op: if denied, recording gracefully proceeds without audio.
    }

    // Zero-permission Android Photo Picker for browsing full device gallery
    val deviceGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        CameraRecentMediaStore.saveFromUri(context, uri)
                    }
                }
                if (imported.isNotEmpty()) {
                    val existing = galleryItems
                    val merged = (imported + existing).distinctBy { it.id }
                    galleryItems = merged
                    imported.forEach { item ->
                        if (item.id !in selectedGalleryIds) {
                            selectedGalleryIds.add(item.id)
                        }
                    }
                    isGalleryExpanded = true
                } else {
                    Toast.makeText(context, "Medya eklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val openDevicePicker: () -> Unit = {
        deviceGalleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }

    // Cleanup active recording on dismiss
    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            activeRecording = null
        }
    }

    // Bind CameraX whenever lensFacing, previewViewRef, or (in fallback mode) captureMode changes
    LaunchedEffect(previewViewRef, lensFacing, if (isSingleUseCaseFallback) captureMode else null) {
        val pv = previewViewRef ?: return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = pv.surfaceProvider
                }

                // v2.4.0: yatay çekimde doğru orientation (EXIF / targetRotation)
                val displayRotation = pv.display?.rotation
                    ?: context.getSystemService(android.content.Context.WINDOW_SERVICE)
                        ?.let { (it as android.view.WindowManager).defaultDisplay.rotation }
                    ?: android.view.Surface.ROTATION_0
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(displayRotation)
                    .setFlashMode(
                        when (flashState) {
                            CameraFlashState.OFF -> ImageCapture.FLASH_MODE_OFF
                            CameraFlashState.AUTO -> ImageCapture.FLASH_MODE_AUTO
                            CameraFlashState.ON -> ImageCapture.FLASH_MODE_ON
                        }
                    )
                    .build()

                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(
                            Quality.HD,
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                        )
                    )
                    .build()
                val videoCapture = VideoCapture.withOutput(recorder)

                val preferredSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                val alternateSelector = CameraSelector.Builder()
                    .requireLensFacing(
                        if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT
                        else CameraSelector.LENS_FACING_BACK
                    )
                    .build()
                val selector = when {
                    runCatching { cameraProvider.hasCamera(preferredSelector) }.getOrDefault(true) -> preferredSelector
                    runCatching { cameraProvider.hasCamera(alternateSelector) }.getOrDefault(false) -> alternateSelector
                    else -> CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                val camera = if (!isSingleUseCaseFallback) {
                    runCatching {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            imageCapture,
                            videoCapture
                        )
                    }.getOrElse {
                        // LEGACY/LIMITED devices cannot bind Preview + ImageCapture + VideoCapture simultaneously.
                        isSingleUseCaseFallback = true
                        cameraProvider.unbindAll()
                        if (captureMode == CameraCaptureMode.PHOTO) {
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        } else {
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                        }
                    }
                } else {
                    if (captureMode == CameraCaptureMode.PHOTO) {
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    } else {
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                    }
                }
                activeCamera = camera
                imageCaptureUseCase = if (!isSingleUseCaseFallback || captureMode == CameraCaptureMode.PHOTO) imageCapture else null
                videoCaptureUseCase = if (!isSingleUseCaseFallback || captureMode == CameraCaptureMode.VIDEO) videoCapture else null
                cameraUnavailableMessage = null
            }.onFailure {
                cameraUnavailableMessage = "Kamera bu cihazda başlatılamadı.\nGaleriden fotoğraf veya video seçebilirsiniz."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Apply flash / torch changes reactively
    LaunchedEffect(flashState, captureMode, activeCamera, imageCaptureUseCase) {
        imageCaptureUseCase?.flashMode = when (flashState) {
            CameraFlashState.OFF -> ImageCapture.FLASH_MODE_OFF
            CameraFlashState.AUTO -> ImageCapture.FLASH_MODE_AUTO
            CameraFlashState.ON -> ImageCapture.FLASH_MODE_ON
        }
        val cam = activeCamera
        if (cam != null && cam.cameraInfo.hasFlashUnit()) {
            val enableTorch = captureMode == CameraCaptureMode.VIDEO && flashState == CameraFlashState.ON
            runCatching { cam.cameraControl.enableTorch(enableTorch) }
        }
    }

    val cycleFlash: () -> Unit = {
        flashState = when (flashState) {
            CameraFlashState.OFF -> CameraFlashState.AUTO
            CameraFlashState.AUTO -> CameraFlashState.ON
            CameraFlashState.ON -> CameraFlashState.OFF
        }
    }

    val flipCamera: () -> Unit = {
        if (!isRecordingVideo) {
            flipRotationTarget += 180f
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
        }
    }

    val takePhoto: () -> Unit = {
        val capture = imageCaptureUseCase
        if (capture == null || isCapturingPhoto) {
            if (capture == null) {
                Toast.makeText(context, "Kamera henüz hazır değil.", Toast.LENGTH_SHORT).show()
            }
        } else {
            isCapturingPhoto = true
            val photoFile = File(context.cacheDir, "chat_camera_${System.currentTimeMillis()}.jpg")
            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        isCapturingPhoto = false
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                CameraRecentMediaStore.saveFromFile(context, photoFile, isVideo = false)
                            }
                            onPhotoCaptured(photoFile.toUri())
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        isCapturingPhoto = false
                        Toast.makeText(context, "Fotoğraf çekilemedi.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    val toggleVideoRecording: () -> Unit = {
        val currentRec = activeRecording
        if (currentRec != null) {
            currentRec.stop()
            activeRecording = null
            isRecordingVideo = false
        } else {
            val vc = videoCaptureUseCase
            if (vc == null) {
                Toast.makeText(context, "Video kamerası henüz hazır değil.", Toast.LENGTH_SHORT).show()
            } else {
                val videoFile = File(context.cacheDir, "chat_video_${System.currentTimeMillis()}.mp4")
                val outputOptions = FileOutputOptions.Builder(videoFile).build()
                val hasAudio = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                var pending = vc.output.prepareRecording(context, outputOptions)
                if (hasAudio) {
                    pending = pending.withAudioEnabled()
                }
                isRecordingVideo = true
                activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Finalize -> {
                            isRecordingVideo = false
                            activeRecording = null
                            if (!event.hasError() && videoFile.exists() && videoFile.length() > 0L) {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        CameraRecentMediaStore.saveFromFile(context, videoFile, isVideo = true)
                                    }
                                    onVideoCaptured(videoFile.toUri())
                                }
                            } else {
                                Toast.makeText(context, "Video kaydedilemedi.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    val toggleGallerySelect: (LocalGalleryItem) -> Unit = { item ->
        if (item.id in selectedGalleryIds) {
            selectedGalleryIds.remove(item.id)
        } else {
            selectedGalleryIds.add(item.id)
        }
    }

    val sendSelectedGallery: () -> Unit = {
        if (!isSendingSelection && selectedGalleryIds.isNotEmpty()) {
            val picked = selectedGalleryIds.mapNotNull { id ->
                galleryItems.firstOrNull { it.id == id }
            }
            if (picked.isNotEmpty()) {
                isSendingSelection = true
                onSendGalleryItems(picked, galleryCaption.trim())
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (isGalleryExpanded) {
                isGalleryExpanded = false
            } else {
                onDismiss()
            }
        },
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
        DialogImeBackHandler {
            if (isGalleryExpanded) {
                isGalleryExpanded = false
            } else {
                onDismiss()
            }
        }

        val safeInsets = rememberDialogSafeInsets()
        val topInsetDp = safeInsets.top
        val bottomInsetDp = safeInsets.bottom
        val startInsetDp = safeInsets.left
        val endInsetDp = safeInsets.right

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val maxHeightDp = maxHeight
            val maxWidthDp = maxWidth
            val usableHeightDp = (maxHeightDp - topInsetDp - bottomInsetDp).coerceAtLeast(240.dp)
            val usableWidthDp = (maxWidthDp - startInsetDp - endInsetDp).coerceAtLeast(240.dp)
            val isLargeFont = density.fontScale > 1.2f
            val isUltraCompactHeight = usableHeightDp < 540.dp || (isLargeFont && usableHeightDp < 620.dp)
            val isCompactHeight = usableHeightDp < 700.dp
            val isNarrowWidth = usableWidthDp < 360.dp || isLargeFont

            val shutterOuterSize = when {
                isUltraCompactHeight -> 56.dp
                isCompactHeight -> 66.dp
                else -> 74.dp
            }
            val shutterInnerSize = when {
                isUltraCompactHeight -> 46.dp
                isCompactHeight -> 54.dp
                else -> 60.dp
            }
            val sideButtonSize = if (isCompactHeight || isNarrowWidth) 48.dp else 50.dp
            val sideRowHorizontalPadding = when {
                isNarrowWidth -> 16.dp
                isUltraCompactHeight -> 24.dp
                else -> 32.dp
            }
            val verticalGap = when {
                isUltraCompactHeight -> 4.dp
                isCompactHeight -> 6.dp
                else -> 10.dp
            }
            val bottomRowPadding = when {
                isUltraCompactHeight -> 6.dp
                isCompactHeight -> 10.dp
                else -> 14.dp
            }

            val maxDrawerHeight = (maxHeightDp - topInsetDp - 12.dp).coerceAtLeast(180.dp)
            val expandedHeightDp = (maxHeightDp * 0.88f).coerceAtMost(maxDrawerHeight)
            val panelHeight by animateDpAsState(
                targetValue = if (isGalleryExpanded) expandedHeightDp else 0.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "gallery_drawer_height"
            )

            // Live CameraX preview layer
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }.also { previewViewRef = it }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(activeCamera) {
                        detectTransformGestures { _, _, zoom, _ ->
                            val cam = activeCamera ?: return@detectTransformGestures
                            val state = cam.cameraInfo.zoomState.value ?: return@detectTransformGestures
                            val nextZoom = (state.zoomRatio * zoom).coerceIn(state.minZoomRatio, state.maxZoomRatio)
                            cam.cameraControl.setZoomRatio(nextZoom)
                        }
                    }
                    .pointerInput(activeCamera, previewViewRef) {
                        detectTapGestures { offset ->
                            val cam = activeCamera ?: return@detectTapGestures
                            val pv = previewViewRef ?: return@detectTapGestures
                            focusIndicatorOffset = offset
                            runCatching {
                                val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                cam.cameraControl.startFocusAndMetering(action)
                            }
                        }
                    }
            )

            // Tap-to-focus ring
            focusIndicatorOffset?.let { pt ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pt.x - with(density) { 28.dp.toPx() }).roundToInt(),
                                (pt.y - with(density) { 28.dp.toPx() }).roundToInt()
                            )
                        }
                        .size(56.dp)
                        .border(2.dp, Color(0xFFFFD54F), CircleShape)
                )
            }

            // Graceful fallback when camera hardware is unavailable
            cameraUnavailableMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1117))
                        .padding(
                            top = topInsetDp + 56.dp,
                            bottom = bottomInsetDp + (if (isUltraCompactHeight) 132.dp else 230.dp),
                            start = 24.dp,
                            end = 24.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(if (isUltraCompactHeight) 36.dp else 48.dp)
                        )
                        Spacer(modifier = Modifier.height(if (isUltraCompactHeight) 6.dp else 12.dp))
                        Text(
                            text = msg,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Top translucent gradient scrim + top actions (Close, Timer, Flash)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                        )
                    )
                    .padding(
                        top = topInsetDp + if (isUltraCompactHeight) 4.dp else 8.dp,
                        bottom = if (isUltraCompactHeight) 4.dp else 8.dp,
                        start = startInsetDp + 8.dp,
                        end = endInsetDp + 8.dp
                    )
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("in_app_camera_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = isRecordingVideo,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFE53935)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formatCameraDuration(recordingSeconds),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = cycleFlash,
                            modifier = Modifier.testTag("in_app_camera_flash_top_button")
                        ) {
                            Icon(
                                imageVector = when (flashState) {
                                    CameraFlashState.OFF -> Icons.Rounded.FlashOff
                                    CameraFlashState.AUTO -> Icons.Rounded.FlashAuto
                                    CameraFlashState.ON -> Icons.Rounded.FlashOn
                                },
                                contentDescription = "Flaş: ${flashState.label}",
                                tint = if (flashState == CameraFlashState.ON) Color(0xFFFFD54F) else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            // Bottom stack: Gallery thumbnail strip ABOVE mode switcher & shutter/flash/flip controls
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.68f),
                                Color.Black.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .padding(
                        bottom = bottomInsetDp,
                        start = startInsetDp,
                        end = endInsetDp
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                // Quick floating send button if items were selected directly from collapsed thumbnail strip
                AnimatedVisibility(
                    visible = selectedGalleryIds.isNotEmpty() && !isGalleryExpanded,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(end = 14.dp, bottom = 4.dp)
                ) {
                    Button(
                        onClick = sendSelectedGallery,
                        enabled = !isSendingSelection,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("camera_strip_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Seçilenleri gönder",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Gönder (${selectedGalleryIds.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact gallery thumbnail strip (drag upward to expand); hidden only in ultra-short viewports where a Galeri tab takes its place
                if (!isRecordingVideo && !isUltraCompactHeight) {
                    CameraCollapsedGalleryStrip(
                        items = galleryItems,
                        selectedIds = selectedGalleryIds,
                        onToggleSelect = toggleGallerySelect,
                        onOpenDevicePicker = openDevicePicker,
                        onExpand = { isGalleryExpanded = true },
                        onDragDelta = { delta ->
                            dragAccumulatedPx += delta
                            if (dragAccumulatedPx < -75f) {
                                dragAccumulatedPx = 0f
                                isGalleryExpanded = true
                            }
                        },
                        onDragStopped = { dragAccumulatedPx = 0f },
                        compact = isCompactHeight
                    )
                }

                Spacer(modifier = Modifier.height(verticalGap))

                // Mode selector: Fotoğraf | Video (+ Galeri shortcut in ultra-compact/landscape viewports)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isUltraCompactHeight && !isRecordingVideo) {
                        CameraModeTab(
                            label = "GALERİ",
                            selected = false,
                            enabled = true,
                            compact = true,
                            onClick = { isGalleryExpanded = true },
                            modifier = Modifier.testTag("camera_compact_gallery_tab")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    CameraModeTab(
                        label = "FOTOĞRAF",
                        selected = captureMode == CameraCaptureMode.PHOTO,
                        enabled = !isRecordingVideo,
                        compact = isNarrowWidth || isCompactHeight,
                        onClick = { captureMode = CameraCaptureMode.PHOTO },
                        modifier = Modifier.testTag("camera_mode_photo_tab")
                    )
                    Spacer(modifier = Modifier.width(if (isNarrowWidth || isUltraCompactHeight) 6.dp else 12.dp))
                    CameraModeTab(
                        label = "VİDEO",
                        selected = captureMode == CameraCaptureMode.VIDEO,
                        enabled = !isRecordingVideo,
                        compact = isNarrowWidth || isCompactHeight,
                        onClick = {
                            captureMode = CameraCaptureMode.VIDEO
                            val hasAudio = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasAudio) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("camera_mode_video_tab")
                    )
                }

                Spacer(modifier = Modifier.height(verticalGap))

                // Main bottom controls row: Flash | Shutter / Record | Flip camera
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sideRowHorizontalPadding)
                        .padding(bottom = bottomRowPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flash toggle button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = cycleFlash,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(sideButtonSize)
                                .testTag("in_app_camera_flash_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (flashState) {
                                        CameraFlashState.OFF -> Icons.Rounded.FlashOff
                                        CameraFlashState.AUTO -> Icons.Rounded.FlashAuto
                                        CameraFlashState.ON -> Icons.Rounded.FlashOn
                                    },
                                    contentDescription = "Flaş",
                                    tint = if (flashState == CameraFlashState.ON) Color(0xFFFFD54F) else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        if (!isUltraCompactHeight) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = flashState.label,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Shutter / Video Record button
                    Box(
                        modifier = Modifier
                            .size(shutterOuterSize)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                            .clickable(
                                enabled = !isCapturingPhoto,
                                onClick = {
                                    if (captureMode == CameraCaptureMode.PHOTO) {
                                        takePhoto()
                                    } else {
                                        toggleVideoRecording()
                                    }
                                }
                            )
                            .testTag("in_app_camera_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCapturingPhoto) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        } else if (captureMode == CameraCaptureMode.PHOTO) {
                            Box(
                                modifier = Modifier
                                    .size(shutterInnerSize)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        } else if (isRecordingVideo) {
                            Box(
                                modifier = Modifier
                                    .size(if (isUltraCompactHeight) 22.dp else 28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFFE53935))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(shutterInnerSize)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE53935)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video çek",
                                    tint = Color.White,
                                    modifier = Modifier.size(if (isUltraCompactHeight) 22.dp else 26.dp)
                                )
                            }
                        }
                    }

                    // Switch camera button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = flipCamera,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(sideButtonSize)
                                .testTag("in_app_camera_flip_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Kamerayı döndür",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .rotate(flipRotation)
                                )
                            }
                        }
                        if (!isUltraCompactHeight) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Döndür",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            }

            // Dim backdrop behind expanded gallery drawer
            if (isGalleryExpanded || panelHeight > 0.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f * (panelHeight / expandedHeightDp).coerceIn(0f, 1f)))
                        .clickable { isGalleryExpanded = false }
                )
            }

            // Expandable full gallery drawer
            if (panelHeight > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(panelHeight)
                        .imePadding()
                ) {
                    CameraExpandedGalleryPanel(
                        items = galleryItems,
                        selectedIds = selectedGalleryIds,
                        filter = galleryFilter,
                        caption = galleryCaption,
                        isSending = isSendingSelection,
                        onFilterChange = { galleryFilter = it },
                        onCaptionChange = { galleryCaption = it },
                        onToggleSelect = toggleGallerySelect,
                        onClearSelection = { selectedGalleryIds.clear() },
                        onOpenDevicePicker = openDevicePicker,
                        onCollapse = { isGalleryExpanded = false },
                        onSendSelected = sendSelectedGallery,
                        onDragDelta = { delta ->
                            dragAccumulatedPx += delta
                            if (dragAccumulatedPx > 120f) {
                                dragAccumulatedPx = 0f
                                isGalleryExpanded = false
                            }
                        },
                        onDragStopped = { dragAccumulatedPx = 0f }
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraModeTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 6.dp else 8.dp
            )
        ) {
            Text(
                text = label,
                color = if (selected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.72f),
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
