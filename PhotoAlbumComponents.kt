package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.util.MediaAlbumMeta
import com.example.core.util.PendingPhotoAlbumUpload
import com.example.core.util.PendingPhotoUploadStatus
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.launch

data class PhotoAlbumViewerItem(
    val id: String,
    val mediaUrl: String,
    val mediaName: String,
    val caption: String = "",
    val aspectRatio: Float = 1f,
    val canDelete: Boolean = false
)

/**
 * Horizontal preview tray shown above the composer bar when the user has selected
 * one or more photos to send as a grouped album.
 */
@Composable
fun PhotoAlbumSelectionBar(
    selectedUris: List<Uri>,
    maxPhotos: Int = MediaAlbumMeta.MAX_ALBUM_PHOTOS,
    onRemoveAt: (Int) -> Unit,
    onAddMore: () -> Unit,
    onOpenCamera: (() -> Unit)? = null,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("photo_album_selection_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PrimaryBlue.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${selectedUris.size} fotoğraf seçildi",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (selectedUris.size >= maxPhotos) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Maks. $maxPhotos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("photo_album_clear_all_button")
                ) {
                    Text(
                        text = "Temizle",
                        style = MaterialTheme.typography.labelMedium,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(
                    items = selectedUris,
                    key = { index, uri -> "${index}_${uri}" }
                ) { index, uri ->
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(12.dp)
                            )
                            .testTag("selected_album_photo_$index")
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(uri)
                                .size(220)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Seçili fotoğraf ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Index badge
                        Surface(
                            shape = CircleShape,
                            color = PrimaryBlue,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                                .size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${index + 1}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        // 48.dp touch target remove button anchored top-end
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .minimumInteractiveComponentSize()
                                .clickable { onRemoveAt(index) }
                                .padding(4.dp)
                                .testTag("remove_selected_album_photo_$index"),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Fotoğrafı kaldır",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedUris.size < maxPhotos) {
                    item(key = "add_more_gallery") {
                        Surface(
                            onClick = onAddMore,
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryBlue.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("photo_album_add_more_button")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Fotoğraf ekle",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Ekle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (onOpenCamera != null) {
                        item(key = "add_from_camera") {
                            Surface(
                                onClick = onOpenCamera,
                                shape = RoundedCornerShape(12.dp),
                                color = Turquoise.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.38f)),
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("photo_album_add_camera_button")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Kameradan çek",
                                        tint = Turquoise,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Kamera",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Turquoise,
                                        fontWeight = FontWeight.SemiBold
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

/**
 * In-feed progress and retry bubble for an active or failed multi-photo upload.
 */
@Composable
fun PhotoAlbumUploadBubble(
    upload: PendingPhotoAlbumUpload,
    onRetryFailed: () -> Unit,
    onDismiss: () -> Unit,
    alignEnd: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasFailure = upload.hasFailures
    val tintColor = if (hasFailure) ErrorRed else PrimaryBlue

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (hasFailure) {
                ErrorRed.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = BorderStroke(1.dp, tintColor.copy(alpha = 0.32f)),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth(0.84f)
                .testTag("photo_album_upload_bubble_${upload.albumId}")
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (hasFailure) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (hasFailure) {
                        Text(
                            text = "${upload.failedCount}/${upload.totalCount} fotoğraf yüklenemedi",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        // "fotoğraf yükleniyor/gönderiliyor" yazısı kaldırıldı (v2.4.0)
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { upload.progressFraction },
                    color = tintColor,
                    trackColor = tintColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(upload.photos.take(6)) { _, photo ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(photo.localUri)
                                    .size(128)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            val overlayColor = when (photo.status) {
                                PendingPhotoUploadStatus.UPLOADED -> Turquoise.copy(alpha = 0.35f)
                                PendingPhotoUploadStatus.FAILED -> ErrorRed.copy(alpha = 0.55f)
                                PendingPhotoUploadStatus.UPLOADING -> Color.Black.copy(alpha = 0.35f)
                                PendingPhotoUploadStatus.PENDING -> Color.Black.copy(alpha = 0.45f)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(overlayColor),
                                contentAlignment = Alignment.Center
                            ) {
                                when (photo.status) {
                                    PendingPhotoUploadStatus.UPLOADING -> {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    PendingPhotoUploadStatus.FAILED -> {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = "Hata",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    if (upload.photos.size > 6) {
                        item {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${upload.photos.size - 6}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (upload.caption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = upload.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasFailure) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("photo_album_dismiss_button_${upload.albumId}")
                        ) {
                            Text("Kaldır", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = onRetryFailed,
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("photo_album_retry_button_${upload.albumId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Responsive rounded photo collage grid supporting:
 * - 1 photo: single layout preserving aspect ratio (clamped safely)
 * - 2 photos: 2 equal side-by-side tiles
 * - 3 photos: 1 large left photo + 2 stacked right photos
 * - 4 photos: 2×2 grid
 * - >4 photos: 2×2 grid of first 4 photos with `+N` overflow overlay on the 4th tile
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoAlbumCollageGrid(
    photos: List<PhotoAlbumViewerItem>,
    onOpenPhoto: (Int) -> Unit,
    onLongClick: (() -> Unit)? = null,
    cornerRadius: Dp = 14.dp,
    gap: Dp = 2.5.dp,
    modifier: Modifier = Modifier
) {
    if (photos.isEmpty()) return
    val shape = RoundedCornerShape(cornerRadius)
    val overflow = MediaAlbumMeta.overflowCount(photos.size)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.08f))
            .testTag("photo_album_collage_${photos.size}")
    ) {
        when (photos.size) {
            1 -> {
                val p = photos[0]
                val safeRatio = p.aspectRatio.coerceIn(0.68f, 1.85f)
                AlbumGridTile(
                    photo = p,
                    contentDescription = "Fotoğraf",
                    overflowCount = 0,
                    onClick = { onOpenPhoto(0) },
                    onLongClick = onLongClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(safeRatio)
                )
            }
            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    AlbumGridTile(
                        photo = photos[0],
                        contentDescription = "Fotoğraf 1/2",
                        overflowCount = 0,
                        onClick = { onOpenPhoto(0) },
                        onLongClick = onLongClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    AlbumGridTile(
                        photo = photos[1],
                        contentDescription = "Fotoğraf 2/2",
                        overflowCount = 0,
                        onClick = { onOpenPhoto(1) },
                        onLongClick = onLongClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            3 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    AlbumGridTile(
                        photo = photos[0],
                        contentDescription = "Fotoğraf 1/3",
                        overflowCount = 0,
                        onClick = { onOpenPhoto(0) },
                        onLongClick = onLongClick,
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        AlbumGridTile(
                            photo = photos[1],
                            contentDescription = "Fotoğraf 2/3",
                            overflowCount = 0,
                            onClick = { onOpenPhoto(1) },
                            onLongClick = onLongClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        AlbumGridTile(
                            photo = photos[2],
                            contentDescription = "Fotoğraf 3/3",
                            overflowCount = 0,
                            onClick = { onOpenPhoto(2) },
                            onLongClick = onLongClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(256.dp),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        AlbumGridTile(
                            photo = photos[0],
                            contentDescription = "Fotoğraf 1/${photos.size}",
                            overflowCount = 0,
                            onClick = { onOpenPhoto(0) },
                            onLongClick = onLongClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        AlbumGridTile(
                            photo = photos[1],
                            contentDescription = "Fotoğraf 2/${photos.size}",
                            overflowCount = 0,
                            onClick = { onOpenPhoto(1) },
                            onLongClick = onLongClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        AlbumGridTile(
                            photo = photos[2],
                            contentDescription = "Fotoğraf 3/${photos.size}",
                            overflowCount = 0,
                            onClick = { onOpenPhoto(2) },
                            onLongClick = onLongClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        AlbumGridTile(
                            photo = photos[3],
                            contentDescription = if (overflow > 0) {
                                "Fotoğraf 4/${photos.size}, +$overflow daha"
                            } else {
                                "Fotoğraf 4/${photos.size}"
                            },
                            overflowCount = overflow,
                            onClick = { onOpenPhoto(3) },
                            onLongClick = onLongClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumGridTile(
    photo: PhotoAlbumViewerItem,
    contentDescription: String,
    overflowCount: Int,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.08f))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(photo.mediaUrl)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (overflowCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .testTag("photo_album_overflow_badge"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$overflowCount",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Fullscreen swipeable photo album viewer supporting mobile & wide/desktop screens,
 * live counter (`3/10`), pinch-to-zoom, optional download/forward, and authorized
 * single-photo deletion with confirmation dialog.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoAlbumFullscreenViewerDialog(
    photos: List<PhotoAlbumViewerItem>,
    initialIndex: Int,
    albumCaption: String = "",
    isDownloading: Boolean = false,
    onDismiss: () -> Unit,
    onDeletePhoto: (PhotoAlbumViewerItem) -> Unit,
    onDownloadPhoto: ((PhotoAlbumViewerItem) -> Unit)? = null,
    onForwardPhoto: ((PhotoAlbumViewerItem) -> Unit)? = null
) {
    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val safeInitial = initialIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { photos.size }
    )
    val scope = rememberCoroutineScope()
    var pendingDeletePhoto by remember { mutableStateOf<PhotoAlbumViewerItem?>(null) }

    LaunchedEffect(photos.size) {
        if (photos.isEmpty()) {
            onDismiss()
        } else if (pagerState.currentPage >= photos.size) {
            pagerState.scrollToPage((photos.size - 1).coerceAtLeast(0))
        }
    }

    val currentIndex = pagerState.currentPage.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val currentPhoto = photos[currentIndex]
    val activeCaption = currentPhoto.caption.ifBlank { albumCaption }

    Dialog(
        onDismissRequest = onDismiss,
        properties = nonDismissingDialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureFullscreenDialogWindow(
            lightStatusBars = false,
            lightNavigationBars = false
        )
        DialogImeBackHandler(onDismiss = onDismiss)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .safeDrawingPadding()
                .testTag("photo_album_fullscreen_viewer")
        ) {
            val isWideScreen = maxWidth >= 600.dp

            val thumbListState = rememberLazyListState()
            var currentPageZoomed by remember(currentPhoto.id) { mutableStateOf(false) }

            LaunchedEffect(currentIndex, photos.size) {
                if (photos.size > 1) {
                    thumbListState.animateScrollToItem(currentIndex.coerceIn(0, photos.lastIndex))
                }
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !currentPageZoomed,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("photo_album_pager")
            ) { page ->
                val item = photos[page]
                var zoomScale by remember(item.id) { mutableFloatStateOf(1f) }
                var panOffset by remember(item.id) { mutableStateOf(Offset.Zero) }
                val zoomAnim = remember(item.id) { Animatable(1f) }

                LaunchedEffect(pagerState.currentPage) {
                    if (page != pagerState.currentPage && (zoomScale != 1f || panOffset != Offset.Zero)) {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                    if (page == pagerState.currentPage) {
                        currentPageZoomed = zoomScale > 1.04f
                    }
                }

                LaunchedEffect(zoomScale) {
                    if (page == pagerState.currentPage) {
                        currentPageZoomed = zoomScale > 1.04f
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(item.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    val target = if (zoomScale > 1.25f) 1f else 2.5f
                                    scope.launch {
                                        zoomAnim.snapTo(zoomScale)
                                        zoomAnim.animateTo(target, tween(200)) {
                                            zoomScale = value
                                            if (value <= 1.04f) {
                                                panOffset = Offset.Zero
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        .pointerInput(item.id) {
                            // Only consume drag/pinch when pinching (2+ pointers) or already zoomed,
                            // so single-finger horizontal swipes pass directly to HorizontalPager.
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val activePointers = event.changes.count { it.pressed }
                                    val isPinching = activePointers >= 2
                                    val isZoomed = zoomScale > 1.04f
                                    if (isPinching || isZoomed) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                                        if (nextScale > 1.02f) {
                                            val maxOffsetX = (size.width * (nextScale - 1f)) / 2f
                                            val maxOffsetY = (size.height * (nextScale - 1f)) / 2f
                                            zoomScale = nextScale
                                            panOffset = Offset(
                                                x = (panOffset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                                y = (panOffset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                            )
                                        } else {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        }
                                        if (isPinching || panChange != Offset.Zero) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(item.mediaUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Fotoğraf ${page + 1}/${photos.size}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = if (isWideScreen) 72.dp else 12.dp,
                                vertical = 72.dp
                            )
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    )
                }
            }

            // Wide-screen / desktop left-right navigation arrows
            if (isWideScreen && photos.size > 1) {
                AnimatedVisibility(
                    visible = currentIndex > 0,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                ) {
                    Surface(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((currentIndex - 1).coerceAtLeast(0))
                            }
                        },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("photo_album_prev_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Önceki fotoğraf",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = currentIndex < photos.lastIndex,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                ) {
                    Surface(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((currentIndex + 1).coerceAtMost(photos.lastIndex))
                            }
                        },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("photo_album_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Sonraki fotoğraf",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Top overlay toolbar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("photo_album_viewer_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.testTag("photo_album_viewer_counter")
                ) {
                    Text(
                        text = "${currentIndex + 1}/${photos.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onForwardPhoto != null) {
                        Surface(
                            onClick = { onForwardPhoto(currentPhoto) },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_album_viewer_forward_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                                    contentDescription = "İlet",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    if (onDownloadPhoto != null) {
                        Surface(
                            onClick = { if (!isDownloading) onDownloadPhoto(currentPhoto) },
                            enabled = !isDownloading,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_album_viewer_download_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        color = Turquoise,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Galeriye indir",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (currentPhoto.canDelete) {
                        Surface(
                            onClick = { pendingDeletePhoto = currentPhoto },
                            shape = CircleShape,
                            color = ErrorRed.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_album_viewer_delete_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Fotoğrafı sil",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Bottom caption + thumbnail strip for quick jumping when multiple photos exist
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeCaption.isNotBlank()) {
                    Text(
                        text = activeCaption,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .padding(bottom = if (photos.size > 1) 10.dp else 0.dp)
                    )
                }

                if (photos.size > 1) {
                    LazyRow(
                        state = thumbListState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(photos, key = { _, p -> p.id }) { idx, p ->
                            val selected = idx == currentIndex
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(if (selected) 48.dp else 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                                    .testTag("photo_album_thumb_$idx")
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(p.mediaUrl)
                                        .size(120)
                                        .build(),
                                    contentDescription = "Küçük önizleme ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeletePhoto?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeletePhoto = null },
            title = {
                Text(
                    text = "Fotoğrafı Sil",
                    fontWeight = FontWeight.Bold,
                    color = ErrorRed
                )
            },
            text = {
                Text(
                    text = if (photos.size > 1) {
                        "Bu fotoğrafı gruptan kalıcı olarak silmek istediğinize emin misiniz? Kalan fotoğrafların sıralaması otomatik olarak güncellenir."
                    } else {
                        "Bu fotoğrafı kalıcı olarak silmek istediğinize emin misiniz?"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeletePhoto = null
                        onDeletePhoto(toDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("confirm_delete_album_photo_button")
                ) {
                    Text("Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeletePhoto = null },
                    modifier = Modifier.testTag("cancel_delete_album_photo_button")
                ) {
                    Text("İptal")
                }
            }
        )
    }
}
