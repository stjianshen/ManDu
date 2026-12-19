package com.linxi.mandu.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class BrightnessGestureTest {

    @Test
    fun edgeWidthUsesDensityAndScreenWidth() {
        // 1440px 宽、3.75 密度：40dp=150px > 6% 屏宽，取 150
        assertEquals(150f, BrightnessGesture.edgeWidthPx(1440, 3.75f), 0.01f)
        // 很宽的屏幕：6% 屏宽大于 40dp，取宽屏值
        assertEquals(120f, BrightnessGesture.edgeWidthPx(2000, 1f), 0.01f)
    }

    @Test
    fun dragUpBrightens() {
        assertEquals(80, BrightnessGesture.percentAfterDrag(50, -300f, 1000f))
    }

    @Test
    fun dragDownDims() {
        assertEquals(20, BrightnessGesture.percentAfterDrag(50, 300f, 1000f))
    }

    @Test
    fun percentIsClamped() {
        assertEquals(100, BrightnessGesture.percentAfterDrag(90, -1000f, 1000f))
        assertEquals(1, BrightnessGesture.percentAfterDrag(10, 1000f, 1000f))
    }

    @Test
    fun zeroRangeKeepsStart() {
        assertEquals(50, BrightnessGesture.percentAfterDrag(50, -300f, 0f))
    }
}
