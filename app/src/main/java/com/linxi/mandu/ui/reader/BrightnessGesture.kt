package com.linxi.mandu.ui.reader

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 左边缘亮度手势的纯数值逻辑（便于 JVM 单测）。
 *
 * 手指沿左侧边缘上下拖动：向上变亮、向下变暗；拖过约 55% 屏高即可走完 1%~100%。
 */
object BrightnessGesture {
    const val MIN_PERCENT = 1
    const val MAX_PERCENT = 100

    /** 拖满 100% 需要的屏幕高度比例。 */
    const val FULL_SWIPE_FRACTION = 0.55f

    private const val EDGE_MIN_DP = 40f
    private const val EDGE_WIDTH_FRACTION = 0.06f

    /** 左侧边缘判定宽度：至少 40dp，宽屏按 6% 屏宽扩大。 */
    fun edgeWidthPx(screenWidthPx: Int, density: Float): Float =
        max(EDGE_MIN_DP * density, screenWidthPx * EDGE_WIDTH_FRACTION)

    /**
     * 从 [startPercent] 开始，手指位移 [deltaY]（向下为正）后的亮度百分比。
     * 向上拖（deltaY < 0）变亮；结果夹在 1%~100%。
     */
    fun percentAfterDrag(startPercent: Int, deltaY: Float, fullRangePx: Float): Int {
        val start = startPercent.coerceIn(MIN_PERCENT, MAX_PERCENT)
        if (fullRangePx <= 0f) return start
        val deltaPercent = -deltaY / fullRangePx * 100f
        return (start + deltaPercent).roundToInt().coerceIn(MIN_PERCENT, MAX_PERCENT)
    }
}
