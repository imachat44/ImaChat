package com.example.features.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.util.SpecialDayKind
import com.example.core.util.SpecialDayPrefs
import com.example.core.util.SpecialDayResolver
import kotlinx.coroutines.delay
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.sin

/**
 * Tracks the current local calendar date key (YYYY-MM-DD) and updates automatically
 * when resuming the app or crossing midnight, so special-day banners and themes
 * appear and disappear promptly without restarting.
 */
@Composable
fun rememberTodaySpecialDayKey(): String {
    var todayKey by remember { mutableStateOf(SpecialDayResolver.todayKey()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latest = SpecialDayResolver.todayKey()
                if (latest != todayKey) {
                    todayKey = latest
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(todayKey) {
        delay(SpecialDayResolver.millisUntilNextMidnight())
        val latest = SpecialDayResolver.todayKey()
        if (latest != todayKey) {
            todayKey = latest
        }
    }

    return todayKey
}

private data class SpecialDayVisualTheme(
    val gradientColors: List<Color>,
    val borderBrush: Brush,
    val badgeBgColors: List<Color>,
    val badgeBorderColor: Color,
    val eyebrowText: String,
    val eyebrowBg: Color,
    val eyebrowColor: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val defaultSubtitle: String?,
    val sparkleColors: List<Color>,
    val bokehColor: Color,
    val trailingIcon: ImageVector?,
    val trailingIconTint: Color,
    val showCelebrationEffects: Boolean,
    val fallbackEmoji: String
)

private data class ParsedGreetingText(
    val emoji: String,
    val title: String,
    val subtitle: String?
)

private fun parseGreetingMessage(raw: String, fallbackEmoji: String): ParsedGreetingText {
    val trimmed = raw.trim()
    val parts = trimmed.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }
    val primaryRaw = parts.firstOrNull().orEmpty()
    val secondaryRaw = if (parts.size > 1) parts.drop(1).joinToString(" • ") else null

    val breakIterator = BreakIterator.getCharacterInstance()
    breakIterator.setText(primaryRaw)
    val end = breakIterator.next()
    var emoji = fallbackEmoji
    var title = primaryRaw

    if (end != BreakIterator.DONE && end > 0) {
        val firstCluster = primaryRaw.substring(0, end)
        val isEmojiLike = firstCluster.any { ch ->
            !ch.isLetterOrDigit() && !ch.isWhitespace() && ch != '-' && ch != '—' && ch != '!'
        }
        if (isEmojiLike) {
            emoji = firstCluster.trim()
            title = primaryRaw.substring(end).trim().ifEmpty { primaryRaw }
        }
    }

    return ParsedGreetingText(
        emoji = emoji,
        title = title,
        subtitle = secondaryRaw
    )
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val innerRadius = outerRadius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        quadraticTo(center.x + innerRadius * 0.45f, center.y - innerRadius * 0.45f, center.x + outerRadius, center.y)
        quadraticTo(center.x + innerRadius * 0.45f, center.y + innerRadius * 0.45f, center.x, center.y + outerRadius)
        quadraticTo(center.x - innerRadius * 0.45f, center.y + innerRadius * 0.45f, center.x - outerRadius, center.y)
        quadraticTo(center.x - innerRadius * 0.45f, center.y - innerRadius * 0.45f, center.x, center.y - outerRadius)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun ChatSpecialDayBanner(
    modifier: Modifier = Modifier,
    dayKey: String = rememberTodaySpecialDayKey()
) {
    val hideAll by SpecialDayPrefs.hideAllFlow.collectAsStateWithLifecycle()
    val dismissedDayKey by SpecialDayPrefs.dismissedDayKeyFlow.collectAsStateWithLifecycle()
    if (!SpecialDayPrefs.shouldShowForDay(dayKey, hideAll, dismissedDayKey)) return

    val greeting = remember(dayKey) { SpecialDayResolver.resolveToday() } ?: return
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showDismissDialog by remember { mutableStateOf(false) }

    val theme = remember(greeting.kind, isDark) {
        when (greeting.kind) {
            SpecialDayKind.NEW_YEAR -> SpecialDayVisualTheme(
                gradientColors = if (isDark) {
                    listOf(Color(0xFF0F3D34), Color(0xFF1E3A5F), Color(0xFF5C1D2D))
                } else {
                    listOf(Color(0xFFE6F7EF), Color(0xFFFFF8E6), Color(0xFFFDECEF))
                },
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFFFBBF24).copy(alpha = if (isDark) 0.72f else 0.78f),
                        Color(0xFFEF4444).copy(alpha = if (isDark) 0.55f else 0.45f),
                        Color(0xFF10B981).copy(alpha = if (isDark) 0.65f else 0.55f)
                    )
                ),
                badgeBgColors = if (isDark) {
                    listOf(Color(0xFFFBBF24).copy(alpha = 0.28f), Color(0xFFEF4444).copy(alpha = 0.22f))
                } else {
                    listOf(Color(0xFFFFFFFF), Color(0xFFFFF1D0))
                },
                badgeBorderColor = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.65f else 0.55f),
                eyebrowText = "YENİ YIL COŞKUSU",
                eyebrowBg = if (isDark) Color(0xFFFBBF24).copy(alpha = 0.22f) else Color(0xFFB91C1C).copy(alpha = 0.11f),
                eyebrowColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF991B1B),
                titleColor = if (isDark) Color(0xFFFFFBEB) else Color(0xFF112A22),
                subtitleColor = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF3F4E48),
                defaultSubtitle = "Sağlık, neşe ve güzel sohbetlerle dolu harika bir yıl olsun!",
                sparkleColors = listOf(
                    Color(0xFFFBBF24),
                    Color(0xFFEF4444),
                    Color(0xFF10B981),
                    Color(0xFF38BDF8),
                    Color(0xFFFF8FAB)
                ),
                bokehColor = if (isDark) Color(0xFFFBBF24).copy(alpha = 0.14f) else Color(0xFFF59E0B).copy(alpha = 0.12f),
                trailingIcon = Icons.Rounded.Celebration,
                trailingIconTint = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309),
                showCelebrationEffects = true,
                fallbackEmoji = "🎄"
            )

            SpecialDayKind.NATIONAL -> SpecialDayVisualTheme(
                gradientColors = if (isDark) {
                    listOf(Color(0xFF5A161F), Color(0xFF7B1C28), Color(0xFF3A1220))
                } else {
                    listOf(Color(0xFFFFEBEE), Color(0xFFFFF5F5), Color(0xFFFFF2DF))
                },
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFFE53935).copy(alpha = if (isDark) 0.72f else 0.52f),
                        Color(0xFFFFD54F).copy(alpha = if (isDark) 0.60f else 0.62f),
                        Color(0xFFE53935).copy(alpha = if (isDark) 0.65f else 0.45f)
                    )
                ),
                badgeBgColors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.20f), Color(0xFFE53935).copy(alpha = 0.24f))
                } else {
                    listOf(Color.White, Color(0xFFFFE5E8))
                },
                badgeBorderColor = Color(0xFFE53935).copy(alpha = if (isDark) 0.62f else 0.38f),
                eyebrowText = "MİLLÎ BAYRAMIMIZ KUTLU OLSUN",
                eyebrowBg = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFC62828).copy(alpha = 0.11f),
                eyebrowColor = if (isDark) Color(0xFFFFEBEE) else Color(0xFFB71C1C),
                titleColor = if (isDark) Color.White else Color(0xFF4A0E16),
                subtitleColor = if (isDark) Color.White.copy(alpha = 0.86f) else Color(0xFF6B2A32),
                defaultSubtitle = "Coşku, gurur ve birlik içinde nice bayramlara!",
                sparkleColors = listOf(
                    Color(0xFFE53935),
                    Color(0xFFFFC107),
                    Color(0xFFFFFFFF),
                    Color(0xFFFF6E6E)
                ),
                bokehColor = if (isDark) Color(0xFFFF5252).copy(alpha = 0.16f) else Color(0xFFE53935).copy(alpha = 0.09f),
                trailingIcon = Icons.Rounded.Celebration,
                trailingIconTint = if (isDark) Color(0xFFFFE082) else Color(0xFFC62828),
                showCelebrationEffects = true,
                fallbackEmoji = "🇹🇷"
            )

            SpecialDayKind.ANNIVERSARY -> SpecialDayVisualTheme(
                gradientColors = if (isDark) {
                    listOf(Color(0xFF14346B), Color(0xFF1F4B8E), Color(0xFF103F52))
                } else {
                    listOf(Color(0xFFE3F2FD), Color(0xFFFFF8E1), Color(0xFFE0F7FA))
                },
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFF2878F0).copy(alpha = if (isDark) 0.72f else 0.56f),
                        Color(0xFFFBBF24).copy(alpha = if (isDark) 0.75f else 0.70f),
                        Color(0xFF20C9C3).copy(alpha = if (isDark) 0.68f else 0.52f)
                    )
                ),
                badgeBgColors = if (isDark) {
                    listOf(Color(0xFF2878F0).copy(alpha = 0.35f), Color(0xFFFBBF24).copy(alpha = 0.24f))
                } else {
                    listOf(Color.White, Color(0xFFE6F0FF))
                },
                badgeBorderColor = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.68f else 0.55f),
                eyebrowText = "YIL DÖNÜMÜ KUTLAMASI",
                eyebrowBg = if (isDark) Color(0xFFFBBF24).copy(alpha = 0.20f) else Color(0xFF1D4ED8).copy(alpha = 0.11f),
                eyebrowColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF1E40AF),
                titleColor = if (isDark) Color.White else Color(0xFF0F294D),
                subtitleColor = if (isDark) Color.White.copy(alpha = 0.86f) else Color(0xFF334E68),
                defaultSubtitle = "Bizimle olduğunuz için teşekkürler, nice yıllara!",
                sparkleColors = listOf(
                    Color(0xFFFBBF24),
                    Color(0xFF38BDF8),
                    Color(0xFF20C9C3),
                    Color(0xFFFF7EB3)
                ),
                bokehColor = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.15f) else Color(0xFF2878F0).copy(alpha = 0.10f),
                trailingIcon = Icons.Rounded.Celebration,
                trailingIconTint = if (isDark) Color(0xFFFDE68A) else Color(0xFF1A5CC6),
                showCelebrationEffects = true,
                fallbackEmoji = "🎉"
            )

            SpecialDayKind.RELIGIOUS -> SpecialDayVisualTheme(
                gradientColors = if (isDark) {
                    listOf(Color(0xFF0E3B3E), Color(0xFF144D4A), Color(0xFF2D3822))
                } else {
                    listOf(Color(0xFFE3F7F4), Color(0xFFFFF9E8), Color(0xFFEAF6EE))
                },
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFF20C9C3).copy(alpha = if (isDark) 0.65f else 0.50f),
                        Color(0xFFFBBF24).copy(alpha = if (isDark) 0.72f else 0.68f),
                        Color(0xFF10B981).copy(alpha = if (isDark) 0.58f else 0.45f)
                    )
                ),
                badgeBgColors = if (isDark) {
                    listOf(Color(0xFFFBBF24).copy(alpha = 0.24f), Color(0xFF20C9C3).copy(alpha = 0.22f))
                } else {
                    listOf(Color.White, Color(0xFFFFF6DC))
                },
                badgeBorderColor = Color(0xFFD97706).copy(alpha = if (isDark) 0.65f else 0.45f),
                eyebrowText = "MÜBAREK GÜN & BAYRAM",
                eyebrowBg = if (isDark) Color(0xFFFBBF24).copy(alpha = 0.18f) else Color(0xFF0F766E).copy(alpha = 0.11f),
                eyebrowColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF0F766E),
                titleColor = if (isDark) Color(0xFFFFFBEB) else Color(0xFF103230),
                subtitleColor = if (isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF335552),
                defaultSubtitle = "Sevdiklerinizle huzur, bereket ve esenlikler dileriz.",
                sparkleColors = listOf(
                    Color(0xFFFBBF24),
                    Color(0xFF20C9C3),
                    Color(0xFFFDE68A),
                    Color(0xFF34D399)
                ),
                bokehColor = if (isDark) Color(0xFFFBBF24).copy(alpha = 0.13f) else Color(0xFFF59E0B).copy(alpha = 0.10f),
                trailingIcon = Icons.Rounded.AutoAwesome,
                trailingIconTint = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309),
                showCelebrationEffects = true,
                fallbackEmoji = "🌙"
            )

            SpecialDayKind.SPECIAL -> SpecialDayVisualTheme(
                gradientColors = if (isDark) {
                    listOf(Color(0xFF47203F), Color(0xFF2B2D5F), Color(0xFF164354))
                } else {
                    listOf(Color(0xFFFFF0F5), Color(0xFFFFF7E6), Color(0xFFE6F6FD))
                },
                borderBrush = Brush.linearGradient(
                    listOf(
                        Color(0xFFEC4899).copy(alpha = if (isDark) 0.62f else 0.45f),
                        Color(0xFFF59E0B).copy(alpha = if (isDark) 0.60f else 0.50f),
                        Color(0xFF38BDF8).copy(alpha = if (isDark) 0.62f else 0.45f)
                    )
                ),
                badgeBgColors = if (isDark) {
                    listOf(Color(0xFFEC4899).copy(alpha = 0.28f), Color(0xFFF59E0B).copy(alpha = 0.22f))
                } else {
                    listOf(Color.White, Color(0xFFFFEBF2))
                },
                badgeBorderColor = Color(0xFFEC4899).copy(alpha = if (isDark) 0.58f else 0.40f),
                eyebrowText = "GÜNÜN KUTLAMASI",
                eyebrowBg = if (isDark) Color(0xFFF472B6).copy(alpha = 0.20f) else Color(0xFFBE185D).copy(alpha = 0.10f),
                eyebrowColor = if (isDark) Color(0xFFFBCFE8) else Color(0xFF9D174D),
                titleColor = if (isDark) Color.White else Color(0xFF3B1329),
                subtitleColor = if (isDark) Color.White.copy(alpha = 0.86f) else Color(0xFF4E3546),
                defaultSubtitle = "Sevgi, mutluluk ve güzel dileklerimizle!",
                sparkleColors = listOf(
                    Color(0xFFEC4899),
                    Color(0xFFFBBF24),
                    Color(0xFF38BDF8),
                    Color(0xFF20C9C3)
                ),
                bokehColor = if (isDark) Color(0xFFF472B6).copy(alpha = 0.14f) else Color(0xFFEC4899).copy(alpha = 0.08f),
                trailingIcon = Icons.Rounded.AutoAwesome,
                trailingIconTint = if (isDark) Color(0xFFFBCFE8) else Color(0xFFBE185D),
                showCelebrationEffects = true,
                fallbackEmoji = "✨"
            )

            SpecialDayKind.MEMORIAL -> SpecialDayVisualTheme(
                gradientColors = if (isDark) {
                    listOf(Color(0xFF252830), Color(0xFF2E313A), Color(0xFF23252C))
                } else {
                    listOf(Color(0xFFECEEF2), Color(0xFFF4F5F7), Color(0xFFE7E9EE))
                },
                borderBrush = Brush.linearGradient(
                    listOf(
                        if (isDark) Color.White.copy(alpha = 0.20f) else Color(0xFF64748B).copy(alpha = 0.30f),
                        if (isDark) Color(0xFFD6C7A1).copy(alpha = 0.28f) else Color(0xFF94A3B8).copy(alpha = 0.32f)
                    )
                ),
                badgeBgColors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.05f))
                } else {
                    listOf(Color.White.copy(alpha = 0.90f), Color(0xFFE2E8F0))
                },
                badgeBorderColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF64748B).copy(alpha = 0.28f),
                eyebrowText = "SAYGI VE MİNNETLE",
                eyebrowBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF334155).copy(alpha = 0.09f),
                eyebrowColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
                titleColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1E293B),
                subtitleColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                defaultSubtitle = null,
                sparkleColors = emptyList(),
                bokehColor = Color.Transparent,
                trailingIcon = null,
                trailingIconTint = Color.Transparent,
                showCelebrationEffects = false,
                fallbackEmoji = "🖤"
            )
        }
    }

    val parsed = remember(greeting.message, theme.fallbackEmoji) {
        parseGreetingMessage(greeting.message, theme.fallbackEmoji)
    }
    val effectiveSubtitle = parsed.subtitle ?: theme.defaultSubtitle

    val infiniteTransition = rememberInfiniteTransition(label = "special_day_festive")
    val shimmerProgress by if (theme.showCelebrationEffects) {
        infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer"
        )
    } else {
        remember { mutableStateOf(-1f) }
    }

    val twinklePhase by if (theme.showCelebrationEffects) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "twinkle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val emblemScale by if (theme.showCelebrationEffects) {
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emblem_scale"
        )
    } else {
        remember { mutableStateOf(1f) }
    }

    val cardShape = RoundedCornerShape(20.dp)

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(300)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(300)) +
            expandVertically(tween(260))
    ) {
        Surface(
            color = Color.Transparent,
            shape = cardShape,
            border = BorderStroke(1.25.dp, theme.borderBrush),
            shadowElevation = if (isDark) 0.dp else 4.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag("special_day_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(theme.gradientColors))
                    .drawBehind {
                        if (theme.showCelebrationEffects) {
                            // Ambient glowing celebration bokeh orbs
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(theme.bokehColor, Color.Transparent),
                                    center = Offset(size.width * 0.12f, size.height * 0.25f),
                                    radius = size.height * 0.95f
                                ),
                                radius = size.height * 0.95f,
                                center = Offset(size.width * 0.12f, size.height * 0.25f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(theme.bokehColor, Color.Transparent),
                                    center = Offset(size.width * 0.90f, size.height * 0.80f),
                                    radius = size.height * 0.88f
                                ),
                                radius = size.height * 0.88f,
                                center = Offset(size.width * 0.90f, size.height * 0.80f)
                            )

                            // Gentle gliding diagonal shimmer highlight
                            val shimmerCenterX = size.width * shimmerProgress
                            val shimmerWidth = size.width * 0.34f
                            val shimmerAlpha = if (isDark) 0.11f else 0.36f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = shimmerAlpha),
                                        Color.Transparent
                                    ),
                                    start = Offset(shimmerCenterX - shimmerWidth, 0f),
                                    end = Offset(shimmerCenterX + shimmerWidth, size.height)
                                )
                            )
                        }
                    }
            ) {
                if (theme.showCelebrationEffects && theme.sparkleColors.isNotEmpty()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val confettiSeeds = listOf(
                            Triple(0.05f, 0.18f, 26f),
                            Triple(0.16f, 0.86f, -22f),
                            Triple(0.29f, 0.14f, 38f),
                            Triple(0.49f, 0.89f, -28f),
                            Triple(0.66f, 0.13f, 18f),
                            Triple(0.79f, 0.82f, -34f),
                            Triple(0.92f, 0.20f, 30f),
                            Triple(0.95f, 0.72f, -18f)
                        )
                        confettiSeeds.forEachIndexed { idx, (fx, fy, angle) ->
                            val bob = sin(twinklePhase + idx * 0.9f) * 2.5.dp.toPx()
                            val x = size.width * fx
                            val y = size.height * fy + bob
                            val baseColor = theme.sparkleColors[idx % theme.sparkleColors.size]
                            val alpha = (if (isDark) 0.56f else 0.44f) +
                                0.18f * sin(twinklePhase + idx * 1.15f)
                            if (idx % 3 == 0) {
                                rotate(degrees = angle + sin(twinklePhase + idx) * 6f, pivot = Offset(x, y)) {
                                    drawRoundRect(
                                        color = baseColor.copy(alpha = alpha.coerceIn(0.15f, 0.82f)),
                                        topLeft = Offset(x - 4.5.dp.toPx(), y - 1.9.dp.toPx()),
                                        size = Size(9.dp.toPx(), 3.8.dp.toPx()),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                }
                            } else if (idx % 3 == 1) {
                                drawCircle(
                                    color = baseColor.copy(alpha = alpha.coerceIn(0.15f, 0.78f)),
                                    radius = 2.6.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            } else {
                                val starRadius = 4.6.dp.toPx() * (0.85f + 0.25f * sin(twinklePhase + idx * 1.4f))
                                drawFourPointStar(
                                    center = Offset(x, y),
                                    outerRadius = starRadius,
                                    color = baseColor.copy(alpha = (alpha + 0.15f).coerceIn(0.25f, 0.95f))
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 46.dp, top = 13.dp, bottom = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Glowing celebratory emoji emblem
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = emblemScale
                                scaleY = emblemScale
                            }
                            .clip(RoundedCornerShape(15.dp))
                            .background(Brush.linearGradient(theme.badgeBgColors))
                            .border(
                                width = 1.dp,
                                color = theme.badgeBorderColor,
                                shape = RoundedCornerShape(15.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = parsed.emoji,
                            fontSize = 24.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            color = theme.eyebrowBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = theme.eyebrowText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = theme.eyebrowColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(1.dp))

                        Text(
                            text = parsed.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = theme.titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!effectiveSubtitle.isNullOrBlank()) {
                            Text(
                                text = effectiveSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = theme.subtitleColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (theme.trailingIcon != null) {
                    Icon(
                        imageVector = theme.trailingIcon,
                        contentDescription = null,
                        tint = theme.trailingIconTint.copy(alpha = 0.30f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 10.dp)
                            .size(20.dp)
                    )
                }

                IconButton(
                    onClick = { showDismissDialog = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("special_day_dismiss_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) Color.Black.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.80f)
                            )
                            .border(
                                width = 0.7.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.22f)
                                else Color.Black.copy(alpha = 0.10f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Özel gün mesajını kapat",
                            tint = theme.titleColor.copy(alpha = 0.80f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDismissDialog) {
        AlertDialog(
            onDismissRequest = { showDismissDialog = false },
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Özel Gün Mesajını Kapat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bu özel gün mesajını yalnızca bugün için mi gizlemek istersiniz, yoksa her seferinde kapalı mı kalsın?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            SpecialDayPrefs.dismissForDay(dayKey)
                            showDismissDialog = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("special_day_dismiss_once_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tek Seferlik Kapat",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            SpecialDayPrefs.setHideAll(true)
                            showDismissDialog = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("special_day_dismiss_forever_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Her Seferinde Gizle",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "İsterseniz daha sonra Ayarlar > Görünüm bölümünden tekrar açabilirsiniz.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showDismissDialog = false },
                    modifier = Modifier.testTag("special_day_dismiss_cancel_button")
                ) {
                    Text("Vazgeç")
                }
            }
        )
    }
}
