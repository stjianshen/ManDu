package com.linxi.mandu.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkPullTest {

    private val spec = BookmarkPull(thresholdPx = 300f, maxOffsetPx = 900f)

    @Test
    fun noDownwardMovementKeepsPageAtRest() {
        assertEquals(0f, spec.offsetFor(0f), 0f)
        assertEquals(0f, spec.offsetFor(-120f), 0f)
    }

    @Test
    fun pullIsDamped() {
        assertEquals(58f, spec.offsetFor(100f), 0.001f)
        assertEquals(174f, spec.offsetFor(300f), 0.001f)
    }

    @Test
    fun offsetIsCapped() {
        assertEquals(900f, spec.offsetFor(2000f), 0f)
        assertEquals(900f, spec.offsetFor(3000f), 0f)
    }

    @Test
    fun smallWindowStillReachesThreshold() {
        // 分屏等矮窗口：maxOffset < threshold 时也要能拉到阈值，不能永远触发不了
        val tiny = BookmarkPull(thresholdPx = 300f, maxOffsetPx = 200f)
        assertEquals(300f, tiny.offsetFor(1000f), 0f)
        assertTrue(tiny.shouldTrigger(tiny.offsetFor(1000f)))
    }

    @Test
    fun releaseTriggersOnlyAtOrAboveThreshold() {
        assertFalse(spec.shouldTrigger(0f))
        assertFalse(spec.shouldTrigger(299.9f))
        assertTrue(spec.shouldTrigger(300f))
        assertTrue(spec.shouldTrigger(520f))
    }

    @Test
    fun draggingBackBelowThresholdCancelsTrigger() {
        // 拉过阈值后再回拉到阈值以下：松手不触发
        val pulled = spec.offsetFor(700f)
        assertTrue(spec.shouldTrigger(pulled))
        val pulledBack = spec.offsetFor(400f)
        assertFalse(spec.shouldTrigger(pulledBack))
    }

    @Test
    fun progressIsClamped() {
        assertEquals(0f, spec.progress(-5f), 0f)
        assertEquals(0.5f, spec.progress(150f), 0.001f)
        assertEquals(1f, spec.progress(500f), 0f)
    }
}
