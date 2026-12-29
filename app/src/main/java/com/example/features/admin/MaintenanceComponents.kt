package com.example.features.admin

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.MaintenanceConfig
import com.example.ui.components.VerifiedAccountBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Turquoise
import java.util.Calendar
import java.util.Locale

private val MaintenanceAmber = PrimaryBlue
private val MaintenanceAmberBright = Turquoise

@Composable
fun MaintenanceCountdownTimerCard(
    label: String,
    targetMillis: Long,
    nowMillis: Long,
    startsAtMillis: Long? = null,
    endsAtMillis: Long? = null,
    durationMinutes: Int = 0,
    modifier: Modifier = Modifier
) {
    val remaining = (targetMillis - nowMillis).coerceAtLeast(0L)
    val parts = MaintenanceScheduleUtils.splitCountdown(remaining)
    val progress = MaintenanceScheduleUtils.progressFraction(startsAtMillis, endsAtMillis, nowMillis)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaintenanceAmber.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, MaintenanceAmberBright.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("maintenance_countdown_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaintenanceAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaintenanceAmber
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (parts.days > 0) {
                    CountdownUnitTile(
                        value = parts.days,
                        unit = "GÜN",
                        modifier = Modifier.weight(1f).widthIn(max = 72.dp)
                    )
                }
                CountdownUnitTile(
                    value = parts.hours,
                    unit = "SAAT",
                    modifier = Modifier.weight(1f).widthIn(max = 72.dp)
                )
                CountdownUnitTile(
                    value = parts.minutes,
                    unit = "DAKİKA",
                    modifier = Modifier.weight(1f).widthIn(max = 72.dp)
                )
                CountdownUnitTile(
                    value = parts.seconds,
                    unit = "SANİYE",
                    modifier = Modifier.weight(1f).widthIn(max = 72.dp)
                )
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = MaintenanceAmber,
                    trackColor = MaintenanceAmber.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            if (startsAtMillis != null || endsAtMillis != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (startsAtMillis != null) {
                        ScheduleMetaRow(
                            title = "Başlangıç",
                            value = MaintenanceScheduleUtils.formatDateTime(startsAtMillis)
                        )
                    }
                    if (endsAtMillis != null) {
                        ScheduleMetaRow(
                            title = "Bitiş",
                            value = MaintenanceScheduleUtils.formatDateTime(endsAtMillis)
                        )
                    }
                    if (durationMinutes > 0) {
                        ScheduleMetaRow(
                            title = "Süre",
                            value = MaintenanceScheduleUtils.formatDurationLabel(durationMinutes)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: Long,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaintenanceAmberBright.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format(Locale.US, "%02d", value),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = 20.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaintenanceAmber,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScheduleMetaRow(
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ScheduledMaintenanceBanner(
    config: MaintenanceConfig,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startMillis = config.startsAtMillis() ?: return
    val remaining = (startMillis - nowMillis).coerceAtLeast(0L)
    val countdownText = MaintenanceScheduleUtils.formatCompactCountdown(remaining)

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFB45309), MaintenanceAmber)
                )
            )
            .clickable(onClick = onClick)
            .testTag("scheduled_maintenance_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Construction,
                    contentDescription = "Planlı bakım uyarısı",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.title.ifBlank { "Planlı Bakım" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Başlangıç: ${MaintenanceScheduleUtils.formatDateTime(startMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun MaintenanceScheduleDetailsDialog(
    config: MaintenanceConfig,
    nowMillis: Long,
    onDismiss: () -> Unit
) {
    val startMillis = config.startsAtMillis()
    val endMillis = config.endsAtMillis()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Construction,
                contentDescription = null,
                tint = MaintenanceAmber
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@imachat Resmi Duyurusu",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryBlue
                    )
                    VerifiedAccountBadge(username = "imachat", iconSize = 14.dp)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = config.title.ifBlank { "Planlı Bakım" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = config.message.ifBlank {
                        "İmaChat planlı bakım çalışması nedeniyle belirtilen tarihlerde geçici olarak kapalı olacaktır."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (startMillis != null && nowMillis < startMillis) {
                    MaintenanceCountdownTimerCard(
                        label = "Bakımın Başlamasına Kalan Süre",
                        targetMillis = startMillis,
                        nowMillis = nowMillis,
                        startsAtMillis = startMillis,
                        endsAtMillis = endMillis,
                        durationMinutes = config.durationMinutes
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("maintenance_details_close_button")
            ) {
                Text("Anladım", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaintenanceScheduleEditorSection(
    scheduleCustomStart: Boolean,
    startsAtMillis: Long?,
    endsAtMillis: Long?,
    durationMinutes: Int,
    nowMillis: Long,
    onScheduleCustomStartChange: (Boolean) -> Unit,
    onStartsAtChange: (Long?) -> Unit,
    onSelectDurationPreset: (Int) -> Unit,
    onSelectCustomEnd: (Long) -> Unit,
    onExtendMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveStart = if (scheduleCustomStart && startsAtMillis != null) startsAtMillis else nowMillis
    val hasInvalidEnd = endsAtMillis != null && endsAtMillis <= nowMillis
    val hasOrderError = startsAtMillis != null && endsAtMillis != null && scheduleCustomStart && endsAtMillis <= startsAtMillis

    fun openDateTimePicker(initialMillis: Long, minMillis: Long?, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        val dateDialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedCal = Calendar.getInstance().apply {
                    timeInMillis = initialMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        pickedCal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        pickedCal.set(Calendar.MINUTE, minute)
                        pickedCal.set(Calendar.SECOND, 0)
                        pickedCal.set(Calendar.MILLISECOND, 0)
                        onPicked(pickedCal.timeInMillis)
                    },
                    pickedCal.get(Calendar.HOUR_OF_DAY),
                    pickedCal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        if (minMillis != null) {
            dateDialog.datePicker.minDate = minMillis
        }
        dateDialog.show()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.EditCalendar,
                    contentDescription = null,
                    tint = MaintenanceAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tarih & Süre Planlama",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Start time mode chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !scheduleCustomStart,
                    onClick = {
                        onScheduleCustomStartChange(false)
                        onStartsAtChange(nowMillis)
                    },
                    label = { Text("Hemen Başlat") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaintenanceAmber.copy(alpha = 0.16f),
                        selectedLabelColor = MaintenanceAmber,
                        selectedLeadingIconColor = MaintenanceAmber
                    ),
                    modifier = Modifier.testTag("admin_maintenance_start_now_chip")
                )
                FilterChip(
                    selected = scheduleCustomStart,
                    onClick = {
                        onScheduleCustomStartChange(true)
                        val seed = startsAtMillis?.takeIf { it > nowMillis }
                            ?: (nowMillis + 30 * 60_000L)
                        openDateTimePicker(seed, nowMillis - 60_000L) { picked ->
                            onStartsAtChange(picked)
                        }
                    },
                    label = {
                        Text(
                            if (scheduleCustomStart && startsAtMillis != null) {
                                MaintenanceScheduleUtils.formatDateTime(startsAtMillis)
                            } else {
                                "Tarih & Saat Seç"
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryBlue.copy(alpha = 0.16f),
                        selectedLabelColor = PrimaryBlue,
                        selectedLeadingIconColor = PrimaryBlue
                    ),
                    modifier = Modifier.testTag("admin_maintenance_pick_start_chip")
                )
            }

            Text(
                text = "Bakım Süresi (süre bitince otomatik kapanır)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MaintenanceScheduleUtils.durationPresets.forEach { preset ->
                    val selected = durationMinutes == preset.minutes && endsAtMillis != null
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDurationPreset(preset.minutes) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaintenanceAmber.copy(alpha = 0.18f),
                            selectedLabelColor = MaintenanceAmber
                        ),
                        modifier = Modifier.testTag("admin_maintenance_duration_${preset.minutes}")
                    )
                }
                FilterChip(
                    selected = endsAtMillis == null && durationMinutes == 0,
                    onClick = { onSelectDurationPreset(0) },
                    label = { Text("Süresiz") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("admin_maintenance_duration_unlimited")
                )
                AssistChip(
                    onClick = {
                        val seed = endsAtMillis?.takeIf { it > effectiveStart }
                            ?: (effectiveStart + 60 * 60_000L)
                        openDateTimePicker(seed, effectiveStart) { picked ->
                            onSelectCustomEnd(picked)
                        }
                    },
                    label = { Text("Özel Bitiş") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        leadingIconContentColor = PrimaryBlue
                    ),
                    modifier = Modifier.testTag("admin_maintenance_pick_end_chip")
                )
            }

            if (endsAtMillis != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Süre uzat:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(15 to "+15 dk", 30 to "+30 dk", 60 to "+1 sa").forEach { (mins, label) ->
                        AssistChip(
                            onClick = { onExtendMinutes(mins) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.testTag("admin_maintenance_extend_$mins")
                        )
                    }
                }
            }

            // Summary box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (hasInvalidEnd || hasOrderError) {
                    ErrorRed.copy(alpha = 0.1f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasInvalidEnd || hasOrderError) {
                        ErrorRed.copy(alpha = 0.45f)
                    } else {
                        Turquoise.copy(alpha = 0.35f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ScheduleMetaRow(
                        title = "Başlangıç",
                        value = if (scheduleCustomStart && startsAtMillis != null) {
                            MaintenanceScheduleUtils.formatDateTime(startsAtMillis)
                        } else {
                            "Kaydedildiğinde hemen"
                        }
                    )
                    ScheduleMetaRow(
                        title = "Bitiş",
                        value = if (endsAtMillis != null) {
                            MaintenanceScheduleUtils.formatDateTime(endsAtMillis)
                        } else {
                            "Süresiz (manuel kapanır)"
                        }
                    )
                    ScheduleMetaRow(
                        title = "Planlanan Süre",
                        value = MaintenanceScheduleUtils.formatDurationLabel(durationMinutes)
                    )
                    if (hasOrderError || hasInvalidEnd) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (hasOrderError) {
                                    "Bitiş zamanı başlangıçtan sonra olmalıdır."
                                } else {
                                    "Bitiş tarihi geçmişte; lütfen yeni süre veya tarih seçin."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                    }
                }
            }
        }
    }
}
