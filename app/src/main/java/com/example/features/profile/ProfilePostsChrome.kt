package com.example.features.profile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise

enum class ProfilePostsViewMode {
    GRID,
    FEED
}

enum class ProfilePostsFilter {
    ALL,
    PHOTO,
    VIDEO,
    PINNED
}

@Composable
fun ProfilePostsHeaderCard(
    title: String,
    subtitle: String,
    count: Int,
    showCount: Boolean,
    isOwner: Boolean,
    shareLabel: String,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) Color(0xFF151921) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE2E8F0)
        ),
        shadowElevation = if (isDark) 0.dp else 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                PrimaryBlue.copy(alpha = if (isDark) 0.16f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.08f, size.height * 0.5f),
                            radius = size.height * 1.6f
                        ),
                        center = Offset(size.width * 0.08f, size.height * 0.5f),
                        radius = size.height * 1.6f
                    )
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(PrimaryBlue, Color(0xFF1E88B5))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Collections,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveEditableSpot(
                            key = "postsTitle",
                            shape = RoundedCornerShape(8.dp),
                            showBadge = false
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    letterSpacing = (-0.25).sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showCount) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.11f) else Color(0xFFF1F5F9),
                                border = BorderStroke(
                                    0.7.dp,
                                    if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)
                                )
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else Color(0xFF0F172A),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isOwner) {
                Spacer(modifier = Modifier.width(8.dp))
                LiveEditableSpot(
                    key = "sharePost",
                    colorRole = LiveColorRole.PRIMARY,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Surface(
                        onClick = onShareClick,
                        shape = RoundedCornerShape(999.dp),
                        color = PrimaryBlue,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_inline_add_post_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = shareLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfilePostsToolbar(
    viewMode: ProfilePostsViewMode,
    selectedFilter: ProfilePostsFilter,
    allCount: Int,
    photoCount: Int,
    videoCount: Int,
    pinnedCount: Int,
    onViewModeChange: (ProfilePostsViewMode) -> Unit,
    onFilterChange: (ProfilePostsFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Horizontal Filter Pills
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PostFilterPill(
                label = "Tümü ($allCount)",
                icon = null,
                selected = selectedFilter == ProfilePostsFilter.ALL,
                isDark = isDark,
                onClick = { onFilterChange(ProfilePostsFilter.ALL) },
                testTag = "profile_posts_filter_all"
            )
            if (photoCount > 0) {
                PostFilterPill(
                    label = "Fotoğraf ($photoCount)",
                    icon = Icons.Rounded.Collections,
                    selected = selectedFilter == ProfilePostsFilter.PHOTO,
                    isDark = isDark,
                    onClick = { onFilterChange(ProfilePostsFilter.PHOTO) },
                    testTag = "profile_posts_filter_photo"
                )
            }
            if (videoCount > 0) {
                PostFilterPill(
                    label = "Video ($videoCount)",
                    icon = Icons.Rounded.Videocam,
                    selected = selectedFilter == ProfilePostsFilter.VIDEO,
                    isDark = isDark,
                    onClick = { onFilterChange(ProfilePostsFilter.VIDEO) },
                    testTag = "profile_posts_filter_video"
                )
            }
            if (pinnedCount > 0) {
                PostFilterPill(
                    label = "Sabitli ($pinnedCount)",
                    icon = Icons.Rounded.PushPin,
                    selected = selectedFilter == ProfilePostsFilter.PINNED,
                    isDark = isDark,
                    onClick = { onFilterChange(ProfilePostsFilter.PINNED) },
                    testTag = "profile_posts_filter_pinned"
                )
            }
        }

        // Segmented Grid / Feed View Switcher
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) Color(0xFF151921) else Color(0xFFF1F5F9),
            border = BorderStroke(
                0.8.dp,
                if (isDark) Color.White.copy(alpha = 0.1f) else Color(0xFFE2E8F0)
            )
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PostViewToggleChip(
                    icon = Icons.Rounded.GridView,
                    contentDescription = "Izgara görünümü",
                    selected = viewMode == ProfilePostsViewMode.GRID,
                    onClick = { onViewModeChange(ProfilePostsViewMode.GRID) },
                    testTag = "profile_posts_view_grid"
                )
                PostViewToggleChip(
                    icon = Icons.Rounded.ViewAgenda,
                    contentDescription = "Akış görünümü",
                    selected = viewMode == ProfilePostsViewMode.FEED,
                    onClick = { onViewModeChange(ProfilePostsViewMode.FEED) },
                    testTag = "profile_posts_view_feed"
                )
            }
        }
    }
}

@Composable
private fun PostFilterPill(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> PrimaryBlue
            isDark -> Color(0xFF151921)
            else -> Color.White
        },
        animationSpec = tween(180),
        label = "post_filter_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> Color.White
            isDark -> Color.White.copy(alpha = 0.82f)
            else -> Color(0xFF334155)
        },
        animationSpec = tween(180),
        label = "post_filter_fg"
    )
    val borderColor = when {
        selected -> PrimaryBlue
        isDark -> Color.White.copy(alpha = 0.1f)
        else -> Color(0xFFE2E8F0)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else Turquoise,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PostViewToggleChip(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) PrimaryBlue else Color.Transparent,
        animationSpec = tween(180),
        label = "post_view_toggle_bg"
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun EditorialTextPostBanner(
    title: String,
    body: String,
    seed: Int,
    modifier: Modifier = Modifier
) {
    val gradientColors = when (kotlin.math.abs(seed) % 3) {
        0 -> listOf(Color(0xFF0B1F3A), Color(0xFF134E6F))
        1 -> listOf(Color(0xFF0F2942), PrimaryBlue)
        else -> listOf(Color(0xFF112233), Color(0xFF0E7490))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 168.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradientColors))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.18f),
                        radius = size.width * 0.55f
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.18f),
                    radius = size.width * 0.55f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Turquoise.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.9f),
                        radius = size.width * 0.48f
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.9f),
                    radius = size.width * 0.48f
                )
            }
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp)
            )
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = (-0.3).sp,
                        lineHeight = 26.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (body.isNotBlank()) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 22.sp
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Turquoise.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
fun ProfilePostsStatusCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isDark) Color(0xFF151921) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE2E8F0)
        ),
        shadowElevation = if (isDark) 0.dp else 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                PrimaryBlue.copy(alpha = if (isDark) 0.14f else 0.07f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.28f),
                            radius = size.width * 0.42f
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.28f),
                        radius = size.width * 0.42f
                    )
                }
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(PrimaryBlue.copy(alpha = 0.18f), Turquoise.copy(alpha = 0.14f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDark) Color.White else PrimaryBlue,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
