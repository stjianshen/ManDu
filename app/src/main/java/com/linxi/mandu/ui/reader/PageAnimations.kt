package com.linxi.mandu.ui.reader

import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs

/** 页模式翻页动画：左右滑入 / 上下滑入 / 淡入淡出 / 左右翻转 / 书本近似。 */
object PageAnimations {
    const val NONE = "NONE"
    const val SLIDE_H = "SLIDE_H"
    const val SLIDE_V = "SLIDE_V"
    const val FADE = "FADE"
    const val FLIP_H = "FLIP_H"
    const val BOOK = "BOOK"

    fun apply(pager: ViewPager2, mode: String, rtl: Boolean = false) {
        when (mode) {
            SLIDE_V -> pager.setPageTransformer { page, position ->
                page.translationY = position * page.height
                page.alpha = 1f - abs(position).coerceAtMost(1f) * 0.25f
            }
            FADE -> pager.setPageTransformer { page, position ->
                page.alpha = (1f - abs(position)).coerceIn(0f, 1f)
                page.translationX = 0f
            }
            FLIP_H -> pager.setPageTransformer { page, position ->
                page.cameraDistance = 12000f * page.resources.displayMetrics.density
                page.pivotX = page.width / 2f
                page.pivotY = page.height / 2f
                page.rotationY = position * -180f
                page.alpha = if (abs(position) > 0.5f) 0f else 1f
            }
            BOOK -> pager.setPageTransformer { page, position ->
                page.cameraDistance = 16000f * page.resources.displayMetrics.density
                page.pivotX = if (rtl) page.width.toFloat() else 0f
                page.pivotY = page.height / 2f
                page.rotationY = position * 90f * (if (rtl) -1f else 1f)
                page.translationX = -position * page.width * 0.12f
                page.alpha = 1f - abs(position).coerceAtMost(1f) * 0.15f
            }
            NONE -> pager.setPageTransformer(null)
            else -> pager.setPageTransformer(null)
        }
    }

    fun label(mode: String): String = when (mode) {
        SLIDE_V -> "上下滑入"
        FADE -> "淡入淡出"
        FLIP_H -> "左右翻转"
        BOOK -> "书本翻页（近似）"
        else -> "左右滑入"
    }

    val options: List<Pair<String, String>> = listOf(
        NONE to "无翻页动画",
        SLIDE_H to "左右滑入（默认）",
        SLIDE_V to "上下滑入",
        FADE to "淡入淡出",
        FLIP_H to "左右翻转",
        BOOK to "书本翻页（近似）",
    )
}
