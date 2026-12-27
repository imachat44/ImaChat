package com.example.features.status

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.core.model.StatusOverlayItem
import com.example.core.model.TextAlignOption
import com.example.ui.theme.PrimaryBlue

internal data class StudioThemePreset(
    val label: String,
    val bgSpec: String
)

/**
 * Curated studio background presets encoded within Firestore's 16-char limit
 * ("#RRGGBB,#RRGGBB" is 15 chars). Legacy single-hex values stay fully compatible.
 */
internal val STUDIO_THEME_PRESETS = listOf(
    StudioThemePreset("Okyanus", "#1E40AF,#06B6D4"),
    StudioThemePreset("Kuzey Işığı", "#0F766E,#6366F1"),
    StudioThemePreset("Gün Batımı", "#F97316,#E11D48"),
    StudioThemePreset("Neon Mor", "#6D28D9,#EC4899"),
    StudioThemePreset("Kiraz", "#BE123C,#FB7185"),
    StudioThemePreset("Zümrüt", "#065F46,#10B981"),
    StudioThemePreset("Altın Gece", "#1E293B,#D97706"),
    StudioThemePreset("Buz Mavisi", "#0369A1,#38BDF8"),
    StudioThemePreset("Kozmik", "#0F172A,#4C1D95"),
    StudioThemePreset("Gece", "#0B1120,#1E293B")
)

internal fun parseStatusBackgroundColors(
    raw: String,
    fallback: Color = PrimaryBlue
): Pair<Color, Color> {
    val parts = raw.trim().split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size >= 2) {
        val start = parseColorSafe(parts[0], fallback)
        val end = parseColorSafe(parts[1], lerp(start, Color.Black, 0.25f))
        return start to end
    }
    val base = parseColorSafe(parts.firstOrNull().orEmpty(), fallback)
    return lerp(base, Color.White, 0.08f) to lerp(base, Color.Black, 0.26f)
}

internal fun parseStatusBackgroundBrush(
    raw: String,
    fallback: Color = PrimaryBlue
): Brush {
    val (start, end) = parseStatusBackgroundColors(raw, fallback)
    val mid = lerp(start, end, 0.52f)
    return Brush.linearGradient(colors = listOf(start, mid, end))
}

internal fun primaryStatusColor(
    raw: String,
    fallback: Color = PrimaryBlue
): Color {
    val first = raw.trim().substringBefore(",").trim()
    return parseColorSafe(first, fallback)
}

internal data class TextStylePreset(
    val id: String,
    val label: String,
    val fontSizeSp: Float,
    val textColorHex: String,
    val bgColorHex: String,
    val align: TextAlignOption
)

internal val STUDIO_TEXT_STYLE_PRESETS = listOf(
    TextStylePreset("classic", "Klasik", 24f, "#FFFFFF", "TRANSPARENT", TextAlignOption.CENTER),
    TextStylePreset("card", "Kart", 21f, "#142D4E", "#FFFFFF", TextAlignOption.CENTER),
    TextStylePreset("bold_dark", "Vurgu", 26f, "#FFFFFF", "#000000", TextAlignOption.CENTER),
    TextStylePreset("neon", "Neon", 25f, "#20C9C3", "#111827", TextAlignOption.CENTER),
    TextStylePreset("headline", "Başlık", 34f, "#FDE047", "TRANSPARENT", TextAlignOption.CENTER),
    TextStylePreset("note", "Not", 18f, "#FFFFFF", "#2878F0", TextAlignOption.START)
)

internal data class StatusUndoSnapshot(
    val bgColorHex: String,
    val overlays: List<StatusOverlayItem>,
    val pollQuestion: String,
    val pollOptions: List<String>,
    val questionBoxPrompt: String
)
