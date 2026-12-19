package com.linxi.mandu.ui.reader

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeBackGestureTest {

    private val density = 3f
    private val width = 1080 // 360dp
    private val edgePx = EdgeBackGesture.EDGE_DP * density
    private val minTravel = EdgeBackGesture.MIN_TRAVEL_DP * density

    @Test
    fun `左边缘向内滑足够远触发`() {
        assertTrue(
            EdgeBackGesture.shouldExit(
                downX = edgePx / 2f,
                dx = minTravel + 10f,
                dy = 8f,
                durationMs = 220,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `右边缘向内滑足够远触发`() {
        assertTrue(
            EdgeBackGesture.shouldExit(
                downX = width - edgePx / 2f,
                dx = -(minTravel + 10f),
                dy = -6f,
                durationMs = 260,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `从屏幕中间开始不触发`() {
        assertFalse(
            EdgeBackGesture.shouldExit(
                downX = width / 2f,
                dx = minTravel * 2f,
                dy = 4f,
                durationMs = 200,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `左边缘向外滑不触发`() {
        assertFalse(
            EdgeBackGesture.shouldExit(
                downX = edgePx / 2f,
                dx = -(minTravel + 20f),
                dy = 4f,
                durationMs = 200,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `滑动太慢不触发`() {
        assertFalse(
            EdgeBackGesture.shouldExit(
                downX = edgePx / 2f,
                dx = minTravel + 20f,
                dy = 4f,
                durationMs = EdgeBackGesture.MAX_DURATION_MS + 1,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `纵向拖动不触发`() {
        assertFalse(
            EdgeBackGesture.shouldExit(
                downX = edgePx / 2f,
                dx = minTravel + 20f,
                dy = minTravel + 20f,
                durationMs = 200,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `距离不足不触发`() {
        assertFalse(
            EdgeBackGesture.shouldExit(
                downX = edgePx / 2f,
                dx = minTravel - 4f,
                dy = 2f,
                durationMs = 150,
                widthPx = width,
                density = density,
            ),
        )
    }

    @Test
    fun `起点识别左右边缘`() {
        assertTrue(EdgeBackGesture.startsAtEdge(0f, width, density))
        assertTrue(EdgeBackGesture.startsAtEdge(width - 1f, width, density))
        assertFalse(EdgeBackGesture.startsAtEdge(edgePx + 1f, width, density))
    }
}
