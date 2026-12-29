package com.example.core.i18n

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeoutOrNull

enum class LiveColorRole(val label: String) {
    PRIMARY("Ana Renk"),
    SECONDARY("Vurgu Rengi"),
    BACKGROUND_DARK("Koyu Arka Plan"),
    SURFACE_DARK("Koyu Kart Yüzeyi"),
    BACKGROUND_LIGHT("Açık Arka Plan"),
    SURFACE_LIGHT("Açık Kart Yüzeyi")
}

@Immutable
data class LiveEditTarget(
    val key: String? = null,
    val label: String,
    val group: String = "Genel",
    val colorRole: LiveColorRole? = null
)

class LiveEditController(
    val isOfficialAdmin: Boolean,
    val isInspectMode: Boolean,
    val onEditRequested: (LiveEditTarget) -> Unit
)

val LocalLiveEditController = staticCompositionLocalOf<LiveEditController?> { null }

fun resolveLiveEditTarget(
    key: String? = null,
    label: String? = null,
    group: String? = null,
    colorRole: LiveColorRole? = null
): LiveEditTarget {
    val meta = if (key != null) LIVE_CUSTOMIZATION_TEXT_FIELDS.firstOrNull { it.key == key } else null
    return LiveEditTarget(
        key = key,
        label = label ?: meta?.label ?: colorRole?.label ?: "Görünüm",
        group = group ?: meta?.group ?: "Görünüm",
        colorRole = colorRole
    )
}

/**
 * Wraps any UI element so the official @imachat account can:
 * - Long-press directly on the element at ANY time to edit it immediately.
 * - Tap the element while Dokun-Düzenle (Inspect) mode is enabled (with a visual highlight frame).
 *
 * For all regular users this renders [content] directly with zero overhead.
 */
@Composable
fun LiveEditableSpot(
    key: String? = null,
    label: String? = null,
    group: String? = null,
    colorRole: LiveColorRole? = null,
    shape: Shape = RoundedCornerShape(10.dp),
    showBadge: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val controller = LocalLiveEditController.current
    if (controller == null || !controller.isOfficialAdmin) {
        if (modifier === Modifier) {
            content()
        } else {
            Box(modifier = modifier) { content() }
        }
        return
    }

    val haptic = LocalHapticFeedback.current
    val target = remember(key, label, group, colorRole) {
        resolveLiveEditTarget(key = key, label = label, group = group, colorRole = colorRole)
    }

    val longPressModifier = if (!controller.isInspectMode) {
        Modifier.pointerInput(target, controller) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val startPos = down.position
                val completedBeforeTimeout = withTimeoutOrNull(longPressTimeout) {
                    var upOrCancel = false
                    while (!upOrCancel) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            upOrCancel = true
                        } else if ((change.position - startPos).getDistance() > touchSlop) {
                            upOrCancel = true
                        }
                    }
                    true
                }
                if (completedBeforeTimeout == null) {
                    // Long press timeout reached without moving or lifting finger
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    controller.onEditRequested(target)
                    // Wait for release so children don't accidentally fire stray clicks
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)?.consume()
                }
            }
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.then(longPressModifier)) {
        content()
        if (controller.isInspectMode) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .border(
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                        shape = shape
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        controller.onEditRequested(target)
                    }
            ) {
                if (showBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "${target.label} düzenle",
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
    }
}
