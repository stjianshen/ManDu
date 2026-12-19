package com.linxi.mandu.data.reader

import com.linxi.mandu.data.settings.ReadingMode

/**
 * 宽图半页浏览策略（纯逻辑，便于单测）：
 * - 仅单页模式、非 GIF；
 * - 宽度/高度比超出 1 的百分比达到阈值；
 * - 开启后优先于「按页面比例自动旋转」（半页会取代整页旋转）。
 */
object WidePagePolicy {

    fun isWide(ratio: Float?, thresholdPercent: Int): Boolean {
        if (ratio == null || ratio <= 1f) return false
        return (ratio - 1f) * 100f >= thresholdPercent
    }

    fun shouldHalfPage(
        enabled: Boolean,
        readingMode: String,
        mime: String,
        ratio: Float?,
        thresholdPercent: Int,
    ): Boolean {
        if (!enabled) return false
        if (readingMode != ReadingMode.PAGE) return false
        if (mime == "image/gif") return false
        return isWide(ratio, thresholdPercent)
    }
}
