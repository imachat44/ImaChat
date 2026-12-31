package com.example.features.status

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.MusicDisplayStyle
import com.example.core.model.ProfilePost
import com.example.core.model.PublicProfile
import com.example.core.model.StatusMusicTrack
import com.example.core.model.StatusOverlayItem
import com.example.core.model.StatusPrivacy
import com.example.core.model.StatusType
import com.example.core.model.TextAlignOption
import com.example.core.model.TextPositionOption
import com.example.core.model.safeEnum
import com.example.core.util.GifStudioUtils
import com.example.core.util.MediaUtils
import com.example.core.util.MentionAndPresenceUtils
import com.example.core.util.PostMetaUtils
import com.example.features.chat.SearchableEmojiPickerContent
import com.example.ui.components.ImeAwareBackHandler
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StatusComposerLaunchAction {
    NONE, TEXT, PHOTO, GIF, EMOJI, MUSIC, POLL, QUESTION
}

private enum class StudioDockTab {
    NONE, BACKGROUND, DESIGN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerticalStatusComposerScreen(
    defaultPrivacy: StatusPrivacy,
    initialLaunchAction: StatusComposerLaunchAction = StatusComposerLaunchAction.NONE,
    isPublishing: Boolean = false,
    followerUids: List<String> = emptyList(),
    candidateProfiles: List<PublicProfile> = emptyList(),
    initialQuestionReply: com.example.core.model.StatusQuestionResponse? = null,
    initialSharedPost: ProfilePost? = null,
    onBack: () -> Unit,
    onPublishText: (
        text: String,
        fontSize: Int,
        textColorHex: String,
        bgHex: String,
        align: TextAlignOption,
        pos: TextPositionOption,
        privacy: StatusPrivacy,
        selectedAudienceUids: List<String>,
        textScale: Float,
        textOffsetX: Float,
        textOffsetY: Float,
        durationSec: Int,
        music: StatusMusicTrack?,
        overlays: List<StatusOverlayItem>,
        pollQuestion: String,
        pollOptions: List<String>,
        pollOffsetX: Float,
        pollOffsetY: Float,
        pollScale: Float,
        allowShare: Boolean,
        questionDraft: StatusQuestionDraft
    ) -> Unit,
    onPublishMedia: (
        type: StatusType,
        caption: String,
        mediaUrl: String,
        privacy: StatusPrivacy,
        selectedAudienceUids: List<String>,
        textColorHex: String,
        bgHex: String,
        fontSize: Int,
        mediaScale: Float,
        mediaOffsetX: Float,
        mediaOffsetY: Float,
        textScale: Float,
        textOffsetX: Float,
        textOffsetY: Float,
        durationSec: Int,
        music: StatusMusicTrack?,
        overlays: List<StatusOverlayItem>,
        pollQuestion: String,
        pollOptions: List<String>,
        pollOffsetX: Float,
        pollOffsetY: Float,
        pollScale: Float,
        allowShare: Boolean,
        questionDraft: StatusQuestionDraft
    ) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf(StatusType.TEXT) }
    var isGifBackground by remember { mutableStateOf(false) }
    var bgColorHex by remember { mutableStateOf(STUDIO_THEME_PRESETS.first().bgSpec) }
    var durationSec by remember { mutableFloatStateOf(30f) }
    var privacy by remember { mutableStateOf(defaultPrivacy) }
    var selectedAudienceUids by remember { mutableStateOf<List<String>>(emptyList()) }
    var allowShare by remember { mutableStateOf(true) }
    var selectedMediaUrl by remember { mutableStateOf<String?>(null) }
    var mediaContentScaleFit by remember { mutableStateOf(false) }
    var isPreviewMode by remember { mutableStateOf(false) }
    var videoThumbnail by remember(selectedMediaUrl) { mutableStateOf<Bitmap?>(null) }

    // Music
    var selectedMusic by remember { mutableStateOf<StatusMusicTrack?>(null) }
    var showMusicPickerSheet by remember { mutableStateOf(false) }
    var isComposerMusicPlaying by remember { mutableStateOf(false) }
    var composerMusicError by remember { mutableStateOf<String?>(null) }
    var isMusicSelected by remember { mutableStateOf(false) }

    // Multiple Text, Emoji & GIF Overlays
    val overlays = remember { mutableStateListOf<StatusOverlayItem>() }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }
    var editingTextItem by remember { mutableStateOf<StatusOverlayItem?>(null) }
    var showTextEditorSheet by remember { mutableStateOf(false) }
    var showEmojiPickerSheet by remember { mutableStateOf(false) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showTagPeopleSheet by remember { mutableStateOf(false) }
    var gifPickerMode by remember { mutableStateOf<StatusGifPickerMode?>(null) }

    // Poll State
    var pollQuestion by remember { mutableStateOf("") }
    var pollOptions by remember { mutableStateOf(listOf("", "")) }
    var pollOffsetX by remember { mutableFloatStateOf(0f) }
    var pollOffsetY by remember { mutableFloatStateOf(0.14f) }
    var pollScale by remember { mutableFloatStateOf(1f) }
    var isPollSelected by remember { mutableStateOf(false) }
    var showPollEditorSheet by remember { mutableStateOf(false) }

    // Question Box Sticker State ("Soru Sor")
    var questionBoxPrompt by remember { mutableStateOf("") }
    var questionBoxOffsetX by remember { mutableFloatStateOf(0f) }
    var questionBoxOffsetY by remember { mutableFloatStateOf(0.16f) }
    var questionBoxScale by remember { mutableFloatStateOf(1f) }
    var isQuestionBoxSelected by remember { mutableStateOf(false) }
    var showQuestionBoxEditorSheet by remember { mutableStateOf(false) }

    // Re-shared Question Response Card State
    var questionReplyPrompt by remember(initialQuestionReply?.id) {
        mutableStateOf(initialQuestionReply?.prompt?.ifBlank { "Soru Sor" }.orEmpty())
    }
    var questionReplyText by remember(initialQuestionReply?.id) {
        mutableStateOf(initialQuestionReply?.text.orEmpty())
    }
    var questionReplyAuthorName by remember(initialQuestionReply?.id) {
        mutableStateOf(
            initialQuestionReply?.let {
                it.senderDisplayName.ifBlank { "@${it.senderUsername}" }
            }.orEmpty()
        )
    }
    var questionReplyOffsetX by remember { mutableFloatStateOf(0f) }
    var questionReplyOffsetY by remember { mutableFloatStateOf(-0.06f) }
    var questionReplyScale by remember { mutableFloatStateOf(1f) }
    var isQuestionReplySelected by remember { mutableStateOf(false) }

    // Templates, Layers, Sticker Tray & Settings Sheets
    var showTemplateSheet by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showStudioSettingsSheet by remember { mutableStateOf(false) }
    var showStickerTraySheet by remember { mutableStateOf(false) }
    val isAnyComposerSheetOpen = showTextEditorSheet ||
        showEmojiPickerSheet ||
        showStickerSheet ||
        showStickerTraySheet ||
        showTagPeopleSheet ||
        showQuestionBoxEditorSheet ||
        showPollEditorSheet ||
        showStudioSettingsSheet ||
        showMusicPickerSheet ||
        showTemplateSheet ||
        showLayersSheet ||
        gifPickerMode != null
    ImeAwareBackHandler(enabled = !isAnyComposerSheetOpen) {
        if (isPreviewMode) {
            isPreviewMode = false
        } else {
            onBack()
        }
    }
    var showVerticalGuide by remember { mutableStateOf(false) }
    var showHorizontalGuide by remember { mutableStateOf(false) }

    // Undo history stack (capped at 15 states)
    val undoStack = remember { mutableStateListOf<StatusUndoSnapshot>() }
    val pushUndoSnapshot: () -> Unit = {
        if (undoStack.size >= 15) undoStack.removeAt(0)
        undoStack.add(
            StatusUndoSnapshot(
                bgColorHex = bgColorHex,
                overlays = overlays.toList(),
                pollQuestion = pollQuestion,
                pollOptions = pollOptions.toList(),
                questionBoxPrompt = questionBoxPrompt
            )
        )
    }
    val performUndo: () -> Unit = {
        if (undoStack.isNotEmpty()) {
            val snap = undoStack.removeAt(undoStack.lastIndex)
            bgColorHex = snap.bgColorHex
            overlays.clear()
            overlays.addAll(snap.overlays)
            pollQuestion = snap.pollQuestion
            pollOptions = snap.pollOptions
            questionBoxPrompt = snap.questionBoxPrompt
            selectedOverlayId = null
            isPollSelected = false
            isQuestionBoxSelected = false
            isQuestionReplySelected = false
            isMusicSelected = false
        }
    }
    val shuffleBackgroundPreset: () -> Unit = {
        pushUndoSnapshot()
        val currentIdx = STUDIO_THEME_PRESETS.indexOfFirst { it.bgSpec.equals(bgColorHex, ignoreCase = true) }
        val nextIdx = (currentIdx + 1) % STUDIO_THEME_PRESETS.size
        bgColorHex = STUDIO_THEME_PRESETS[nextIdx].bgSpec
    }

    LaunchedEffect(showVerticalGuide, showHorizontalGuide) {
        if (showVerticalGuide || showHorizontalGuide) {
            kotlinx.coroutines.delay(950)
            showVerticalGuide = false
            showHorizontalGuide = false
        }
    }

    LaunchedEffect(selectedType, selectedMediaUrl) {
        val url = selectedMediaUrl
        if (selectedType == StatusType.VIDEO && !url.isNullOrBlank()) {
            videoThumbnail = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    val file = java.io.File(url)
                    if (file.exists()) {
                        retriever.setDataSource(file.absolutePath)
                    } else {
                        retriever.setDataSource(context, Uri.parse(url))
                    }
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Throwable) {
                    null
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } else {
            videoThumbnail = null
        }
    }

    // Media transforms
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var mediaScale by remember { mutableFloatStateOf(1f) }
    var mediaOffsetX by remember { mutableFloatStateOf(0f) }
    var mediaOffsetY by remember { mutableFloatStateOf(0f) }

    val maxDurationSec = if (selectedType == StatusType.VIDEO) 60 else 30
    val hasPoll = pollQuestion.isNotBlank() && pollOptions.count { it.isNotBlank() } >= 2
    val hasQuestionBox = questionBoxPrompt.isNotBlank()
    val hasQuestionReply = questionReplyText.isNotBlank()
    val hasCanvasAdjustments = overlays.isNotEmpty() || hasPoll || hasQuestionBox || hasQuestionReply ||
        selectedMusic != null || mediaScale != 1f || mediaOffsetX != 0f || mediaOffsetY != 0f

    val resetAllTransforms: () -> Unit = {
        pushUndoSnapshot()
        mediaScale = 1f
        mediaOffsetX = 0f
        mediaOffsetY = 0f
        pollOffsetX = 0f
        pollOffsetY = if (overlays.isEmpty()) 0f else 0.14f
        pollScale = 1f
        questionBoxOffsetX = 0f
        questionBoxOffsetY = 0.16f
        questionBoxScale = 1f
        questionReplyOffsetX = 0f
        questionReplyOffsetY = -0.06f
        questionReplyScale = 1f
        selectedMusic = selectedMusic?.copy(offsetX = 0.0, offsetY = -0.30, scale = 0.85)
        val resetItems = overlays.mapIndexed { idx, item ->
            val staggerY = ((idx % 4) - 1.5) * 0.08
            item.copy(x = 0.0, y = staggerY, scale = 1.0)
        }
        overlays.clear()
        overlays.addAll(resetItems)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaUtils.compressImageUriToDataUrl(context, uri, maxDimension = 960)
                }
                if (compressed != null) {
                    selectedType = StatusType.IMAGE
                    isGifBackground = false
                    selectedMediaUrl = compressed
                    durationSec = durationSec.coerceIn(3f, 30f)
                    mediaScale = 1f
                    mediaOffsetX = 0f
                    mediaOffsetY = 0f
                } else {
                    Toast.makeText(context, "Fotoğraf yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val sharedPostImages = remember(initialSharedPost?.id) {
        initialSharedPost?.imageUrls.orEmpty().filter { it.isNotBlank() }
    }
    var selectedSharedPostImageIndex by remember(initialSharedPost?.id) { mutableStateOf(0) }

    LaunchedEffect(initialSharedPost?.id) {
        val post = initialSharedPost ?: return@LaunchedEffect
        val postPhotos = post.imageUrls.filter { it.isNotBlank() }
        if (postPhotos.isNotEmpty()) {
            selectedType = StatusType.IMAGE
            isGifBackground = false
            mediaContentScaleFit = true
            selectedMediaUrl = postPhotos.first()
            bgColorHex = "#0F172A"
            mediaScale = 0.88f
            mediaOffsetX = 0f
            mediaOffsetY = -0.02f
            selectedSharedPostImageIndex = 0
        } else {
            selectedType = StatusType.TEXT
            bgColorHex = "#1E3A8A"
        }
        overlays.clear()
        val authorTag = when {
            post.authorUsername.isNotBlank() -> "@${post.authorUsername.trim()}"
            post.authorDisplayName.isNotBlank() -> post.authorDisplayName.trim()
            else -> ""
        }
        if (authorTag.isNotBlank()) {
            overlays.add(
                StatusOverlayItem(
                    id = "post_author_${post.id}",
                    kind = "TEXT",
                    text = authorTag,
                    fontSizeSp = 15L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "#0F172A",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = if (postPhotos.isNotEmpty()) -0.36 else -0.22,
                    scale = 1.0
                )
            )
        }
        val cleanPostDesc = PostMetaUtils.cleanDescription(post.description)
        val captionBody = buildString {
            if (post.title.isNotBlank()) append(post.title.trim())
            if (cleanPostDesc.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append(cleanPostDesc.trim())
            }
        }.take(240)
        if (captionBody.isNotBlank()) {
            overlays.add(
                StatusOverlayItem(
                    id = "post_caption_${post.id}",
                    kind = "TEXT",
                    text = captionBody,
                    fontSizeSp = if (postPhotos.isNotEmpty()) 17L else 22L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = if (postPhotos.isNotEmpty()) "#0F172A" else "TRANSPARENT",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = if (postPhotos.isNotEmpty()) 0.31 else 0.04,
                    scale = 1.0
                )
            )
        }
    }

    LaunchedEffect(initialLaunchAction) {
        when (initialLaunchAction) {
            StatusComposerLaunchAction.TEXT -> showTextEditorSheet = true
            StatusComposerLaunchAction.PHOTO -> {
                selectedType = StatusType.IMAGE
                isGifBackground = false
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            StatusComposerLaunchAction.GIF -> gifPickerMode = StatusGifPickerMode.BACKGROUND
            StatusComposerLaunchAction.EMOJI -> showEmojiPickerSheet = true
            StatusComposerLaunchAction.MUSIC -> showMusicPickerSheet = true
            StatusComposerLaunchAction.POLL -> showPollEditorSheet = true
            StatusComposerLaunchAction.QUESTION -> showQuestionBoxEditorSheet = true
            StatusComposerLaunchAction.NONE -> Unit
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    MediaUtils.copyMediaToAppCache(context, uri, "status_video")?.first
                }
                if (copied != null) {
                    selectedType = StatusType.VIDEO
                    selectedMediaUrl = copied
                } else {
                    Toast.makeText(context, "Video yüklenemedi.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val detectedSec = withContext(Dispatchers.IO) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                        if (durationMs > 0L) ((durationMs + 500L) / 1000L).toInt() else null
                    } catch (_: Throwable) {
                        null
                    } finally {
                        try {
                            retriever.release()
                        } catch (_: Throwable) {
                        }
                    }
                }
                if (detectedSec != null) {
                    durationSec = detectedSec.coerceIn(3, 60).toFloat()
                }
            }
        }
    }

    val bgColor = primaryStatusColor(bgColorHex, PrimaryBlue)
    val canvasBgBrush = remember(bgColorHex) { parseStatusBackgroundBrush(bgColorHex, PrimaryBlue) }
    val canPublish = if (selectedType == StatusType.TEXT) {
        overlays.isNotEmpty() || hasPoll || hasQuestionBox || hasQuestionReply || selectedMusic != null
    } else {
        !selectedMediaUrl.isNullOrBlank()
    }

    val textCount = overlays.count { it.kind == "TEXT" }
    val emojiCount = overlays.count { it.kind == "EMOJI" }
    val gifOverlayCount = overlays.count { it.kind == "GIF" }
    val totalLayerCount = overlays.size + (if (hasPoll) 1 else 0) + (if (hasQuestionBox) 1 else 0) +
        (if (hasQuestionReply) 1 else 0) + (if (selectedMusic != null) 1 else 0)

    val triggerPublish: () -> Unit = {
        if (canPublish && !isPublishing) {
            if (privacy == StatusPrivacy.CLOSE_FRIENDS && selectedAudienceUids.isEmpty()) {
                showStudioSettingsSheet = true
                Toast.makeText(context, "Seçili kişiler için en az 1 kişi seçin.", Toast.LENGTH_SHORT).show()
            } else {
                isComposerMusicPlaying = false
                val clampedDuration = durationSec.toInt().coerceIn(3, maxDurationSec)
                val primaryText = overlays.firstOrNull { it.kind == "TEXT" && it.text.isNotBlank() }
                val fallbackSummary = primaryText?.text
                    ?: overlays.joinToString(" ") { it.text }.trim().take(200)
                        .ifBlank {
                            when {
                                hasQuestionReply -> "💬 $questionReplyText".take(200)
                                hasQuestionBox -> "❓ $questionBoxPrompt"
                                hasPoll -> "📊 $pollQuestion"
                                selectedMusic != null -> "🎵 ${selectedMusic?.title.orEmpty()}"
                                else -> ""
                            }
                        }
                val snapshotOverlays = overlays.toList()
                val cleanPollOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
                val questionDraft = StatusQuestionDraft(
                    boxPrompt = if (hasQuestionBox) questionBoxPrompt.trim() else "",
                    boxOffsetX = questionBoxOffsetX,
                    boxOffsetY = questionBoxOffsetY,
                    boxScale = questionBoxScale,
                    replyPrompt = if (hasQuestionReply) questionReplyPrompt.trim() else "",
                    replyText = if (hasQuestionReply) questionReplyText.trim() else "",
                    replyAuthorName = if (hasQuestionReply) questionReplyAuthorName.trim() else "",
                    replyOffsetX = questionReplyOffsetX,
                    replyOffsetY = questionReplyOffsetY,
                    replyScale = questionReplyScale
                )

                if (selectedType == StatusType.TEXT) {
                    onPublishText(
                        fallbackSummary,
                        primaryText?.fontSizeSp?.toInt() ?: 24,
                        primaryText?.textColorHex ?: "#FFFFFF",
                        bgColorHex,
                        safeEnum(primaryText?.textAlign, TextAlignOption.CENTER),
                        TextPositionOption.CENTER,
                        privacy,
                        selectedAudienceUids,
                        primaryText?.scale?.toFloat() ?: 1f,
                        primaryText?.x?.toFloat() ?: 0f,
                        primaryText?.y?.toFloat() ?: 0f,
                        clampedDuration,
                        selectedMusic,
                        snapshotOverlays,
                        if (hasPoll) pollQuestion else "",
                        if (hasPoll) cleanPollOpts else emptyList(),
                        pollOffsetX,
                        pollOffsetY,
                        pollScale,
                        allowShare,
                        questionDraft
                    )
                } else if (!selectedMediaUrl.isNullOrBlank()) {
                    onPublishMedia(
                        selectedType,
                        fallbackSummary,
                        selectedMediaUrl!!,
                        privacy,
                        selectedAudienceUids,
                        primaryText?.textColorHex ?: "#FFFFFF",
                        bgColorHex,
                        primaryText?.fontSizeSp?.toInt() ?: 24,
                        mediaScale,
                        mediaOffsetX,
                        mediaOffsetY,
                        primaryText?.scale?.toFloat() ?: 1f,
                        primaryText?.x?.toFloat() ?: 0f,
                        primaryText?.y?.toFloat() ?: 0f,
                        clampedDuration,
                        selectedMusic,
                        snapshotOverlays,
                        if (hasPoll) pollQuestion else "",
                        if (hasPoll) cleanPollOpts else emptyList(),
                        pollOffsetX,
                        pollOffsetY,
                        pollScale,
                        allowShare,
                        questionDraft
                    )
                }
            }
        }
    }

    val hasAnySelection = !isPreviewMode && (
        overlays.any { it.id == selectedOverlayId } ||
            isPollSelected ||
            isQuestionBoxSelected ||
            isQuestionReplySelected ||
            (selectedMusic != null && isMusicSelected)
        )

    Surface(
        color = Color.Black,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .safeDrawingPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Hidden audio-only preview engine outside scrolling areas
            if (selectedMusic != null && !showMusicPickerSheet) {
                HiddenYouTubeAudioEngine(
                    videoId = selectedMusic?.videoId,
                    directAudioUrl = selectedMusic?.audioUrl.orEmpty(),
                    trackTitle = selectedMusic?.title.orEmpty(),
                    trackArtist = selectedMusic?.artist.orEmpty(),
                    startSec = selectedMusic?.startSec ?: 0,
                    isPlaying = isComposerMusicPlaying,
                    isMuted = false,
                    onPlaybackError = { composerMusicError = it }
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Immersive Full-Bleed Instagram Stories / WhatsApp Status Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (isPreviewMode) 0.dp else 4.dp, vertical = if (isPreviewMode) 0.dp else 2.dp)
                        .clip(RoundedCornerShape(if (isPreviewMode) 0.dp else 22.dp))
                        .background(canvasBgBrush)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(isPreviewMode, selectedType, overlays.size, hasPoll, hasQuestionBox, hasQuestionReply, selectedMusic) {
                            detectTapGestures(
                                onTap = {
                                    if (!isPreviewMode) {
                                        val nothingSelected = selectedOverlayId == null &&
                                            !isPollSelected &&
                                            !isQuestionBoxSelected &&
                                            !isQuestionReplySelected &&
                                            !isMusicSelected
                                        if (nothingSelected && selectedType == StatusType.TEXT &&
                                            overlays.isEmpty() && !hasPoll && !hasQuestionBox && !hasQuestionReply && selectedMusic == null
                                        ) {
                                            editingTextItem = null
                                            showTextEditorSheet = true
                                        } else {
                                            selectedOverlayId = null
                                            isPollSelected = false
                                            isQuestionBoxSelected = false
                                            isQuestionReplySelected = false
                                            isMusicSelected = false
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle radial highlight for rich depth on text gradient canvases
                    if (selectedType == StatusType.TEXT) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                                    )
                                )
                        )
                    }
                        // Media / Empty State Layer
                        if (selectedType == StatusType.IMAGE && selectedMediaUrl != null) {
                            AsyncImage(
                                model = GifStudioUtils.toCoilGifModel(selectedMediaUrl!!),
                                contentDescription = if (isGifBackground) "Durum GIF'i" else "Durum fotoğrafı",
                                contentScale = if (mediaContentScaleFit) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(selectedMediaUrl, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                mediaScale = (mediaScale * zoom).coerceIn(0.45f, 3.0f)
                                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                mediaOffsetX = (mediaOffsetX + pan.x / w).coerceIn(-0.48f, 0.48f)
                                                mediaOffsetY = (mediaOffsetY + pan.y / h).coerceIn(-0.48f, 0.48f)
                                            }
                                        }
                                    }
                                    .graphicsLayer(
                                        scaleX = mediaScale,
                                        scaleY = mediaScale,
                                        translationX = mediaOffsetX * canvasSize.width,
                                        translationY = mediaOffsetY * canvasSize.height
                                    )
                            )
                            if (sharedPostImages.size > 1) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 12.dp)
                                        .testTag("story_shared_post_photo_switcher")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        sharedPostImages.forEachIndexed { idx, imgUrl ->
                                            val isPicked = idx == selectedSharedPostImageIndex
                                            Surface(
                                                onClick = {
                                                    selectedSharedPostImageIndex = idx
                                                    selectedMediaUrl = imgUrl
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isPicked) PrimaryBlue else Color.White.copy(alpha = 0.14f),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (selectedType == StatusType.VIDEO && selectedMediaUrl != null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                videoThumbnail?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Video önizlemesi",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.25f))
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.48f))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Video hazır",
                                            tint = Color.White,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.56f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                                    ) {
                                        Text(
                                            text = "Video hazır • ${durationSec.toInt()} sn",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        } else if (selectedType != StatusType.TEXT) {
                            Surface(
                                onClick = {
                                    if (selectedType == StatusType.IMAGE) {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    } else {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }
                                },
                                color = Color.Black.copy(alpha = 0.38f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedType == StatusType.IMAGE) "Galeriden Fotoğraf Seç" else "Galeriden Video Seç",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else if (!isPreviewMode && overlays.isEmpty() && !hasPoll && !hasQuestionBox && !hasQuestionReply && selectedMusic == null) {
                            // WhatsApp Status / Instagram Create Mode: clean centered tap-to-type prompt
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp)
                                    .clickable {
                                        editingTextItem = null
                                        showTextEditorSheet = true
                                    }
                            ) {
                                Text(
                                    text = "Bir şeyler yaz...",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 38.sp
                                )
                                Surface(
                                    onClick = { showStickerTraySheet = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Anket, soru veya müzik ekle",
                                            color = Color.White.copy(alpha = 0.92f),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // Multiple Text, Emoji & GIF Overlays
                        overlays.forEach { item ->
                            val isSelected = !isPreviewMode && selectedOverlayId == item.id
                            val isEmoji = item.kind == "EMOJI"
                            val isGif = item.kind == "GIF"
                            val isMention = item.kind == "MENTION"
                            val itemTextColor = parseColorSafe(item.textColorHex, Color.White)
                            val itemBgColor = if (item.bgColorHex == "TRANSPARENT" || item.bgColorHex.isBlank()) {
                                Color.Transparent
                            } else {
                                parseColorSafe(item.bgColorHex, Color.Black).copy(alpha = 0.72f)
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .graphicsLayer(
                                        scaleX = item.scale.toFloat().coerceIn(0.4f, 4.0f),
                                        scaleY = item.scale.toFloat().coerceIn(0.4f, 4.0f),
                                        translationX = item.x.toFloat() * canvasSize.width,
                                        translationY = item.y.toFloat() * canvasSize.height
                                    )
                                    .pointerInput(item.id, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTapGestures(
                                                onTap = {
                                                    selectedOverlayId = item.id
                                                    isPollSelected = false
                                                    isQuestionBoxSelected = false
                                                    isQuestionReplySelected = false
                                                    isMusicSelected = false
                                                },
                                                onDoubleTap = {
                                                    selectedOverlayId = item.id
                                                    isPollSelected = false
                                                    isQuestionBoxSelected = false
                                                    isQuestionReplySelected = false
                                                    isMusicSelected = false
                                                    if (item.kind == "TEXT") {
                                                        editingTextItem = item
                                                        showTextEditorSheet = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    .pointerInput(item.id, canvasSize, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val index = overlays.indexOfFirst { it.id == item.id }
                                                if (index >= 0) {
                                                    val current = overlays[index]
                                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                    val nextScale = (current.scale * zoom).coerceIn(0.45, 3.6)
                                                    val rawX = (current.x + pan.x / w).coerceIn(-0.46, 0.46)
                                                    val rawY = (current.y + pan.y / h).coerceIn(-0.46, 0.46)
                                                    showVerticalGuide = kotlin.math.abs(rawX) < 0.025
                                                    showHorizontalGuide = kotlin.math.abs(rawY) < 0.025
                                                    overlays[index] = current.copy(scale = nextScale, x = rawX, y = rawY)
                                                    selectedOverlayId = item.id
                                                    isPollSelected = false
                                                    isQuestionBoxSelected = false
                                                    isQuestionReplySelected = false
                                                    isMusicSelected = false
                                                }
                                            }
                                        }
                                    }
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = Color.White,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clip(if (isMention) RoundedCornerShape(50) else RoundedCornerShape(14.dp))
                                    .then(
                                        when {
                                            isEmoji || isGif -> Modifier.background(Color.Transparent)
                                            isMention -> Modifier.background(
                                                Brush.horizontalGradient(listOf(PrimaryBlue, Turquoise.copy(alpha = 0.92f)))
                                            )
                                            else -> Modifier.background(itemBgColor)
                                        }
                                    )
                                    .padding(
                                        horizontal = when {
                                            isEmoji || isGif -> 4.dp
                                            isMention -> 13.dp
                                            else -> 12.dp
                                        },
                                        vertical = when {
                                            isEmoji || isGif -> 4.dp
                                            isMention -> 7.dp
                                            else -> 7.dp
                                        }
                                    )
                            ) {
                                when {
                                    isGif -> {
                                        StatusGifOverlayImage(
                                            gifValue = item.text,
                                            contentDescription = "GIF çıkartması",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(118.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    }
                                    isEmoji -> {
                                        Text(
                                            text = item.text,
                                            fontSize = item.fontSizeSp.toInt().coerceIn(28, 56).sp
                                        )
                                    }
                                    isMention -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AlternateEmail,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = item.text.trim().removePrefix("@"),
                                                color = Color.White,
                                                fontSize = item.fontSizeSp.toInt().coerceIn(14, 28).sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = item.text,
                                            color = itemTextColor,
                                            fontSize = item.fontSizeSp.toInt().coerceIn(14, 42).sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                shadow = Shadow(color = Color.Black.copy(alpha = 0.45f), blurRadius = 6f)
                                            ),
                                            textAlign = when (safeEnum(item.textAlign, TextAlignOption.CENTER)) {
                                                TextAlignOption.START -> TextAlign.Start
                                                TextAlignOption.CENTER -> TextAlign.Center
                                                TextAlignOption.END -> TextAlign.End
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Draggable / Scalable Poll Sticker
                        if (hasPoll) {
                            val cleanOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 20.dp)
                                    .graphicsLayer(
                                        scaleX = pollScale.coerceIn(0.55f, 1.8f),
                                        scaleY = pollScale.coerceIn(0.55f, 1.8f),
                                        translationX = pollOffsetX * canvasSize.width,
                                        translationY = pollOffsetY * canvasSize.height
                                    )
                                    .pointerInput(hasPoll, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTapGestures(
                                                onTap = {
                                                    isPollSelected = true
                                                    isQuestionBoxSelected = false
                                                    isQuestionReplySelected = false
                                                    selectedOverlayId = null
                                                    isMusicSelected = false
                                                },
                                                onDoubleTap = {
                                                    isPollSelected = true
                                                    isQuestionBoxSelected = false
                                                    isQuestionReplySelected = false
                                                    selectedOverlayId = null
                                                    isMusicSelected = false
                                                    showPollEditorSheet = true
                                                }
                                            )
                                        }
                                    }
                                    .pointerInput(hasPoll, canvasSize, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                pollScale = (pollScale * zoom).coerceIn(0.6f, 1.5f)
                                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                pollOffsetX = (pollOffsetX + pan.x / w).coerceIn(-0.42f, 0.42f)
                                                pollOffsetY = (pollOffsetY + pan.y / h).coerceIn(-0.42f, 0.42f)
                                                showVerticalGuide = kotlin.math.abs(pollOffsetX) < 0.025f
                                                showHorizontalGuide = kotlin.math.abs(pollOffsetY) < 0.025f
                                                isPollSelected = true
                                                isQuestionBoxSelected = false
                                                isQuestionReplySelected = false
                                                selectedOverlayId = null
                                                isMusicSelected = false
                                            }
                                        }
                                    }
                                    .then(
                                        if (!isPreviewMode && isPollSelected) {
                                            Modifier.border(1.5.dp, Color.White, RoundedCornerShape(20.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                StatusPollCard(
                                    question = pollQuestion.trim(),
                                    options = cleanOpts,
                                    votes = emptyMap(),
                                    currentUid = "",
                                    interactive = false,
                                    onVote = {}
                                )
                            }
                        }

                        // Draggable & Scalable "Soru Sor" Question Box Sticker
                        if (hasQuestionBox) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp)
                                    .graphicsLayer(
                                        scaleX = questionBoxScale,
                                        scaleY = questionBoxScale,
                                        translationX = questionBoxOffsetX * canvasSize.width,
                                        translationY = questionBoxOffsetY * canvasSize.height
                                    )
                                    .pointerInput(hasQuestionBox, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTapGestures(
                                                onTap = {
                                                    isQuestionBoxSelected = true
                                                    isQuestionReplySelected = false
                                                    isPollSelected = false
                                                    selectedOverlayId = null
                                                    isMusicSelected = false
                                                },
                                                onDoubleTap = {
                                                    isQuestionBoxSelected = true
                                                    isQuestionReplySelected = false
                                                    isPollSelected = false
                                                    selectedOverlayId = null
                                                    isMusicSelected = false
                                                    showQuestionBoxEditorSheet = true
                                                }
                                            )
                                        }
                                    }
                                    .pointerInput(hasQuestionBox, canvasSize, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                questionBoxScale = (questionBoxScale * zoom).coerceIn(0.6f, 1.45f)
                                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                questionBoxOffsetX = (questionBoxOffsetX + pan.x / w).coerceIn(-0.42f, 0.42f)
                                                questionBoxOffsetY = (questionBoxOffsetY + pan.y / h).coerceIn(-0.42f, 0.42f)
                                                showVerticalGuide = kotlin.math.abs(questionBoxOffsetX) < 0.025f
                                                showHorizontalGuide = kotlin.math.abs(questionBoxOffsetY) < 0.025f
                                                isQuestionBoxSelected = true
                                                isQuestionReplySelected = false
                                                isPollSelected = false
                                                selectedOverlayId = null
                                                isMusicSelected = false
                                            }
                                        }
                                    }
                                    .then(
                                        if (!isPreviewMode && isQuestionBoxSelected) {
                                            Modifier.border(1.5.dp, Color.White, RoundedCornerShape(22.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                StatusQuestionBoxCard(
                                    prompt = questionBoxPrompt,
                                    isOwner = false,
                                    responsesCount = 0,
                                    interactive = false,
                                    onClick = {}
                                )
                            }
                        }

                        // Draggable & Scalable Re-shared Question Response Card
                        if (hasQuestionReply) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp)
                                    .graphicsLayer(
                                        scaleX = questionReplyScale,
                                        scaleY = questionReplyScale,
                                        translationX = questionReplyOffsetX * canvasSize.width,
                                        translationY = questionReplyOffsetY * canvasSize.height
                                    )
                                    .pointerInput(hasQuestionReply, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTapGestures(
                                                onTap = {
                                                    isQuestionReplySelected = true
                                                    isQuestionBoxSelected = false
                                                    isPollSelected = false
                                                    selectedOverlayId = null
                                                    isMusicSelected = false
                                                }
                                            )
                                        }
                                    }
                                    .pointerInput(hasQuestionReply, canvasSize, isPreviewMode) {
                                        if (!isPreviewMode) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                questionReplyScale = (questionReplyScale * zoom).coerceIn(0.6f, 1.45f)
                                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                questionReplyOffsetX = (questionReplyOffsetX + pan.x / w).coerceIn(-0.42f, 0.42f)
                                                questionReplyOffsetY = (questionReplyOffsetY + pan.y / h).coerceIn(-0.42f, 0.42f)
                                                showVerticalGuide = kotlin.math.abs(questionReplyOffsetX) < 0.025f
                                                showHorizontalGuide = kotlin.math.abs(questionReplyOffsetY) < 0.025f
                                                isQuestionReplySelected = true
                                                isQuestionBoxSelected = false
                                                isPollSelected = false
                                                selectedOverlayId = null
                                                isMusicSelected = false
                                            }
                                        }
                                    }
                                    .then(
                                        if (!isPreviewMode && isQuestionReplySelected) {
                                            Modifier.border(1.5.dp, Color.White, RoundedCornerShape(22.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                StatusQuestionReplyCard(
                                    prompt = questionReplyPrompt,
                                    responseText = questionReplyText,
                                    authorName = questionReplyAuthorName
                                )
                            }
                        }

                        // Subtle Snap-to-Center Alignment Guides while dragging
                        if (showVerticalGuide) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(Turquoise.copy(alpha = 0.72f))
                            )
                        }
                        if (showHorizontalGuide) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Turquoise.copy(alpha = 0.72f))
                            )
                        }

                        // Top gradient scrim + Floating Instagram Stories / WhatsApp Status top overlay bar
                        if (!isPreviewMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.50f), Color.Transparent)
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Left: Close (X) + Undo when available
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("status_composer_back")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.42f))
                                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.back,
                                                tint = Color.White,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                    if (undoStack.isNotEmpty()) {
                                        IconButton(
                                            onClick = performUndo,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("status_composer_undo_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.42f))
                                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                    contentDescription = "Geri al",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Right: Minimal floating tool icons (IG/WA style)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    // Background cycle swatch (WhatsApp Status style)
                                    if (selectedType != StatusType.VIDEO) {
                                        IconButton(
                                            onClick = shuffleBackgroundPreset,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("status_canvas_shuffle_bg")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(canvasBgBrush)
                                                    .border(2.dp, Color.White, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Palette,
                                                    contentDescription = "Temayı değiştir",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    // Text (Aa) button
                                    IconButton(
                                        onClick = {
                                            editingTextItem = null
                                            showTextEditorSheet = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("status_add_text_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (textCount > 0) PrimaryBlue.copy(alpha = 0.85f)
                                                    else Color.Black.copy(alpha = 0.42f)
                                                )
                                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Aa",
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            )
                                        }
                                    }
                                    // Music shortcut
                                    IconButton(
                                        onClick = {
                                            isComposerMusicPlaying = false
                                            showMusicPickerSheet = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("add_status_music_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selectedMusic != null) Turquoise.copy(alpha = 0.85f)
                                                    else Color.Black.copy(alpha = 0.42f)
                                                )
                                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = "Müzik ekle",
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    // Instagram-style Sticker Tray button (Poll, Question, Mention, GIF, Emoji, Templates, Layers)
                                    IconButton(
                                        onClick = { showStickerTraySheet = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("status_add_sticker_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (hasPoll || hasQuestionBox || emojiCount > 0 || gifOverlayCount > 0) {
                                                        PurpleAccent.copy(alpha = 0.82f)
                                                    } else {
                                                        Color.Black.copy(alpha = 0.42f)
                                                    }
                                                )
                                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEmotions,
                                                contentDescription = "Çıkartma ve araçlar",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    // Preview / Fit toggle for media OR quick Preview
                                    if (selectedType == StatusType.IMAGE && selectedMediaUrl != null) {
                                        IconButton(
                                            onClick = { mediaContentScaleFit = !mediaContentScaleFit },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("status_canvas_fit_toggle")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.42f))
                                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (mediaContentScaleFit) Icons.Rounded.Fullscreen else Icons.Rounded.FitScreen,
                                                    contentDescription = if (mediaContentScaleFit) "Ekrana doldur" else "Sığdır",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                    // Settings (privacy, duration, background, reset)
                                    IconButton(
                                        onClick = { showStudioSettingsSheet = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("status_bg_settings_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.42f))
                                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = "Durum ayarları",
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Preview Mode Overlay (Mocked Story Progress Bar + Exit Pill)
                        if (isPreviewMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.35f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.45f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White)
                                    )
                                }
                            }
                            Surface(
                                onClick = { isPreviewMode = false },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.70f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 16.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("status_preview_exit_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = Turquoise,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Önizlemeden Çık",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Draggable & Scalable Music Sticker (freely movable & resizable)
                        selectedMusic?.let { music ->
                            val composerStyle = safeEnum(music.displayStyle, MusicDisplayStyle.COMPACT_CHIP)
                            if (composerStyle == MusicDisplayStyle.HIDDEN) {
                                Surface(
                                    onClick = {
                                        isMusicSelected = true
                                        selectedOverlayId = null
                                        isPollSelected = false
                                    },
                                    color = Color.Black.copy(alpha = 0.58f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = "Gizli müzik",
                                            tint = Turquoise,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${music.title.take(16)} (Gizli)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                val safeMusicScale = music.scale.toFloat().coerceIn(0.55f, 1.45f)
                                val safeMusicX = music.offsetX.toFloat().coerceIn(-0.42f, 0.42f)
                                val safeMusicY = music.offsetY.toFloat().coerceIn(-0.42f, 0.42f)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .graphicsLayer(
                                            scaleX = safeMusicScale,
                                            scaleY = safeMusicScale,
                                            translationX = safeMusicX * canvasSize.width,
                                            translationY = safeMusicY * canvasSize.height
                                        )
                                        .pointerInput(music.videoId, isPreviewMode) {
                                            if (!isPreviewMode) {
                                                detectTapGestures(
                                                    onTap = {
                                                        isMusicSelected = true
                                                        selectedOverlayId = null
                                                        isPollSelected = false
                                                        isQuestionBoxSelected = false
                                                        isQuestionReplySelected = false
                                                    },
                                                    onDoubleTap = {
                                                        isMusicSelected = true
                                                        selectedOverlayId = null
                                                        isPollSelected = false
                                                        isQuestionBoxSelected = false
                                                        isQuestionReplySelected = false
                                                        isComposerMusicPlaying = false
                                                        showMusicPickerSheet = true
                                                    }
                                                )
                                            }
                                        }
                                        // v2.4.0: yalnızca seçiliyken sürükle/ölçekle; aksi halde durum metni düzenlemeyi engellemesin
                                        .pointerInput(music.videoId, canvasSize, isPreviewMode, isMusicSelected) {
                                            if (!isPreviewMode && isMusicSelected) {
                                                detectTransformGestures { _, pan, zoom, _ ->
                                                    val current = selectedMusic ?: return@detectTransformGestures
                                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                                    val nextScale = (current.scale * zoom).coerceIn(0.55, 1.45)
                                                    val nextX = (current.offsetX + pan.x / w).coerceIn(-0.42, 0.42)
                                                    val nextY = (current.offsetY + pan.y / h).coerceIn(-0.42, 0.42)
                                                    showVerticalGuide = kotlin.math.abs(nextX) < 0.025
                                                    showHorizontalGuide = kotlin.math.abs(nextY) < 0.025
                                                    selectedMusic = current.copy(
                                                        offsetX = nextX,
                                                        offsetY = nextY,
                                                        scale = nextScale
                                                    )
                                                    isMusicSelected = true
                                                    selectedOverlayId = null
                                                    isPollSelected = false
                                                    isQuestionBoxSelected = false
                                                    isQuestionReplySelected = false
                                                }
                                            }
                                        }
                                        .then(
                                            if (!isPreviewMode && isMusicSelected) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = Turquoise,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(2.dp)
                                        .testTag("composer_music_sticker")
                                ) {
                                    StatusMusicStickerOverlay(
                                        title = music.title,
                                        artist = music.artist,
                                        artworkUrl = music.artworkUrl,
                                        isPlaying = isComposerMusicPlaying && !showMusicPickerSheet,
                                        isMuted = false,
                                        showMuteToggle = false,
                                        displayStyle = composerStyle
                                    )
                                }
                            }
                        }

                        // Contextual Selection Floating Pill (Scale - / +, Style, Edit, Delete)
                        val activeOverlay = overlays.firstOrNull { it.id == selectedOverlayId }
                        val activeMusic = selectedMusic?.takeIf { isMusicSelected }
                        if (!isPreviewMode && (activeOverlay != null || isPollSelected || isQuestionBoxSelected || isQuestionReplySelected || activeMusic != null)) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.84f),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            when {
                                                activeOverlay != null -> {
                                                    val idx = overlays.indexOfFirst { it.id == activeOverlay.id }
                                                    if (idx >= 0) {
                                                        overlays[idx] = activeOverlay.copy(
                                                            scale = (activeOverlay.scale - 0.15).coerceIn(0.45, 3.6)
                                                        )
                                                    }
                                                }
                                                isPollSelected -> {
                                                    pollScale = (pollScale - 0.1f).coerceIn(0.6f, 1.5f)
                                                }
                                                isQuestionBoxSelected -> {
                                                    questionBoxScale = (questionBoxScale - 0.1f).coerceIn(0.6f, 1.45f)
                                                }
                                                isQuestionReplySelected -> {
                                                    questionReplyScale = (questionReplyScale - 0.1f).coerceIn(0.6f, 1.45f)
                                                }
                                                activeMusic != null -> {
                                                    selectedMusic = activeMusic.copy(
                                                        scale = (activeMusic.scale - 0.10).coerceIn(0.55, 1.45)
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("composer_selection_shrink")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Küçült", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    if (activeMusic != null) {
                                        Text(
                                            text = "%${(activeMusic.scale * 100).toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Turquoise,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            when {
                                                activeOverlay != null -> {
                                                    val idx = overlays.indexOfFirst { it.id == activeOverlay.id }
                                                    if (idx >= 0) {
                                                        overlays[idx] = activeOverlay.copy(
                                                            scale = (activeOverlay.scale + 0.15).coerceIn(0.45, 3.6)
                                                        )
                                                    }
                                                }
                                                isPollSelected -> {
                                                    pollScale = (pollScale + 0.1f).coerceIn(0.6f, 1.5f)
                                                }
                                                isQuestionBoxSelected -> {
                                                    questionBoxScale = (questionBoxScale + 0.1f).coerceIn(0.6f, 1.45f)
                                                }
                                                isQuestionReplySelected -> {
                                                    questionReplyScale = (questionReplyScale + 0.1f).coerceIn(0.6f, 1.45f)
                                                }
                                                activeMusic != null -> {
                                                    selectedMusic = activeMusic.copy(
                                                        scale = (activeMusic.scale + 0.10).coerceIn(0.55, 1.45)
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("composer_selection_grow")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Büyüt", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }

                                    if (activeOverlay?.kind == "TEXT") {
                                        TextButton(
                                            onClick = {
                                                editingTextItem = activeOverlay
                                                showTextEditorSheet = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Düzenle", color = Color.White)
                                        }
                                    } else if (isPollSelected) {
                                        TextButton(onClick = { showPollEditorSheet = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Düzenle", color = Color.White)
                                        }
                                    } else if (isQuestionBoxSelected) {
                                        TextButton(onClick = { showQuestionBoxEditorSheet = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Düzenle", color = Color.White)
                                        }
                                    } else if (activeMusic != null) {
                                        IconButton(
                                            onClick = {
                                                composerMusicError = null
                                                isComposerMusicPlaying = !isComposerMusicPlaying
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isComposerMusicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isComposerMusicPlaying) "Duraklat" else "Oynat",
                                                tint = Turquoise,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                val styles = listOf(
                                                    MusicDisplayStyle.COMPACT_CHIP,
                                                    MusicDisplayStyle.GLASS_PILL,
                                                    MusicDisplayStyle.ALBUM_CARD,
                                                    MusicDisplayStyle.MINIMAL_TEXT
                                                )
                                                val curr = safeEnum(activeMusic.displayStyle, MusicDisplayStyle.COMPACT_CHIP)
                                                val next = styles[(styles.indexOf(curr) + 1) % styles.size]
                                                selectedMusic = activeMusic.copy(displayStyle = next.name)
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Style, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Stil", color = Color.White)
                                        }
                                        TextButton(
                                            onClick = {
                                                isComposerMusicPlaying = false
                                                showMusicPickerSheet = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Ayarla", color = Color.White)
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            when {
                                                activeOverlay != null -> {
                                                    val idx = overlays.indexOfFirst { it.id == activeOverlay.id }
                                                    if (idx >= 0) {
                                                        overlays[idx] = activeOverlay.copy(x = 0.0, y = 0.0)
                                                    }
                                                }
                                                isPollSelected -> {
                                                    pollOffsetX = 0f
                                                    pollOffsetY = 0f
                                                }
                                                isQuestionBoxSelected -> {
                                                    questionBoxOffsetX = 0f
                                                    questionBoxOffsetY = 0f
                                                }
                                                isQuestionReplySelected -> {
                                                    questionReplyOffsetX = 0f
                                                    questionReplyOffsetY = 0f
                                                }
                                                activeMusic != null -> {
                                                    selectedMusic = activeMusic.copy(offsetX = 0.0, offsetY = -0.25)
                                                }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("composer_selection_center")
                                    ) {
                                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Ortala", tint = Turquoise, modifier = Modifier.size(16.dp))
                                    }

                                    if (activeOverlay != null) {
                                        if (overlays.size > 1 && overlays.lastOrNull()?.id != activeOverlay.id) {
                                            IconButton(
                                                onClick = {
                                                    val idx = overlays.indexOfFirst { it.id == activeOverlay.id }
                                                    if (idx in 0 until overlays.lastIndex) {
                                                        val item = overlays.removeAt(idx)
                                                        overlays.add(item)
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("composer_selection_bring_front")
                                            ) {
                                                Icon(Icons.Rounded.VerticalAlignTop, contentDescription = "Öne al", tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                pushUndoSnapshot()
                                                val clone = activeOverlay.copy(
                                                    id = "dup_${System.currentTimeMillis()}_${overlays.size}",
                                                    x = (activeOverlay.x + 0.06).coerceIn(-0.4, 0.4),
                                                    y = (activeOverlay.y + 0.06).coerceIn(-0.4, 0.4)
                                                )
                                                overlays.add(clone)
                                                selectedOverlayId = clone.id
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("composer_selection_duplicate")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Çoğalt", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    TextButton(
                                        onClick = {
                                            pushUndoSnapshot()
                                            when {
                                                activeOverlay != null -> {
                                                    overlays.removeAll { it.id == activeOverlay.id }
                                                    selectedOverlayId = null
                                                }
                                                isPollSelected -> {
                                                    pollQuestion = ""
                                                    pollOptions = listOf("", "")
                                                    isPollSelected = false
                                                }
                                                isQuestionBoxSelected -> {
                                                    questionBoxPrompt = ""
                                                    isQuestionBoxSelected = false
                                                }
                                                isQuestionReplySelected -> {
                                                    questionReplyPrompt = ""
                                                    questionReplyText = ""
                                                    questionReplyAuthorName = ""
                                                    isQuestionReplySelected = false
                                                }
                                                activeMusic != null -> {
                                                    isComposerMusicPlaying = false
                                                    selectedMusic = null
                                                    isMusicSelected = false
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Sil", color = Color(0xFFFF6B6B))
                                    }
                                }
                            }
                        }
                        // Bottom overlay strip on canvas (only when nothing is selected):
                        // - Text Mode: slim floating gradient swatch circles (WhatsApp/IG style)
                        // - Media Mode: clean floating caption bar ("Bir açıklama ekle...")
                        if (!isPreviewMode && !hasAnySelection) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f))
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (selectedType == StatusType.TEXT) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        STUDIO_THEME_PRESETS.forEach { preset ->
                                            val isCurrent = bgColorHex.equals(preset.bgSpec, ignoreCase = true)
                                            val presetBrush = parseStatusBackgroundBrush(preset.bgSpec)
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(if (isCurrent) 34.dp else 28.dp)
                                                    .clip(CircleShape)
                                                    .background(presetBrush)
                                                    .border(
                                                        width = if (isCurrent) 2.5.dp else 1.2.dp,
                                                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        pushUndoSnapshot()
                                                        bgColorHex = preset.bgSpec
                                                    }
                                            )
                                        }
                                        STATUS_BG_COLORS.take(10).forEach { hex ->
                                            val isCurrent = bgColorHex.equals(hex, ignoreCase = true)
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(if (isCurrent) 34.dp else 28.dp)
                                                    .clip(CircleShape)
                                                    .background(parseColorSafe(hex, PrimaryBlue))
                                                    .border(
                                                        width = if (isCurrent) 2.5.dp else 1.2.dp,
                                                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        pushUndoSnapshot()
                                                        bgColorHex = hex
                                                    }
                                            )
                                        }
                                    }
                                } else {
                                    // WhatsApp Status caption pill
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                editingTextItem = null
                                                showTextEditorSheet = true
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Black.copy(alpha = 0.56f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("status_media_caption_pill")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Text(
                                                    text = if (textCount > 0) "Yeni yazı ekle..." else "Bir açıklama ekle...",
                                                    color = Color.White.copy(alpha = 0.88f),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        // Swap media button right beside caption
                                        IconButton(
                                            onClick = {
                                                if (selectedType == StatusType.IMAGE) {
                                                    if (isGifBackground) {
                                                        gifPickerMode = StatusGifPickerMode.BACKGROUND
                                                    } else {
                                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                    }
                                                } else {
                                                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.56f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoLibrary,
                                                    contentDescription = "Medyayı değiştir",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                // 2. Iconic WhatsApp + Instagram Hybrid Bottom Share Bar
                AnimatedVisibility(visible = !isPreviewMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black)
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Primary Share Strip: [Gallery/Mode] [Audience Pill] [Circular Send Button]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Mode Switcher Pills (Yazı / Foto / Video)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 3.dp)
                                ) {
                                    // Text mode pill
                                    Surface(
                                        onClick = {
                                            selectedType = StatusType.TEXT
                                            isGifBackground = false
                                            selectedMediaUrl = null
                                            durationSec = durationSec.coerceIn(3f, 30f)
                                        },
                                        shape = CircleShape,
                                        color = if (selectedType == StatusType.TEXT) Color.White else Color.Transparent,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Aa",
                                                color = if (selectedType == StatusType.TEXT) Color.Black else Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                    // Photo picker pill
                                    Surface(
                                        onClick = {
                                            selectedType = StatusType.IMAGE
                                            isGifBackground = false
                                            mediaContentScaleFit = false
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        shape = CircleShape,
                                        color = if (selectedType == StatusType.IMAGE && !isGifBackground) Color.White else Color.Transparent,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = strings.photo,
                                                tint = if (selectedType == StatusType.IMAGE && !isGifBackground) Color.Black else Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    // Video picker pill
                                    Surface(
                                        onClick = {
                                            selectedType = StatusType.VIDEO
                                            isGifBackground = false
                                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        },
                                        shape = CircleShape,
                                        color = if (selectedType == StatusType.VIDEO) Color.White else Color.Transparent,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = strings.video,
                                                tint = if (selectedType == StatusType.VIDEO) Color.Black else Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Center Audience Pill (Instagram "Hikayen / Yakın Arkadaşlar" style)
                            Surface(
                                onClick = { showStudioSettingsSheet = true },
                                shape = RoundedCornerShape(999.dp),
                                color = if (privacy == StatusPrivacy.CLOSE_FRIENDS) {
                                    Color(0xFF10B981).copy(alpha = 0.24f)
                                } else {
                                    Color.White.copy(alpha = 0.14f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (privacy == StatusPrivacy.CLOSE_FRIENDS) {
                                        Color(0xFF10B981).copy(alpha = 0.65f)
                                    } else {
                                        Color.White.copy(alpha = 0.16f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    val privacyIcon = when (privacy) {
                                        StatusPrivacy.PUBLIC -> Icons.Rounded.Public
                                        StatusPrivacy.FOLLOWERS -> Icons.Rounded.Group
                                        StatusPrivacy.CLOSE_FRIENDS -> Icons.Rounded.Favorite
                                    }
                                    Icon(
                                        imageVector = privacyIcon,
                                        contentDescription = null,
                                        tint = if (privacy == StatusPrivacy.CLOSE_FRIENDS) Color(0xFF34D399) else Turquoise,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val privacyText = if (privacy == StatusPrivacy.CLOSE_FRIENDS && selectedAudienceUids.isNotEmpty()) {
                                        "${privacy.label} (${selectedAudienceUids.size})"
                                    } else {
                                        privacy.label
                                    }
                                    Text(
                                        text = "$privacyText • ${durationSec.toInt()}sn",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Iconic WhatsApp/IG Circular Publish Button
                            val sendBg = if (canPublish && !isPublishing) {
                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                            } else {
                                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.18f)))
                            }
                            Surface(
                                onClick = triggerPublish,
                                enabled = canPublish && !isPublishing,
                                shape = CircleShape,
                                color = Color.Transparent,
                                shadowElevation = if (canPublish && !isPublishing) 6.dp else 0.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("status_publish_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(sendBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isPublishing) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = strings.publish,
                                            tint = if (canPublish) Color.White else Color.White.copy(alpha = 0.42f),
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

    // Add / Edit Text Overlay Sheet
    if (showTextEditorSheet) {
        StatusTextOverlayEditorSheet(
            initialItem = editingTextItem,
            previewBgColorHex = bgColorHex,
            candidateProfiles = candidateProfiles,
            onSave = { saved ->
                pushUndoSnapshot()
                val idx = overlays.indexOfFirst { it.id == saved.id }
                if (idx >= 0) {
                    overlays[idx] = saved
                } else {
                    val staggerY = ((overlays.size % 5) - 2) * 0.08
                    overlays.add(saved.copy(y = staggerY))
                }
                selectedOverlayId = saved.id
                isPollSelected = false
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                isMusicSelected = false
                showTextEditorSheet = false
            },
            onDismiss = { showTextEditorSheet = false }
        )
    }

    if (showTagPeopleSheet) {
        val currentTaggedHandles = overlays
            .filter { it.kind == "MENTION" }
            .map { MentionAndPresenceUtils.normalizeUsername(it.text) }
            .toSet()
        StatusTagPeopleSheet(
            candidates = candidateProfiles,
            selectedHandles = currentTaggedHandles,
            onToggleUser = { user ->
                pushUndoSnapshot()
                val handle = user.username.trim().ifBlank { return@StatusTagPeopleSheet }
                val normalized = MentionAndPresenceUtils.normalizeUsername(handle)
                val existingIdx = overlays.indexOfFirst {
                    it.kind == "MENTION" && MentionAndPresenceUtils.normalizeUsername(it.text) == normalized
                }
                if (existingIdx >= 0) {
                    val removedId = overlays[existingIdx].id
                    overlays.removeAt(existingIdx)
                    if (selectedOverlayId == removedId) selectedOverlayId = null
                } else {
                    val staggerY = ((overlays.count { it.kind == "MENTION" } % 4) - 1.5) * 0.09
                    val newTag = StatusOverlayItem(
                        id = "mention_${user.uid}",
                        kind = "MENTION",
                        text = "@$handle",
                        fontSizeSp = 17L,
                        textColorHex = "#FFFFFF",
                        bgColorHex = "#1D4ED8",
                        x = 0.0,
                        y = staggerY.coerceIn(-0.32, 0.32),
                        scale = 1.0
                    )
                    overlays.add(newTag)
                    selectedOverlayId = newTag.id
                    isPollSelected = false
                    isQuestionBoxSelected = false
                    isQuestionReplySelected = false
                    isMusicSelected = false
                }
            },
            onDismiss = { showTagPeopleSheet = false }
        )
    }

    // Searchable Emoji Sticker Picker Sheet
    if (showEmojiPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEmojiPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            properties = nonDismissingModalSheetProperties()
        ) {
            ModalSheetImeBackHandler(onDismiss = { showEmojiPickerSheet = false })
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.62f)
                    .heightIn(min = 240.dp, max = 420.dp)
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Duruma Emoji Ekle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showEmojiPickerSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }
                SearchableEmojiPickerContent(
                    onEmojiSelected = { emoji ->
                        pushUndoSnapshot()
                        val staggerX = (((overlays.size % 3) - 1) * 0.12)
                        val staggerY = (((overlays.size % 4) - 1.5) * 0.10)
                        val newItem = StatusOverlayItem(
                            id = "em_${System.currentTimeMillis()}_${overlays.size}",
                            kind = "EMOJI",
                            text = emoji,
                            fontSizeSp = 40L,
                            x = staggerX,
                            y = staggerY,
                            scale = 1.0
                        )
                        overlays.add(newItem)
                        selectedOverlayId = newItem.id
                        isPollSelected = false
                        showEmojiPickerSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    if (showStickerSheet) {
        StatusStickerTemplateSheet(
            onSelectSticker = { sticker ->
                pushUndoSnapshot()
                val staggerY = ((overlays.size % 5) - 2) * 0.08
                overlays.add(sticker.copy(y = staggerY))
                selectedOverlayId = sticker.id
                isPollSelected = false
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                isMusicSelected = false
            },
            onOpenQuestionBox = { showQuestionBoxEditorSheet = true },
            hasQuestionBox = hasQuestionBox,
            onDismiss = { showStickerSheet = false }
        )
    }

    if (showQuestionBoxEditorSheet) {
        StatusQuestionBoxEditorSheet(
            initialPrompt = questionBoxPrompt,
            onSave = { prompt ->
                pushUndoSnapshot()
                questionBoxPrompt = prompt
                isQuestionBoxSelected = true
                isQuestionReplySelected = false
                isPollSelected = false
                selectedOverlayId = null
                isMusicSelected = false
                showQuestionBoxEditorSheet = false
            },
            onRemove = {
                pushUndoSnapshot()
                questionBoxPrompt = ""
                isQuestionBoxSelected = false
                showQuestionBoxEditorSheet = false
            },
            onDismiss = { showQuestionBoxEditorSheet = false }
        )
    }

    // Poll Creator / Editor Sheet
    if (showPollEditorSheet) {
        StatusPollEditorSheet(
            initialQuestion = pollQuestion,
            initialOptions = pollOptions,
            onSave = { q, opts ->
                pushUndoSnapshot()
                pollQuestion = q
                pollOptions = opts
                isPollSelected = true
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                selectedOverlayId = null
                showPollEditorSheet = false
            },
            onRemove = {
                pushUndoSnapshot()
                pollQuestion = ""
                pollOptions = listOf("", "")
                isPollSelected = false
                showPollEditorSheet = false
            },
            onDismiss = { showPollEditorSheet = false }
        )
    }

    // Unified Status Settings Sheet
    if (showStudioSettingsSheet) {
        StatusStudioSettingsSheet(
            bgColorHex = bgColorHex,
            onSelectBgColor = {
                pushUndoSnapshot()
                bgColorHex = it
            },
            durationSec = durationSec,
            maxDurationSec = maxDurationSec,
            selectedType = selectedType,
            onDurationChange = { durationSec = it },
            privacy = privacy,
            onPrivacyChange = { privacy = it },
            followerUids = followerUids,
            candidateProfiles = candidateProfiles,
            selectedAudienceUids = selectedAudienceUids,
            onSelectedAudienceChange = { selectedAudienceUids = it },
            allowShare = allowShare,
            onAllowShareChange = { allowShare = it },
            hasCanvasAdjustments = hasCanvasAdjustments,
            onResetCanvas = resetAllTransforms,
            onDismiss = { showStudioSettingsSheet = false }
        )
    }

    if (showMusicPickerSheet) {
        YouTubeMusicPickerSheet(
            initialMusic = selectedMusic,
            statusDurationSec = durationSec.toInt().coerceIn(3, maxDurationSec),
            onSelectMusic = { track ->
                composerMusicError = null
                selectedMusic = track
                isMusicSelected = true
                selectedOverlayId = null
                isPollSelected = false
                isComposerMusicPlaying = true
            },
            onRemoveMusic = {
                composerMusicError = null
                isComposerMusicPlaying = false
                isMusicSelected = false
                selectedMusic = null
            },
            onDismiss = { showMusicPickerSheet = false }
        )
    }

    if (showTemplateSheet) {
        StatusDesignTemplateSheet(
            onApplyTemplate = { tpl ->
                pushUndoSnapshot()
                if (selectedType == StatusType.VIDEO) {
                    selectedType = StatusType.TEXT
                    selectedMediaUrl = null
                    isGifBackground = false
                }
                bgColorHex = tpl.bgHex
                overlays.clear()
                overlays.addAll(tpl.overlays)
                selectedOverlayId = tpl.overlays.firstOrNull()?.id
                if (tpl.pollQuestion.isNotBlank() && tpl.pollOptions.size >= 2) {
                    pollQuestion = tpl.pollQuestion
                    pollOptions = tpl.pollOptions
                    pollOffsetX = 0f
                    pollOffsetY = 0.08f
                    pollScale = 1f
                } else {
                    pollQuestion = ""
                    pollOptions = listOf("", "")
                }
                if (tpl.questionBoxPrompt.isNotBlank()) {
                    questionBoxPrompt = tpl.questionBoxPrompt
                    questionBoxOffsetX = 0f
                    questionBoxOffsetY = 0.14f
                    questionBoxScale = 1f
                } else {
                    questionBoxPrompt = ""
                }
                isPollSelected = false
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                isMusicSelected = false
            },
            onDismiss = { showTemplateSheet = false }
        )
    }

    if (showLayersSheet) {
        StatusLayersSheet(
            overlays = overlays.toList(),
            selectedOverlayId = selectedOverlayId,
            hasPoll = hasPoll,
            pollQuestion = pollQuestion,
            isPollSelected = isPollSelected,
            hasQuestionBox = hasQuestionBox,
            questionBoxPrompt = questionBoxPrompt,
            isQuestionBoxSelected = isQuestionBoxSelected,
            hasQuestionReply = hasQuestionReply,
            questionReplyText = questionReplyText,
            isQuestionReplySelected = isQuestionReplySelected,
            hasMusic = selectedMusic != null,
            musicTitle = selectedMusic?.title.orEmpty(),
            isMusicSelected = isMusicSelected,
            onSelectOverlay = { id ->
                selectedOverlayId = id
                isPollSelected = false
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                isMusicSelected = false
            },
            onEditOverlay = { item ->
                editingTextItem = item
                showTextEditorSheet = true
            },
            onBringOverlayFront = { id ->
                val idx = overlays.indexOfFirst { it.id == id }
                if (idx in 0 until overlays.lastIndex) {
                    val moved = overlays.removeAt(idx)
                    overlays.add(moved)
                }
                selectedOverlayId = id
            },
            onDuplicateOverlay = { item ->
                pushUndoSnapshot()
                val clone = item.copy(
                    id = "dup_${System.currentTimeMillis()}_${overlays.size}",
                    x = (item.x + 0.06).coerceIn(-0.4, 0.4),
                    y = (item.y + 0.06).coerceIn(-0.4, 0.4)
                )
                overlays.add(clone)
                selectedOverlayId = clone.id
            },
            onDeleteOverlay = { id ->
                pushUndoSnapshot()
                overlays.removeAll { it.id == id }
                if (selectedOverlayId == id) selectedOverlayId = null
            },
            onSelectPoll = {
                isPollSelected = true
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                selectedOverlayId = null
                isMusicSelected = false
            },
            onEditPoll = { showPollEditorSheet = true },
            onDeletePoll = {
                pushUndoSnapshot()
                pollQuestion = ""
                pollOptions = listOf("", "")
                isPollSelected = false
            },
            onSelectQuestionBox = {
                isQuestionBoxSelected = true
                isQuestionReplySelected = false
                isPollSelected = false
                selectedOverlayId = null
                isMusicSelected = false
            },
            onEditQuestionBox = { showQuestionBoxEditorSheet = true },
            onDeleteQuestionBox = {
                pushUndoSnapshot()
                questionBoxPrompt = ""
                isQuestionBoxSelected = false
            },
            onSelectQuestionReply = {
                isQuestionReplySelected = true
                isQuestionBoxSelected = false
                isPollSelected = false
                selectedOverlayId = null
                isMusicSelected = false
            },
            onDeleteQuestionReply = {
                pushUndoSnapshot()
                questionReplyPrompt = ""
                questionReplyText = ""
                questionReplyAuthorName = ""
                isQuestionReplySelected = false
            },
            onSelectMusic = {
                isMusicSelected = true
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                selectedOverlayId = null
                isPollSelected = false
            },
            onEditMusic = {
                isComposerMusicPlaying = false
                showMusicPickerSheet = true
            },
            onDeleteMusic = {
                isComposerMusicPlaying = false
                selectedMusic = null
                isMusicSelected = false
            },
            onDismiss = { showLayersSheet = false }
        )
    }

    if (showStickerTraySheet) {
        val mentionCount = overlays.count { it.kind == "MENTION" }
        StoryStickerTraySheet(
            totalLayerCount = totalLayerCount,
            hasPoll = hasPoll,
            hasQuestionBox = hasQuestionBox,
            hasMusic = selectedMusic != null,
            mentionCount = mentionCount,
            hasAdjustments = hasCanvasAdjustments,
            onDismiss = { showStickerTraySheet = false },
            onSelectMention = {
                showStickerTraySheet = false
                showTagPeopleSheet = true
            },
            onSelectPoll = {
                showStickerTraySheet = false
                showPollEditorSheet = true
            },
            onSelectQuestion = {
                showStickerTraySheet = false
                showQuestionBoxEditorSheet = true
            },
            onSelectMusic = {
                showStickerTraySheet = false
                isComposerMusicPlaying = false
                showMusicPickerSheet = true
            },
            onSelectGifSticker = {
                showStickerTraySheet = false
                gifPickerMode = StatusGifPickerMode.STICKER
            },
            onSelectGifBackground = {
                showStickerTraySheet = false
                gifPickerMode = StatusGifPickerMode.BACKGROUND
            },
            onSelectEmoji = {
                showStickerTraySheet = false
                showEmojiPickerSheet = true
            },
            onSelectReadyStickers = {
                showStickerTraySheet = false
                showStickerSheet = true
            },
            onSelectTemplates = {
                showStickerTraySheet = false
                showTemplateSheet = true
            },
            onOpenLayers = {
                showStickerTraySheet = false
                showLayersSheet = true
            },
            onOpenPreview = {
                showStickerTraySheet = false
                selectedOverlayId = null
                isPollSelected = false
                isQuestionBoxSelected = false
                isQuestionReplySelected = false
                isMusicSelected = false
                isPreviewMode = true
            },
            onResetTransforms = {
                showStickerTraySheet = false
                resetAllTransforms()
            }
        )
    }

    gifPickerMode?.let { activeMode ->
        StatusGifPickerSheet(
            mode = activeMode,
            onSelectGif = { overlayValue, bgDataUrl ->
                if (activeMode == StatusGifPickerMode.BACKGROUND) {
                    selectedType = StatusType.IMAGE
                    isGifBackground = true
                    selectedMediaUrl = bgDataUrl
                    durationSec = durationSec.coerceIn(3f, 30f)
                    mediaScale = 1f
                    mediaOffsetX = 0f
                    mediaOffsetY = 0f
                } else {
                    val staggerX = (((overlays.size % 3) - 1) * 0.12)
                    val staggerY = (((overlays.size % 4) - 1.5) * 0.10)
                    val gifOverlay = StatusOverlayItem(
                        id = "gif_${System.currentTimeMillis()}_${overlays.size}",
                        kind = "GIF",
                        text = overlayValue,
                        fontSizeSp = 24L,
                        x = staggerX,
                        y = staggerY,
                        scale = 1.0
                    )
                    overlays.add(gifOverlay)
                    selectedOverlayId = gifOverlay.id
                    isPollSelected = false
                    isMusicSelected = false
                }
            },
            onDismiss = { gifPickerMode = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryStickerTraySheet(
    totalLayerCount: Int,
    hasPoll: Boolean,
    hasQuestionBox: Boolean,
    hasMusic: Boolean,
    mentionCount: Int,
    hasAdjustments: Boolean,
    onDismiss: () -> Unit,
    onSelectMention: () -> Unit,
    onSelectPoll: () -> Unit,
    onSelectQuestion: () -> Unit,
    onSelectMusic: () -> Unit,
    onSelectGifSticker: () -> Unit,
    onSelectGifBackground: () -> Unit,
    onSelectEmoji: () -> Unit,
    onSelectReadyStickers: () -> Unit,
    onSelectTemplates: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenPreview: () -> Unit,
    onResetTransforms: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF151922),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Çıkartmalar ve Araçlar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White.copy(alpha = 0.8f))
                }
            }

            // Signature Instagram-style interactive sticker pills row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IgStickerChip(
                    icon = Icons.Rounded.AlternateEmail,
                    label = if (mentionCount > 0) "BAHSET ($mentionCount)" else "BAHSET",
                    gradient = listOf(Color(0xFFF97316), Color(0xFFEC4899)),
                    onClick = onSelectMention,
                    modifier = Modifier.weight(1f).testTag("status_tag_people_button")
                )
                IgStickerChip(
                    icon = Icons.Rounded.Poll,
                    label = "ANKET",
                    gradient = listOf(Color(0xFF2563EB), Color(0xFF06B6D4)),
                    isActive = hasPoll,
                    onClick = onSelectPoll,
                    modifier = Modifier.weight(1f).testTag("status_add_poll_button")
                )
            }

            // Row 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IgStickerChip(
                    icon = Icons.Rounded.Quiz,
                    label = "SORULAR",
                    gradient = listOf(Color(0xFF7C3AED), Color(0xFFC026D3)),
                    isActive = hasQuestionBox,
                    onClick = onSelectQuestion,
                    modifier = Modifier.weight(1f).testTag("status_add_question_box_button")
                )
                IgStickerChip(
                    icon = Icons.Rounded.MusicNote,
                    label = "MÜZİK",
                    gradient = listOf(Color(0xFF0EA5E9), Color(0xFF10B981)),
                    isActive = hasMusic,
                    onClick = onSelectMusic,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IgStickerChip(
                    icon = Icons.Rounded.GifBox,
                    label = "GIF",
                    gradient = listOf(Color(0xFF14B8A6), Color(0xFF3B82F6)),
                    onClick = onSelectGifSticker,
                    modifier = Modifier.weight(1f).testTag("status_add_gif_button")
                )
                IgStickerChip(
                    icon = Icons.Rounded.EmojiEmotions,
                    label = "EMOJİ",
                    gradient = listOf(Color(0xFFF59E0B), Color(0xFFEF4444)),
                    onClick = onSelectEmoji,
                    modifier = Modifier.weight(1f).testTag("status_add_emoji_button")
                )
            }

            // Quick creator actions grid
            Text(
                text = "DİĞER ARAÇLAR",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.52f),
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioToolTile(
                    label = "Çıkartma",
                    icon = Icons.Rounded.Style,
                    accentColor = Turquoise,
                    onClick = onSelectReadyStickers,
                    modifier = Modifier.width(74.dp)
                )
                StudioToolTile(
                    label = "Şablon",
                    icon = Icons.Rounded.AutoAwesome,
                    accentColor = Color(0xFF38BDF8),
                    onClick = onSelectTemplates,
                    modifier = Modifier.width(72.dp).testTag("status_open_templates_button")
                )
                StudioToolTile(
                    label = "GIF Fon",
                    icon = Icons.Rounded.GifBox,
                    accentColor = Color(0xFFA78BFA),
                    onClick = onSelectGifBackground,
                    modifier = Modifier.width(74.dp).testTag("status_mode_gif_tab")
                )
                StudioToolTile(
                    label = "Katman",
                    icon = Icons.Rounded.Layers,
                    accentColor = PrimaryBlue,
                    badgeText = if (totalLayerCount > 0) totalLayerCount.toString() else null,
                    isActive = totalLayerCount > 0,
                    onClick = onOpenLayers,
                    modifier = Modifier.width(74.dp).testTag("status_studio_tab_layers")
                )
                StudioToolTile(
                    label = "Önizle",
                    icon = Icons.Rounded.Visibility,
                    accentColor = Turquoise,
                    onClick = onOpenPreview,
                    modifier = Modifier.width(72.dp).testTag("status_composer_preview_toggle")
                )
                if (hasAdjustments) {
                    StudioToolTile(
                        label = "Sıfırla",
                        icon = Icons.Rounded.RestartAlt,
                        accentColor = Color(0xFFFCA5A5),
                        onClick = onResetTransforms,
                        modifier = Modifier.width(72.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun IgStickerChip(
    icon: ImageVector,
    label: String,
    gradient: List<Color>,
    isActive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = if (isActive) BorderStroke(2.dp, Turquoise) else null,
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = Color(0xFF0F172A),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CanvasQuickStartPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = Turquoise
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
        modifier = modifier.height(48.dp)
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
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = if (selected) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (selected) Brush.horizontalGradient(listOf(PrimaryBlue, Turquoise.copy(alpha = 0.90f)))
                    else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.05f)))
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.76f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun StudioToolTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean = false,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) accentColor.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.10f)
        ),
        modifier = modifier.height(64.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 5.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A0F1A)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusTagPeopleSheet(
    candidates: List<PublicProfile>,
    selectedHandles: Set<String>,
    onToggleUser: (PublicProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(candidates, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) candidates
        else candidates.filter {
            it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kişi Etiketle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Etiketlenen kişilere durum paylaşıldığında mesaj gider",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Kullanıcı adı veya isim ara...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_tag_people_search_input")
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (candidates.isEmpty()) "Etiketlenebilecek kullanıcı yok." else "Aramayla eşleşen kişi bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 290.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.uid }) { user ->
                        val isTagged = MentionAndPresenceUtils.normalizeUsername(user.username) in selectedHandles
                        Surface(
                            onClick = { onToggleUser(user) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isTagged) {
                                PrimaryBlue.copy(alpha = 0.11f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            border = BorderStroke(
                                width = if (isTagged) 1.2.dp else 0.7.dp,
                                color = if (isTagged) {
                                    PrimaryBlue.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(user.photoUrl, user.displayName, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        VerifiedAccountBadge(username = user.username, iconSize = 15.dp)
                                    }
                                    Text(
                                        text = "@${user.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isTagged) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Etiketlendi",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AlternateEmail,
                                        contentDescription = "Etiketle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("status_tag_people_done_button")
            ) {
                Text(
                    text = if (selectedHandles.isNotEmpty()) "Tamam (${selectedHandles.size} kişi)" else "Tamam",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

