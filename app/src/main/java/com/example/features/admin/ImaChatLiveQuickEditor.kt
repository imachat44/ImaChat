package com.example.features.admin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LIVE_CUSTOMIZATION_TEXT_FIELDS
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditTarget
import com.example.core.model.LiveCustomizationConfig
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class LiveEditScreenContext(
    val screenTitle: String,
    val prioritizedKeys: List<String>
)

/**
 * Draggable edge-snapping floating Edit button visible across the entire app
 * exclusively for the official @imachat account.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImaChatDraggableEditButton(
    isCustomizationActive: Boolean,
    isInspectMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val buttonSizeDp = 50.dp
        val marginDp = 12.dp
        val maxX = with(density) { (maxWidth - buttonSizeDp - marginDp * 2).toPx().coerceAtLeast(0f) }
        val maxY = with(density) { (maxHeight - buttonSizeDp - 88.dp).toPx().coerceAtLeast(0f) }
        val minY = with(density) { 64.dp.toPx().coerceAtMost(maxY) }
        val initialY = with(density) { (maxHeight * 0.68f).toPx().coerceIn(minY, maxY) }

        val offsetX = remember { Animatable(0f) }
        val offsetY = remember { Animatable(0f) }
        var initialized by remember { mutableStateOf(false) }

        LaunchedEffect(maxX, initialY) {
            if (!initialized && maxX > 0f) {
                offsetX.snapTo(maxX)
                offsetY.snapTo(initialY)
                initialized = true
            } else {
                val clampedX = offsetX.value.coerceIn(0f, maxX)
                val clampedY = offsetY.value.coerceIn(minY, maxY)
                if (clampedX != offsetX.value) offsetX.snapTo(clampedX)
                if (clampedY != offsetY.value) offsetY.snapTo(clampedY)
            }
        }

        val currentX = if (initialized) offsetX.value else maxX
        val currentY = if (initialized) offsetY.value else initialY

        Box(
            modifier = Modifier
                .padding(horizontal = marginDp)
                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                .size(buttonSizeDp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = Color.White.copy(alpha = 0.7f),
                    shape = CircleShape
                )
                .pointerInput(maxX, maxY, minY) {
                    detectDragGestures(
                        onDragEnd = {
                            val snapTarget = if (offsetX.value < maxX / 2f) 0f else maxX
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = snapTarget,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(0f, maxX))
                            offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(minY, maxY))
                        }
                    }
                }
                .combinedClickable(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                )
                .testTag("imachat_floating_edit_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isInspectMode) Icons.Rounded.Close else Icons.Rounded.Edit,
                contentDescription = if (isInspectMode) "Dokun-Düzenle Modunu Kapat" else "@imachat Dokun-Düzenle",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            if (isCustomizationActive && !isInspectMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                )
            }
        }
    }
}

/**
 * Floating draggable pill banner displayed while @imachat is in tap-to-edit Inspect Mode.
 * Dragging moves it anywhere within safe screen bounds so it never covers editable UI elements.
 */
@Composable
fun ImaChatInspectModeBanner(
    onOpenAllSettings: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val marginPx = with(density) { 10.dp.toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }

        var bannerWidthPx by remember { mutableStateOf(0f) }
        var bannerHeightPx by remember { mutableStateOf(0f) }

        val offsetX = remember { Animatable(0f) }
        val offsetY = remember { Animatable(0f) }
        var initialized by remember { mutableStateOf(false) }

        val minX = marginPx
        val maxX = (maxWidthPx - bannerWidthPx - marginPx).coerceAtLeast(minX)
        val minY = marginPx
        val maxY = (maxHeightPx - bannerHeightPx - marginPx).coerceAtLeast(minY)

        LaunchedEffect(bannerWidthPx, bannerHeightPx, maxWidthPx, maxHeightPx) {
            if (bannerWidthPx <= 0f || maxWidthPx <= 0f) return@LaunchedEffect
            if (!initialized) {
                val initialX = ((maxWidthPx - bannerWidthPx) / 2f).coerceIn(minX, maxX)
                val initialY = with(density) { 8.dp.toPx() }.coerceIn(minY, maxY)
                offsetX.snapTo(initialX)
                offsetY.snapTo(initialY)
                initialized = true
            } else {
                val clampedX = offsetX.value.coerceIn(minX, maxX)
                val clampedY = offsetY.value.coerceIn(minY, maxY)
                if (clampedX != offsetX.value) offsetX.snapTo(clampedX)
                if (clampedY != offsetY.value) offsetY.snapTo(clampedY)
            }
        }

        val currentX = if (initialized) offsetX.value else ((maxWidthPx - bannerWidthPx) / 2f).coerceAtLeast(marginPx)
        val currentY = if (initialized) offsetY.value else with(density) { 8.dp.toPx() }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .onSizeChanged { size ->
                    bannerWidthPx = size.width.toFloat()
                    bannerHeightPx = size.height.toFloat()
                }
                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                .pointerInput(minX, maxX, minY, maxY) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(minX, maxX))
                            offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(minY, maxY))
                        }
                    }
                }
                .testTag("imachat_inspect_mode_banner")
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = "Sürükle",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "Dokun-Düzenle Modu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Sürükle • Bir yere dokun",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onOpenAllSettings,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("inspect_banner_all_button")
                ) {
                    Text("Tümü", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Surface(
                    onClick = onExit,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("inspect_banner_done_button")
                ) {
                    Text(
                        text = "Bitti",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Focused single-element inline editor dialog triggered when @imachat taps (in Inspect Mode)
 * or long-presses directly on any editable element in the app.
 */
@Composable
fun LiveElementInlineEditorDialog(
    target: LiveEditTarget,
    config: LiveCustomizationConfig,
    baseStrings: AppStrings,
    isBusy: Boolean,
    onPreviewConfigChange: (LiveCustomizationConfig?) -> Unit,
    onSave: (
        enabled: Boolean,
        primaryColorHex: String,
        secondaryColorHex: String,
        backgroundColorLightHex: String,
        backgroundColorDarkHex: String,
        surfaceColorLightHex: String,
        surfaceColorDarkHex: String,
        textOverrides: Map<String, String>
    ) -> Unit,
    onOpenAllEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val fieldMeta = remember(target.key) {
        if (target.key != null) LIVE_CUSTOMIZATION_TEXT_FIELDS.firstOrNull { it.key == target.key } else null
    }
    val defaultText = remember(fieldMeta, baseStrings) {
        fieldMeta?.defaultValueProvider(baseStrings).orEmpty()
    }
    var textValue by remember(target.key, config.updatedAt) {
        mutableStateOf(target.key?.let { config.textOverrides[it] }.orEmpty())
    }

    fun initialColorForRole(role: LiveColorRole?): String = when (role) {
        LiveColorRole.PRIMARY -> config.primaryColorHex
        LiveColorRole.SECONDARY -> config.secondaryColorHex
        LiveColorRole.BACKGROUND_DARK -> config.backgroundColorDarkHex
        LiveColorRole.SURFACE_DARK -> config.surfaceColorDarkHex
        LiveColorRole.BACKGROUND_LIGHT -> config.backgroundColorLightHex
        LiveColorRole.SURFACE_LIGHT -> config.surfaceColorLightHex
        null -> ""
    }

    var colorHex by remember(target.colorRole, config.updatedAt) {
        mutableStateOf(initialColorForRole(target.colorRole))
    }

    val swatches = remember(target.colorRole) {
        when (target.colorRole) {
            LiveColorRole.PRIMARY, LiveColorRole.SECONDARY -> ACCENT_SWATCHES
            LiveColorRole.BACKGROUND_DARK -> DARK_BG_SWATCHES
            LiveColorRole.SURFACE_DARK -> DARK_SURFACE_SWATCHES
            LiveColorRole.BACKGROUND_LIGHT -> LIGHT_BG_SWATCHES
            LiveColorRole.SURFACE_LIGHT -> LIGHT_SURFACE_SWATCHES
            null -> emptyList()
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(fieldMeta) {
        if (fieldMeta != null) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    fun buildUpdatedConfig(newText: String = textValue, newColor: String = colorHex): LiveCustomizationConfig {
        val nextOverrides = config.textOverrides.toMutableMap()
        if (target.key != null) {
            val trimmed = newText.trim()
            if (trimmed.isEmpty()) nextOverrides.remove(target.key)
            else nextOverrides[target.key] = trimmed.take(120)
        }
        return config.copy(
            enabled = true,
            primaryColorHex = if (target.colorRole == LiveColorRole.PRIMARY) newColor.trim() else config.primaryColorHex,
            secondaryColorHex = if (target.colorRole == LiveColorRole.SECONDARY) newColor.trim() else config.secondaryColorHex,
            backgroundColorDarkHex = if (target.colorRole == LiveColorRole.BACKGROUND_DARK) newColor.trim() else config.backgroundColorDarkHex,
            surfaceColorDarkHex = if (target.colorRole == LiveColorRole.SURFACE_DARK) newColor.trim() else config.surfaceColorDarkHex,
            backgroundColorLightHex = if (target.colorRole == LiveColorRole.BACKGROUND_LIGHT) newColor.trim() else config.backgroundColorLightHex,
            surfaceColorLightHex = if (target.colorRole == LiveColorRole.SURFACE_LIGHT) newColor.trim() else config.surfaceColorLightHex,
            textOverrides = nextOverrides
        )
    }

    DisposableEffect(Unit) {
        onDispose { onPreviewConfigChange(null) }
    }

    AlertDialog(
        onDismissRequest = {
            onPreviewConfigChange(null)
            onDismiss()
        },
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${target.group} • Canlı Önizleme",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (fieldMeta != null) {
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { updated ->
                            textValue = updated.take(120)
                            onPreviewConfigChange(buildUpdatedConfig(newText = textValue))
                        },
                        label = { Text("Yeni Yazı") },
                        placeholder = { Text(defaultText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingText = { Text("Varsayılan: $defaultText") },
                        trailingIcon = {
                            if (textValue.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        textValue = ""
                                        onPreviewConfigChange(buildUpdatedConfig(newText = ""))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("inline_edit_text_input")
                    )
                }

                if (target.colorRole != null) {
                    LiveColorFieldEditor(
                        label = target.colorRole.label,
                        hint = "Örn: #2563EB",
                        value = colorHex,
                        swatches = swatches,
                        testTag = "inline_edit_color_input",
                        onValueChange = { newHex ->
                            colorHex = newHex
                            onPreviewConfigChange(buildUpdatedConfig(newColor = newHex))
                        }
                    )
                }

                TextButton(
                    onClick = {
                        onPreviewConfigChange(null)
                        onOpenAllEditor()
                    },
                    modifier = Modifier.testTag("inline_edit_open_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DashboardCustomize,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tüm renk ve yazıları aç")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val next = buildUpdatedConfig()
                    onSave(
                        next.enabled,
                        next.primaryColorHex,
                        next.secondaryColorHex,
                        next.backgroundColorLightHex,
                        next.backgroundColorDarkHex,
                        next.surfaceColorLightHex,
                        next.surfaceColorDarkHex,
                        next.textOverrides
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("inline_edit_publish_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Yayınla", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    enabled = !isBusy,
                    onClick = {
                        val next = buildUpdatedConfig(newText = "", newColor = "")
                        onSave(
                            next.enabled,
                            next.primaryColorHex,
                            next.secondaryColorHex,
                            next.backgroundColorLightHex,
                            next.backgroundColorDarkHex,
                            next.surfaceColorLightHex,
                            next.surfaceColorDarkHex,
                            next.textOverrides
                        )
                    },
                    modifier = Modifier.testTag("inline_edit_reset_button")
                ) {
                    Text("Varsayılan", color = ErrorRed)
                }
                TextButton(
                    onClick = {
                        onPreviewConfigChange(null)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("inline_edit_cancel_button")
                ) {
                    Text("İptal")
                }
            }
        }
    )
}

/**
 * Context-aware bottom sheet allowing @imachat to preview and publish live
 * color and text changes directly from any screen in the app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImaChatQuickEditSheet(
    screenContext: LiveEditScreenContext,
    config: LiveCustomizationConfig,
    baseStrings: AppStrings,
    isBusy: Boolean,
    onPreviewConfigChange: (LiveCustomizationConfig?) -> Unit,
    onSave: (
        enabled: Boolean,
        primaryColorHex: String,
        secondaryColorHex: String,
        backgroundColorLightHex: String,
        backgroundColorDarkHex: String,
        surfaceColorLightHex: String,
        surfaceColorDarkHex: String,
        textOverrides: Map<String, String>
    ) -> Unit,
    onReset: () -> Unit,
    onOpenFullPanel: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var enabled by remember(config.updatedAt) { mutableStateOf(config.enabled) }
    var primaryHex by remember(config.updatedAt) { mutableStateOf(config.primaryColorHex) }
    var secondaryHex by remember(config.updatedAt) { mutableStateOf(config.secondaryColorHex) }
    var bgDarkHex by remember(config.updatedAt) { mutableStateOf(config.backgroundColorDarkHex) }
    var surfaceDarkHex by remember(config.updatedAt) { mutableStateOf(config.surfaceColorDarkHex) }
    var bgLightHex by remember(config.updatedAt) { mutableStateOf(config.backgroundColorLightHex) }
    var surfaceLightHex by remember(config.updatedAt) { mutableStateOf(config.surfaceColorLightHex) }

    val textOverrides = remember(config.updatedAt) {
        mutableStateMapOf<String, String>().apply {
            putAll(config.textOverrides)
        }
    }

    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Texts, 1 = Colors
    var showOnlyScreenTexts by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Push live draft preview immediately so @imachat sees the screen behind the sheet update live
    fun pushPreview(
        newEnabled: Boolean = enabled,
        newPrimary: String = primaryHex,
        newSecondary: String = secondaryHex,
        newBgLight: String = bgLightHex,
        newBgDark: String = bgDarkHex,
        newSurfaceLight: String = surfaceLightHex,
        newSurfaceDark: String = surfaceDarkHex,
        newOverrides: Map<String, String> = textOverrides.toMap()
    ) {
        onPreviewConfigChange(
            config.copy(
                enabled = newEnabled,
                primaryColorHex = newPrimary.trim(),
                secondaryColorHex = newSecondary.trim(),
                backgroundColorLightHex = newBgLight.trim(),
                backgroundColorDarkHex = newBgDark.trim(),
                surfaceColorLightHex = newSurfaceLight.trim(),
                surfaceColorDarkHex = newSurfaceDark.trim(),
                textOverrides = newOverrides
            )
        )
    }

    // Clear draft preview whenever the sheet is dismissed without saving
    DisposableEffect(Unit) {
        onDispose {
            onPreviewConfigChange(null)
        }
    }

    val filteredFields = remember(screenContext, showOnlyScreenTexts, searchQuery, baseStrings) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val baseList = if (q.isNotEmpty() || !showOnlyScreenTexts || screenContext.prioritizedKeys.isEmpty()) {
            LIVE_CUSTOMIZATION_TEXT_FIELDS
        } else {
            val prioritySet = screenContext.prioritizedKeys.toSet()
            LIVE_CUSTOMIZATION_TEXT_FIELDS.filter { it.key in prioritySet }
                .sortedBy { screenContext.prioritizedKeys.indexOf(it.key) }
        }
        if (q.isEmpty()) {
            baseList
        } else {
            baseList.filter { meta ->
                meta.label.lowercase(Locale.getDefault()).contains(q) ||
                    meta.group.lowercase(Locale.getDefault()).contains(q) ||
                    meta.key.lowercase(Locale.getDefault()).contains(q) ||
                    meta.defaultValueProvider(baseStrings).lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Varsayılana Sıfırla", fontWeight = FontWeight.Bold) },
            text = {
                Text("Tüm canlı renk ve yazı değişiklikleri kaldırılacak ve tüm kullanıcılar varsayılan görünüme dönecek.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onPreviewConfigChange(null)
                        onReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("quick_edit_reset_confirm_button")
                ) {
                    Text("Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            onPreviewConfigChange(null)
            onDismiss()
        },
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.24f),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(listOf(PrimaryBlue, Turquoise))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Canlı Düzenle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = screenContext.screenTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (enabled) "Önizleme aktif • Yayınlayınca tüm kullanıcılara gider"
                            else "Kapalı • Değişiklik için anahtarı açın",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        pushPreview(newEnabled = it)
                    },
                    modifier = Modifier.testTag("quick_edit_enabled_switch")
                )
                IconButton(
                    onClick = {
                        onPreviewConfigChange(null)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("quick_edit_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // Segmented Switcher: Texts / Colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeTab == 0) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (activeTab == 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activeTab = 0 }
                        .testTag("quick_edit_tab_texts")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = null,
                            tint = if (activeTab == 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Yazılar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeTab == 0) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeTab == 1) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (activeTab == 1) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activeTab = 1 }
                        .testTag("quick_edit_tab_colors")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = if (activeTab == 1) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Renkler",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeTab == 1) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.padding(top = 6.dp)
            )

            // Body Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                if (activeTab == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "quick_text_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Yazı ara...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Rounded.Clear, contentDescription = "Temizle")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_edit_text_search")
                                )
                                if (screenContext.prioritizedKeys.isNotEmpty() && searchQuery.isBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = showOnlyScreenTexts,
                                            onClick = { showOnlyScreenTexts = true },
                                            label = { Text("Bu Ekran (${screenContext.prioritizedKeys.size})") },
                                            modifier = Modifier.testTag("quick_edit_filter_screen")
                                        )
                                        FilterChip(
                                            selected = !showOnlyScreenTexts,
                                            onClick = { showOnlyScreenTexts = false },
                                            label = { Text("Tüm Yazılar (${LIVE_CUSTOMIZATION_TEXT_FIELDS.size})") },
                                            modifier = Modifier.testTag("quick_edit_filter_all")
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredFields, key = { it.key }) { fieldMeta ->
                            LiveTextOverrideField(
                                meta = fieldMeta,
                                defaultText = fieldMeta.defaultValueProvider(baseStrings),
                                value = textOverrides[fieldMeta.key].orEmpty(),
                                onValueChange = { updated ->
                                    if (updated.isBlank()) {
                                        textOverrides.remove(fieldMeta.key)
                                    } else {
                                        textOverrides[fieldMeta.key] = updated.take(120)
                                    }
                                    if (!enabled && updated.isNotBlank()) enabled = true
                                    pushPreview(newEnabled = enabled, newOverrides = textOverrides.toMap())
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "quick_presets") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Hazır Paletler",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(LIVE_THEME_PRESETS, key = { it.id }) { preset ->
                                        val isSelected = preset.primaryHex.equals(primaryHex, ignoreCase = true) &&
                                            preset.secondaryHex.equals(secondaryHex, ignoreCase = true) &&
                                            preset.bgDarkHex.equals(bgDarkHex, ignoreCase = true)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    primaryHex = preset.primaryHex
                                                    secondaryHex = preset.secondaryHex
                                                    bgDarkHex = preset.bgDarkHex
                                                    surfaceDarkHex = preset.surfaceDarkHex
                                                    bgLightHex = preset.bgLightHex
                                                    surfaceLightHex = preset.surfaceLightHex
                                                    if (preset.id != "default") enabled = true
                                                    pushPreview(
                                                        newEnabled = enabled,
                                                        newPrimary = preset.primaryHex,
                                                        newSecondary = preset.secondaryHex,
                                                        newBgLight = preset.bgLightHex,
                                                        newBgDark = preset.bgDarkHex,
                                                        newSurfaceLight = preset.surfaceLightHex,
                                                        newSurfaceDark = preset.surfaceDarkHex
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(preset.previewPrimary, preset.previewSecondary)
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Seçili",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = preset.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "quick_color_primary") {
                            LiveColorFieldEditor(
                                label = "Ana Renk (Primary)",
                                hint = "Örn: #2563EB",
                                value = primaryHex,
                                swatches = ACCENT_SWATCHES,
                                testTag = "quick_color_primary",
                                onValueChange = {
                                    primaryHex = it
                                    if (it.isNotBlank() && !enabled) enabled = true
                                    pushPreview(newEnabled = enabled, newPrimary = it)
                                }
                            )
                        }
                        item(key = "quick_color_secondary") {
                            LiveColorFieldEditor(
                                label = "Vurgu Rengi (Secondary)",
                                hint = "Örn: #0EA5E9",
                                value = secondaryHex,
                                swatches = ACCENT_SWATCHES,
                                testTag = "quick_color_secondary",
                                onValueChange = {
                                    secondaryHex = it
                                    if (it.isNotBlank() && !enabled) enabled = true
                                    pushPreview(newEnabled = enabled, newSecondary = it)
                                }
                            )
                        }
                        item(key = "quick_color_bg_dark") {
                            LiveColorFieldEditor(
                                label = "Koyu Mod Arka Plan",
                                hint = "Örn: #0F172A",
                                value = bgDarkHex,
                                swatches = DARK_BG_SWATCHES,
                                testTag = "quick_color_bg_dark",
                                onValueChange = {
                                    bgDarkHex = it
                                    if (it.isNotBlank() && !enabled) enabled = true
                                    pushPreview(newEnabled = enabled, newBgDark = it)
                                }
                            )
                        }
                        item(key = "quick_color_surface_dark") {
                            LiveColorFieldEditor(
                                label = "Koyu Mod Kart Yüzeyi",
                                hint = "Örn: #1E293B",
                                value = surfaceDarkHex,
                                swatches = DARK_SURFACE_SWATCHES,
                                testTag = "quick_color_surface_dark",
                                onValueChange = {
                                    surfaceDarkHex = it
                                    if (it.isNotBlank() && !enabled) enabled = true
                                    pushPreview(newEnabled = enabled, newSurfaceDark = it)
                                }
                            )
                        }
                        item(key = "quick_color_bg_light") {
                            LiveColorFieldEditor(
                                label = "Açık Mod Arka Plan",
                                hint = "Örn: #F8FAFC",
                                value = bgLightHex,
                                swatches = LIGHT_BG_SWATCHES,
                                testTag = "quick_color_bg_light",
                                onValueChange = {
                                    bgLightHex = it
                                    if (it.isNotBlank() && !enabled) enabled = true
                                    pushPreview(newEnabled = enabled, newBgLight = it)
                                }
                            )
                        }
                        item(key = "quick_color_surface_light") {
                            LiveColorFieldEditor(
                                label = "Açık Mod Kart Yüzeyi",
                                hint = "Örn: #FFFFFF",
                                value = surfaceLightHex,
                                swatches = LIGHT_SURFACE_SWATCHES,
                                testTag = "quick_color_surface_light",
                                onValueChange = {
                                    surfaceLightHex = it
                                    if (it.isNotBlank() && !enabled) enabled = true
                                    pushPreview(newEnabled = enabled, newSurfaceLight = it)
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Footer Actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSave(
                            enabled,
                            primaryHex.trim(),
                            secondaryHex.trim(),
                            bgLightHex.trim(),
                            bgDarkHex.trim(),
                            surfaceLightHex.trim(),
                            surfaceDarkHex.trim(),
                            textOverrides.toMap()
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quick_edit_publish_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PublishedWithChanges,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (enabled) "Yayınla (Tüm Kullanıcılar)" else "Kaydet (Kapalı)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onPreviewConfigChange(null)
                            onOpenFullPanel()
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_edit_open_full_panel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DashboardCustomize,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tam Panel", fontSize = 13.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_edit_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sıfırla", fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}
