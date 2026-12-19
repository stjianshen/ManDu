package com.linxi.mandu.data.reader

/** 阅读器实际渲染单元：整页 FULL，或宽图上下拆分的 TOP/BOTTOM。 */
const val SLICE_FULL = 0
const val SLICE_TOP = 1
const val SLICE_BOTTOM = 2

data class DisplayPage(val pageIndex: Int, val slice: Int = SLICE_FULL)

/**
 * 连续纵向模式下的显示规划：
 * - 普通页 1:1；
 * - 宽图（宽 > 高）且开启拆分时，拆成上下两段（无接缝）；
 * - 只用于文件夹漫画（压缩包不预读尺寸，保持整页）。
 */
object VerticalDisplayPlanner {

    fun plan(ratios: List<Float?>, splitWide: Boolean): List<DisplayPage> {
        val out = ArrayList<DisplayPage>(ratios.size)
        ratios.forEachIndexed { index, ratio ->
            if (splitWide && ratio != null && ratio > 1f) {
                out += DisplayPage(index, SLICE_TOP)
                out += DisplayPage(index, SLICE_BOTTOM)
            } else {
                out += DisplayPage(index, SLICE_FULL)
            }
        }
        return out
    }
}
