package com.example.features.chat

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.RecordedVoiceDraft
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.math.sin

private const val MAX_INLINE_AUDIO_BYTES = 650_000L
private const val MIN_TRIM_SPAN_MS = 500L

internal object AudioTrimHelper {
    /**
     * Losslessly trims an AAC/M4A file between [startMs] and [endMs] using MediaExtractor + MediaMuxer.
     * Falls back to returning the original file if trimming is unnecessary.
     */
    fun trimM4a(
        context: Context,
        inputFile: File,
        startMs: Long,
        endMs: Long,
        totalDurationMs: Long
    ): File? {
        if (!inputFile.exists() || inputFile.length() == 0L) return null
        val safeStartMs = startMs.coerceIn(0L, totalDurationMs.coerceAtLeast(0L))
        val safeEndMs = endMs.coerceIn(safeStartMs + 100L, totalDurationMs.coerceAtLeast(safeStartMs + 100L))
        if (safeStartMs <= 60L && safeEndMs >= totalDurationMs - 60L) {
            return inputFile
        }

        val outFile = File(context.cacheDir, "voice_trim_${System.currentTimeMillis()}.m4a")
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var wroteAny = false

        return try {
            extractor.setDataSource(inputFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return inputFile
            }
            extractor.selectTrack(audioTrackIndex)

            val maxInputSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                runCatching { audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) }.getOrDefault(64 * 1024)
            } else {
                64 * 1024
            }.coerceIn(16 * 1024, 512 * 1024)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrack = muxer.addTrack(audioFormat)
            muxer.start()
            muxerStarted = true

            val startUs = safeStartMs * 1000L
            val endUs = safeEndMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val buffer = ByteBuffer.allocate(maxInputSize)
            val info = MediaCodec.BufferInfo()
            var basePtsUs = -1L
            var lastPtsUs = -1L

            while (true) {
                info.offset = 0
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0L) break
                if (sampleTimeUs > endUs) break

                if (sampleTimeUs >= startUs - 5_000L) {
                    if (basePtsUs < 0L) basePtsUs = sampleTimeUs
                    var shiftedPts = (sampleTimeUs - basePtsUs).coerceAtLeast(0L)
                    if (lastPtsUs >= 0L && shiftedPts <= lastPtsUs) {
                        shiftedPts = lastPtsUs + 1_000L
                    }
                    lastPtsUs = shiftedPts

                    info.size = sampleSize
                    info.presentationTimeUs = shiftedPts
                    val sampleFlags = extractor.sampleFlags
                    info.flags = if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    muxer.writeSampleData(muxerTrack, buffer, info)
                    wroteAny = true
                }
                extractor.advance()
            }

            if (muxerStarted && wroteAny) {
                muxer.stop()
                muxerStarted = false
            }
            if (wroteAny && outFile.exists() && outFile.length() > 0L) {
                outFile
            } else {
                outFile.delete()
                null
            }
        } catch (_: Throwable) {
            runCatching { outFile.delete() }
            null
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    fun estimateBytesForRange(
        fileSizeBytes: Long,
        totalDurationMs: Long,
        trimStartMs: Long,
        trimEndMs: Long
    ): Long {
        if (totalDurationMs <= 0L) return fileSizeBytes
        val ratio = ((trimEndMs - trimStartMs).coerceAtLeast(0L).toDouble() / totalDurationMs.toDouble())
            .coerceIn(0.0, 1.0)
        return (fileSizeBytes * ratio).roundToLong()
    }
}

internal fun formatVoiceSpeed(speed: Float): String {
    return when {
        abs(speed - 1.0f) < 0.01f -> "1x"
        abs(speed - 1.25f) < 0.01f -> "1.25x"
        abs(speed - 1.5f) < 0.01f -> "1.5x"
        abs(speed - 2.0f) < 0.01f -> "2x"
        else -> String.format(Locale.US, "%.2gx", speed)
    }
}

internal fun formatVoiceClock(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

internal fun formatVoicePrecise(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val mins = safe / 60_000L
    val secs = (safe % 60_000L) / 1000L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%d:%02d.%d", mins, secs, tenths)
}

internal fun buildDeterministicWaveform(seedKey: String, barCount: Int = 34): List<Float> {
    val rng = Random(seedKey.hashCode().toLong())
    return List(barCount) { idx ->
        val envelope = sin((idx.toDouble() / (barCount - 1).coerceAtLeast(1)) * Math.PI).toFloat()
        val wave = 0.25f + envelope * 0.35f + rng.nextFloat() * 0.40f
        wave.coerceIn(0.18f, 0.98f)
    }
}

private fun formatFileKb(bytes: Long): String {
    val kb = (bytes / 1024L).coerceAtLeast(1L)
    return if (kb >= 1024L) String.format(Locale.US, "%.1f MB", kb / 1024f) else "$kb KB"
}

@Composable
fun VoiceRecordingBar(
    elapsedMs: Long,
    amplitudes: List<Float>,
    onCancel: () -> Unit,
    onStopForPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "rec_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "rec_dot_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cancel recording button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onCancel)
                .testTag("voice_record_cancel_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ErrorRed.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Kaydı İptal Et",
                    tint = ErrorRed,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Live waveform + timer capsule
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(ErrorRed)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatVoiceClock(elapsedMs),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ErrorRed
                )
                Spacer(modifier = Modifier.width(12.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                ) {
                    val maxBars = 28
                    val visible = if (amplitudes.size > maxBars) amplitudes.takeLast(maxBars) else amplitudes
                    val gap = 3.dp.toPx()
                    val barW = ((size.width - gap * (maxBars - 1)) / maxBars).coerceAtLeast(2.dp.toPx())
                    val centerY = size.height / 2f
                    val startOffset = (maxBars - visible.size) * (barW + gap)
                    visible.forEachIndexed { i, amp ->
                        val h = (amp.coerceIn(0.14f, 1f) * size.height).coerceAtLeast(4.dp.toPx())
                        val x = startOffset + i * (barW + gap)
                        drawRoundRect(
                            color = PrimaryBlue.copy(alpha = 0.85f),
                            topLeft = Offset(x, centerY - h / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Stop & go to preview/trim
        Surface(
            onClick = onStopForPreview,
            shape = CircleShape,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            color = Color.Transparent,
            modifier = Modifier
                .size(48.dp)
                .testTag("chat_voice_record_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(ErrorRed, Color(0xFFDC2626)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Kaydı Durdur ve Düzenle",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun VoicePreviewTrimCard(
    draft: RecordedVoiceDraft,
    trimStartMs: Long,
    trimEndMs: Long,
    isPlaying: Boolean,
    playPositionMs: Long,
    playbackSpeed: Float,
    isSending: Boolean,
    errorMessage: String?,
    onTrimChanged: (Long, Long) -> Unit,
    onSeek: (Long) -> Unit,
    onPlayToggle: () -> Unit,
    onCycleSpeed: () -> Unit,
    onResetTrim: () -> Unit,
    onDiscard: () -> Unit,
    onReRecord: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = draft.durationMs.coerceAtLeast(MIN_TRIM_SPAN_MS)
    val clampedStart = trimStartMs.coerceIn(0L, (totalMs - MIN_TRIM_SPAN_MS).coerceAtLeast(0L))
    val clampedEnd = trimEndMs.coerceIn(clampedStart + MIN_TRIM_SPAN_MS, totalMs)
    val selectedDurationMs = (clampedEnd - clampedStart).coerceAtLeast(MIN_TRIM_SPAN_MS)
    val isTrimmed = clampedStart > 60L || clampedEnd < totalMs - 60L

    val estimatedBytes = remember(draft.file.length(), totalMs, clampedStart, clampedEnd) {
        AudioTrimHelper.estimateBytesForRange(draft.file.length(), totalMs, clampedStart, clampedEnd)
    }
    val isOverLimit = estimatedBytes > MAX_INLINE_AUDIO_BYTES

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            border = BorderStroke(
                1.dp,
                if (isOverLimit) ErrorRed.copy(alpha = 0.55f) else PrimaryBlue.copy(alpha = 0.28f)
            ),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header row: icon + title + size badge + reset chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Önizle ve Kırp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isTrimmed) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onResetTrim)
                                .background(PrimaryBlue.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("voice_trim_reset_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sıfırla",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryBlue
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isOverLimit) ErrorRed.copy(alpha = 0.14f) else Turquoise.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = formatFileKb(estimatedBytes),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isOverLimit) ErrorRed else Turquoise,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Player controls + interactive waveform trimmer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isSending, onClick = onPlayToggle)
                            .testTag("voice_preview_play_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Duraklat" else "Önizlemeyi Dinle",
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    WaveformTrimSlider(
                        amplitudes = draft.amplitudes,
                        totalDurationMs = totalMs,
                        startMs = clampedStart,
                        endMs = clampedEnd,
                        playPositionMs = playPositionMs,
                        onTrimChanged = onTrimChanged,
                        onSeek = onSeek,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    // Speed chip with 48dp minimum touch target
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onCycleSpeed)
                            .background(PrimaryBlue.copy(alpha = 0.14f))
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("voice_preview_speed_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatVoiceSpeed(playbackSpeed),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = PrimaryBlue
                        )
                    }
                }

                // Exact time markers row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatVoicePrecise(clampedStart),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Süre: ${formatVoicePrecise(selectedDurationMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = PrimaryBlue
                    )
                    Text(
                        text = formatVoicePrecise(clampedEnd),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isOverLimit) {
                    Text(
                        text = "Kayıt 650 KB sınırını aşıyor. Göndermek için tutamaçları kaydırarak biraz kırpın.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorRed
                    )
                } else if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorRed
                    )
                }
            }
        }

        // Bottom actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isSending, onClick = onDiscard)
                    .testTag("voice_preview_discard_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ErrorRed.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Kaydı Sil",
                        tint = ErrorRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isSending, onClick = onReRecord)
                    .testTag("voice_preview_rerecord_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Yeniden Kaydet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onSend,
                enabled = !isSending && !isOverLimit,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("voice_preview_send_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hazırlanıyor...", fontWeight = FontWeight.SemiBold)
                } else {
                    Text(
                        text = if (isTrimmed) "Kırp ve Gönder" else "Gönder",
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private enum class TrimDragTarget { NONE, START, END, PLAYHEAD }

@Composable
private fun WaveformTrimSlider(
    amplitudes: List<Float>,
    totalDurationMs: Long,
    startMs: Long,
    endMs: Long,
    playPositionMs: Long,
    onTrimChanged: (Long, Long) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalDurationMs.coerceAtLeast(MIN_TRIM_SPAN_MS)
    val startFrac = (startMs.toFloat() / safeTotal).coerceIn(0f, 1f)
    val endFrac = (endMs.toFloat() / safeTotal).coerceIn(startFrac, 1f)
    val playFrac = (playPositionMs.toFloat() / safeTotal).coerceIn(0f, 1f)
    val minFracSpan = (MIN_TRIM_SPAN_MS.toFloat() / safeTotal).coerceIn(0.05f, 1f)

    val latestStartFrac by rememberUpdatedState(startFrac)
    val latestEndFrac by rememberUpdatedState(endFrac)
    val latestSafeTotal by rememberUpdatedState(safeTotal)
    val latestOnTrimChanged by rememberUpdatedState(onTrimChanged)
    val latestOnSeek by rememberUpdatedState(onSeek)
    var dragTarget by remember { mutableStateOf(TrimDragTarget.NONE) }

    val primary = PrimaryBlue
    val turquoise = Turquoise
    val dimTrack = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val shadeColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f)
    val playheadColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f))
            .pointerInput(safeTotal) {
                detectTapGestures { offset ->
                    val handlePad = 12.dp.toPx()
                    val usableW = (size.width - handlePad * 2f).coerceAtLeast(1f)
                    val tappedFrac = ((offset.x - handlePad) / usableW).coerceIn(0f, 1f)
                    val clamped = tappedFrac.coerceIn(latestStartFrac, latestEndFrac)
                    latestOnSeek((clamped * latestSafeTotal).roundToLong())
                }
            }
            .pointerInput(safeTotal) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val handlePad = 12.dp.toPx()
                        val usableW = (size.width - handlePad * 2f).coerceAtLeast(1f)
                        val startX = handlePad + latestStartFrac * usableW
                        val endX = handlePad + latestEndFrac * usableW
                        val touchSlop = 22.dp.toPx()
                        val distStart = abs(offset.x - startX)
                        val distEnd = abs(offset.x - endX)
                        dragTarget = when {
                            distStart <= touchSlop && distStart <= distEnd -> TrimDragTarget.START
                            distEnd <= touchSlop -> TrimDragTarget.END
                            else -> TrimDragTarget.PLAYHEAD
                        }
                    },
                    onDragEnd = { dragTarget = TrimDragTarget.NONE },
                    onDragCancel = { dragTarget = TrimDragTarget.NONE },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val handlePad = 12.dp.toPx()
                        val usableW = (size.width - handlePad * 2f).coerceAtLeast(1f)
                        val frac = ((change.position.x - handlePad) / usableW).coerceIn(0f, 1f)
                        when (dragTarget) {
                            TrimDragTarget.START -> {
                                val nextStart = frac.coerceIn(0f, (latestEndFrac - minFracSpan).coerceAtLeast(0f))
                                val nextStartMs = (nextStart * latestSafeTotal).roundToLong()
                                val endMsNow = (latestEndFrac * latestSafeTotal).roundToLong()
                                latestOnTrimChanged(nextStartMs, endMsNow)
                            }
                            TrimDragTarget.END -> {
                                val nextEnd = frac.coerceIn((latestStartFrac + minFracSpan).coerceAtMost(1f), 1f)
                                val startMsNow = (latestStartFrac * latestSafeTotal).roundToLong()
                                val nextEndMs = (nextEnd * latestSafeTotal).roundToLong()
                                latestOnTrimChanged(startMsNow, nextEndMs)
                            }
                            TrimDragTarget.PLAYHEAD -> {
                                val clamped = frac.coerceIn(latestStartFrac, latestEndFrac)
                                latestOnSeek((clamped * latestSafeTotal).roundToLong())
                            }
                            TrimDragTarget.NONE -> Unit
                        }
                    }
                )
            }
            .testTag("voice_trim_waveform")
    ) {
        val handlePad = 12.dp.toPx()
        val usableW = (size.width - handlePad * 2f).coerceAtLeast(1f)
        val startX = handlePad + startFrac * usableW
        val endX = handlePad + endFrac * usableW
        val playX = handlePad + playFrac * usableW

        // Waveform bars
        val bars = if (amplitudes.isEmpty()) buildDeterministicWaveform("draft", 38) else amplitudes
        val count = bars.size
        val gap = 2.dp.toPx()
        val barW = ((usableW - gap * (count - 1)) / count).coerceAtLeast(1.8.dp.toPx())
        val maxBarH = size.height - 14.dp.toPx()
        val centerY = size.height / 2f

        bars.forEachIndexed { idx, amp ->
            val f = if (count > 1) idx.toFloat() / (count - 1) else 0f
            val x = handlePad + idx * (barW + gap)
            val barH = (amp.coerceIn(0.14f, 1f) * maxBarH).coerceAtLeast(4.dp.toPx())
            val insideTrim = f in startFrac..endFrac
            val color = when {
                !insideTrim -> dimTrack
                f <= playFrac -> turquoise
                else -> primary
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }

        // Shaded trimmed-out regions
        if (startX > 0f) {
            drawRect(color = shadeColor, topLeft = Offset.Zero, size = Size(startX, size.height))
        }
        if (endX < size.width) {
            drawRect(color = shadeColor, topLeft = Offset(endX, 0f), size = Size(size.width - endX, size.height))
        }

        // Top & bottom selection borders
        val borderThick = 2.5.dp.toPx()
        drawRect(color = primary, topLeft = Offset(startX, 0f), size = Size((endX - startX).coerceAtLeast(0f), borderThick))
        drawRect(
            color = primary,
            topLeft = Offset(startX, size.height - borderThick),
            size = Size((endX - startX).coerceAtLeast(0f), borderThick)
        )

        // Left trim handle
        val handleW = 10.dp.toPx()
        drawRoundRect(
            color = primary,
            topLeft = Offset((startX - handleW).coerceAtLeast(0f), 0f),
            size = Size(handleW, size.height),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawLine(
            color = Color.White,
            start = Offset((startX - handleW / 2f).coerceAtLeast(2.dp.toPx()), size.height * 0.30f),
            end = Offset((startX - handleW / 2f).coerceAtLeast(2.dp.toPx()), size.height * 0.70f),
            strokeWidth = 2.dp.toPx()
        )

        // Right trim handle
        drawRoundRect(
            color = turquoise,
            topLeft = Offset(endX.coerceAtMost(size.width - handleW), 0f),
            size = Size(handleW, size.height),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawLine(
            color = Color.White,
            start = Offset((endX + handleW / 2f).coerceAtMost(size.width - 2.dp.toPx()), size.height * 0.30f),
            end = Offset((endX + handleW / 2f).coerceAtMost(size.width - 2.dp.toPx()), size.height * 0.70f),
            strokeWidth = 2.dp.toPx()
        )

        // Playhead line
        drawLine(
            color = playheadColor,
            start = Offset(playX, 3.dp.toPx()),
            end = Offset(playX, size.height - 3.dp.toPx()),
            strokeWidth = 2.2.dp.toPx()
        )
        drawCircle(
            color = playheadColor,
            radius = 4.dp.toPx(),
            center = Offset(playX, 6.dp.toPx())
        )
    }
}

@Composable
fun ChatVoiceMessageBubble(
    messageId: String,
    durationSec: Long,
    isMine: Boolean,
    contentColor: Color,
    isActive: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    totalDurationMs: Long,
    speed: Float,
    onPlayToggle: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveTotalMs = when {
        isActive && totalDurationMs > 0L -> totalDurationMs
        durationSec > 0L -> durationSec * 1000L
        else -> 1000L
    }
    var isScrubbing by remember(messageId) { mutableStateOf(false) }
    var scrubFrac by remember(messageId) { mutableFloatStateOf(0f) }

    val actualFrac = if (isActive) {
        (positionMs.toFloat() / effectiveTotalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        (positionMs.toFloat() / effectiveTotalMs.toFloat()).coerceIn(0f, 1f)
    }
    val displayFrac = if (isScrubbing) scrubFrac else actualFrac
    val displayPosMs = if (isScrubbing) (scrubFrac * effectiveTotalMs).roundToLong() else positionMs.coerceIn(0L, effectiveTotalMs)
    val bars = remember(messageId) { buildDeterministicWaveform(messageId, 30) }

    val activeBarColor = if (isMine) Color.White else PrimaryBlue
    val inactiveBarColor = contentColor.copy(alpha = if (isMine) 0.34f else 0.24f)
    val chipBg = contentColor.copy(alpha = if (isMine) 0.20f else 0.12f)
    val latestTotalMs by rememberUpdatedState(effectiveTotalMs)
    val latestOnSeekMs by rememberUpdatedState(onSeekMs)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(min = 210.dp)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayToggle)
                    .testTag("voice_msg_play_$messageId"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Sesli mesajı duraklat" else "Sesli mesajı oynat",
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .pointerInput(messageId) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scrubFrac = frac
                            latestOnSeekMs((frac * latestTotalMs).roundToLong())
                        }
                    }
                    .pointerInput(messageId) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isScrubbing = true
                                scrubFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                latestOnSeekMs((scrubFrac * latestTotalMs).roundToLong())
                                isScrubbing = false
                            },
                            onDragCancel = {
                                isScrubbing = false
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                scrubFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            }
                        )
                    }
                    .testTag("voice_msg_waveform_$messageId")
            ) {
                val count = bars.size
                val gap = 2.5.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
                val centerY = size.height / 2f
                val maxBarH = size.height - 8.dp.toPx()

                bars.forEachIndexed { idx, amp ->
                    val frac = if (count > 1) idx.toFloat() / (count - 1) else 0f
                    val x = idx * (barW + gap)
                    val barH = (amp * maxBarH).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = if (frac <= displayFrac && (displayFrac > 0.01f)) activeBarColor else inactiveBarColor,
                        topLeft = Offset(x, centerY - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }

                // Interactive thumb dot
                val dotX = (displayFrac * size.width).coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
                drawCircle(
                    color = activeBarColor,
                    radius = if (isScrubbing) 6.dp.toPx() else 4.5.dp.toPx(),
                    center = Offset(dotX, centerY)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Speed toggle pill with full 48dp minimum touch target
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onCycleSpeed)
                    .background(chipBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("voice_msg_speed_$messageId"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatVoiceSpeed(speed),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = contentColor
                )
            }
        }

        // Time indicator line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val timeLabel = if (isActive || isScrubbing || displayPosMs > 0L) {
                "${formatVoiceClock(displayPosMs)} / ${formatVoiceClock(effectiveTotalMs)}"
            } else {
                formatVoiceClock(effectiveTotalMs)
            }
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = contentColor.copy(alpha = 0.85f)
            )
            if (isPlaying && abs(speed - 1.0f) > 0.01f) {
                Text(
                    text = "${formatVoiceSpeed(speed)} hızında",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = contentColor.copy(alpha = 0.78f)
                )
            }
        }
    }
}
