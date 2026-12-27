package com.example.features.admin

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class MaintenanceCountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long
) {
    val totalRemainingSeconds: Long
        get() = days * 86_400L + hours * 3_600L + minutes * 60L + seconds
}

data class MaintenanceDurationPreset(
    val minutes: Int,
    val label: String
)

object MaintenanceScheduleUtils {
    private val trLocale = Locale.forLanguageTag("tr-TR")

    val durationPresets: List<MaintenanceDurationPreset> = listOf(
        MaintenanceDurationPreset(minutes = 15, label = "15 dk"),
        MaintenanceDurationPreset(minutes = 30, label = "30 dk"),
        MaintenanceDurationPreset(minutes = 60, label = "1 sa"),
        MaintenanceDurationPreset(minutes = 120, label = "2 sa"),
        MaintenanceDurationPreset(minutes = 240, label = "4 sa"),
        MaintenanceDurationPreset(minutes = 720, label = "12 sa"),
        MaintenanceDurationPreset(minutes = 1440, label = "1 gün")
    )

    fun formatDateTime(millis: Long?): String {
        if (millis == null) return "Belirtilmedi"
        val fmt = SimpleDateFormat("d MMM yyyy • HH:mm", trLocale)
        return fmt.format(Date(millis))
    }

    fun formatDateOnly(millis: Long): String {
        val fmt = SimpleDateFormat("d MMMM yyyy", trLocale)
        return fmt.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", trLocale)
        return fmt.format(Date(millis))
    }

    fun formatDurationLabel(minutes: Int): String {
        if (minutes <= 0) return "Süresiz (manuel kapanır)"
        val days = minutes / 1440
        val remAfterDays = minutes % 1440
        val hours = remAfterDays / 60
        val mins = remAfterDays % 60
        return buildString {
            if (days > 0) append("$days gün")
            if (hours > 0) {
                if (isNotEmpty()) append(" ")
                append("$hours saat")
            }
            if (mins > 0) {
                if (isNotEmpty()) append(" ")
                append("$mins dk")
            }
        }.ifBlank { "1 dk" }
    }

    fun splitCountdown(remainingMillis: Long): MaintenanceCountdownParts {
        val safeSeconds = max(0L, (remainingMillis + 999L) / 1000L)
        val days = safeSeconds / 86_400L
        val remAfterDays = safeSeconds % 86_400L
        val hours = remAfterDays / 3_600L
        val remAfterHours = remAfterDays % 3_600L
        val minutes = remAfterHours / 60L
        val seconds = remAfterHours % 60L
        return MaintenanceCountdownParts(days, hours, minutes, seconds)
    }

    fun formatCompactCountdown(remainingMillis: Long): String {
        val parts = splitCountdown(remainingMillis)
        return if (parts.days > 0) {
            String.format(
                Locale.US,
                "%dg %02d:%02d:%02d",
                parts.days,
                parts.hours,
                parts.minutes,
                parts.seconds
            )
        } else {
            String.format(
                Locale.US,
                "%02d:%02d:%02d",
                parts.hours,
                parts.minutes,
                parts.seconds
            )
        }
    }

    fun progressFraction(
        startsAtMillis: Long?,
        endsAtMillis: Long?,
        nowMillis: Long
    ): Float? {
        if (startsAtMillis == null || endsAtMillis == null || endsAtMillis <= startsAtMillis) {
            return null
        }
        val elapsed = (nowMillis - startsAtMillis).toDouble()
        val total = (endsAtMillis - startsAtMillis).toDouble()
        return (elapsed / total).toFloat().coerceIn(0f, 1f)
    }
}
