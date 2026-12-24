package com.example

import com.example.core.util.BirthdayIcon
import com.example.core.util.BirthdayInfo
import com.example.core.util.BirthdayUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BirthdayUtilsTest {

    @Test
    fun encodeAndParseWithoutYearHiddenByDefault() {
        val info = BirthdayInfo(
            day = 23,
            month = 12,
            year = null,
            showOnProfile = false,
            icons = setOf(BirthdayIcon.CAKE, BirthdayIcon.CONFETTI)
        )
        val encoded = BirthdayUtils.encode(info)
        assertTrue(encoded.length <= 32)
        val parsed = BirthdayUtils.parse(encoded)
        assertNotNull(parsed)
        assertEquals(23, parsed?.day)
        assertEquals(12, parsed?.month)
        assertNull(parsed?.year)
        assertFalse(parsed?.showOnProfile ?: true)
        assertEquals(setOf(BirthdayIcon.CAKE, BirthdayIcon.CONFETTI), parsed?.icons)
        assertEquals("23 Aralık", BirthdayUtils.formatDisplayDate(parsed!!))
    }

    @Test
    fun encodeAndParseWithOptionalYearAndVisibleOnProfile() {
        val info = BirthdayInfo(
            day = 5,
            month = 3,
            year = 1999,
            showOnProfile = true,
            icons = BirthdayIcon.DEFAULT_SET
        )
        val encoded = BirthdayUtils.encode(info)
        assertTrue(encoded.length <= 32)
        val parsed = BirthdayUtils.parse(encoded)
        assertNotNull(parsed)
        assertEquals(5, parsed?.day)
        assertEquals(3, parsed?.month)
        assertEquals(1999, parsed?.year)
        assertTrue(parsed?.showOnProfile ?: false)
        assertEquals(BirthdayIcon.DEFAULT_SET, parsed?.icons)
        assertEquals("5 Mart 1999", BirthdayUtils.formatDisplayDate(parsed!!))
    }

    @Test
    fun parseRejectsInvalidOrEmptyStrings() {
        assertNull(BirthdayUtils.parse(null))
        assertNull(BirthdayUtils.parse(""))
        assertNull(BirthdayUtils.parse("Istanbul"))
        assertNull(BirthdayUtils.parse("bday|32|01|2000|1|C"))
        assertNull(BirthdayUtils.parse("bday|10|13|2000|1|C"))
        assertNull(BirthdayUtils.parse("bday|29|02|2023|1|C")) // 2023 is not leap year
    }

    @Test
    fun isBirthdayOnDateHandlesExactMatchAndLeapDay() {
        val normal = BirthdayInfo(day = 23, month = 12)
        assertTrue(BirthdayUtils.isBirthdayOnDate(normal, 12, 23, isTodayYearLeap = false))
        assertFalse(BirthdayUtils.isBirthdayOnDate(normal, 12, 24, isTodayYearLeap = false))
        assertFalse(BirthdayUtils.isBirthdayOnDate(normal, 12, 22, isTodayYearLeap = false))

        val leapDay = BirthdayInfo(day = 29, month = 2, year = 2000)
        assertTrue(BirthdayUtils.isBirthdayOnDate(leapDay, 2, 29, isTodayYearLeap = true))
        assertFalse(BirthdayUtils.isBirthdayOnDate(leapDay, 2, 28, isTodayYearLeap = true))
        assertTrue(BirthdayUtils.isBirthdayOnDate(leapDay, 2, 28, isTodayYearLeap = false))
    }

    @Test
    fun daysInMonthRespectsLeapYearAndOptionalYear() {
        assertEquals(29, BirthdayUtils.daysInMonth(2, null))
        assertEquals(29, BirthdayUtils.daysInMonth(2, 2024))
        assertEquals(28, BirthdayUtils.daysInMonth(2, 2025))
        assertEquals(30, BirthdayUtils.daysInMonth(4, 2025))
        assertEquals(31, BirthdayUtils.daysInMonth(12, 2025))
    }

    @Test
    fun encodeNullClearsStoredField() {
        assertEquals("", BirthdayUtils.encode(null))
    }

    @Test
    fun millisUntilNextMidnightIsPositiveAndWithinOneDay() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 30)
            set(Calendar.MILLISECOND, 0)
        }
        val ms = BirthdayUtils.millisUntilNextMidnight(cal.timeInMillis)
        assertTrue(ms in 1_000L..86_400_000L)
        assertEquals(30_000L, ms)
    }

    @Test
    fun iconEmojisFollowConsistentOrder() {
        val info = BirthdayInfo(
            day = 10,
            month = 7,
            icons = setOf(BirthdayIcon.CONFETTI, BirthdayIcon.CAKE)
        )
        assertEquals(listOf(BirthdayIcon.CAKE.emoji, BirthdayIcon.CONFETTI.emoji), BirthdayUtils.iconEmojis(info))
    }
}
