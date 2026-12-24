package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.BirthdayIcon
import com.example.core.util.BirthdayInfo
import com.example.core.util.BirthdayUtils
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val FestivePink = Color(0xFFFF4D8D)
private val FestiveGold = Color(0xFFFFC83D)
private val FestiveCoral = Color(0xFFFF7A59)
private val FestiveMint = Color(0xFF10B981)
private val FestiveSky = Color(0xFF38BDF8)
private val FestiveViolet = Color(0xFF8B5CF6)

private val CelebrationRingColors = listOf(
    FestivePink,
    FestiveGold,
    FestiveMint,
    FestiveSky,
    FestiveViolet,
    FestiveCoral,
    FestivePink
)

/**
 * Evaluates whether [birthday] matches the device's current local date and
 * automatically refreshes right after midnight so decorations turn on/off cleanly
 * without requiring an app restart.
 */
@Composable
fun rememberIsBirthdayToday(birthday: BirthdayInfo?): Boolean {
    var dayTick by remember(birthday) { mutableIntStateOf(0) }
    LaunchedEffect(birthday, dayTick) {
        if (birthday != null) {
            val waitMs = BirthdayUtils.millisUntilNextMidnight() + 500L
            delay(waitMs)
            dayTick++
        }
    }
    return remember(birthday, dayTick) {
        BirthdayUtils.isBirthdayToday(birthday)
    }
}

/**
 * Wraps a profile avatar with a colorful, festive, animated celebration frame
 * (rotating rainbow sweep gradient, glowing aura, and sparkle garland dots)
 * ONLY when [isActive] is true.
 */
@Composable
fun BirthdayCelebrationAvatarFrame(
    birthday: BirthdayInfo?,
    avatarSize: Dp,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!isActive || birthday == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            content()
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "birthday_frame")
    val ringRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "birthday_ring_rotation"
    )

    val framePadding = 10.dp
    val outerSize = avatarSize + framePadding * 2

    Box(
        modifier = modifier
            .size(outerSize)
            .testTag("birthday_avatar_celebration_frame"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.2.dp.toPx()
            val radius = (size.minDimension - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Soft celebratory outer halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FestiveGold.copy(alpha = 0.28f),
                        FestivePink.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.54f
                ),
                radius = size.minDimension * 0.54f,
                center = center
            )

            // Rotating colorful sweep ring
            rotate(degrees = ringRotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = CelebrationRingColors,
                        center = center
                    ),
                    radius = radius - 1.dp.toPx(),
                    center = center,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Inner white/gold dashed sparkle accent
            val jewelCount = 12
            val jewelRadius = 2.1.dp.toPx()
            val orbitRadius = radius - 1.dp.toPx()
            for (i in 0 until jewelCount) {
                val angleDeg = i * (360f / jewelCount) + (ringRotation * 0.5f)
                val rad = angleDeg * (PI / 180.0)
                val px = center.x + (orbitRadius * cos(rad)).toFloat()
                val py = center.y + (orbitRadius * sin(rad)).toFloat()
                val dotColor = if (i % 2 == 0) Color.White.copy(alpha = 0.92f) else FestiveGold
                drawCircle(
                    color = dotColor,
                    radius = jewelRadius,
                    center = Offset(px, py)
                )
            }
        }

        // Actual avatar content centered inside the festive frame
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private data class ConfettiParticle(
    val startXFraction: Float,
    val delayFraction: Float,
    val durationFraction: Float,
    val swayAmplitudeDp: Float,
    val swayFrequency: Float,
    val swayPhase: Float,
    val initialRotation: Float,
    val spinDegrees: Float,
    val flipFrequency: Float,
    val flipPhase: Float,
    val widthDp: Float,
    val heightDp: Float,
    val shapeKind: Int, // 0 = rounded rect, 1 = streamer ribbon, 2 = circle dot
    val color: Color
)

/**
 * Plays a one-time celebratory confetti rain animation from the top of the screen
 * whenever a birthday profile is opened (or when [triggerKey] changes).
 * Non-interactive: touches pass straight through to the profile beneath.
 */
@Composable
fun BirthdayConfettiRainOverlay(
    isActive: Boolean,
    triggerKey: Any? = Unit,
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    val progress = remember(isActive, triggerKey) { Animatable(0f) }
    var hasFinished by remember(isActive, triggerKey) { mutableStateOf(false) }

    val particles = remember(triggerKey) {
        val seed = (triggerKey?.hashCode() ?: 0) xor 0x5BD1E995
        val rng = Random(seed)
        val palette = listOf(
            FestivePink,
            FestiveGold,
            FestiveCoral,
            FestiveMint,
            FestiveSky,
            FestiveViolet,
            Color.White.copy(alpha = 0.95f)
        )
        List(64) { index ->
            val shapeKind = when {
                index % 5 == 0 -> 2
                index % 3 == 0 -> 1
                else -> 0
            }
            val delayFraction = rng.nextFloat() * 0.34f
            val durationFraction = (0.52f + rng.nextFloat() * 0.22f).coerceAtMost(1f - delayFraction)
            val widthDp = when (shapeKind) {
                1 -> 4.5f + rng.nextFloat() * 2.5f
                2 -> 5.5f + rng.nextFloat() * 3.5f
                else -> 7f + rng.nextFloat() * 4.5f
            }
            val heightDp = when (shapeKind) {
                1 -> 15f + rng.nextFloat() * 9f
                2 -> widthDp
                else -> 5f + rng.nextFloat() * 4f
            }
            ConfettiParticle(
                startXFraction = rng.nextFloat(),
                delayFraction = delayFraction,
                durationFraction = durationFraction.coerceAtLeast(0.45f),
                swayAmplitudeDp = 12f + rng.nextFloat() * 22f,
                swayFrequency = 1.2f + rng.nextFloat() * 2.2f,
                swayPhase = rng.nextFloat() * (2f * PI.toFloat()),
                initialRotation = rng.nextFloat() * 360f,
                spinDegrees = (if (rng.nextBoolean()) 1f else -1f) * (200f + rng.nextFloat() * 420f),
                flipFrequency = 2.0f + rng.nextFloat() * 3.5f,
                flipPhase = rng.nextFloat() * (2f * PI.toFloat()),
                widthDp = widthDp,
                heightDp = heightDp,
                shapeKind = shapeKind,
                color = palette[index % palette.size]
            )
        }
    }

    LaunchedEffect(isActive, triggerKey) {
        hasFinished = false
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3600, easing = LinearEasing)
        )
        hasFinished = true
    }

    if (hasFinished) return

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("birthday_confetti_rain_overlay")
    ) {
        val globalT = progress.value
        val totalTravelY = size.height + 72.dp.toPx()
        val topStartY = -28.dp.toPx()

        for (p in particles) {
            val localT = (globalT - p.delayFraction) / p.durationFraction
            if (localT < 0f || localT > 1f) continue

            val fadeInAlpha = if (localT < 0.08f) localT / 0.08f else 1f
            val fadeOutAlpha = if (localT > 0.72f) ((1f - localT) / 0.28f).coerceIn(0f, 1f) else 1f
            val alpha = fadeInAlpha * fadeOutAlpha
            if (alpha <= 0.01f) continue

            val easedY = localT * (0.86f + 0.14f * localT)
            val x = p.startXFraction * size.width +
                sin(localT * p.swayFrequency * 2f * PI.toFloat() + p.swayPhase) * p.swayAmplitudeDp.dp.toPx()
            val y = topStartY + totalTravelY * easedY
            val w = p.widthDp.dp.toPx()
            val h = p.heightDp.dp.toPx()
            val rotationDeg = p.initialRotation + p.spinDegrees * localT
            val flipScaleX = 0.28f + 0.72f * abs(cos(localT * p.flipFrequency * 2f * PI.toFloat() + p.flipPhase))

            withTransform({
                translate(left = x, top = y)
                rotate(degrees = rotationDeg, pivot = Offset.Zero)
                scale(scaleX = flipScaleX, scaleY = 1f, pivot = Offset.Zero)
            }) {
                val drawColor = p.color.copy(alpha = p.color.alpha * alpha)
                when (p.shapeKind) {
                    2 -> drawCircle(
                        color = drawColor,
                        radius = w / 2f,
                        center = Offset.Zero
                    )
                    1 -> drawRoundRect(
                        color = drawColor,
                        topLeft = Offset(-w / 2f, -h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(w / 2f, w / 2f)
                    )
                    else -> drawRoundRect(
                        color = drawColor,
                        topLeft = Offset(-w / 2f, -h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Festive profile banner shown strictly on the user's birthday date.
 */
@Composable
fun BirthdayCelebrationBanner(
    displayName: String,
    birthday: BirthdayInfo,
    isOwnProfile: Boolean,
    onCelebrateClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val emojis = remember(birthday.icons) { BirthdayUtils.iconEmojis(birthday).joinToString(" ") }
    val bgColors = if (isDark) {
        listOf(
            Color(0xFF4A1942),
            Color(0xFF2B1B4E),
            Color(0xFF13384C)
        )
    } else {
        listOf(
            Color(0xFFFFF0F6),
            Color(0xFFFFF8E1),
            Color(0xFFE0F7FA)
        )
    }
    val titleColor = if (isDark) Color(0xFFFFE57F) else Color(0xFF9D174D)
    val subtitleColor = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF334155)
    val borderColor = if (isDark) FestiveGold.copy(alpha = 0.45f) else FestivePink.copy(alpha = 0.35f)

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, borderColor),
            shadowElevation = if (isDark) 0.dp else 2.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag("birthday_celebration_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(bgColors))
                    .drawBehind {
                        // Subtle festive confetti flecks across the card
                        val confettiColors = listOf(
                            FestivePink.copy(alpha = if (isDark) 0.38f else 0.28f),
                            FestiveGold.copy(alpha = if (isDark) 0.42f else 0.38f),
                            FestiveMint.copy(alpha = if (isDark) 0.36f else 0.26f),
                            FestiveSky.copy(alpha = if (isDark) 0.36f else 0.26f),
                            FestiveViolet.copy(alpha = if (isDark) 0.36f else 0.24f)
                        )
                        val seeds = listOf(
                            Triple(0.06f, 0.22f, 22f),
                            Triple(0.18f, 0.78f, -18f),
                            Triple(0.32f, 0.16f, 35f),
                            Triple(0.54f, 0.84f, -30f),
                            Triple(0.72f, 0.18f, 16f),
                            Triple(0.84f, 0.74f, -24f),
                            Triple(0.93f, 0.28f, 40f),
                            Triple(0.45f, 0.14f, -12f)
                        )
                        seeds.forEachIndexed { idx, (fx, fy, angle) ->
                            val x = size.width * fx
                            val y = size.height * fy
                            val c = confettiColors[idx % confettiColors.size]
                            if (idx % 2 == 0) {
                                rotate(degrees = angle, pivot = Offset(x, y)) {
                                    drawRoundRect(
                                        color = c,
                                        topLeft = Offset(x - 4.dp.toPx(), y - 1.8.dp.toPx()),
                                        size = Size(8.dp.toPx(), 3.6.dp.toPx())
                                    )
                                }
                            } else {
                                drawCircle(
                                    color = c,
                                    radius = 2.6.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, FestiveGold.copy(alpha = 0.55f)),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = BirthdayUtils.iconEmojis(birthday).firstOrNull() ?: BirthdayIcon.CAKE.emoji,
                                fontSize = 20.sp
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOwnProfile) {
                                "İyi ki doğdun! $emojis"
                            } else {
                                "Bugün ${displayName.ifBlank { "bu kullanıcının" }}'in doğum günü! $emojis"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOwnProfile) {
                                "Harika bir yeni yaş dileriz. Doğum günü süslemen gün sonuna kadar aktif."
                            } else {
                                "Profil fotoğrafını kutlama çerçevesi süslüyor. Mesaj göndererek kutlayabilirsin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor
                        )
                    }

                    if (!isOwnProfile && onCelebrateClick != null) {
                        Button(
                            onClick = onCelebrateClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FestivePink,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("birthday_celebrate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Kutla",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact chip displaying the user's birth date ONLY when they opted to show it publicly.
 */
@Composable
fun BirthdayDateChip(
    birthday: BirthdayInfo,
    isBirthdayToday: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = if (isBirthdayToday) FestivePink else PrimaryBlue
    val bgColor = if (isBirthdayToday) {
        if (isDark) FestivePink.copy(alpha = 0.22f) else FestivePink.copy(alpha = 0.11f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val dateText = remember(birthday) { BirthdayUtils.formatDisplayDate(birthday) }
    val primaryEmoji = remember(birthday.icons) { BirthdayUtils.iconEmojis(birthday).firstOrNull() ?: "\uD83C\uDF82" }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (isBirthdayToday) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier.testTag("profile_birthday_date_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = primaryEmoji, fontSize = 14.sp)
            Text(
                text = if (isBirthdayToday) "$dateText • Bugün!" else dateText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isBirthdayToday) FontWeight.Bold else FontWeight.Medium,
                color = if (isBirthdayToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Edit Profile card allowing the user to pick Day + Month, optional Year,
 * celebration icons (cake / balloon / confetti), and whether to show the birth
 * date on their profile (hidden by default).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BirthdayEditorSection(
    birthday: BirthdayInfo?,
    onBirthdayChange: (BirthdayInfo?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedDay by remember { mutableStateOf(false) }
    var expandedMonth by remember { mutableStateOf(false) }
    var expandedYear by remember { mutableStateOf(false) }

    val activeMonth = birthday?.month ?: 1
    val activeYear = birthday?.year
    val maxDayForSelection = remember(activeMonth, activeYear) {
        BirthdayUtils.daysInMonth(activeMonth, activeYear)
    }
    val yearsList = remember {
        (BirthdayUtils.maxAllowedYear() downTo BirthdayUtils.MIN_YEAR).toList()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("birthday_editor_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = FestivePink.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Cake,
                            contentDescription = null,
                            tint = FestivePink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Doğum Günü",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (birthday != null) {
                            BirthdayUtils.formatDisplayDate(birthday)
                        } else {
                            "Eklenmedi (isteğe bağlı)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (birthday != null) FestivePink else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (birthday != null) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                if (birthday != null) {
                    TextButton(
                        onClick = { onBirthdayChange(null) },
                        modifier = Modifier.testTag("birthday_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Kaldır",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (birthday == null) {
                Button(
                    onClick = {
                        onBirthdayChange(
                            BirthdayInfo(
                                day = 1,
                                month = 1,
                                year = null,
                                showOnProfile = false,
                                icons = BirthdayIcon.DEFAULT_SET
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FestivePink.copy(alpha = 0.14f),
                        contentColor = FestivePink
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("birthday_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cake,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Doğum Günü Ekle", fontWeight = FontWeight.Bold)
                }
            } else {
                // Day, Month, Optional Year selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Day
                    Box(modifier = Modifier.weight(0.9f)) {
                        PickerFieldButton(
                            label = "Gün",
                            value = birthday.day.toString(),
                            onClick = { expandedDay = true },
                            modifier = Modifier.testTag("birthday_day_picker")
                        )
                        DropdownMenu(
                            expanded = expandedDay,
                            onDismissRequest = { expandedDay = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            (1..maxDayForSelection).forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d.toString()) },
                                    onClick = {
                                        expandedDay = false
                                        onBirthdayChange(birthday.copy(day = d))
                                    }
                                )
                            }
                        }
                    }

                    // Month
                    Box(modifier = Modifier.weight(1.35f)) {
                        PickerFieldButton(
                            label = "Ay",
                            value = BirthdayUtils.monthName(birthday.month),
                            onClick = { expandedMonth = true },
                            modifier = Modifier.testTag("birthday_month_picker")
                        )
                        DropdownMenu(
                            expanded = expandedMonth,
                            onDismissRequest = { expandedMonth = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            (1..12).forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(BirthdayUtils.monthName(m)) },
                                    onClick = {
                                        expandedMonth = false
                                        val nextMaxDay = BirthdayUtils.daysInMonth(m, birthday.year)
                                        onBirthdayChange(
                                            birthday.copy(
                                                month = m,
                                                day = birthday.day.coerceIn(1, nextMaxDay)
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Optional Year
                    Box(modifier = Modifier.weight(1.1f)) {
                        PickerFieldButton(
                            label = "Yıl (Ops.)",
                            value = birthday.year?.toString() ?: "Seçilmedi",
                            onClick = { expandedYear = true },
                            modifier = Modifier.testTag("birthday_year_picker")
                        )
                        DropdownMenu(
                            expanded = expandedYear,
                            onDismissRequest = { expandedYear = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Yıl belirtme",
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrimaryBlue
                                    )
                                },
                                onClick = {
                                    expandedYear = false
                                    val nextMaxDay = BirthdayUtils.daysInMonth(birthday.month, null)
                                    onBirthdayChange(
                                        birthday.copy(
                                            year = null,
                                            day = birthday.day.coerceIn(1, nextMaxDay)
                                        )
                                    )
                                }
                            )
                            yearsList.forEach { y ->
                                DropdownMenuItem(
                                    text = { Text(y.toString()) },
                                    onClick = {
                                        expandedYear = false
                                        val nextMaxDay = BirthdayUtils.daysInMonth(birthday.month, y)
                                        onBirthdayChange(
                                            birthday.copy(
                                                year = y,
                                                day = birthday.day.coerceIn(1, nextMaxDay)
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Celebration icon selection chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Doğum günü simgeleri",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Doğum gününde bildirim kartında görünür.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BirthdayIcon.entries.forEach { iconOption ->
                            val selected = iconOption in birthday.icons
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected) {
                                        if (birthday.icons.size > 1) birthday.icons - iconOption else birthday.icons
                                    } else {
                                        birthday.icons + iconOption
                                    }
                                    onBirthdayChange(birthday.copy(icons = updated))
                                },
                                label = {
                                    Text(
                                        text = "${iconOption.emoji} ${iconOption.label}",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FestivePink.copy(alpha = 0.16f),
                                    selectedLabelColor = FestivePink
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("birthday_icon_chip_${iconOption.name.lowercase()}")
                            )
                        }
                    }
                }

                // Privacy toggle: show birth date on profile or keep hidden
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (birthday.showOnProfile) Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (birthday.showOnProfile) Turquoise else PurpleAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Doğum tarihini profilde göster",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (birthday.showOnProfile) {
                                    "Profilini ziyaret edenler \"${BirthdayUtils.formatDisplayDate(birthday)}\" bilgisini görebilir."
                                } else {
                                    "Doğum tarihin gizli kalır; yalnızca doğum gününde kutlama süslemesi aktif olur."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = birthday.showOnProfile,
                            onCheckedChange = { checked ->
                                onBirthdayChange(birthday.copy(showOnProfile = checked))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Turquoise),
                            modifier = Modifier.testTag("birthday_visibility_switch")
                        )
                    }
                }

                // Subtle note about automatic expiration
                Text(
                    text = "Kutlama çerçevesi ve doğum günü bildirimi yalnızca doğum günü tarihinde aktif olur; gün bittiğinde otomatik kaldırılır.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PickerFieldButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
