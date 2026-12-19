package com.linxi.mandu.ui.reader

/**
 * 下拉书签手势的数值换算（纯 Kotlin，便于 JVM 单测）。
 *
 * 手指向下拖动时，阅读面不是 1:1 跟手，而是按 [RESISTANCE] 阻尼下移；
 * 下移量达到 [thresholdPx] 才算「已经拉开」，松手才切换书签；
 * 没到阈值、或者往回拉使下移量掉回阈值以下，松手都不触发。
 */
class BookmarkPull(
    /** 松手触发阈值（阅读面下移距离，px）。 */
    val thresholdPx: Float,
    /** 阅读面最大下移量（px），避免拉出屏幕。 */
    val maxOffsetPx: Float,
) {

    /** 手指下拉距离 rawDy（px，向下为正）→ 阅读面下移量。 */
    fun offsetFor(rawDy: Float): Float {
        if (rawDy <= 0f) return 0f
        // 小窗口（分屏/横屏）下 34% 屏高可能比阈值还小，至少要能拉到阈值
        val cap = maxOffsetPx.coerceAtLeast(thresholdPx)
        return (rawDy * RESISTANCE).coerceAtMost(cap)
    }

    /** 下移量对应的进度，用于提示层淡入/缩放。 */
    fun progress(offsetPx: Float): Float {
        if (thresholdPx <= 0f) return 0f
        return (offsetPx / thresholdPx).coerceIn(0f, 1f)
    }

    /** 松手时是否触发：只看松手瞬间的下移量，回拉后不算数。 */
    fun shouldTrigger(offsetPx: Float): Boolean =
        thresholdPx > 0f && offsetPx >= thresholdPx

    companion object {
        /** 阻尼系数：手指移动 1px，页面下移 0.58px。 */
        const val RESISTANCE = 0.58f

        /** 触发阈值（dp）。 */
        const val THRESHOLD_DP = 84f

        /** 最大下移量占屏幕高度的比例。 */
        const val MAX_FRACTION = 0.34f
    }
}
