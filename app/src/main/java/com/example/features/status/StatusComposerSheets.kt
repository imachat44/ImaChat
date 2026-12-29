package com.example.features.status

import androidx.core.graphics.toColorInt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.PublicProfile
import com.example.core.model.StatusOverlayItem
import com.example.core.model.StatusPrivacy
import com.example.core.model.StatusType
import com.example.core.model.TextAlignOption
import com.example.core.model.safeEnum
import com.example.ui.components.ModalSheetImeBackHandler
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.components.nonDismissingModalSheetProperties
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val STATUS_BG_COLORS = listOf(
    "#2878F0", "#1D4ED8", "#20C9C3", "#0D9488",
    "#8664E8", "#6D28D9", "#EC4899", "#E11D48",
    "#E53935", "#F97316", "#D97706", "#10B981",
    "#059669", "#0EA5E9", "#142D4E", "#1F2937",
    "#111827", "#4C1D95"
)

internal val STATUS_TEXT_COLORS = listOf(
    "#FFFFFF", "#142D4E", "#FDE047", "#20C9C3",
    "#F472B6", "#93C5FD", "#FCA5A5", "#111827"
)

internal val OVERLAY_PILL_BG_OPTIONS = listOf(
    "TRANSPARENT", "#000000", "#FFFFFF", "#2878F0", "#8664E8", "#EC4899", "#10B981"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun StatusTextOverlayEditorSheet(
    initialItem: StatusOverlayItem?,
    previewBgColorHex: String,
    candidateProfiles: List<com.example.core.model.PublicProfile> = emptyList(),
    onSave: (StatusOverlayItem) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialItem?.text.orEmpty()) }
    var fontSize by remember { mutableFloatStateOf((initialItem?.fontSizeSp ?: 24L).toFloat()) }
    var textColorHex by remember { mutableStateOf(initialItem?.textColorHex ?: "#FFFFFF") }
    var bgColorHex by remember { mutableStateOf(initialItem?.bgColorHex ?: "TRANSPARENT") }
    var alignOption by remember {
        mutableStateOf(safeEnum(initialItem?.textAlign, TextAlignOption.CENTER))
    }

    val previewCanvasBrush = parseStatusBackgroundBrush(previewBgColorHex, PrimaryBlue)
    val previewTextColor = parseColorSafe(textColorHex, Color.White)
    val previewPillColor = if (bgColorHex == "TRANSPARENT") {
        Color.Transparent
    } else {
        parseColorSafe(bgColorHex, Color.Black).copy(alpha = 0.72f)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialItem == null) "Metin Ekle" else "Metni Düzenle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // Live WYSIWYG Preview Box with Gradient Support
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(previewCanvasBrush)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewPillColor)
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = text.ifBlank { "Önizleme metni" },
                            color = if (text.isBlank()) previewTextColor.copy(alpha = 0.58f) else previewTextColor,
                            fontSize = fontSize.toInt().coerceIn(14, 34).sp,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.4f), blurRadius = 5f)
                            ),
                            textAlign = when (alignOption) {
                                TextAlignOption.START -> TextAlign.Start
                                TextAlignOption.CENTER -> TextAlign.Center
                                TextAlignOption.END -> TextAlign.End
                            }
                        )
                    }
                }
            }

            // One-tap Text Style Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                STUDIO_TEXT_STYLE_PRESETS.forEach { preset ->
                    val isPresetActive = kotlin.math.abs(fontSize - preset.fontSizeSp) < 2f &&
                        textColorHex.equals(preset.textColorHex, ignoreCase = true) &&
                        bgColorHex.equals(preset.bgColorHex, ignoreCase = true)
                    Surface(
                        onClick = {
                            fontSize = preset.fontSizeSp
                            textColorHex = preset.textColorHex
                            bgColorHex = preset.bgColorHex
                            alignOption = preset.align
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPresetActive) PrimaryBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (isPresetActive) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isPresetActive) PrimaryBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(400) },
                label = { Text("Metninizi yazın (@kullanici ile etiketleyin)") },
                supportingText = { Text("${text.length}/400") },
                maxLines = 4,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Default),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_overlay_text_input")
            )

            val activeMention = remember(text) {
                com.example.core.util.MentionAndPresenceUtils.findActiveMentionQuery(text)
            }
            val mentionSuggestions = remember(activeMention, candidateProfiles) {
                val q = activeMention?.query?.lowercase() ?: return@remember emptyList()
                candidateProfiles.filter { p ->
                    p.username.isNotBlank() && (
                        q.isEmpty() ||
                            p.username.lowercase().contains(q) ||
                            p.displayName.lowercase().contains(q)
                        )
                }.take(8)
            }
            if (activeMention != null && mentionSuggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    mentionSuggestions.forEach { user ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                text = com.example.core.util.MentionAndPresenceUtils
                                    .applyMentionSuggestion(text, activeMention, user.username)
                                    .take(400)
                            },
                            label = {
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                            }
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Boyut", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${fontSize.toInt()} sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 14f..42f
                    )
                    val fontPresets = listOf("Küçük" to 16f, "Orta" to 22f, "Büyük" to 28f, "Başlık" to 36f)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fontPresets.forEach { (presetLabel, presetSp) ->
                            FilterChip(
                                selected = kotlin.math.abs(fontSize - presetSp) < 2.2f,
                                onClick = { fontSize = presetSp },
                                label = { Text(presetLabel) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hizalama", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { alignOption = TextAlignOption.START }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FormatAlignLeft,
                                    contentDescription = "Sola yasla",
                                    tint = if (alignOption == TextAlignOption.START) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { alignOption = TextAlignOption.CENTER }) {
                                Icon(
                                    Icons.Rounded.FormatAlignCenter,
                                    contentDescription = "Ortala",
                                    tint = if (alignOption == TextAlignOption.CENTER) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { alignOption = TextAlignOption.END }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FormatAlignRight,
                                    contentDescription = "Sağa yasla",
                                    tint = if (alignOption == TextAlignOption.END) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text("Yazı Rengi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        STATUS_TEXT_COLORS.forEach { hex ->
                            StudioColorCircle(
                                color = parseColorSafe(hex, Color.White),
                                selected = textColorHex == hex,
                                onClick = { textColorHex = hex }
                            )
                        }
                    }

                    Text("Kutu Arka Planı", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OVERLAY_PILL_BG_OPTIONS.forEach { hex ->
                            val isClear = hex == "TRANSPARENT"
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isClear) MaterialTheme.colorScheme.surface else parseColorSafe(hex, Color.Black))
                                    .border(
                                        width = if (bgColorHex == hex) 2.5.dp else 1.dp,
                                        color = if (bgColorHex == hex) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { bgColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isClear) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Şeffaf", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val saved = (initialItem ?: StatusOverlayItem(
                        id = "txt_${System.currentTimeMillis()}_${(100..999).random()}",
                        kind = "TEXT"
                    )).copy(
                        text = text.trim(),
                        fontSizeSp = fontSize.toLong(),
                        textColorHex = textColorHex,
                        bgColorHex = bgColorHex,
                        textAlign = alignOption.name
                    )
                    onSave(saved)
                },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("status_overlay_text_save")
            ) {
                Text(if (initialItem == null) "Duruma Ekle" else "Güncelle", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusPollEditorSheet(
    initialQuestion: String,
    initialOptions: List<String>,
    onSave: (question: String, options: List<String>) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf(initialQuestion) }
    val options = remember {
        mutableStateListOf<String>().apply {
            val base = initialOptions.take(4)
            addAll(base)
            while (size < 2) add("")
        }
    }

    val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
    val canSave = question.isNotBlank() && cleanOptions.size >= 2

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Poll, contentDescription = null, tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Durum Anketi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "İzleyiciler durum üzerinden oy kullanabilir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            OutlinedTextField(
                value = question,
                onValueChange = { question = it.take(180) },
                label = { Text("Anket sorusu") },
                placeholder = { Text("Örn: Bu hafta sonu ne yapalım?") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("status_poll_question_input")
            )

            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = option,
                        onValueChange = { options[index] = it.take(70) },
                        label = { Text("Seçenek ${index + 1}") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("status_poll_option_$index")
                    )
                    if (options.size > 2) {
                        IconButton(onClick = { options.removeAt(index) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Seçeneği sil")
                        }
                    }
                }
            }

            if (options.size < 4) {
                OutlinedButton(
                    onClick = { options.add("") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Seçenek Ekle (Maks. 4)")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initialQuestion.isNotBlank()) {
                    OutlinedButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Kaldır")
                    }
                }
                Button(
                    onClick = { onSave(question.trim(), cleanOptions) },
                    enabled = canSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("status_poll_save_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Anketi Ekle", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun StatusStudioSettingsSheet(
    bgColorHex: String,
    onSelectBgColor: (String) -> Unit,
    durationSec: Float,
    maxDurationSec: Int,
    selectedType: StatusType,
    onDurationChange: (Float) -> Unit,
    privacy: StatusPrivacy,
    onPrivacyChange: (StatusPrivacy) -> Unit,
    followerUids: List<String> = emptyList(),
    candidateProfiles: List<PublicProfile> = emptyList(),
    selectedAudienceUids: List<String> = emptyList(),
    onSelectedAudienceChange: (List<String>) -> Unit = {},
    allowShare: Boolean,
    onAllowShareChange: (Boolean) -> Unit,
    hasCanvasAdjustments: Boolean,
    onResetCanvas: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var audienceSearchQuery by remember { mutableStateOf("") }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Durum Ayarları",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            // 1. Privacy Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.statusPrivacy,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPrivacy.entries.forEach { option ->
                            val icon = when (option) {
                                StatusPrivacy.PUBLIC -> Icons.Rounded.Public
                                StatusPrivacy.FOLLOWERS -> Icons.Rounded.Group
                                StatusPrivacy.CLOSE_FRIENDS -> Icons.Rounded.Favorite
                            }
                            FilterChip(
                                selected = privacy == option,
                                onClick = { onPrivacyChange(option) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        if (option == StatusPrivacy.CLOSE_FRIENDS && selectedAudienceUids.isNotEmpty()) {
                                            "${option.label} (${selectedAudienceUids.size})"
                                        } else {
                                            option.label
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.18f),
                                    selectedLabelColor = PrimaryBlue,
                                    selectedLeadingIconColor = PrimaryBlue
                                )
                            )
                        }
                    }
                    Text(
                        text = when (privacy) {
                            StatusPrivacy.PUBLIC -> "Herkese açık profilinde tüm İmaChat kullanıcıları görebilir (gizli hesapta takipçiler)."
                            StatusPrivacy.FOLLOWERS -> "Yalnızca seni takip eden kişiler görebilir."
                            StatusPrivacy.CLOSE_FRIENDS -> "Yalnızca aşağıdan seçtiğin kişiler bu durumu görebilir."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedVisibility(visible = privacy == StatusPrivacy.CLOSE_FRIENDS) {
                        val followerSet = remember(followerUids) { followerUids.toSet() }
                        val q = audienceSearchQuery.trim()
                        val sortedCandidates = remember(candidateProfiles, followerSet, q) {
                            candidateProfiles
                                .filter {
                                    !it.accountFrozen && (
                                        q.isEmpty() ||
                                            it.displayName.contains(q, ignoreCase = true) ||
                                            it.username.contains(q, ignoreCase = true)
                                        )
                                }
                                .sortedWith(
                                    compareByDescending<PublicProfile> { it.uid in followerSet }
                                        .thenBy { it.displayName.lowercase() }
                                )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kişileri Seç (${selectedAudienceUids.size} seçili)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryBlue
                                )
                                if (selectedAudienceUids.isNotEmpty()) {
                                    TextButton(onClick = { onSelectedAudienceChange(emptyList()) }) {
                                        Text("Temizle")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = audienceSearchQuery,
                                onValueChange = { audienceSearchQuery = it },
                                placeholder = { Text("Kişi ara...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("status_selected_audience_search")
                            )
                            if (sortedCandidates.isEmpty()) {
                                Text(
                                    text = "Seçilebilecek kullanıcı bulunamadı.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sortedCandidates.take(25).forEach { person ->
                                        val isChosen = person.uid in selectedAudienceUids
                                        Surface(
                                            onClick = {
                                                val updated = if (isChosen) {
                                                    selectedAudienceUids - person.uid
                                                } else {
                                                    (selectedAudienceUids + person.uid).distinct().take(90)
                                                }
                                                onSelectedAudienceChange(updated)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isChosen) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isChosen) PrimaryBlue.copy(alpha = 0.45f)
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("status_audience_pick_${person.uid}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                UserAvatar(
                                                    photoUrl = person.photoUrl,
                                                    displayName = person.displayName.ifBlank { person.username },
                                                    size = 36.dp
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = person.displayName.ifBlank { person.username },
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        VerifiedAccountBadge(username = person.username, iconSize = 15.dp)
                                                    }
                                                    Text(
                                                        text = "@${person.username}" + if (person.uid in followerSet) " • Takipçi" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (isChosen) Icons.Rounded.Check else Icons.Rounded.Add,
                                                    contentDescription = if (isChosen) "Seçildi" else "Seç",
                                                    tint = if (isChosen) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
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

            // 2. Sharing & Replies Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (allowShare) Icons.Rounded.Share else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (allowShare) Turquoise else ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Sohbetlerde Paylaşılabilir",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (allowShare) {
                                    "İzleyiciler bu durumu sohbetlere gönderebilir."
                                } else {
                                    "Bu durum sohbetlerde paylaşılamaz."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = allowShare,
                        onCheckedChange = onAllowShareChange,
                        modifier = Modifier.testTag("status_allow_share_toggle")
                    )
                }
            }

            // 3. Display Duration Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gösterim Süresi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            color = PrimaryBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${durationSec.toInt()} sn",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = durationSec.coerceIn(3f, maxDurationSec.toFloat()),
                        onValueChange = onDurationChange,
                        valueRange = 3f..maxDurationSec.toFloat()
                    )
                    val presets = if (selectedType == StatusType.VIDEO) listOf(10, 15, 30, 45, 60) else listOf(5, 10, 15, 20, 30)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = durationSec.toInt() == preset,
                                onClick = { onDurationChange(preset.toFloat()) },
                                label = { Text("$preset sn") }
                            )
                        }
                    }
                }
            }

            // 4. Full Background Palette Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Arka Plan Teması", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        STUDIO_THEME_PRESETS.forEach { preset ->
                            val selected = bgColorHex.equals(preset.bgSpec, ignoreCase = true)
                            Surface(
                                onClick = { onSelectBgColor(preset.bgSpec) },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(parseStatusBackgroundBrush(preset.bgSpec))
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        STATUS_BG_COLORS.forEach { hex ->
                            StudioColorCircle(
                                color = parseColorSafe(hex, PrimaryBlue),
                                selected = bgColorHex == hex,
                                onClick = { onSelectBgColor(hex) }
                            )
                        }
                    }
                }
            }

            if (hasCanvasAdjustments) {
                TextButton(
                    onClick = {
                        onResetCanvas()
                        onDismiss()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yerleşim ve Yakınlaştırmayı Sıfırla")
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Tamam", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
internal fun StudioColorCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    sizeDp: Int = 34
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Seçili renk",
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
        }
    }
}

internal fun parseColorSafe(hex: String, fallback: Color): Color {
    return try {
        Color(hex.toColorInt())
    } catch (_: Exception) {
        fallback
    }
}

private enum class StickerCategory(val label: String) {
    ALL("Tümü"),
    TIME("Zaman"),
    MOOD("Mod"),
    ACTIVITY("Aktivite")
}

private data class StickerBadgeTemplate(
    val title: String,
    val badgeText: String,
    val textColorHex: String,
    val bgColorHex: String,
    val category: StickerCategory
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun StatusStickerTemplateSheet(
    onSelectSticker: (StatusOverlayItem) -> Unit,
    onOpenQuestionBox: () -> Unit = {},
    hasQuestionBox: Boolean = false,
    onDismiss: () -> Unit
) {
    val trLocale = remember { Locale.forLanguageTag("tr") }
    val nowTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val todayDate = remember { SimpleDateFormat("dd MMM", trLocale).format(Date()) }
    val todayDay = remember { SimpleDateFormat("EEEE", trLocale).format(Date()).replaceFirstChar { it.uppercase(trLocale) } }
    var selectedCategory by remember { mutableStateOf(StickerCategory.ALL) }
    var customPlace by remember { mutableStateOf("") }
    var customTag by remember { mutableStateOf("") }

    val presets = remember(nowTime, todayDate, todayDay) {
        listOf(
            StickerBadgeTemplate("Saat", "🕒 $nowTime", "#FFFFFF", "#0F172A", StickerCategory.TIME),
            StickerBadgeTemplate("Tarih", "📅 $todayDate", "#FFFFFF", "#2878F0", StickerCategory.TIME),
            StickerBadgeTemplate("Gün", "☀️ $todayDay", "#142D4E", "#FDE047", StickerCategory.TIME),
            StickerBadgeTemplate("Günaydın", "🌅 Günaydın", "#142D4E", "#FFFFFF", StickerCategory.TIME),
            StickerBadgeTemplate("İyi Geceler", "🌙 İyi Geceler", "#FFFFFF", "#312E81", StickerCategory.TIME),
            StickerBadgeTemplate("Mod", "✨ Harika Hissediyorum", "#FFFFFF", "#8664E8", StickerCategory.MOOD),
            StickerBadgeTemplate("Mutlu", "😊 İyi Enerji", "#FFFFFF", "#EC4899", StickerCategory.MOOD),
            StickerBadgeTemplate("Odak", "🎯 Odak Modu", "#FFFFFF", "#0D9488", StickerCategory.MOOD),
            StickerBadgeTemplate("Günün Notu", "📝 Günün Notu", "#FFFFFF", "#111827", StickerCategory.MOOD),
            StickerBadgeTemplate("Kahve", "☕ Kahve Molası", "#142D4E", "#FFFFFF", StickerCategory.ACTIVITY),
            StickerBadgeTemplate("Müzik", "🎧 Şu An Dinliyorum", "#FFFFFF", "#7C3AED", StickerCategory.ACTIVITY),
            StickerBadgeTemplate("Çalışma", "🚀 Çalışma Zamanı", "#FFFFFF", "#10B981", StickerCategory.ACTIVITY),
            StickerBadgeTemplate("Spor", "💪 Spor Modu", "#FFFFFF", "#E11D48", StickerCategory.ACTIVITY),
            StickerBadgeTemplate("Yolda", "🚗 Yoldayım", "#FFFFFF", "#0284C7", StickerCategory.ACTIVITY),
            StickerBadgeTemplate("Film", "🎬 Film Keyfi", "#FFFFFF", "#1F2937", StickerCategory.ACTIVITY)
        )
    }
    val visiblePresets = remember(presets, selectedCategory) {
        if (selectedCategory == StickerCategory.ALL) presets else presets.filter { it.category == selectedCategory }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Çıkartmalar & Rozetler",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tek dokunuşla saat, mod, konum veya etiket ekle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            Surface(
                onClick = {
                    onDismiss()
                    onOpenQuestionBox()
                },
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, PrimaryBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(PrimaryBlue.copy(alpha = 0.14f), Turquoise.copy(alpha = 0.14f))
                        )
                    )
                    .testTag("sticker_add_question_box_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Quiz,
                            contentDescription = "Soru Sor",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasQuestionBox) "Soru Sor Kutusunu Düzenle" else "Soru Sor (Etkileşimli)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Özel başlık ver; izleyiciler tıklayıp sana yanıt yazsın",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StickerCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                visiblePresets.forEachIndexed { idx, preset ->
                    Surface(
                        onClick = {
                            onSelectSticker(
                                StatusOverlayItem(
                                    id = "stk_${System.currentTimeMillis()}_$idx",
                                    kind = "TEXT",
                                    text = preset.badgeText,
                                    fontSizeSp = 19L,
                                    textColorHex = preset.textColorHex,
                                    bgColorHex = preset.bgColorHex,
                                    textAlign = TextAlignOption.CENTER.name,
                                    scale = 1.0
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = parseColorSafe(preset.bgColorHex, PrimaryBlue).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("sticker_template_$idx")
                    ) {
                        Text(
                            text = preset.badgeText,
                            color = parseColorSafe(preset.textColorHex, Color.White),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Özel Konum & Etiket Rozeti",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customPlace,
                            onValueChange = { customPlace = it.take(40) },
                            placeholder = { Text("📍 Konum (Örn: İstanbul)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = customPlace.trim()
                                if (clean.isNotEmpty()) {
                                    onSelectSticker(
                                        StatusOverlayItem(
                                            id = "loc_${System.currentTimeMillis()}",
                                            kind = "TEXT",
                                            text = "📍 $clean",
                                            fontSizeSp = 19L,
                                            textColorHex = "#FFFFFF",
                                            bgColorHex = "#2878F0",
                                            textAlign = TextAlignOption.CENTER.name,
                                            scale = 1.0
                                        )
                                    )
                                    onDismiss()
                                }
                            },
                            enabled = customPlace.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Ekle")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customTag,
                            onValueChange = { customTag = it.take(28) },
                            placeholder = { Text("#Etiket (Örn: yeniplan)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = customTag.trim().removePrefix("#").replace(" ", "")
                                if (clean.isNotEmpty()) {
                                    onSelectSticker(
                                        StatusOverlayItem(
                                            id = "hash_${System.currentTimeMillis()}",
                                            kind = "TEXT",
                                            text = "#$clean",
                                            fontSizeSp = 20L,
                                            textColorHex = "#FFFFFF",
                                            bgColorHex = "#8664E8",
                                            textAlign = TextAlignOption.CENTER.name,
                                            scale = 1.0
                                        )
                                    )
                                    onDismiss()
                                }
                            },
                            enabled = customTag.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Ekle")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

internal data class StatusDesignTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val bgHex: String,
    val overlays: List<StatusOverlayItem>,
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val questionBoxPrompt: String = ""
)

internal fun buildStatusDesignTemplates(): List<StatusDesignTemplate> {
    val nowTs = System.currentTimeMillis()
    return listOf(
        StatusDesignTemplate(
            id = "tpl_quote",
            title = "Günün Sözü",
            subtitle = "Sade başlık + söz kartı",
            bgHex = "#0F172A,#1E3A8A",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_q_1_$nowTs",
                    kind = "TEXT",
                    text = "✨ GÜNÜN SÖZÜ",
                    fontSizeSp = 15L,
                    textColorHex = "#142D4E",
                    bgColorHex = "#FFFFFF",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = -0.18,
                    scale = 1.0
                ),
                StatusOverlayItem(
                    id = "tpl_q_2_$nowTs",
                    kind = "TEXT",
                    text = "Küçük adımlar büyük\ndeğişimlerin başlangıcıdır.",
                    fontSizeSp = 23L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "TRANSPARENT",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = 0.02,
                    scale = 1.0
                )
            )
        ),
        StatusDesignTemplate(
            id = "tpl_qa",
            title = "Soru - Cevap",
            subtitle = "Etkileşimli soru kutusu",
            bgHex = "#6D28D9,#EC4899",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_qa_1_$nowTs",
                    kind = "TEXT",
                    text = "💬 Merak Ettiklerini Sor",
                    fontSizeSp = 20L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "#000000",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = -0.18,
                    scale = 1.0
                )
            ),
            questionBoxPrompt = "Bana istediğini sor 👇"
        ),
        StatusDesignTemplate(
            id = "tpl_poll",
            title = "Hızlı Anket",
            subtitle = "Hazır 2 seçenekli anket",
            bgHex = "#1E40AF,#06B6D4",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_p_1_$nowTs",
                    kind = "TEXT",
                    text = "📊 Sen Hangisini Seçersin?",
                    fontSizeSp = 21L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "#0F172A",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = -0.22,
                    scale = 1.0
                )
            ),
            pollQuestion = "Bu akşamki plan hangisi?",
            pollOptions = listOf("☕ Kahve & Sohbet", "🎬 Film Keyfi")
        ),
        StatusDesignTemplate(
            id = "tpl_coffee",
            title = "Günlük Mod",
            subtitle = "Sıcak kahve & mola kartı",
            bgHex = "#F97316,#E11D48",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_c_1_$nowTs",
                    kind = "EMOJI",
                    text = "☕",
                    fontSizeSp = 48L,
                    x = 0.0,
                    y = -0.14,
                    scale = 1.15
                ),
                StatusOverlayItem(
                    id = "tpl_c_2_$nowTs",
                    kind = "TEXT",
                    text = "Kısa bir mola zamanı",
                    fontSizeSp = 23L,
                    textColorHex = "#142D4E",
                    bgColorHex = "#FFFFFF",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = 0.06,
                    scale = 1.0
                )
            )
        ),
        StatusDesignTemplate(
            id = "tpl_announce",
            title = "Minimal Duyuru",
            subtitle = "Koyu zemin + net başlık",
            bgHex = "#0B1120,#1E293B",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_a_1_$nowTs",
                    kind = "TEXT",
                    text = "📢 DUYURU",
                    fontSizeSp = 16L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "#2878F0",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = -0.16,
                    scale = 1.0
                ),
                StatusOverlayItem(
                    id = "tpl_a_2_$nowTs",
                    kind = "TEXT",
                    text = "Çift dokunup duyuru\nmetnini düzenle",
                    fontSizeSp = 22L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "TRANSPARENT",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = 0.04,
                    scale = 1.0
                )
            )
        ),
        StatusDesignTemplate(
            id = "tpl_emerald",
            title = "Doğa & Enerji",
            subtitle = "Ferah zümrüt palet",
            bgHex = "#065F46,#10B981",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_e_1_$nowTs",
                    kind = "TEXT",
                    text = "🌿 Bugün her şey yolunda",
                    fontSizeSp = 22L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "#000000",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = 0.0,
                    scale = 1.0
                )
            )
        ),
        StatusDesignTemplate(
            id = "tpl_music_vibe",
            title = "Müzik Modu",
            subtitle = "Kuzey ışığı + şarkı önerisi",
            bgHex = "#0F766E,#6366F1",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_m_1_$nowTs",
                    kind = "EMOJI",
                    text = "🎧",
                    fontSizeSp = 46L,
                    x = 0.0,
                    y = -0.14,
                    scale = 1.1
                ),
                StatusOverlayItem(
                    id = "tpl_m_2_$nowTs",
                    kind = "TEXT",
                    text = "Bugün döngüde bu var",
                    fontSizeSp = 21L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "#0F172A",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = 0.06,
                    scale = 1.0
                )
            )
        ),
        StatusDesignTemplate(
            id = "tpl_night_note",
            title = "Gece Notu",
            subtitle = "Kozmik koyu + altın vurgu",
            bgHex = "#0F172A,#4C1D95",
            overlays = listOf(
                StatusOverlayItem(
                    id = "tpl_n_1_$nowTs",
                    kind = "TEXT",
                    text = "🌙 GECE NOTU",
                    fontSizeSp = 15L,
                    textColorHex = "#FDE047",
                    bgColorHex = "#000000",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = -0.16,
                    scale = 1.0
                ),
                StatusOverlayItem(
                    id = "tpl_n_2_$nowTs",
                    kind = "TEXT",
                    text = "Yarın yeni bir sayfa,\nrahat uyu ✨",
                    fontSizeSp = 22L,
                    textColorHex = "#FFFFFF",
                    bgColorHex = "TRANSPARENT",
                    textAlign = TextAlignOption.CENTER.name,
                    x = 0.0,
                    y = 0.04,
                    scale = 1.0
                )
            )
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusDesignTemplateSheet(
    onApplyTemplate: (StatusDesignTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val templates = remember { buildStatusDesignTemplates() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0) },
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hazır Tasarım Şablonları",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tek dokunuşla uyumlu gradyan ve düzen uygula",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            templates.chunked(2).forEach { rowTemplates ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTemplates.forEach { tpl ->
                        val bgBrush = parseStatusBackgroundBrush(tpl.bgHex, PrimaryBlue)
                        Surface(
                            onClick = {
                                onApplyTemplate(tpl)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("status_template_${tpl.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(124.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bgBrush)
                                        .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        tpl.overlays.take(2).forEach { ov ->
                                            Text(
                                                text = ov.text.replace("\n", " "),
                                                color = if (ov.bgColorHex == "#FFFFFF") Color(0xFF142D4E) else Color.White,
                                                fontSize = if (ov.kind == "EMOJI") 26.sp else 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        if (ov.bgColorHex == "TRANSPARENT" || ov.kind == "EMOJI") Color.Transparent
                                                        else parseColorSafe(ov.bgColorHex, Color.Black).copy(alpha = 0.72f)
                                                    )
                                                    .padding(horizontal = if (ov.bgColorHex == "TRANSPARENT") 0.dp else 5.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (tpl.pollQuestion.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color.White.copy(alpha = 0.9f)
                                            ) {
                                                Text(
                                                    text = "📊 Anket",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF142D4E),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (tpl.questionBoxPrompt.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color.White.copy(alpha = 0.9f)
                                            ) {
                                                Text(
                                                    text = "❓ Soru Kutusu",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF142D4E),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tpl.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowTemplates.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusLayersSheet(
    overlays: List<StatusOverlayItem>,
    selectedOverlayId: String?,
    hasPoll: Boolean,
    pollQuestion: String,
    isPollSelected: Boolean,
    hasQuestionBox: Boolean = false,
    questionBoxPrompt: String = "",
    isQuestionBoxSelected: Boolean = false,
    hasQuestionReply: Boolean = false,
    questionReplyText: String = "",
    isQuestionReplySelected: Boolean = false,
    hasMusic: Boolean,
    musicTitle: String,
    isMusicSelected: Boolean,
    onSelectOverlay: (String) -> Unit,
    onEditOverlay: (StatusOverlayItem) -> Unit,
    onBringOverlayFront: (String) -> Unit,
    onDuplicateOverlay: (StatusOverlayItem) -> Unit,
    onDeleteOverlay: (String) -> Unit,
    onSelectPoll: () -> Unit,
    onEditPoll: () -> Unit,
    onDeletePoll: () -> Unit,
    onSelectQuestionBox: () -> Unit = {},
    onEditQuestionBox: () -> Unit = {},
    onDeleteQuestionBox: () -> Unit = {},
    onSelectQuestionReply: () -> Unit = {},
    onDeleteQuestionReply: () -> Unit = {},
    onSelectMusic: () -> Unit,
    onEditMusic: () -> Unit,
    onDeleteMusic: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0) },
        properties = nonDismissingModalSheetProperties()
    ) {
        ModalSheetImeBackHandler(onDismiss = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tasarım Katmanları",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Öğeleri seçin, düzenleyin veya öne getirin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                }
            }

            if (overlays.isEmpty() && !hasPoll && !hasQuestionBox && !hasQuestionReply && !hasMusic) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tuvalde henüz katman yok. Alt menüden metin, çıkartma, emoji, anket, soru veya müzik ekleyebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            if (hasMusic) {
                Surface(
                    onClick = {
                        onSelectMusic()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMusicSelected) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isMusicSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Müzik Çıkartması", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(musicTitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onEditMusic(); onDismiss() }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = PrimaryBlue)
                        }
                        IconButton(onClick = onDeleteMusic) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = ErrorRed)
                        }
                    }
                }
            }

            if (hasPoll) {
                Surface(
                    onClick = {
                        onSelectPoll()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPollSelected) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isPollSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Poll, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anket", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(pollQuestion, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onEditPoll(); onDismiss() }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = PrimaryBlue)
                        }
                        IconButton(onClick = onDeletePoll) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = ErrorRed)
                        }
                    }
                }
            }

            if (hasQuestionBox) {
                Surface(
                    onClick = {
                        onSelectQuestionBox()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isQuestionBoxSelected) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isQuestionBoxSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Turquoise.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = Turquoise, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Soru Sor Kutusu", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(questionBoxPrompt, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onEditQuestionBox(); onDismiss() }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = PrimaryBlue)
                        }
                        IconButton(onClick = onDeleteQuestionBox) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = ErrorRed)
                        }
                    }
                }
            }

            if (hasQuestionReply) {
                Surface(
                    onClick = {
                        onSelectQuestionReply()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isQuestionReplySelected) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isQuestionReplySelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Turquoise.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = Turquoise, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Soru Yanıtı Kartı", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(questionReplyText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = onDeleteQuestionReply) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = ErrorRed)
                        }
                    }
                }
            }

            overlays.asReversed().forEachIndexed { revIdx, item ->
                val isSelected = item.id == selectedOverlayId
                val kindTitle = when (item.kind) {
                    "EMOJI" -> "Emoji"
                    "GIF" -> "GIF Çıkartması"
                    "MENTION" -> "Kişi Etiketi"
                    else -> "Metin / Etiket"
                }
                val previewLabel = when (item.kind) {
                    "GIF" -> "Animasyonlu GIF"
                    else -> item.text
                }
                Surface(
                    onClick = {
                        onSelectOverlay(item.id)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) PrimaryBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kindTitle, style = MaterialTheme.typography.labelSmall, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                            Text(previewLabel, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (revIdx > 0) {
                            IconButton(onClick = { onBringOverlayFront(item.id) }) {
                                Icon(Icons.Rounded.VerticalAlignTop, contentDescription = "Öne al", tint = Turquoise)
                            }
                        }
                        if (item.kind == "TEXT") {
                            IconButton(onClick = { onEditOverlay(item); onDismiss() }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Düzenle", tint = PrimaryBlue)
                            }
                        }
                        IconButton(onClick = { onDuplicateOverlay(item) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Çoğalt")
                        }
                        IconButton(onClick = { onDeleteOverlay(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = ErrorRed)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

