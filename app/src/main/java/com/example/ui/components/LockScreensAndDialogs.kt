package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.util.AppAndChatLockStore
import com.example.core.util.LockType
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import kotlin.math.hypot

/**
 * Interactive 3x3 Pattern Lock pad with smooth drag tracking and haptic feedback.
 */
@Composable
fun PatternLockPad(
    isError: Boolean = false,
    onPatternComplete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val selectedDots = remember { mutableStateListOf<Int>() }
    var currentFinger by remember { mutableStateOf<Offset?>(null) }
    val activeColor = if (isError) ErrorRed else PrimaryBlue
    val secondaryColor = if (isError) ErrorRed else Turquoise

    LaunchedEffect(isError) {
        if (isError) {
            selectedDots.clear()
            currentFinger = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 264.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (isDark) MaterialTheme.colorScheme.surfaceContainerLow
                else MaterialTheme.colorScheme.surfaceContainerLowest
            )
            .border(
                1.dp,
                if (isError) ErrorRed.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                RoundedCornerShape(24.dp)
            )
            .pointerInput(Unit) {
                fun dotCenter(index: Int): Offset {
                    val col = index % 3
                    val row = index / 3
                    val cellW = size.width / 3f
                    val cellH = size.height / 3f
                    return Offset(cellW * (col + 0.5f), cellH * (row + 0.5f))
                }

                fun hitTestDot(pos: Offset): Int? {
                    val hitRadius = (minOf(size.width, size.height) / 3f) * 0.40f
                    for (i in 0 until 9) {
                        val c = dotCenter(i)
                        if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) return i
                    }
                    return null
                }

                detectDragGestures(
                    onDragStart = { start ->
                        selectedDots.clear()
                        currentFinger = start
                        hitTestDot(start)?.let { idx ->
                            selectedDots.add(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentFinger = pos
                        val hit = hitTestDot(pos)
                        if (hit != null && hit !in selectedDots) {
                            selectedDots.add(hit)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        val result = selectedDots.joinToString("-")
                        currentFinger = null
                        if (selectedDots.isNotEmpty()) {
                            onPatternComplete(result)
                        }
                        selectedDots.clear()
                    },
                    onDragCancel = {
                        selectedDots.clear()
                        currentFinger = null
                    }
                )
            }
            .testTag("pattern_lock_pad")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun centerOf(index: Int): Offset {
                val col = index % 3
                val row = index / 3
                val cellW = size.width / 3f
                val cellH = size.height / 3f
                return Offset(cellW * (col + 0.5f), cellH * (row + 0.5f))
            }

            // Draw connecting lines
            if (selectedDots.size >= 2) {
                for (i in 0 until selectedDots.lastIndex) {
                    val a = centerOf(selectedDots[i])
                    val b = centerOf(selectedDots[i + 1])
                    drawLine(
                        brush = Brush.linearGradient(listOf(activeColor, secondaryColor)),
                        start = a,
                        end = b,
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )
                }
            }
            // Active trailing line to finger
            val finger = currentFinger
            if (selectedDots.isNotEmpty() && finger != null) {
                drawLine(
                    color = activeColor.copy(alpha = 0.5f),
                    start = centerOf(selectedDots.last()),
                    end = finger,
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )
            }

            // Draw 9 dots
            for (i in 0 until 9) {
                val c = centerOf(i)
                val active = i in selectedDots
                if (active) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.18f),
                        radius = 34f,
                        center = c
                    )
                    drawCircle(
                        color = activeColor.copy(alpha = 0.55f),
                        radius = 22f,
                        center = c
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 10f,
                        center = c
                    )
                } else {
                    drawCircle(
                        color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f),
                        radius = 16f,
                        center = c
                    )
                    drawCircle(
                        color = if (isDark) Color.White.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.35f),
                        radius = 7f,
                        center = c
                    )
                }
            }
        }
    }
}

/**
 * Tactile 6-digit numeric PIN pad with animated dot indicators.
 */
@Composable
fun Pin6Pad(
    pin: String,
    isError: Boolean = false,
    onPinChange: (String) -> Unit,
    onPinComplete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 6 indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(6) { idx ->
                val filled = idx < pin.length
                val dotColor by animateColorAsState(
                    targetValue = when {
                        isError -> ErrorRed
                        filled -> PrimaryBlue
                        isDark -> Color.White.copy(alpha = 0.22f)
                        else -> Color.Black.copy(alpha = 0.14f)
                    },
                    label = "pin_dot_color"
                )
                val dotSize by animateDpAsState(
                    targetValue = if (filled) 16.dp else 13.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "pin_dot_size"
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }

        // Numeric keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(64.dp))
                            "DEL" -> Surface(
                                onClick = {
                                    if (pin.isNotEmpty()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPinChange(pin.dropLast(1))
                                    }
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(64.dp)
                                    .testTag("pin_key_backspace")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Sil",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            else -> Surface(
                                onClick = {
                                    if (pin.length < 6) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = pin + key
                                        onPinChange(next)
                                        if (next.length == 6) {
                                            onPinComplete(next)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                                shadowElevation = if (isDark) 0.dp else 1.dp,
                                border = BorderStroke(
                                    0.8.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.42f)
                                ),
                                modifier = Modifier
                                    .size(64.dp)
                                    .testTag("pin_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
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

@Composable
private fun LockTypeSelectorRow(
    selectedType: LockType,
    onSelect: (LockType) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LockType.entries.forEach { type ->
                val selected = type == selectedType
                val icon = when (type) {
                    LockType.PATTERN -> Icons.Rounded.GridOn
                    LockType.PIN6 -> Icons.Rounded.Pin
                    LockType.PASSWORD -> Icons.Rounded.Key
                }
                val label = when (type) {
                    LockType.PATTERN -> "Desen"
                    LockType.PIN6 -> "6 Haneli"
                    LockType.PASSWORD -> "Şifre"
                }
                Surface(
                    onClick = { onSelect(type) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) PrimaryBlue else Color.Transparent,
                    shadowElevation = if (selected && !isDark) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog to create or change a lock (App Lock or Chat Lock) using Pattern, 6-digit PIN, or Free Password.
 */
@Composable
fun SetOrChangeLockDialog(
    title: String,
    subtitle: String,
    initialType: LockType = LockType.PIN6,
    onDismiss: () -> Unit,
    onConfirm: (LockType, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var firstSecret by remember { mutableStateOf("") }
    var currentPin by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var stepConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun resetEntry() {
        firstSecret = ""
        currentPin = ""
        currentPassword = ""
        stepConfirm = false
        errorMessage = null
    }

    fun handleSubmit(candidate: String) {
        if (!stepConfirm) {
            if (!AppAndChatLockStore.isSecretValid(selectedType, candidate)) {
                errorMessage = selectedType.shortHint
                currentPin = ""
                return
            }
            firstSecret = candidate
            currentPin = ""
            currentPassword = ""
            errorMessage = null
            stepConfirm = true
        } else {
            if (candidate == firstSecret) {
                onConfirm(selectedType, candidate)
            } else {
                errorMessage = "Şifreler eşleşmedi. Lütfen tekrar deneyin."
                currentPin = ""
                currentPassword = ""
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 420.dp)
                .testTag("set_lock_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (stepConfirm) "Şifreyi onaylamak için tekrar girin" else subtitle,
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

                if (!stepConfirm) {
                    LockTypeSelectorRow(
                        selectedType = selectedType,
                        onSelect = {
                            selectedType = it
                            resetEntry()
                        }
                    )
                }

                Text(
                    text = if (stepConfirm) "Tekrar Girin" else selectedType.shortHint,
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                when (selectedType) {
                    LockType.PATTERN -> PatternLockPad(
                        isError = errorMessage != null,
                        onPatternComplete = { pattern -> handleSubmit(pattern) }
                    )
                    LockType.PIN6 -> Pin6Pad(
                        pin = currentPin,
                        isError = errorMessage != null,
                        onPinChange = {
                            errorMessage = null
                            currentPin = it
                        },
                        onPinComplete = { pin -> handleSubmit(pin) }
                    )
                    LockType.PASSWORD -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = currentPassword,
                            onValueChange = {
                                errorMessage = null
                                currentPassword = it
                            },
                            label = { Text(if (stepConfirm) "Şifreyi Tekrar Girin" else "Yeni Şifre") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Gizle" else "Göster"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { handleSubmit(currentPassword) }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("set_lock_password_input")
                        )
                        Button(
                            onClick = { handleSubmit(currentPassword) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("set_lock_password_confirm_button")
                        ) {
                            Text(
                                text = if (stepConfirm) "Kaydet" else "Devam",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                if (stepConfirm) {
                    TextButton(onClick = { resetEntry() }) {
                        Text("Baştan Başla")
                    }
                }
            }
        }
    }
}

/**
 * Forgot lock dialog: verifies the user's real Firebase account password
 * before allowing them to reset a forgotten App Lock or Chat Lock.
 */
@Composable
fun ForgotLockResetDialog(
    lockLabel: String,
    onDismiss: () -> Unit,
    onResetSuccess: () -> Unit
) {
    var accountPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val hasEmailPass = remember { AppAndChatLockStore.hasEmailPasswordProvider() }

    fun submit() {
        if (isBusy) return
        isBusy = true
        errorMessage = null
        AppAndChatLockStore.verifyAccountPassword(accountPassword) { success, err ->
            isBusy = false
            if (success) {
                onResetSuccess()
            } else {
                errorMessage = err ?: "Doğrulama başarısız."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LockReset,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "$lockLabel Sıfırla",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasEmailPass) {
                        "Şifrenizi unuttuysanız devam etmek için İmaChat hesap şifrenizi girin."
                    } else {
                        "Bu hesap Google ile giriş yaptığı için e-posta şifresi doğrulaması kullanılamaz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasEmailPass) {
                    OutlinedTextField(
                        value = accountPassword,
                        onValueChange = {
                            errorMessage = null
                            accountPassword = it
                        },
                        label = { Text("Hesap Şifresi") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Gizle" else "Göster"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_lock_account_password_input")
                    )
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            if (hasEmailPass) {
                Button(
                    onClick = { submit() },
                    enabled = !isBusy && accountPassword.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                    modifier = Modifier.testTag("forgot_lock_confirm_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Doğrula ve Sıfırla")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

/**
 * Reusable dialog to verify either App Lock or Chat Lock before sensitive actions.
 */
@Composable
fun VerifyLockDialog(
    title: String,
    subtitle: String,
    lockType: LockType,
    isChatLock: Boolean,
    onDismiss: () -> Unit,
    onVerified: () -> Unit,
    onForgotResetSuccess: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    var showForgot by remember { mutableStateOf(false) }

    fun check(candidate: String) {
        val ok = if (isChatLock) {
            AppAndChatLockStore.verifyChatLock(context, candidate)
        } else {
            AppAndChatLockStore.verifyAppLock(context, candidate)
        }
        if (ok) {
            isError = false
            onVerified()
        } else {
            isError = true
            pin = ""
        }
    }

    if (showForgot) {
        ForgotLockResetDialog(
            lockLabel = if (isChatLock) "Sohbet Kilidini" else "Uygulama Kilidini",
            onDismiss = { showForgot = false },
            onResetSuccess = {
                showForgot = false
                if (isChatLock) {
                    AppAndChatLockStore.clearChatLock(context, unlockAllChats = true)
                } else {
                    AppAndChatLockStore.clearAppLock(context)
                }
                onForgotResetSuccess()
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 420.dp)
                .testTag("verify_lock_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }

                when (lockType) {
                    LockType.PATTERN -> PatternLockPad(
                        isError = isError,
                        onPatternComplete = { check(it) }
                    )
                    LockType.PIN6 -> Pin6Pad(
                        pin = pin,
                        isError = isError,
                        onPinChange = {
                            isError = false
                            pin = it
                        },
                        onPinComplete = { check(it) }
                    )
                    LockType.PASSWORD -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                isError = false
                                password = it
                            },
                            label = { Text("Şifre") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Gizle" else "Göster"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { check(password) }),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { check(password) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Doğrula", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (isError) {
                    Text(
                        text = "Hatalı şifre. Lütfen tekrar deneyin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = { showForgot = true },
                    modifier = Modifier.testTag("verify_lock_forgot_button")
                ) {
                    Text("Şifremi Unuttum (Hesap Şifresiyle Sıfırla)", color = PrimaryBlue)
                }
            }
        }
    }
}

/**
 * Full-screen App Lock overlay displayed on launch and when returning from background.
 */
@Composable
fun AppLockScreenOverlay(
    lockType: LockType,
    onUnlocked: () -> Unit,
    onForgotResetSuccess: () -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var pin by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    var showForgot by remember { mutableStateOf(false) }

    fun check(candidate: String) {
        if (AppAndChatLockStore.verifyAppLock(context, candidate)) {
            isError = false
            onUnlocked()
        } else {
            isError = true
            pin = ""
        }
    }

    if (showForgot) {
        ForgotLockResetDialog(
            lockLabel = "Uygulama Kilidini",
            onDismiss = { showForgot = false },
            onResetSuccess = {
                showForgot = false
                AppAndChatLockStore.clearAppLock(context)
                onForgotResetSuccess()
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PrimaryBlue.copy(alpha = if (isDark) 0.24f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.85f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                    radius = size.width * 0.85f
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(
                        elevation = if (isDark) 0.dp else 10.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = PrimaryBlue.copy(alpha = 0.40f),
                        spotColor = PrimaryBlue.copy(alpha = 0.45f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(PrimaryBlue, Turquoise)))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Uygulama Kilitli",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "İmaChat Kilitli",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Devam etmek için ${lockType.displayLabel.lowercase()} girin",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            when (lockType) {
                LockType.PATTERN -> PatternLockPad(
                    isError = isError,
                    onPatternComplete = { check(it) }
                )
                LockType.PIN6 -> Pin6Pad(
                    pin = pin,
                    isError = isError,
                    onPinChange = {
                        isError = false
                        pin = it
                    },
                    onPinComplete = { check(it) }
                )
                LockType.PASSWORD -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            isError = false
                            password = it
                        },
                        label = { Text("Uygulama Şifresi") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Gizle" else "Göster"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { check(password) }),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlue,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_lock_password_input")
                    )
                    Button(
                        onClick = { check(password) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("app_lock_unlock_button")
                    ) {
                        Text("Kilidi Aç", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isError) {
                Text(
                    text = "Hatalı şifre. Lütfen tekrar deneyin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = { showForgot = true },
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("app_lock_forgot_button")
            ) {
                Text("Şifremi Unuttum", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
