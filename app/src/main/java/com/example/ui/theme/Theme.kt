package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.applyLiveTextOverrides
import com.example.core.model.FontScaleOption
import com.example.core.model.LiveCustomizationConfig
import com.example.core.model.ThemeMode
import com.example.core.util.SpecialDayResolver

val LocalIsNewYearSnowTheme = staticCompositionLocalOf { false }

private val ImaChatLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueContainer,
    onPrimaryContainer = DeepNavy,
    secondary = Turquoise,
    onSecondary = DeepNavy,
    secondaryContainer = TurquoiseContainer,
    onSecondaryContainer = DeepNavy,
    tertiary = PurpleAccent,
    onTertiary = Color.White,
    tertiaryContainer = PurpleContainer,
    onTertiaryContainer = DeepNavy,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color(0xFFF8F9FA),
    surfaceContainerLow = Color(0xFFF1F2F4),
    surfaceContainer = Color(0xFFEAECEF),
    surfaceContainerHigh = Color(0xFFE3E5EA),
    surfaceContainerHighest = Color(0xFFDBDDE3),
    outline = Color(0xFFC7CBD3),
    outlineVariant = Color(0xFFD8DBE2),
    error = ErrorRed,
    onError = Color(0xFFF7F9FC)
)

private val ImaChatDarkColorScheme = darkColorScheme(
    primary = PrimaryBlueDarkMode,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueContainerDark,
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = TurquoiseDarkMode,
    onSecondary = DarkBackground,
    secondaryContainer = TurquoiseContainerDark,
    onSecondaryContainer = Color(0xFFD6FAF8),
    tertiary = PurpleAccentDarkMode,
    onTertiary = Color.White,
    tertiaryContainer = PurpleContainerDark,
    onTertiaryContainer = Color(0xFFECE4FF),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF1C1E21),
    surfaceContainerLow = Color(0xFF24262A),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = Color(0xFF535760),
    outlineVariant = Color(0xFF393C43),
    error = ErrorRedDark,
    onError = DarkBackground
)

private val ImaChatNewYearSnowLightColorScheme = lightColorScheme(
    primary = SnowIcePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = SnowIceContainerLight,
    onPrimaryContainer = Color(0xFF0A2E1D),
    secondary = SnowFrostCyanLight,
    onSecondary = Color.White,
    secondaryContainer = SnowFrostContainerLight,
    onSecondaryContainer = Color(0xFF4A0E0E),
    tertiary = NewYearGoldLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF452403),
    background = SnowMistLight,
    onBackground = Color(0xFF102124),
    surface = SnowSurfaceLight,
    onSurface = Color(0xFF102124),
    surfaceVariant = SnowSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF495F65),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F8FA),
    surfaceContainer = Color(0xFFEAF2F5),
    surfaceContainerHigh = Color(0xFFE0EBF0),
    surfaceContainerHighest = Color(0xFFD6E4EA),
    outline = Color(0xFFBDD0D8),
    outlineVariant = Color(0xFFD5E2E8),
    error = ErrorRed,
    onError = Color(0xFFF7F9FC)
)

private val ImaChatNewYearSnowDarkColorScheme = darkColorScheme(
    primary = SnowIcePrimaryDark,
    onPrimary = Color(0xFF05291C),
    primaryContainer = SnowIceContainerDark,
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = SnowFrostCyanDark,
    onSecondary = Color(0xFF3A0B0B),
    secondaryContainer = SnowFrostContainerDark,
    onSecondaryContainer = Color(0xFFFEE2E2),
    tertiary = NewYearGoldDark,
    onTertiary = Color(0xFF311D02),
    tertiaryContainer = Color(0xFF4B3208),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = SnowNightDark,
    onBackground = Color(0xFFF0F8F8),
    surface = SnowNightSurfaceDark,
    onSurface = Color(0xFFF0F8F8),
    surfaceVariant = SnowNightSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFC2D7DB),
    surfaceContainerLowest = Color(0xFF172529),
    surfaceContainerLow = Color(0xFF1F3035),
    surfaceContainer = SnowNightSurfaceDark,
    surfaceContainerHigh = SnowNightSurfaceElevatedDark,
    surfaceContainerHighest = SnowNightSurfaceHighestDark,
    outline = Color(0xFF486A73),
    outlineVariant = Color(0xFF324C53),
    error = ErrorRedDark,
    onError = SnowNightDark
)

val ImaChatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ImaChatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScaleOption: FontScaleOption = FontScaleOption.MEDIUM,
    isNewYearSnowTheme: Boolean = remember(SpecialDayResolver.todayKey()) {
        SpecialDayResolver.isTodayNewYearSnowTheme()
    },
    useMiceFont: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scaleMultiplier = when (fontScaleOption) {
        FontScaleOption.SMALL -> 0.90f
        FontScaleOption.MEDIUM -> 1.0f
        FontScaleOption.LARGE -> 1.14f
    }

    val colorScheme = when {
        isNewYearSnowTheme && darkTheme -> ImaChatNewYearSnowDarkColorScheme
        isNewYearSnowTheme -> ImaChatNewYearSnowLightColorScheme
        darkTheme -> ImaChatDarkColorScheme
        else -> ImaChatLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIsNewYearSnowTheme provides isNewYearSnowTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildImaChatTypography(scaleMultiplier, useMiceFont),
            shapes = ImaChatShapes,
            content = content
        )
    }
}

val LocalLiveCustomizationConfig = staticCompositionLocalOf { LiveCustomizationConfig() }

fun parseLiveHexColorOrNull(raw: String): Color? {
    val clean = raw.trim().removePrefix("#").uppercase()
    if (clean.length != 6 || !clean.all { it in '0'..'9' || it in 'A'..'F' }) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or rgb)
}

private fun contrastingOnColor(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF0F172A) else Color.White

fun applyLiveColorSchemeOverrides(
    base: ColorScheme,
    config: LiveCustomizationConfig
): ColorScheme {
    if (!config.enabled) return base
    val isDark = base.background.luminance() < 0.5f

    val primary = parseLiveHexColorOrNull(config.primaryColorHex) ?: base.primary
    val secondary = parseLiveHexColorOrNull(config.secondaryColorHex) ?: base.secondary
    val bgHex = if (isDark) config.backgroundColorDarkHex else config.backgroundColorLightHex
    val surfaceHex = if (isDark) config.surfaceColorDarkHex else config.surfaceColorLightHex
    val background = parseLiveHexColorOrNull(bgHex) ?: base.background
    val surface = parseLiveHexColorOrNull(surfaceHex) ?: base.surface

    val onPrimary = if (primary != base.primary) contrastingOnColor(primary) else base.onPrimary
    val onSecondary = if (secondary != base.secondary) contrastingOnColor(secondary) else base.onSecondary
    val onBackground = if (background != base.background) contrastingOnColor(background) else base.onBackground
    val onSurface = if (surface != base.surface) contrastingOnColor(surface) else base.onSurface

    val primaryContainer = if (primary != base.primary) {
        if (isDark) lerp(surface, primary, 0.30f) else lerp(Color.White, primary, 0.16f)
    } else base.primaryContainer
    val onPrimaryContainer = if (primary != base.primary) contrastingOnColor(primaryContainer) else base.onPrimaryContainer

    val secondaryContainer = if (secondary != base.secondary) {
        if (isDark) lerp(surface, secondary, 0.28f) else lerp(Color.White, secondary, 0.16f)
    } else base.secondaryContainer
    val onSecondaryContainer = if (secondary != base.secondary) contrastingOnColor(secondaryContainer) else base.onSecondaryContainer

    val surfaceVariant = if (surface != base.surface) {
        if (isDark) lerp(surface, Color.White, 0.08f) else lerp(surface, Color.Black, 0.05f)
    } else base.surfaceVariant

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        surfaceContainerLowest = if (surface != base.surface) lerp(background, surface, 0.4f) else base.surfaceContainerLowest,
        surfaceContainerLow = if (surface != base.surface) lerp(background, surface, 0.7f) else base.surfaceContainerLow,
        surfaceContainer = surface,
        surfaceContainerHigh = if (surface != base.surface) lerp(surface, if (isDark) Color.White else Color.Black, 0.06f) else base.surfaceContainerHigh,
        surfaceContainerHighest = if (surface != base.surface) lerp(surface, if (isDark) Color.White else Color.Black, 0.11f) else base.surfaceContainerHighest
    )
}

@Composable
fun ImaChatLiveCustomizationProvider(
    config: LiveCustomizationConfig,
    content: @Composable () -> Unit
) {
    val baseColors = MaterialTheme.colorScheme
    val baseStrings = LocalAppStrings.current

    val effectiveColors = remember(baseColors, config) {
        applyLiveColorSchemeOverrides(baseColors, config)
    }
    val effectiveStrings = remember(baseStrings, config.enabled, config.textOverrides) {
        if (config.enabled) applyLiveTextOverrides(baseStrings, config.textOverrides) else baseStrings
    }

    CompositionLocalProvider(
        LocalLiveCustomizationConfig provides config,
        LocalAppStrings provides effectiveStrings
    ) {
        MaterialTheme(
            colorScheme = effectiveColors,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content
        )
    }
}

