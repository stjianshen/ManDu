package com.linxi.mandu.ui.reader

import kotlin.math.abs

/**
 * 「从屏幕边缘向中间滑」退出阅读器（纯数值逻辑，便于单测）。
 *
 * 和翻页手势的区别：
 * 1. 起点必须在屏幕最外侧 [EDGE_DP] 以内（左右都算）；
 * 2. 必须往屏幕中间滑（左边缘向右、右边缘向左），反方向不退出；
 * 3. 横向位移要明显大于纵向，且是一次较快、足够长的拖动；
 * 4. 短促的点击/小抖动不触发，避免误退。
 */
object EdgeBackGesture {

    /** 起点距离屏幕边缘的最大宽度。 */
    const val EDGE_DP = 12f

    /** 最小向内滑动距离（和屏宽 12% 取大值，避免大屏上太容易触发）。 */
    const val MIN_TRAVEL_DP = 64f
    const val MIN_TRAVEL_WIDTH_FRACTION = 0.12f

    /** 超过这个时长视为「慢慢拖」而不是一次返回手势。 */
    const val MAX_DURATION_MS = 800L

    /** 横向位移至少是纵向的多少倍。 */
    const val HORIZONTAL_DOMINANCE = 1.8f

    /** 起点是否落在左/右边缘带内。 */
    fun startsAtEdge(x: Float, widthPx: Int, density: Float): Boolean {
        if (widthPx <= 0 || density <= 0f) return false
        val edge = EDGE_DP * density
        return x <= edge || x >= widthPx - edge
    }

    /** 起点在左边缘（否则视为右边缘；调用方需先确认 [startsAtEdge]）。 */
    fun isLeftEdge(downX: Float, widthPx: Int): Boolean = downX <= widthPx / 2f

    /**
     * 一次完整的按下→抬起是否构成「边缘向内滑退出」。
     *
     * @param downX 按下点 X（屏幕坐标）
     * @param dx 抬起点 - 按下点的横向位移
     * @param dy 抬起点 - 按下点的纵向位移
     * @param durationMs 按下到抬起的时长
     */
    fun shouldExit(
        downX: Float,
        dx: Float,
        dy: Float,
        durationMs: Long,
        widthPx: Int,
        density: Float,
    ): Boolean {
        if (widthPx <= 0 || density <= 0f) return false
        if (!startsAtEdge(downX, widthPx, density)) return false
        if (durationMs !in 0..MAX_DURATION_MS) return false
        if (abs(dx) < abs(dy) * HORIZONTAL_DOMINANCE) return false
        val inward = if (isLeftEdge(downX, widthPx)) dx > 0f else dx < 0f
        if (!inward) return false
        val minTravel = maxOf(MIN_TRAVEL_DP * density, widthPx * MIN_TRAVEL_WIDTH_FRACTION)
        return abs(dx) >= minTravel
    }
}
