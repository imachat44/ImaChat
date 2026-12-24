package com.example

import com.example.core.util.AppIconManager
import com.example.core.util.AppIconOption
import com.example.core.util.AppIconSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconManagerTest {

    @Test
    fun resolveSeason_mapsAllMonthsAccurately() {
        assertEquals(AppIconSeason.WINTER, AppIconManager.resolveSeason(12))
        assertEquals(AppIconSeason.WINTER, AppIconManager.resolveSeason(1))
        assertEquals(AppIconSeason.WINTER, AppIconManager.resolveSeason(2))
        assertEquals(AppIconSeason.SPRING, AppIconManager.resolveSeason(3))
        assertEquals(AppIconSeason.SPRING, AppIconManager.resolveSeason(4))
        assertEquals(AppIconSeason.SPRING, AppIconManager.resolveSeason(5))
        assertEquals(AppIconSeason.SUMMER, AppIconManager.resolveSeason(6))
        assertEquals(AppIconSeason.SUMMER, AppIconManager.resolveSeason(7))
        assertEquals(AppIconSeason.SUMMER, AppIconManager.resolveSeason(8))
        assertEquals(AppIconSeason.AUTUMN, AppIconManager.resolveSeason(9))
        assertEquals(AppIconSeason.AUTUMN, AppIconManager.resolveSeason(10))
        assertEquals(AppIconSeason.AUTUMN, AppIconManager.resolveSeason(11))
    }

    @Test
    fun newYearIcon_isStrictlyAvailableDec20ToJan5() {
        assertFalse(AppIconManager.isNewYearIconAvailable(12, 19))
        assertTrue(AppIconManager.isNewYearIconAvailable(12, 20))
        assertTrue(AppIconManager.isNewYearIconAvailable(12, 31))
        assertTrue(AppIconManager.isNewYearIconAvailable(1, 1))
        assertTrue(AppIconManager.isNewYearIconAvailable(1, 5))
        assertFalse(AppIconManager.isNewYearIconAvailable(1, 6))
        assertFalse(AppIconManager.isNewYearIconAvailable(6, 15))
    }

    @Test
    fun resolveEffectiveAlias_handlesSeasonalAndNewYearFallback() {
        assertEquals(
            AppIconManager.ALIAS_DEFAULT,
            AppIconManager.resolveEffectiveAlias(AppIconOption.ORIGINAL, 7, 1)
        )
        assertEquals(
            AppIconManager.ALIAS_ALTERNATE,
            AppIconManager.resolveEffectiveAlias(AppIconOption.ALTERNATE, 7, 1)
        )
        assertEquals(
            AppIconManager.ALIAS_SPRING,
            AppIconManager.resolveEffectiveAlias(AppIconOption.SEASONAL, 4, 10)
        )
        assertEquals(
            AppIconManager.ALIAS_SUMMER,
            AppIconManager.resolveEffectiveAlias(AppIconOption.SEASONAL, 7, 10)
        )
        assertEquals(
            AppIconManager.ALIAS_AUTUMN,
            AppIconManager.resolveEffectiveAlias(AppIconOption.SEASONAL, 10, 10)
        )
        assertEquals(
            AppIconManager.ALIAS_WINTER,
            AppIconManager.resolveEffectiveAlias(AppIconOption.SEASONAL, 1, 10)
        )
        assertEquals(
            AppIconManager.ALIAS_NEW_YEAR,
            AppIconManager.resolveEffectiveAlias(AppIconOption.NEW_YEAR, 12, 25)
        )
        assertEquals(
            AppIconManager.ALIAS_DEFAULT,
            AppIconManager.resolveEffectiveAlias(AppIconOption.NEW_YEAR, 1, 6)
        )
    }
}
