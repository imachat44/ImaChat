package com.example.features.profile

import android.graphics.Bitmap
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.util.MediaUtils
import com.example.core.util.PostVideoUtils
import com.example.ui.theme.PrimaryBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PostVideoThumbnail(
    videoUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true
) {
    val context = LocalContext.current
    var thumbBitmap by remember(videoUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(videoUrl) {
        thumbBitmap = withContext(Dispatchers.IO) {
            MediaUtils.loadVideoFrameBitmap(context, videoUrl)
        }
    }

    Box(
        modifier = modifier.background(Color(0xFF101824)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumbBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(32.dp)
            )
        }
        if (showBadge) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PostVideoPlayer(
    videoUrl: String,
    postId: String,
    autoPlayEnabled: Boolean,
    isVisibleInViewport: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var posterBitmap by remember(videoUrl) { mutableStateOf<Bitmap?>(null) }
    var aspectRatio by remember(videoUrl) { mutableFloatStateOf(16f / 9f) }
    var isPrepared by remember(videoUrl) { mutableStateOf(false) }
    var isBuffering by remember(videoUrl) { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(videoUrl) { mutableStateOf(false) }
    var hasError by remember(videoUrl) { mutableStateOf(false) }
    var isPlaying by remember(videoUrl) { mutableStateOf(false) }
    var isMuted by remember(videoUrl) { mutableStateOf(true) }
    var userPaused by remember(videoUrl) { mutableStateOf(false) }
    var userStartedPlayback by remember(videoUrl) { mutableStateOf(false) }
    var durationMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var positionMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var isScrubbing by remember(videoUrl) { mutableStateOf(false) }
    var scrubFraction by remember(videoUrl) { mutableFloatStateOf(0f) }

    val playableUri = remember(videoUrl) {
        MediaUtils.resolvePlayableVideoUri(context, videoUrl)
    }

    LaunchedEffect(videoUrl) {
        withContext(Dispatchers.IO) {
            val bmp = MediaUtils.loadVideoFrameBitmap(context, videoUrl)
            if (bmp != null && !bmp.isRecycled) {
                posterBitmap = bmp
                if (aspectRatio == 16f / 9f) {
                    aspectRatio = PostVideoUtils.clampVideoAspectRatio(bmp.width, bmp.height)
                }
            }
        }
    }

    val shouldBePlaying = (autoPlayEnabled && isVisibleInViewport && !userPaused && isResumed) ||
        (userStartedPlayback && !userPaused && isVisibleInViewport && isResumed)

    val exoPlayer = remember(videoUrl, playableUri) {
        if (playableUri == null) return@remember null
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            setMediaItem(MediaItem.fromUri(playableUri))
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) {
            hasError = true
            return@DisposableEffect onDispose {}
        }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    isPrepared = true
                    hasError = false
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspectRatio = PostVideoUtils.clampVideoAspectRatio(
                        videoSize.width,
                        videoSize.height
                    )
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onPlayerError(error: PlaybackException) {
                hasError = true
                isBuffering = false
                isPlaying = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.release() }
        }
    }

    LaunchedEffect(exoPlayer, shouldBePlaying) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.playWhenReady = shouldBePlaying
        if (!shouldBePlaying && player.isPlaying) {
            player.pause()
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, isPlaying, isScrubbing) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (isPlaying && !isScrubbing) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration
            if (dur > 0L) durationMs = dur
            delay(200L)
        }
        if (!isScrubbing) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val naturalHeight = maxWidth / aspectRatio
        val cappedHeight = min(naturalHeight, 420.dp).coerceAtLeast(180.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cappedHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    val player = exoPlayer ?: return@clickable
                    if (isPlaying) {
                        userPaused = true
                        player.pause()
                    } else {
                        userPaused = false
                        userStartedPlayback = true
                        player.playWhenReady = true
                        player.play()
                    }
                }
                .testTag("post_video_surface_$postId"),
            contentAlignment = Alignment.Center
        ) {
            if (exoPlayer != null && !hasError) {
                Box(
                    modifier = Modifier
                        .aspectRatio(aspectRatio)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { textureView ->
                            exoPlayer.setVideoTextureView(textureView)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Poster image until first video frame renders
            val poster = posterBitmap
            if ((!hasRenderedFirstFrame || hasError) && poster != null && !poster.isRecycled) {
                Image(
                    bitmap = poster.asImageBitmap(),
                    contentDescription = "Video önizlemesi",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (hasError) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.7f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Video oynatılamadı",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            } else {
                if (isBuffering && !hasRenderedFirstFrame) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp)
                    )
                } else if (!isPlaying) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Videoyu oynat",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                // Bottom controls: play/pause, seek bar, duration, mute/unmute
                val displayFraction = when {
                    isScrubbing -> scrubFraction
                    durationMs > 0L -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    else -> 0f
                }
                val displayPosMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else positionMs

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val player = exoPlayer ?: return@IconButton
                                if (isPlaying) {
                                    userPaused = true
                                    player.pause()
                                } else {
                                    userPaused = false
                                    userStartedPlayback = true
                                    player.playWhenReady = true
                                    player.play()
                                }
                            },
                            modifier = Modifier.testTag("post_video_play_pause_$postId")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Slider(
                            value = displayFraction,
                            onValueChange = { frac ->
                                isScrubbing = true
                                scrubFraction = frac
                            },
                            onValueChangeFinished = {
                                val player = exoPlayer
                                if (player != null && durationMs > 0L) {
                                    val target = (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
                                    player.seekTo(target)
                                    positionMs = target
                                }
                                isScrubbing = false
                            },
                            enabled = isPrepared && durationMs > 0L,
                            colors = SliderDefaults.colors(
                                thumbColor = PrimaryBlue,
                                activeTrackColor = PrimaryBlue,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("post_video_seek_$postId")
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = "${PostVideoUtils.formatDurationMs(displayPosMs)}/${PostVideoUtils.formatDurationMs(durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )

                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.testTag("post_video_mute_$postId")
                        ) {
                            Icon(
                                imageVector = if (isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "Sesi aç" else "Sesi kapat",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
