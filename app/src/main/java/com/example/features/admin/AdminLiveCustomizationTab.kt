package com.example.features.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LIVE_CUSTOMIZATION_TEXT_FIELDS
import com.example.core.i18n.LiveTextFieldMeta
import com.example.core.model.LiveCustomizationConfig
import com.example.core.util.DateFormatUtils
import com.example.ui.components.GradientIconBadge
import com.example.ui.components.lazyListScrollbar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import com.example.ui.theme.parseLiveHexColorOrNull
import java.util.Locale

internal data class LiveThemePreset(
    val id: String,
    val name: String,
    val primaryHex: String,
    val secondaryHex: String,
    val bgDarkHex: String,
    val surfaceDarkHex: String,
    val bgLightHex: String,
    val surfaceLightHex: String,
    val previewPrimary: Color,
    val previewSecondary: Color
)

internal val LIVE_THEME_PRESETS = listOf(
    LiveThemePreset(
        id = "default",
        name = "Varsayılan",
        primaryHex = "",
        secondaryHex = "",
        bgDarkHex = "",
        surfaceDarkHex = "",
        bgLightHex = "",
        surfaceLightHex = "",
        previewPrimary = PrimaryBlue,
        previewSecondary = Turquoise
    ),
    LiveThemePreset(
        id = "ocean",
        name = "Okyanus",
        primaryHex = "#0284C7",
        secondaryHex = "#0EA5E9",
        bgDarkHex = "#0C1420",
        surfaceDarkHex = "#132030",
        bgLightHex = "#F4F8FB",
        surfaceLightHex = "#FFFFFF",
        previewPrimary = Color(0xFF0284C7),
        previewSecondary = Color(0xFF0EA5E9)
    ),
    LiveThemePreset(
        id = "slate",
        name = "Arduvaz",
        primaryHex = "#3B82F6",
        secondaryHex = "#64748B",
        bgDarkHex = "#0F172A",
        surfaceDarkHex = "#1E293B",
        bgLightHex = "#F8FAFC",
        surfaceLightHex = "#FFFFFF",
        previewPrimary = Color(0xFF3B82F6),
        previewSecondary = Color(0xFF64748B)
    ),
    LiveThemePreset(
        id = "coral_teal",
        name = "Mercan",
        primaryHex = "#0F766E",
        secondaryHex = "#EA580C",
        bgDarkHex = "#0B1919",
        surfaceDarkHex = "#142727",
        bgLightHex = "#F3FAF8",
        surfaceLightHex = "#FFFFFF",
        previewPrimary = Color(0xFF0F766E),
        previewSecondary = Color(0xFFEA580C)
    ),
    LiveThemePreset(
        id = "navy",
        name = "Lacivert",
        primaryHex = "#1D4ED8",
        secondaryHex = "#38BDF8",
        bgDarkHex = "#091124",
        surfaceDarkHex = "#12203E",
        bgLightHex = "#F3F6FD",
        surfaceLightHex = "#FFFFFF",
        previewPrimary = Color(0xFF1D4ED8),
        previewSecondary = Color(0xFF38BDF8)
    ),
    LiveThemePreset(
        id = "rose",
        name = "Gül Kurusu",
        primaryHex = "#BE123C",
        secondaryHex = "#FB7185",
        bgDarkHex = "#1C0F14",
        surfaceDarkHex = "#2A171F",
        bgLightHex = "#FDF5F7",
        surfaceLightHex = "#FFFFFF",
        previewPrimary = Color(0xFFBE123C),
        previewSecondary = Color(0xFFFB7185)
    ),
    LiveThemePreset(
        id = "pine",
        name = "Çam",
        primaryHex = "#15803D",
        secondaryHex = "#0D9488",
        bgDarkHex = "#0B1912",
        surfaceDarkHex = "#14291E",
        bgLightHex = "#F4FBF6",
        surfaceLightHex = "#FFFFFF",
        previewPrimary = Color(0xFF15803D),
        previewSecondary = Color(0xFF0D9488)
    )
)

internal val ACCENT_SWATCHES = listOf(
    "#2563EB", "#0284C7", "#0F766E", "#15803D",
    "#D97706", "#EA580C", "#BE123C", "#475569",
    "#38BDF8", "#14B8A6", "#F59E0B", "#FB7185"
)

internal val DARK_BG_SWATCHES = listOf(
    "#0F172A", "#0C1420", "#111827", "#18181B",
    "#0B1919", "#1C0F14", "#121826", "#1E222A"
)

internal val DARK_SURFACE_SWATCHES = listOf(
    "#1E293B", "#132030", "#1F2937", "#27272A",
    "#142727", "#2A171F", "#1B2436", "#262B35"
)

internal val LIGHT_BG_SWATCHES = listOf(
    "#F8FAFC", "#F4F8FB", "#F3F4F6", "#F3FAF8",
    "#FDF5F7", "#F5F7FA", "#EFF6FF", "#F9FAFB"
)

internal val LIGHT_SURFACE_SWATCHES = listOf(
    "#FFFFFF", "#F8FAFC", "#F1F5F9", "#F0F9FF",
    "#F0FDFA", "#FFF1F2", "#F4F4F5", "#F8F9FA"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminLiveCustomizationTab(
    config: LiveCustomizationConfig,
    baseStrings: AppStrings,
    isBusy: Boolean,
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
    onReset: () -> Unit
) {
    var enabled by remember(config.updatedAt, config.enabled) { mutableStateOf(config.enabled) }
    var primaryHex by remember(config.updatedAt, config.primaryColorHex) { mutableStateOf(config.primaryColorHex) }
    var secondaryHex by remember(config.updatedAt, config.secondaryColorHex) { mutableStateOf(config.secondaryColorHex) }
    var bgDarkHex by remember(config.updatedAt, config.backgroundColorDarkHex) { mutableStateOf(config.backgroundColorDarkHex) }
    var surfaceDarkHex by remember(config.updatedAt, config.surfaceColorDarkHex) { mutableStateOf(config.surfaceColorDarkHex) }
    var bgLightHex by remember(config.updatedAt, config.backgroundColorLightHex) { mutableStateOf(config.backgroundColorLightHex) }
    var surfaceLightHex by remember(config.updatedAt, config.surfaceColorLightHex) { mutableStateOf(config.surfaceColorLightHex) }

    val textOverrides = remember(config.updatedAt) {
        mutableStateMapOf<String, String>().apply {
            putAll(config.textOverrides)
        }
    }

    var textSearchQuery by rememberSaveable { mutableStateOf("") }
    var previewDarkMode by rememberSaveable { mutableStateOf(true) }
    var showResetDialog by remember { mutableStateOf(false) }

    val expandedGroups = remember {
        mutableStateMapOf<String, Boolean>().apply {
            put("Marka & Genel", true)
            put("Alt Sekmeler", true)
        }
    }

    val groupedFields = remember {
        LIVE_CUSTOMIZATION_TEXT_FIELDS.groupBy { it.group }
    }

    val filteredGroups = remember(textSearchQuery, baseStrings) {
        val query = textSearchQuery.trim().lowercase(Locale.getDefault())
        if (query.isEmpty()) {
            groupedFields
        } else {
            groupedFields.mapValues { (_, items) ->
                items.filter { meta ->
                    meta.label.lowercase(Locale.getDefault()).contains(query) ||
                        meta.group.lowercase(Locale.getDefault()).contains(query) ||
                        meta.key.lowercase(Locale.getDefault()).contains(query) ||
                        meta.defaultValueProvider(baseStrings).lowercase(Locale.getDefault()).contains(query)
                }
            }.filterValues { it.isNotEmpty() }
        }
    }

    val activeOverrideCount = remember(textOverrides.toMap()) {
        textOverrides.values.count { it.trim().isNotEmpty() }
    }
    val activeColorCount = remember(primaryHex, secondaryHex, bgDarkHex, surfaceDarkHex, bgLightHex, surfaceLightHex) {
        listOf(primaryHex, secondaryHex, bgDarkHex, surfaceDarkHex, bgLightHex, surfaceLightHex)
            .count { parseLiveHexColorOrNull(it) != null }
    }

    val listState = rememberLazyListState()

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Varsayılana Sıfırla", fontWeight = FontWeight.Bold) },
            text = {
                Text("Tüm canlı renk ve yazı değişiklikleri kaldırılacak ve tüm kullanıcılar varsayılan görünüme dönecek. Onaylıyor musunuz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.testTag("admin_live_reset_confirm_button")
                ) {
                    Text("Evet, Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .lazyListScrollbar(listState),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Activation Card
        item(key = "live_status_card") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (enabled) 1.5.dp else 1.dp,
                    color = if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            GradientIconBadge(
                                icon = Icons.Rounded.Palette,
                                gradientColors = listOf(PrimaryBlue, Turquoise),
                                size = 42.dp,
                                iconSize = 22.dp,
                                cornerRadius = 13.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Canlı Görünüm ve Yazılar",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (enabled) {
                                        "Aktif • $activeColorCount renk, $activeOverrideCount yazı özelleştirmesi"
                                    } else {
                                        "Kapalı • Tüm kullanıcılarda varsayılan tema"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it },
                            modifier = Modifier.testTag("admin_live_customization_switch")
                        )
                    }

                    Text(
                        text = "Yayınladığınız renkler ve yazılar güncelleme gerektirmeden tüm kullanıcılarda anlık olarak değişir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (config.updatedAt != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "Son güncelleme: ${DateFormatUtils.formatChatListTime(config.updatedAt)} • @${config.updatedByUsername.ifBlank { "imachat" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Live Preview Card
        item(key = "live_preview_card") {
            val previewBg = if (previewDarkMode) {
                parseLiveHexColorOrNull(bgDarkHex) ?: Color(0xFF14161A)
            } else {
                parseLiveHexColorOrNull(bgLightHex) ?: Color(0xFFF5F7FA)
            }
            val previewSurface = if (previewDarkMode) {
                parseLiveHexColorOrNull(surfaceDarkHex) ?: Color(0xFF1E222A)
            } else {
                parseLiveHexColorOrNull(surfaceLightHex) ?: Color.White
            }
            val previewPrimary = parseLiveHexColorOrNull(primaryHex) ?: MaterialTheme.colorScheme.primary
            val previewSecondary = parseLiveHexColorOrNull(secondaryHex) ?: MaterialTheme.colorScheme.secondary
            val onPreviewBg = if (previewBg.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
            val onPreviewSurface = if (previewSurface.luminance() > 0.45f) Color(0xFF0F172A) else Color.White
            val onPreviewPrimary = if (previewPrimary.luminance() > 0.45f) Color(0xFF0F172A) else Color.White

            val previewAppName = textOverrides["appName"]?.trim()?.takeIf { it.isNotEmpty() } ?: baseStrings.appName
            val previewTagline = textOverrides["splashTagline"]?.trim()?.takeIf { it.isNotEmpty() } ?: baseStrings.splashTagline
            val previewTabChat = textOverrides["tabChat"]?.trim()?.takeIf { it.isNotEmpty() } ?: baseStrings.tabChat
            val previewTabStatus = textOverrides["tabStatus"]?.trim()?.takeIf { it.isNotEmpty() } ?: baseStrings.tabStatus
            val previewTabProfile = textOverrides["tabProfile"]?.trim()?.takeIf { it.isNotEmpty() } ?: baseStrings.tabProfile

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Anlık Önizleme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { previewDarkMode = !previewDarkMode }
                                .testTag("admin_live_preview_mode_toggle")
                        ) {
                            Text(
                                text = if (previewDarkMode) "Koyu Görünüm" else "Açık Görünüm",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Mini simulated app frame
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = previewBg,
                        border = BorderStroke(1.dp, onPreviewBg.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = previewAppName,
                                        color = onPreviewBg,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = previewTagline,
                                        color = onPreviewBg.copy(alpha = 0.65f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(previewPrimary, previewSecondary))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = previewSurface,
                                border = BorderStroke(1.dp, onPreviewSurface.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Örnek Kart Yüzeyi",
                                            color = onPreviewSurface,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Tüm kullanıcıların ekranında anında görünür",
                                            color = onPreviewSurface.copy(alpha = 0.65f),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = previewPrimary
                                    ) {
                                        Text(
                                            text = "Buton",
                                            color = onPreviewPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // Mini bottom navigation bar preview
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = previewSurface,
                                border = BorderStroke(1.dp, onPreviewSurface.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = previewPrimary.copy(alpha = 0.18f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forum,
                                                contentDescription = null,
                                                tint = previewPrimary,
                                                modifier = Modifier
                                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = previewTabChat,
                                            color = previewPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = onPreviewSurface.copy(alpha = 0.55f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = previewTabStatus,
                                            color = onPreviewSurface.copy(alpha = 0.65f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = onPreviewSurface.copy(alpha = 0.55f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = previewTabProfile,
                                            color = onPreviewSurface.copy(alpha = 0.65f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Preset Theme Palettes
        item(key = "live_presets_card") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Hazır Renk Paletleri",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(LIVE_THEME_PRESETS, key = { it.id }) { preset ->
                            val isSelected = preset.primaryHex.equals(primaryHex, ignoreCase = true) &&
                                preset.secondaryHex.equals(secondaryHex, ignoreCase = true) &&
                                preset.bgDarkHex.equals(bgDarkHex, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        primaryHex = preset.primaryHex
                                        secondaryHex = preset.secondaryHex
                                        bgDarkHex = preset.bgDarkHex
                                        surfaceDarkHex = preset.surfaceDarkHex
                                        bgLightHex = preset.bgLightHex
                                        surfaceLightHex = preset.surfaceLightHex
                                        if (preset.id != "default") enabled = true
                                    }
                                    .testTag("admin_live_preset_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(preset.previewPrimary, preset.previewSecondary))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Seçili",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Individual Color Controls
        item(key = "live_colors_editor") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ColorLens,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Özel Renk Ayarları",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LiveColorFieldEditor(
                        label = "Ana Renk (Primary)",
                        hint = "Örn: #2563EB",
                        value = primaryHex,
                        swatches = ACCENT_SWATCHES,
                        testTag = "admin_color_primary",
                        onValueChange = { primaryHex = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    LiveColorFieldEditor(
                        label = "Vurgu Rengi (Secondary)",
                        hint = "Örn: #0EA5E9",
                        value = secondaryHex,
                        swatches = ACCENT_SWATCHES,
                        testTag = "admin_color_secondary",
                        onValueChange = { secondaryHex = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    LiveColorFieldEditor(
                        label = "Koyu Mod Arka Plan",
                        hint = "Örn: #0F172A",
                        value = bgDarkHex,
                        swatches = DARK_BG_SWATCHES,
                        testTag = "admin_color_bg_dark",
                        onValueChange = { bgDarkHex = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    LiveColorFieldEditor(
                        label = "Koyu Mod Kart Yüzeyi",
                        hint = "Örn: #1E293B",
                        value = surfaceDarkHex,
                        swatches = DARK_SURFACE_SWATCHES,
                        testTag = "admin_color_surface_dark",
                        onValueChange = { surfaceDarkHex = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    LiveColorFieldEditor(
                        label = "Açık Mod Arka Plan",
                        hint = "Örn: #F8FAFC",
                        value = bgLightHex,
                        swatches = LIGHT_BG_SWATCHES,
                        testTag = "admin_color_bg_light",
                        onValueChange = { bgLightHex = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    LiveColorFieldEditor(
                        label = "Açık Mod Kart Yüzeyi",
                        hint = "Örn: #FFFFFF",
                        value = surfaceLightHex,
                        swatches = LIGHT_SURFACE_SWATCHES,
                        testTag = "admin_color_surface_light",
                        onValueChange = { surfaceLightHex = it }
                    )
                }
            }
        }

        // 5. Text Overrides Header & Search
        item(key = "live_texts_header") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Uygulama Yazıları ($activeOverrideCount özelleştirildi)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "Boş bırakılan alanlarda varsayılan metin görünür. Değiştirdiğiniz yazılar tüm kullanıcılarda anında güncellenir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = textSearchQuery,
                        onValueChange = { textSearchQuery = it },
                        placeholder = { Text("Yazı veya bölüm ara...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (textSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { textSearchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_live_text_search_input")
                    )
                }
            }
        }

        // Grouped Text Override Cards
        filteredGroups.forEach { (groupName, fields) ->
            item(key = "text_group_$groupName") {
                val isExpanded = textSearchQuery.isNotBlank() || (expandedGroups[groupName] == true)
                val changedInGroup = fields.count { !textOverrides[it.key].isNullOrBlank() }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (changedInGroup > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { expandedGroups[groupName] = !isExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("admin_text_group_toggle_$groupName"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (changedInGroup > 0) {
                                        "${fields.size} alan • $changedInGroup değiştirildi"
                                    } else {
                                        "${fields.size} alan"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (changedInGroup > 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                fields.forEach { fieldMeta ->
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
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Action Buttons
        item(key = "live_action_buttons") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_live_publish_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PublishedWithChanges,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (enabled) "Yayınla & Tüm Kullanıcılara Uygula" else "Ayarları Kaydet (Kapalı)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showResetDialog = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_live_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Varsayılana Sıfırla", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiveColorFieldEditor(
    label: String,
    hint: String,
    value: String,
    swatches: List<String>,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    val parsedColor = parseLiveHexColorOrNull(value)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(parsedColor ?: MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = 1.5.dp,
                        color = if (parsedColor != null) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (parsedColor == null) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Varsayılan renk",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            OutlinedTextField(
                value = value,
                onValueChange = { raw ->
                    val filtered = raw
                        .uppercase(Locale.US)
                        .filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                        .take(7)
                    onValueChange(filtered)
                },
                label = { Text(label) },
                placeholder = { Text(hint) },
                singleLine = true,
                isError = value.isNotBlank() && parsedColor == null,
                supportingText = if (value.isNotBlank() && parsedColor == null) {
                    { Text("Geçerli #RRGGBB kodu girin") }
                } else null,
                trailingIcon = {
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onValueChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Rengi sıfırla")
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            swatches.forEach { hex ->
                val swatchColor = parseLiveHexColorOrNull(hex) ?: return@forEach
                val isSelected = value.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onValueChange(hex) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Seçili",
                                tint = if (swatchColor.luminance() > 0.45f) Color(0xFF0F172A) else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LiveTextOverrideField(
    meta: LiveTextFieldMeta,
    defaultText: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(meta.label) },
        placeholder = { Text(defaultText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingText = {
            Text(
                text = "Varsayılan: $defaultText",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Varsayılana dön")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_text_field_${meta.key}")
    )
}
