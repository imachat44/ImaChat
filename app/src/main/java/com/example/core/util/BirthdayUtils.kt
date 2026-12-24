package com.example.core.util

import java.util.Calendar
import java.util.Locale

enum class BirthdayIcon(
    val code: Char,
    val emoji: String,
    val label: String
) {
    CAKE('C', "\uD83C\uDF82", "Pasta"),
    BALLOON('B', "\uD83C\uDF88", "Balon"),
    CONFETTI('F', "\uD83C\uDF89", "Konfeti");

    companion object {
        val DEFAULT_SET: Set<BirthdayIcon> = setOf(CAKE, BALLOON, CONFETTI)

        fun decode(raw: String?): Set<BirthdayIcon> {
            if (raw.isNullOrBlank()) return DEFAULT_SET
            val found = raw.uppercase(Locale.ROOT)
                .mapNotNull { ch -> entries.firstOrNull { it.code == ch } }
                .toSet()
            return found.ifEmpty { DEFAULT_SET }
        }

        fun encode(icons: Set<BirthdayIcon>): String {
            val safe = icons.ifEmpty { DEFAULT_SET }
            return entries.filter { it in safe }.joinToString("") { it.code.toString() }
        }
    }
}

data class BirthdayInfo(
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val showOnProfile: Boolean = false,
    val icons: Set<BirthdayIcon> = BirthdayIcon.DEFAULT_SET
)

/**
 * Compact birthday metadata encoder stored inside existing Firestore profile fields:
 * - `users/{uid}.birthDate` (max 32 chars)
 * - `public_profiles/{uid}.city` (max 80 chars, unused elsewhere)
 *
 * This preserves 100% compatibility with deployed Firestore security rules without
 * risking permission errors.
 *
 * Format: `bday|DD|MM|YYYY|S|ICONS` (max 22 chars)
 * Example: `bday|23|12|1998|1|CBF` or `bday|23|12||0|CB`
 */
object BirthdayUtils {
    private const val PREFIX = "bday"
    private const val SEPARATOR = "|"
    const val MIN_YEAR = 1920

    val TURKISH_MONTHS: List<String> = listOf(
        "Ocak",
        "Şubat",
        "Mart",
        "Nisan",
        "Mayıs",
        "Haziran",
        "Temmuz",
        "Ağustos",
        "Eylül",
        "Ekim",
        "Kasım",
        "Aralık"
    )

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun maxAllowedYear(): Int = currentYear()

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    /**
     * Returns valid number of days in [month] (1..12).
     * When [year] is null, February permits 29 days so leap-day users can save their date without a year.
     */
    fun daysInMonth(month: Int, year: Int? = null): Int = when (month) {
        2 -> if (year == null || isLeapYear(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    fun monthName(month: Int): String =
        TURKISH_MONTHS.getOrNull(month - 1) ?: ""

    fun encode(info: BirthdayInfo?): String {
        if (info == null) return ""
        val safeMonth = info.month.coerceIn(1, 12)
        val safeYear = info.year?.takeIf { it in MIN_YEAR..maxAllowedYear() }
        val maxDay = daysInMonth(safeMonth, safeYear)
        val safeDay = info.day.coerceIn(1, maxDay)
        val dd = safeDay.toString().padStart(2, '0')
        val mm = safeMonth.toString().padStart(2, '0')
        val yyyy = safeYear?.toString().orEmpty()
        val showFlag = if (info.showOnProfile) "1" else "0"
        val icons = BirthdayIcon.encode(info.icons)
        return listOf(PREFIX, dd, mm, yyyy, showFlag, icons).joinToString(SEPARATOR)
    }

    fun parse(raw: String?): BirthdayInfo? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("$PREFIX$SEPARATOR")) return null
        val parts = trimmed.split(SEPARATOR)
        if (parts.size < 3) return null
        val day = parts[1].toIntOrNull() ?: return null
        val month = parts[2].toIntOrNull() ?: return null
        if (month !in 1..12) return null
        val year = parts.getOrNull(3)?.trim()?.toIntOrNull()?.takeIf { it in MIN_YEAR..maxAllowedYear() }
        val maxDay = daysInMonth(month, year)
        if (day !in 1..maxDay) return null
        val showOnProfile = parts.getOrNull(4)?.trim() == "1"
        val icons = BirthdayIcon.decode(parts.getOrNull(5))
        return BirthdayInfo(
            day = day,
            month = month,
            year = year,
            showOnProfile = showOnProfile,
            icons = icons
        )
    }

    /**
     * Resolves a user's birthday preferring the primary encoded field and falling back safely.
     */
    fun resolve(primary: String?, fallback: String? = null): BirthdayInfo? =
        parse(primary) ?: parse(fallback)

    /**
     * Formats the birthday cleanly in Turkish: `"23 Aralık"` or `"23 Aralık 1998"`.
     */
    fun formatDisplayDate(info: BirthdayInfo): String {
        val mName = monthName(info.month)
        return if (info.year != null) {
            "${info.day} $mName ${info.year}"
        } else {
            "${info.day} $mName"
        }
    }

    /**
     * Returns true strictly when [todayMonth]/[todayDay] matches the user's birthday.
     * For Feb 29 birthdays, non-leap years celebrate on Feb 28.
     */
    fun isBirthdayOnDate(
        info: BirthdayInfo?,
        todayMonth: Int,
        todayDay: Int,
        isTodayYearLeap: Boolean
    ): Boolean {
        if (info == null) return false
        if (info.month == todayMonth && info.day == todayDay) return true
        if (info.month == 2 && info.day == 29 && !isTodayYearLeap && todayMonth == 2 && todayDay == 28) {
            return true
        }
        return false
    }

    fun isBirthdayToday(info: BirthdayInfo?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (info == null) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val year = cal.get(Calendar.YEAR)
        return isBirthdayOnDate(info, month, day, isLeapYear(year))
    }

    /**
     * Returns the milliseconds until the next local midnight (00:00:00.000),
     * used to automatically activate/deactivate birthday decorations when the day changes.
     */
    fun millisUntilNextMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (next.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }

    /**
     * Returns the ordered emoji string for the user's chosen celebration icons.
     */
    fun iconEmojis(info: BirthdayInfo?): List<String> {
        val selected = info?.icons?.ifEmpty { BirthdayIcon.DEFAULT_SET } ?: BirthdayIcon.DEFAULT_SET
        return BirthdayIcon.entries.filter { it in selected }.map { it.emoji }
    }

    /**
     * Computes age on the current calendar year when an optional year was provided.
     */
    fun ageThisYear(info: BirthdayInfo?, currentYear: Int = currentYear()): Int? {
        val y = info?.year ?: return null
        val age = currentYear - y
        return age.takeIf { it in 1..130 }
    }
}
