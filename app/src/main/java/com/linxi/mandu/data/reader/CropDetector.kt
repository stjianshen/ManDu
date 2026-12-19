package com.linxi.mandu.data.reader

/**
 * 裁剪区域（相对整图的 0..1 比例），纯 Kotlin 以方便单测。
 */
data class CropBox(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * 逐页白边检测（纯逻辑，输入为缩小后的 ARGB 像素，便于单测）：
 * - 以四角颜色的均值作为背景色；四角差异过大则放弃（可能是整页画面）；
 * - 从四边向内扫描“接近背景色”的行/列；
 * - 只有裁切收益 ≥ minGain 才返回，防止误裁。
 */
object CropDetector {

    fun detect(
        pixels: IntArray,
        width: Int,
        height: Int,
        tolerance: Int = 30,
        minGain: Float = 0.02f,
        maxMargin: Float = 0.35f,
    ): CropBox? {
        if (width < 8 || height < 8 || pixels.size < width * height) return null
        val corners = intArrayOf(
            pixels[0],
            pixels[width - 1],
            pixels[(height - 1) * width],
            pixels[height * width - 1],
        )
        val r0 = corners.sumOf { (it shr 16) and 0xFF } / 4
        val g0 = corners.sumOf { (it shr 8) and 0xFF } / 4
        val b0 = corners.sumOf { it and 0xFF } / 4
        // 四角差异太大，说明不是纯色边，直接不裁
        if (corners.any { c ->
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                kotlin.math.abs(r - r0) + kotlin.math.abs(g - g0) + kotlin.math.abs(b - b0) > tolerance * 2
            }
        ) {
            return null
        }

        fun isBg(x: Int, y: Int): Boolean {
            val c = pixels[y * width + x]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            return kotlin.math.abs(r - r0) <= tolerance &&
                kotlin.math.abs(g - g0) <= tolerance &&
                kotlin.math.abs(b - b0) <= tolerance
        }

        fun rowBg(y: Int): Boolean {
            val step = (width / 48).coerceAtLeast(1)
            var x = 0
            while (x < width) {
                if (!isBg(x, y)) return false
                x += step
            }
            return true
        }

        fun colBg(x: Int): Boolean {
            val step = (height / 48).coerceAtLeast(1)
            var y = 0
            while (y < height) {
                if (!isBg(x, y)) return false
                y += step
            }
            return true
        }

        var top = 0
        while (top < height / 2 && rowBg(top)) top++
        var bottom = height - 1
        while (bottom > height / 2 && rowBg(bottom)) bottom--
        var left = 0
        while (left < width / 2 && colBg(left)) left++
        var right = width - 1
        while (right > width / 2 && colBg(right)) right--

        if (right <= left || bottom <= top) return null
        val margins = floatArrayOf(
            left.toFloat() / width,
            top.toFloat() / height,
            (width - 1 - right).toFloat() / width,
            (height - 1 - bottom).toFloat() / height,
        )
        if (margins.any { it > maxMargin }) return null
        val kept = (right - left + 1).toFloat() * (bottom - top + 1) / (width.toFloat() * height)
        if (1f - kept < minGain) return null
        return CropBox(
            left.toFloat() / width,
            top.toFloat() / height,
            (right + 1).toFloat() / width,
            (bottom + 1).toFloat() / height,
        )
    }
}
