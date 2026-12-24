package com.example.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeBackDecisionLogicTest {

    @Test
    fun isFrameShrunkForIme_respectsThreshold() {
        assertFalse(ImeBackDecisionLogic.isFrameShrunkForIme(rootHeightPx = 0, visibleBottomPx = 0))
        assertFalse(ImeBackDecisionLogic.isFrameShrunkForIme(rootHeightPx = 2000, visibleBottomPx = 1900))
        assertFalse(ImeBackDecisionLogic.isFrameShrunkForIme(rootHeightPx = 2000, visibleBottomPx = 1760))
        assertTrue(ImeBackDecisionLogic.isFrameShrunkForIme(rootHeightPx = 2000, visibleBottomPx = 1759))
        assertTrue(ImeBackDecisionLogic.isFrameShrunkForIme(rootHeightPx = 2000, visibleBottomPx = 1200))
    }

    @Test
    fun isWithinGraceWindow_handlesBoundsAndClockSafety() {
        assertFalse(ImeBackDecisionLogic.isWithinGraceWindow(lastVisibleElapsedMs = 0L, nowElapsedMs = 100L))
        assertTrue(ImeBackDecisionLogic.isWithinGraceWindow(lastVisibleElapsedMs = 1000L, nowElapsedMs = 1000L))
        assertTrue(ImeBackDecisionLogic.isWithinGraceWindow(lastVisibleElapsedMs = 1000L, nowElapsedMs = 1750L))
        assertFalse(ImeBackDecisionLogic.isWithinGraceWindow(lastVisibleElapsedMs = 1000L, nowElapsedMs = 1751L))
        assertFalse(ImeBackDecisionLogic.isWithinGraceWindow(lastVisibleElapsedMs = 2000L, nowElapsedMs = 1500L))
    }

    @Test
    fun shouldConsumeBackForIme_consumesWhenVisibleOrRecentlyHidden() {
        assertTrue(
            ImeBackDecisionLogic.shouldConsumeBackForIme(
                imeVisibleNow = true,
                lastVisibleElapsedMs = 0L,
                nowElapsedMs = 5000L
            )
        )
        assertTrue(
            ImeBackDecisionLogic.shouldConsumeBackForIme(
                imeVisibleNow = false,
                lastVisibleElapsedMs = 4500L,
                nowElapsedMs = 5000L
            )
        )
        assertFalse(
            ImeBackDecisionLogic.shouldConsumeBackForIme(
                imeVisibleNow = false,
                lastVisibleElapsedMs = 4000L,
                nowElapsedMs = 5000L
            )
        )
    }
}
