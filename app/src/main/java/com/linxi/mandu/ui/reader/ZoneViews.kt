package com.linxi.mandu.ui.reader

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.linxi.mandu.data.settings.FitMode
import kotlin.math.abs

/**
 * 支持「分区点击 / 长按」的 SSIV。
 *
 * SSIV 内部用 GestureDetector 判定单击（onSingleTapConfirmed → performClick），
 * 双击缩放不会触发单击，因此这里重写 performClick 来分发触摸分区，避免双击误翻页。
 */
class ZoneTouchImageView(context: Context) : SubsamplingScaleImageView(context) {

    var onZoneTap: ((Float, Float, Int, Int) -> Unit)? = null
    var onZoneLongPress: ((Float, Float) -> Unit)? = null
    var onZoneTapHint: ((Float, Float) -> Unit)? = null

    var fitMode: String = FitMode.FIT_WIDTH
    /** 缩放后图片在视口内的对齐：CENTER/LEFT/RIGHT/TOP/BOTTOM/FLOW（按阅读方向）。 */
    var anchor: String = "CENTER"
    var rtlFlow: Boolean = true
    /** 符合高度等导致横向溢出：此页先用 SSIV 平移，到边缘再翻页。 */
    var fitOverflowX: Boolean = false
    /** 当前对齐模式下的基准比例（用于判断是否被用户放大）。 */
    private var baseScale: Float = 0f
    /** 卷动模式：不消费触摸，交给外层 RecyclerView 滚动。 */
    var ignoreTouches: Boolean = false
    /** 1 = 该页被旋转 90°（横图在竖屏里放大显示），点击坐标需要换算回屏幕空间。 */
    var rotationQuarterTurns: Int = 0

    /** 连续纵向宽图拆分：SLICE_TOP/SLICE_BOTTOM 时只显示上下半页。 */
    var verticalSlice: Int = 0

    /** 自动裁白边后的可见区域（相对整图 0..1），null = 不裁。 */
    var cropFraction: android.graphics.RectF? = null

    /** 宽图半页浏览：初始只显示一半，横向滑动在左右半页间切换，到底后再翻页。 */
    var halfPage: Boolean = false
    var halfStartSecond: Boolean = false
    private var halfSecond: Boolean = false

    fun isZoomedBeyondFit(): Boolean = baseScale > 0f && scale > baseScale * 1.05f

    fun halfPageGesture(forward: Boolean): Int {
        if (!halfPage) return HALF_NONE
        if (baseScale > 0f && scale > baseScale * 1.25f) return HALF_NONE // 用户手动放大时交给 SSIV
        return if (forward) {
            if (!halfSecond) {
                halfSecond = true
                applyFit()
                HALF_CONSUMED
            } else {
                HALF_TURN_FORWARD
            }
        } else {
            if (halfSecond) {
                halfSecond = false
                applyFit()
                HALF_CONSUMED
            } else {
                HALF_TURN_BACKWARD
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var moved = false
    private var longFired = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val longPressRunnable = Runnable {
        if (isZoomedBeyondFit()) return@Runnable
        longFired = true
        onZoneLongPress?.invoke(downX, downY)
    }

    init {
        setMinimumScaleType(SCALE_TYPE_CENTER_INSIDE)
        setPanLimit(PAN_LIMIT_INSIDE)
        setDoubleTapZoomDpi(160)
        setOnImageEventListener(object : OnImageEventListener {
            override fun onReady() {
                post { applyFit() }
            }

            override fun onImageLoaded() {}

            override fun onPreviewLoadError(e: Exception?) {}

            override fun onImageLoadError(e: Exception?) {}

            override fun onTileLoadError(e: Exception?) {}

            override fun onPreviewReleased() {}
        })
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        post { applyFit() }
    }

    /** 按对齐方式设置初始缩放（就绪后调用；不改变用户后续手势缩放）。 */
    fun applyFit() {
        if (sWidth <= 0 || sHeight <= 0 || width == 0 || height == 0) return
        if (verticalSlice == com.linxi.mandu.data.reader.SLICE_TOP ||
            verticalSlice == com.linxi.mandu.data.reader.SLICE_BOTTOM
        ) {
            val scale = width.toFloat() / sWidth
            baseScale = scale
            val cy = if (verticalSlice == com.linxi.mandu.data.reader.SLICE_TOP) sHeight * 0.25f else sHeight * 0.75f
            setScaleAndCenter(scale, android.graphics.PointF(sWidth / 2f, cy))
            return
        }
        cropFraction?.let { crop ->
            val cw = sWidth * (crop.right - crop.left)
            val ch = sHeight * (crop.bottom - crop.top)
            if (cw > 1f && ch > 1f) {
                val scale = when (fitMode) {
                    FitMode.FIT_WIDTH -> width.toFloat() / cw
                    FitMode.FIT_HEIGHT -> height.toFloat() / ch
                    else -> minOf(width.toFloat() / cw, height.toFloat() / ch)
                }
                baseScale = scale
                setScaleAndCenter(
                    scale,
                    anchoredCenter(scale, crop.left * sWidth, crop.top * sHeight, crop.right * sWidth, crop.bottom * sHeight),
                )
                return
            }
        }
        if (halfPage) {
            setPanEnabled(true)
            if (!halfSecond) halfSecond = halfStartSecond
            val halfWidth = sWidth / 2f
            val scale = maxOf(width.toFloat() / halfWidth, height.toFloat() / sHeight)
            baseScale = scale
            val cx = if (halfSecond) sWidth * 0.75f else sWidth * 0.25f
            setScaleAndCenter(scale, android.graphics.PointF(cx, sHeight / 2f))
            return
        }
        val containScale = minOf(width.toFloat() / sWidth, height.toFloat() / sHeight)
        val scale = when (fitMode) {
            FitMode.FIT_WIDTH -> width.toFloat() / sWidth
            FitMode.FIT_HEIGHT -> height.toFloat() / sHeight
            else -> containScale
        }
        baseScale = scale
        setPanEnabled(halfPage || fitOverflowX || (baseScale > 0f && scale > baseScale * 1.05f))
        val base = anchoredCenter(scale, 0f, 0f, sWidth.toFloat(), sHeight.toFloat())
        setScaleAndCenter(scale, base)
    }

    /** 双指缩放（按中心缩放，之后可单指拖动）。 */
    fun scaleBy(factor: Float) {
        if (!isReady || baseScale <= 0f || width == 0) return
        val ns = (scale * factor).coerceIn(baseScale, baseScale * 4f)
        if (kotlin.math.abs(ns - scale) < 0.001f) return
        val c = center ?: android.graphics.PointF(sWidth / 2f, sHeight / 2f)
        setScaleAndCenter(ns, c)
    }

    /** 缩放态下的二维拖动。 */
    fun panByScreen2D(dx: Float, dy: Float) {
        if (!isReady || scale <= 0f || width == 0) return
        val c = center ?: return
        val visW = width / scale
        val visH = height / scale
        val minX = if (sWidth > visW) visW / 2f else sWidth / 2f
        val maxX = if (sWidth > visW) sWidth - visW / 2f else sWidth / 2f
        val minY = if (sHeight > visH) visH / 2f else sHeight / 2f
        val maxY = if (sHeight > visH) sHeight - visH / 2f else sHeight / 2f
        val nx = (c.x - dx / scale).coerceIn(minX, maxX)
        val ny = (c.y - dy / scale).coerceIn(minY, maxY)
        if (kotlin.math.abs(nx - c.x) < 0.3f && kotlin.math.abs(ny - c.y) < 0.3f) return
        setScaleAndCenter(scale, android.graphics.PointF(nx, ny))
    }

    fun resetZoomToFit() {
        applyFit()
    }

    fun canPanHorizontally(dx: Float): Boolean {
        if (!isReady || sWidth <= 0 || width <= 0 || scale <= 0f) return false
        val visW = width / scale
        if (visW >= sWidth - 1f) return false
        val minCx = visW / 2f
        val maxCx = sWidth - visW / 2f
        val cx = center?.x ?: (sWidth / 2f)
        return if (dx < 0) cx < maxCx - 1f else cx > minCx + 1f
    }

    /** 根据锚点计算要让哪块区域显示在屏幕中心（区域为图片坐标）。 */
    private fun anchoredCenter(scale: Float, l: Float, t: Float, r: Float, b: Float): android.graphics.PointF {
        val regionW = r - l
        val regionH = b - t
        val visW = if (width > 0) width / scale else regionW
        val visH = if (height > 0) height / scale else regionH
        val cx = when (anchor.uppercase()) {
            "LEFT" -> l + minOf(visW, regionW) / 2f
            "RIGHT" -> r - minOf(visW, regionW) / 2f
            "FLOW" -> if (rtlFlow) r - minOf(visW, regionW) / 2f else l + minOf(visW, regionW) / 2f
            else -> (l + r) / 2f
        }
        val cy = when (anchor.uppercase()) {
            "TOP" -> t + minOf(visH, regionH) / 2f
            "BOTTOM" -> b - minOf(visH, regionH) / 2f
            else -> (t + b) / 2f
        }
        return android.graphics.PointF(cx, cy)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (ignoreTouches) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!halfPage && verticalSlice == 0) {
                    val wantPan = halfPage || fitOverflowX || (baseScale > 0f && scale > baseScale * 1.05f)
                    if (isPanEnabled != wantPan) setPanEnabled(wantPan)
                }
                downX = event.x
                downY = event.y
                moved = false
                longFired = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, 500)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isPanEnabled && !halfPage && verticalSlice == 0) {
                    // 未放大时把拖动让给 ViewPager2，由它做原生跟手翻页
                    parent?.requestDisallowInterceptTouchEvent(false)
                }
                if (abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop) {
                    moved = true
                    handler.removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (!moved && !longFired && !isZoomedBeyondFit()) {
                    if (rotationQuarterTurns % 4 == 1) {
                        val slotW = height
                        val slotH = width
                        onZoneTapHint?.invoke(slotW - downY, downX)
                        onZoneTap?.invoke(slotW - downY, downX, slotW, slotH)
                    } else {
                        onZoneTapHint?.invoke(downX, downY)
                        onZoneTap?.invoke(downX, downY, width, height)
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> handler.removeCallbacks(longPressRunnable)
        }
        return super.onTouchEvent(event)
    }


    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    companion object {
        const val HALF_NONE = 0
        const val HALF_CONSUMED = 1
        const val HALF_TURN_FORWARD = 2
        const val HALF_TURN_BACKWARD = 3
    }
}

/** 用于 GIF 等非 SSIV 页的触摸容器：分区点击/长按 + 滑动翻页，不支持缩放。 */
class ZoneFrameLayout(context: Context) : FrameLayout(context) {

    var onZoneTap: ((Float, Float) -> Unit)? = null
    var onZoneLongPress: ((Float, Float) -> Unit)? = null
    var onZoneTapHint: ((Float, Float) -> Unit)? = null
    var ignoreTouches: Boolean = false

    private var downX = 0f
    private var downY = 0f

    private val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            onZoneTapHint?.invoke(e.x, e.y)
            onZoneTap?.invoke(e.x, e.y)
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            onZoneLongPress?.invoke(e.x, e.y)
        }
    })

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (ignoreTouches) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
            }
            MotionEvent.ACTION_UP -> {

            }
            else -> Unit
        }
        detector.onTouchEvent(event)
        return true
    }
}
