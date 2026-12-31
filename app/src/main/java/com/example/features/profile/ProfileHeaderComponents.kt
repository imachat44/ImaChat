package com.example.features.profile

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

data class ProfileStatItem(
    val count: Int,
    val label: String,
    val accentColor: Color = PrimaryBlue,
    val icon: ImageVector? = null,
    val liveEditKey: String? = null,
    val onClick: () -> Unit
)

/**
 * Full-bleed edge-to-edge hero cover banner with frosted floating top controls,
 * ambient radial glow when no cover image is set, and a curved sheet seam at the bottom.
 */
@Composable
fun ProfileHeroBanner(
    coverUrl: String,
    coverContentDescription: String,
    bannerHeight: Dp? = null,
    leadingOverlay: @Composable (() -> Unit)? = null,
    titleOverlay: @Composable (() -> Unit)? = null,
    trailingOverlay: @Composable RowScope.() -> Unit = {},
    avatarContent: @Composable BoxScope.() -> Unit,
    seamTrailingContent: @Composable (BoxScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val surfaceBg = MaterialTheme.colorScheme.background
    val curveOverlap = 26.dp

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Adapt cover height across devices using Facebook cover photo proportions:
        // Mobile (640x360 -> 16:9 = 0.5625) interpolating smoothly to Desktop/Tablet (820x312 -> 0.3805).
        val widthDp = maxWidth.value
        val facebookRatio = when {
            widthDp <= 600f -> 360f / 640f
            widthDp >= 840f -> 312f / 820f
            else -> {
                val t = (widthDp - 600f) / (840f - 600f)
                (360f / 640f) + t * ((312f / 820f) - (360f / 640f))
            }
        }
        val effectiveBannerHeight = bannerHeight ?: (maxWidth * facebookRatio).coerceIn(190.dp, 320.dp)

        // Cover visual layer extending behind status bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(effectiveBannerHeight)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF102A4C),
                            Color(0xFF1A4B84),
                            PrimaryBlue.copy(alpha = 0.90f),
                            Color(0xFF147494)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(1100f, 650f)
                    )
                )
                .drawBehind {
                    if (coverUrl.isBlank()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.16f, size.height * 0.22f),
                                radius = size.width * 0.50f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Turquoise.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.86f, size.height * 0.68f),
                                radius = size.width * 0.46f
                            )
                        )
                    }
                }
        ) {
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = coverContentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top scrim for crisp readability of floating glass icons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.46f),
                                Color.Black.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Bottom subtle vignette scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.26f)
                            )
                        )
                    )
            )
        }

        // Curved sheet transition overlapping the bottom of the cover with subtle top hairline
        val isDarkBanner = surfaceBg.luminance() < 0.5f
        Surface(
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            color = surfaceBg,
            border = BorderStroke(
                width = 0.75.dp,
                color = if (isDarkBanner) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = effectiveBannerHeight - curveOverlap)
                .height(68.dp)
        ) {}

        // Floating top bar inside status bar insets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingOverlay != null) {
                leadingOverlay()
            }
            if (titleOverlay != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    titleOverlay()
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = trailingOverlay
            )
        }

        // Overlapping avatar & optional trailing badge/chip on the seam
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = effectiveBannerHeight - 62.dp)
        ) {
            avatarContent()
            if (seamTrailingContent != null) {
                seamTrailingContent()
            }
        }
    }
}

/**
 * Frosted circular floating button for hero cover overlays with guaranteed 48.dp touch target.
 */
@Composable
fun ProfileOverlayIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    tint: Color = Color.White,
    containerColor: Color = Color.Black.copy(alpha = 0.34f)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "overlay_btn_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(containerColor)
                .border(
                    width = 0.9.dp,
                    color = Color.White.copy(alpha = 0.28f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        if (badgeCount > 0) {
            val badgeText = if (badgeCount > 99) "99+" else badgeCount.toString()
            Surface(
                shape = CircleShape,
                color = com.example.ui.theme.ErrorRed,
                contentColor = Color.White,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.92f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        translationX = 4.dp.toPx()
                        translationY = (-1).dp.toPx()
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(
                        horizontal = if (badgeText.length > 1) 5.dp else 5.5.dp,
                        vertical = 1.dp
                    )
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Elevated pill label for username overlay in top bar over cover image.
 */
@Composable
fun ProfileOverlayHandlePill(
    text: String,
    trailingContent: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.34f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/**
 * Stylish clickable or static @username pill chip placed under the display name.
 */
@Composable
fun ProfileUsernameChip(
    username: String,
    showSwitcherChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = PrimaryBlue.copy(alpha = 0.10f),
        border = BorderStroke(0.8.dp, PrimaryBlue.copy(alpha = 0.22f)),
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "@$username",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSwitcherChevron) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Hesap Değiştir",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Refined, understated single-surface stats strip with tabular numbers, subtle inline icons,
 * tapered hairline dividers, and gentle press feedback.
 */
@Composable
fun ProfileStatsStrip(
    items: List<ProfileStatItem>,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isCompact = items.size >= 4
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.46f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val dividerPeakColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    val dividerBrush = remember(dividerPeakColor) {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, dividerPeakColor, Color.Transparent)
        )
    }
    val countColor = if (isDark) Color.White.copy(alpha = 0.96f) else MaterialTheme.colorScheme.onSurface
    val labelColor = if (isDark) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.95f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "profile_stat_press_scale"
                )

                LiveEditableSpot(
                    key = item.liveEditKey,
                    label = if (item.liveEditKey == null) item.label else null,
                    group = "Profil",
                    colorRole = if (isDark) LiveColorRole.SURFACE_DARK else LiveColorRole.SURFACE_LIGHT,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = item.onClick
                            )
                            .padding(
                                vertical = 12.dp,
                                horizontal = if (isCompact) 3.dp else 6.dp
                            )
                    ) {
                        Text(
                            text = formatProfileStatCount(item.count),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (isCompact) 18.5.sp else 21.sp,
                                lineHeight = if (isCompact) 22.sp else 25.sp,
                                fontFeatureSettings = "tnum",
                                letterSpacing = (-0.5).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = countColor,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (item.icon != null && !isCompact) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = labelColor.copy(alpha = 0.78f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    letterSpacing = 0.1.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (index < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(32.dp)
                            .background(dividerBrush)
                    )
                }
            }
        }
    }
}

private fun formatProfileStatCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", count / 1_000_000f).replace(".0M", "M")
    count >= 10_000 -> String.format(java.util.Locale.US, "%.1fB", count / 1_000f).replace(".0B", "B")
    else -> count.toString()
}

/**
 * Primary pill button with rich gradient fill and tactile spring press scale.
 */
@Composable
fun ProfilePrimaryGradientButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    gradientColors: List<Color> = listOf(PrimaryBlue, Color(0xFF1BA9C8)),
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "primary_pill_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 1.dp else 5.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = gradientColors.first().copy(alpha = 0.35f),
                spotColor = gradientColors.first().copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(gradientColors))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Secondary soft elevated tonal button matching ProfilePrimaryGradientButton dimensions.
 */
@Composable
fun ProfileSecondaryTonalButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "secondary_pill_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp,
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact 50x50 squircle action button for quick icons (e.g., Call, Share) beside primary pills.
 */
@Composable
fun ProfileIconSquircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Turquoise,
    containerColor: Color = Turquoise.copy(alpha = 0.14f),
    borderColor: Color = Turquoise.copy(alpha = 0.42f),
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squircle_btn_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/**
 * Sleek editorial bio card with a slim primary vertical accent bar and soft matte surface.
 */
@Composable
fun ProfileEditorialBioCard(
    text: androidx.compose.ui.text.AnnotatedString,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .width(3.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(PrimaryBlue, Turquoise)
                        )
                    )
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

