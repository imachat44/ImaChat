package com.example.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LiveColorRole
import com.example.core.i18n.LiveEditableSpot
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

@Composable
fun ImaChatBottomNavBar(
    visibleTabs: List<MainTab>,
    currentTab: MainTab,
    strings: AppStrings,
    totalUnreadChats: Int,
    hasUnseenStatuses: Boolean,
    profilePhotoUrl: String?,
    profileDisplayName: String,
    channelsTabShowsPostsOnly: Boolean = false,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f || isSystemInDarkTheme() && colorScheme.surface.luminance() < 0.5f
    val dockShape = RoundedCornerShape(26.dp)
    val dockBackground = if (isDark) {
        Brush.verticalGradient(
            listOf(
                colorScheme.surfaceContainerHigh,
                colorScheme.surfaceContainer
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                colorScheme.surfaceContainerLowest,
                colorScheme.surfaceContainerLow
            )
        )
    }
    val borderBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.Black.copy(alpha = 0.08f),
                Color.Black.copy(alpha = 0.04f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = dockShape,
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
                )
                .clip(dockShape)
                .background(dockBackground)
                .border(BorderStroke(1.dp, borderBrush), dockShape)
                .height(66.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                visibleTabs.forEach { tab ->
                    val isSelected = currentTab == tab
                    val tabEditKey = when (tab) {
                        MainTab.CHAT -> "tabChat"
                        MainTab.STATUS -> "tabStatus"
                        MainTab.CHANNELS -> "tabChannels"
                        MainTab.PROFILE -> "tabProfile"
                        MainTab.CALLS -> null
                    }
                    val dynamicLabel = if (tab == MainTab.CHANNELS && channelsTabShowsPostsOnly) {
                        "Gönderiler"
                    } else {
                        tab.title(strings)
                    }
                    LiveEditableSpot(
                        key = tabEditKey,
                        label = if (tab == MainTab.CALLS) "Aramalar Sekmesi" else null,
                        group = "Alt Sekmeler",
                        colorRole = LiveColorRole.PRIMARY,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        BottomNavDockItem(
                            tab = tab,
                            label = dynamicLabel,
                            selected = isSelected,
                            unreadCount = if (tab == MainTab.CHAT) totalUnreadChats else 0,
                            showDot = tab == MainTab.STATUS && hasUnseenStatuses,
                            profilePhotoUrl = profilePhotoUrl,
                            profileDisplayName = profileDisplayName,
                            channelsTabShowsPostsOnly = channelsTabShowsPostsOnly,
                            isDark = isDark,
                            dockSurfaceColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest,
                            onClick = { onTabSelected(tab) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavDockItem(
    tab: MainTab,
    label: String,
    selected: Boolean,
    unreadCount: Int,
    showDot: Boolean,
    profilePhotoUrl: String?,
    profileDisplayName: String,
    channelsTabShowsPostsOnly: Boolean,
    isDark: Boolean,
    dockSurfaceColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val colorScheme = MaterialTheme.colorScheme

    val accentColor = when (tab) {
        MainTab.CHAT -> colorScheme.primary
        MainTab.STATUS -> Turquoise
        MainTab.CHANNELS -> PrimaryBlue
        MainTab.CALLS -> Turquoise
        MainTab.PROFILE -> colorScheme.primary
    }

    val iconTint by animateColorAsState(
        targetValue = if (selected) accentColor else colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        animationSpec = tween(220),
        label = "nav_icon_tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) {
            if (isDark) Color.White else accentColor
        } else {
            colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        },
        animationSpec = tween(220),
        label = "nav_label_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_icon_scale"
    )
    val pillWidth by animateDpAsState(
        targetValue = if (selected) 48.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_pill_width"
    )
    val indicatorBarWidth by animateDpAsState(
        targetValue = if (selected) 18.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_indicator_bar"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(200),
        label = "nav_pill_alpha"
    )
    val itemShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(itemShape)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = accentColor.copy(alpha = 0.25f)),
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(tab.testTag),
        contentAlignment = Alignment.Center
    ) {
        // Subtle glowing pill backdrop behind selected item
        if (pillAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight()
                    .clip(itemShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentColor.copy(alpha = (if (isDark) 0.2f else 0.14f) * pillAlpha),
                                accentColor.copy(alpha = (if (isDark) 0.08f else 0.05f) * pillAlpha)
                            )
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        color = accentColor.copy(alpha = (if (isDark) 0.34f else 0.22f) * pillAlpha),
                        shape = itemShape
                    )
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top micro accent bar for active tab
            Box(
                modifier = Modifier
                    .width(indicatorBarWidth)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(listOf(accentColor, PrimaryBlue))
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier.height(28.dp),
                contentAlignment = Alignment.Center
            ) {
                // Soft inner halo circle behind icon when selected
                if (pillWidth > 1.dp) {
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(26.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accentColor.copy(alpha = (if (isDark) 0.14f else 0.1f) * pillAlpha))
                    )
                }

                if (tab == MainTab.PROFILE && (profilePhotoUrl?.isNotBlank() == true || profileDisplayName.isNotBlank())) {
                    val ringModifier = if (selected) {
                        Modifier
                            .border(
                                width = 1.8.dp,
                                brush = Brush.linearGradient(listOf(PrimaryBlue, Turquoise, PurpleAccent)),
                                shape = CircleShape
                            )
                            .padding(2.dp)
                    } else {
                        Modifier
                            .border(
                                width = 1.dp,
                                color = colorScheme.outlineVariant.copy(alpha = 0.7f),
                                shape = CircleShape
                            )
                            .padding(1.dp)
                    }
                    Box(
                        modifier = Modifier
                            .scale(iconScale)
                            .then(ringModifier),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            photoUrl = profilePhotoUrl,
                            displayName = profileDisplayName,
                            size = 21.dp
                        )
                    }
                } else {
                    val resolvedIcon = if (tab == MainTab.CHANNELS && channelsTabShowsPostsOnly) {
                        if (selected) Icons.Rounded.DynamicFeed else Icons.Outlined.DynamicFeed
                    } else {
                        if (selected) tab.selectedIcon else tab.unselectedIcon
                    }
                    Icon(
                        imageVector = resolvedIcon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale)
                    )
                }

                // Unread chat count pill badge
                if (unreadCount > 0) {
                    val badgeText = if (unreadCount > 99) "99+" else unreadCount.toString()
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-3).dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(dockSurfaceColor)
                            .padding(1.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(PrimaryBlue, PurpleAccent))
                                )
                                .padding(horizontal = 4.5.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = badgeText,
                                color = Color.White,
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Subtle unseen status indicator dot
                if (showDot && unreadCount == 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 8.dp, y = 0.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dockSurfaceColor)
                            .padding(1.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ErrorRed)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = label,
                fontSize = 10.5.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = labelTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
