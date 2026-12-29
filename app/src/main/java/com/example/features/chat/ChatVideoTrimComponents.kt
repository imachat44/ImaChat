package com.example.features.chat

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.util.DateFormatUtils
import com.example.ui.components.ConfigureFullscreenDialogWindow
import com.example.ui.components.DialogImeBackHandler
import com.example.ui.components.nonDismissingDialogProperties
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

object VideoTrimHelper {

    fun loadDurationMs(context: Context, uri: Uri): Long {
        val tempFile = if (isRemoteUri(uri)) downloadToTempFile(context, uri) else null
        val targetUri = tempFile?.let { Uri.fromFile(it) } ?: uri
        val retriever = MediaMetadataRetriever()
        return try {
            setRetrieverDataSource(retriever, context, targetUri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
            runCatching { tempFile?.delete() }
        }
    }

    fun extractTimelineFrames(
        context: Context,
        uri: Uri,
        frameCount: Int = 8
    ): List<Bitmap> {
        val tempFile = if (isRemoteUri(uri)) downloadToTempFile(context, uri) else null
        val targetUri = tempFile?.let { Uri.fromFile(it) } ?: uri
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        return try {
            setRetrieverDataSource(retriever, context, targetUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (durationMs <= 0L) return emptyList()
            val count = frameCount.coerceIn(4, 12)
            for (i in 0 until count) {
                val timeMs = if (count == 1) 0L else (durationMs * i) / (count - 1).coerceAtLeast(1)
                val timeUs = (timeMs * 1000L).coerceAtMost((durationMs * 1000L - 10_000L).coerceAtLeast(0L))
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: continue
                val scaled = scaleBitmapForStrip(raw, maxWidth = 140, maxHeight = 140)
                if (scaled !== raw) raw.recycle()
                frames.add(scaled)
            }
            frames
        } catch (_: Exception) {
            frames
        } finally {
            runCatching { retriever.release() }
            runCatching { tempFile?.delete() }
        }
    }

    fun trimVideo(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        muteAudio: Boolean,
        outputFile: File
    ): Result<File> {
        val safeStartMs = startMs.coerceAtLeast(0L)
        val safeEndMs = endMs.coerceAtLeast(safeStartMs + 300L)
        val downloadedSource = if (isRemoteUri(sourceUri)) downloadToTempFile(context, sourceUri) else null
        if (isRemoteUri(sourceUri) && downloadedSource == null) {
            return Result.failure(IllegalStateException("Video indirilemedi."))
        }
        val localUri = downloadedSource?.let { Uri.fromFile(it) } ?: sourceUri

        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        return try {
            // Read orientation hint so portrait videos stay rotated properly
            val orientationDegrees = try {
                setRetrieverDataSource(retriever, context, localUri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
            } catch (_: Exception) {
                0
            } finally {
                runCatching { retriever.release() }
            }

            setExtractorDataSource(extractor, context, localUri)

            val trackMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 2 * 1024 * 1024
            var videoTrackIndex = -1

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (orientationDegrees != 0) {
                runCatching { muxer.setOrientationHint(orientationDegrees) }
            }

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                val isVideo = mime.startsWith("video/")
                val isAudio = mime.startsWith("audio/") && !muteAudio
                if (isVideo || isAudio) {
                    val dstIndex = muxer.addTrack(format)
                    trackMap[i] = dstIndex
                    extractor.selectTrack(i)
                    if (isVideo && videoTrackIndex == -1) {
                        videoTrackIndex = i
                    }
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize) maxBufferSize = size
                    }
                }
            }

            if (trackMap.isEmpty()) {
                return Result.failure(IllegalStateException("Videoda geçerli görüntü veya ses izi bulunamadı."))
            }

            muxer.start()

            val startUs = safeStartMs * 1000L
            val endUs = safeEndMs * 1000L
            val buffer = ByteBuffer.allocate(maxBufferSize.coerceAtMost(8 * 1024 * 1024))
            val bufferInfo = MediaCodec.BufferInfo()

            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            var baseTimeUs = -1L
            val lastPtsByTrack = mutableMapOf<Int, Long>()
            var wroteAnyVideoFrame = false

            while (true) {
                buffer.clear()
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) {
                    // For video track stop once past end; if audio runs ahead continue only briefly
                    if (trackIndex == videoTrackIndex || videoTrackIndex == -1) {
                        break
                    } else {
                        extractor.advance()
                        continue
                    }
                }

                val dstIndex = trackMap[trackIndex]
                if (dstIndex == null) {
                    extractor.advance()
                    continue
                }

                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                // Establish base timestamp from the first accepted sample so trimmed clip starts at 0
                if (baseTimeUs < 0L) {
                    baseTimeUs = sampleTimeUs
                }
                val rawPts = (sampleTimeUs - baseTimeUs).coerceAtLeast(0L)
                val prevPts = lastPtsByTrack[dstIndex] ?: -1L
                val safePts = if (rawPts <= prevPts) prevPts + 1L else rawPts

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = safePts
                bufferInfo.flags = extractor.sampleFlags

                muxer.writeSampleData(dstIndex, buffer, bufferInfo)
                lastPtsByTrack[dstIndex] = safePts
                if (trackIndex == videoTrackIndex) {
                    wroteAnyVideoFrame = true
                }

                extractor.advance()
            }

            if (videoTrackIndex != -1 && !wroteAnyVideoFrame) {
                throw IllegalStateException("Seçilen aralıkta video karesi bulunamadı.")
            }

            muxer.stop()
            muxer.release()
            muxer = null

            if (!outputFile.exists() || outputFile.length() <= 0L) {
                return Result.failure(IllegalStateException("Kırpılmış video dosyası oluşturulamadı."))
            }
            Result.success(outputFile)
        } catch (e: Exception) {
            runCatching { outputFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
            runCatching { downloadedSource?.delete() }
        }
    }

    private fun isRemoteUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        return scheme == "http" || scheme == "https"
    }

    private fun downloadToTempFile(context: Context, uri: Uri): File? {
        var connection: HttpURLConnection? = null
        return try {
            val outFile = File(context.cacheDir, "trim_src_${System.currentTimeMillis()}.mp4")
            connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            connection.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun setRetrieverDataSource(
        retriever: MediaMetadataRetriever,
        context: Context,
        uri: Uri
    ) {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            retriever.setDataSource(uri.path)
        } else {
            retriever.setDataSource(context, uri)
        }
    }

    private fun setExtractorDataSource(
        extractor: MediaExtractor,
        context: Context,
        uri: Uri
    ) {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            extractor.setDataSource(uri.path!!)
        } else {
            extractor.setDataSource(context, uri, null)
        }
    }

    private fun scaleBitmapForStrip(src: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        val ratio = minOf(maxWidth.toFloat() / w.toFloat(), maxHeight.toFloat() / h.toFloat(), 1f)
        if (ratio >= 0.99f) return src
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}

@Composable
fun VideoTrimAndSendDialog(
    sourceUri: Uri,
    videoTitle: String,
    onDismiss: () -> Unit,
    onSendTrimmed: (Uri, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var durationMs by remember(sourceUri) { mutableLongStateOf(0L) }
    var startMs by remember(sourceUri) { mutableLongStateOf(0L) }
    var endMs by remember(sourceUri) { mutableLongStateOf(0L) }
    var positionMs by remember(sourceUri) { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var muteAudio by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var aspectRatio by remember { mutableFloatStateOf(9f / 16f) }
    var frames by remember(sourceUri) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var caption by remember { mutableStateOf("") }
    var isTrimming by remember { mutableStateOf(false) }
    var trimError by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(sourceUri) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(sourceUri) {
        val loadedDuration = withContext(Dispatchers.IO) {
            VideoTrimHelper.loadDurationMs(context, sourceUri)
        }
        if (loadedDuration > 0L && durationMs == 0L) {
            durationMs = loadedDuration
            endMs = loadedDuration
        }
        val extracted = withContext(Dispatchers.IO) {
            VideoTrimHelper.extractTimelineFrames(context, sourceUri, frameCount = 8)
        }
        frames = extracted
    }

    DisposableEffect(exoPlayer, sourceUri) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    if (dur > 0L) {
                        durationMs = dur
                        if (endMs <= 0L || endMs > dur) {
                            endMs = dur
                        }
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekTo(startMs)
                    exoPlayer.play()
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspectRatio = (videoSize.width.toFloat() / videoSize.height.toFloat()).coerceIn(0.45f, 2.2f)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = "Video önizlemesi yüklenemedi."
            }
        }
        exoPlayer.addListener(listener)
        exoPlayer.setMediaItem(MediaItem.fromUri(sourceUri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, muteAudio) {
        exoPlayer.volume = if (muteAudio) 0f else 1f
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Keep playback looped strictly inside [startMs, endMs]
    LaunchedEffect(exoPlayer, startMs, endMs, durationMs) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            positionMs = pos
            if (endMs > startMs && pos >= endMs && exoPlayer.isPlaying) {
                exoPlayer.seekTo(startMs)
            }
            delay(120L)
        }
    }

    val minClipMs = if (durationMs > 1_200L) 1_000L else (durationMs / 2L).coerceAtLeast(300L)
    val selectedDurationMs = (endMs - startMs).coerceAtLeast(0L)

    Dialog(
        onDismissRequest = { if (!isTrimming) onDismiss() },
        properties = nonDismissingDialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullscreenDialogWindow(
            lightStatusBars = false,
            lightNavigationBars = false
        )
        DialogImeBackHandler(onDismiss = { if (!isTrimming) onDismiss() })

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0D12))
                .safeDrawingPadding()
                .imePadding()
                .testTag("video_trim_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (!isTrimming) onDismiss() },
                        enabled = !isTrimming,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("video_trim_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Videoyu Kırp ve Gönder",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (videoTitle.isNotBlank()) {
                            Text(
                                text = videoTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { muteAudio = !muteAudio },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("video_trim_mute_button")
                    ) {
                        Icon(
                            imageVector = if (muteAudio) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (muteAudio) "Sesi koru" else "Sesi kapat",
                            tint = if (muteAudio) Color.White.copy(alpha = 0.6f) else Turquoise
                        )
                    }
                }

                // Video Preview Viewport
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clickable {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else {
                                if (exoPlayer.currentPosition >= endMs || exoPlayer.currentPosition < startMs) {
                                    exoPlayer.seekTo(startMs)
                                }
                                exoPlayer.play()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val safeAspect = aspectRatio.coerceIn(0.4f, 2.4f)
                    val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                    val videoMod = if (safeAspect >= containerAspect) {
                        Modifier.fillMaxWidth().aspectRatio(safeAspect)
                    } else {
                        Modifier.height(maxHeight).aspectRatio(safeAspect)
                    }

                    if (playbackError == null) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    exoPlayer.setVideoTextureView(this)
                                }
                            },
                            update = { tv -> exoPlayer.setVideoTextureView(tv) },
                            modifier = videoMod.clip(RoundedCornerShape(16.dp))
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = playbackError ?: "Önizleme açılamadı.",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (isBuffering && playbackError == null) {
                        CircularProgressIndicator(color = Turquoise)
                    } else if (!isPlaying && playbackError == null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Oynat",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                // Controls & Timeline Sheet
                Surface(
                    color = Color(0xFF131820),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Trim Timing Summary
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Başlangıç: ${formatTrimTime(startMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PrimaryBlue.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCut,
                                        contentDescription = null,
                                        tint = Turquoise,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Süre: ${formatTrimTime(selectedDurationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Text(
                                text = "Bitiş: ${formatTrimTime(endMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }

                        // Visual Frame Strip + RangeSlider
                        val safeDuration = durationMs.coerceAtLeast(1L)
                        val startFraction = (startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        val endFraction = (endMs.toFloat() / safeDuration.toFloat()).coerceIn(startFraction, 1f)
                        val playheadFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Thumbnail Strip Background
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1E2633))
                            ) {
                                if (frames.isNotEmpty()) {
                                    frames.forEach { bmp ->
                                        if (!bmp.isRecycled) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                            }

                            // Dimmed Unselected Regions & Playhead
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                if (startFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(startFraction)
                                            .fillMaxHeight()
                                            .align(Alignment.CenterStart)
                                            .background(Color.Black.copy(alpha = 0.62f))
                                    )
                                }
                                if (endFraction < 1f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(1f - endFraction)
                                            .fillMaxHeight()
                                            .align(Alignment.CenterEnd)
                                            .background(Color.Black.copy(alpha = 0.62f))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(start = (maxWidth - 2.dp).coerceAtLeast(0.dp) * playheadFraction)
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.92f))
                                )
                            }

                            RangeSlider(
                                value = startFraction..endFraction,
                                onValueChange = { range ->
                                    val minFrac = (minClipMs.toFloat() / safeDuration.toFloat()).coerceIn(0.01f, 0.95f)
                                    var nextStart = range.start.coerceIn(0f, 1f - minFrac)
                                    var nextEnd = range.endInclusive.coerceIn(nextStart + minFrac, 1f)
                                    if (nextEnd - nextStart < minFrac) {
                                        nextEnd = (nextStart + minFrac).coerceAtMost(1f)
                                        nextStart = (nextEnd - minFrac).coerceAtLeast(0f)
                                    }
                                    val newStartMs = (nextStart * safeDuration).toLong()
                                    val newEndMs = (nextEnd * safeDuration).toLong()
                                    val movedStart = newStartMs != startMs
                                    startMs = newStartMs
                                    endMs = newEndMs
                                    exoPlayer.seekTo(if (movedStart) newStartMs else newEndMs)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Turquoise,
                                    activeTrackColor = PrimaryBlue,
                                    inactiveTrackColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_trim_range_slider")
                            )
                        }

                        // Playback Controls Row: -5s / Play-Pause / +5s / Preview Speed / Mute label
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val target = (positionMs - 5_000L).coerceIn(startMs, endMs)
                                        positionMs = target
                                        exoPlayer.seekTo(target)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("video_trim_rewind_5_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Replay5,
                                        contentDescription = "5 saniye geri al",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else {
                                            if (exoPlayer.currentPosition >= endMs || exoPlayer.currentPosition < startMs) {
                                                exoPlayer.seekTo(startMs)
                                            }
                                            exoPlayer.play()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("video_trim_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val target = (positionMs + 5_000L).coerceIn(startMs, endMs)
                                        positionMs = target
                                        exoPlayer.seekTo(target)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("video_trim_forward_5_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forward5,
                                        contentDescription = "5 saniye ileri al",
                                        tint = Color.White
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { muteAudio = !muteAudio },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (muteAudio) Color.White.copy(alpha = 0.08f) else Turquoise.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (muteAudio) Color.White.copy(alpha = 0.2f) else Turquoise.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (muteAudio) "Sessiz" else "Sesli",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (muteAudio) Color.White.copy(alpha = 0.72f) else Turquoise,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Box {
                                    Surface(
                                        onClick = { showSpeedMenu = true },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("video_trim_speed_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Speed,
                                                contentDescription = "Önizleme hızı",
                                                tint = Turquoise,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = ChatMediaControlsHelper.formatSpeedLabel(playbackSpeed),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showSpeedMenu,
                                        onDismissRequest = { showSpeedMenu = false }
                                    ) {
                                        ChatMediaControlsHelper.VIDEO_SPEED_OPTIONS.forEach { speed ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = ChatMediaControlsHelper.formatSpeedLabel(speed),
                                                        fontWeight = if (speed == playbackSpeed) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (speed == playbackSpeed) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                onClick = {
                                                    playbackSpeed = speed
                                                    showSpeedMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        trimError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCA5A5)
                            )
                        }

                        // Caption + Trim & Send Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = caption,
                                onValueChange = { if (it.length <= 240) caption = it },
                                placeholder = {
                                    Text(
                                        text = "Açıklama ekle...",
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Turquoise,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                                    cursorColor = Turquoise
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("video_trim_caption_input")
                            )

                            Button(
                                onClick = {
                                    if (isTrimming || durationMs <= 0L) return@Button
                                    exoPlayer.pause()
                                    isTrimming = true
                                    trimError = null
                                    scope.launch {
                                        val outFile = File(
                                            context.cacheDir,
                                            "trimmed_video_${System.currentTimeMillis()}.mp4"
                                        )
                                        val result = withContext(Dispatchers.IO) {
                                            VideoTrimHelper.trimVideo(
                                                context = context,
                                                sourceUri = sourceUri,
                                                startMs = startMs,
                                                endMs = endMs,
                                                muteAudio = muteAudio,
                                                outputFile = outFile
                                            )
                                        }
                                        isTrimming = false
                                        result.onSuccess { file ->
                                            onSendTrimmed(Uri.fromFile(file), caption.trim())
                                        }.onFailure { err ->
                                            trimError = err.message ?: "Video kırpılamadı."
                                            Toast.makeText(
                                                context,
                                                "Video kırpılamadı: ${err.message ?: "Bilinmeyen hata"}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isTrimming && durationMs > 0L,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("video_trim_send_button")
                            ) {
                                if (isTrimming) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Kırp ve gönder",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Gönder",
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
}

private fun formatTrimTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val tenths = ((ms % 1000L) / 100L).coerceIn(0L, 9L)
    val base = DateFormatUtils.formatDuration(totalSec)
    return if (totalSec < 60L) "$base.$tenths" else base
}
