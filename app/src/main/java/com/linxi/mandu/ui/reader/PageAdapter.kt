package com.linxi.mandu.ui.reader

import android.content.Context
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.linxi.mandu.data.archive.PasswordRequiredException
import com.linxi.mandu.data.archive.WrongPasswordException
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.db.PageEntity
import com.linxi.mandu.data.reader.PageStore
import com.linxi.mandu.data.reader.WidePagePolicy
import com.linxi.mandu.data.settings.FitMode
import com.linxi.mandu.data.settings.GifMode
import com.linxi.mandu.data.settings.ReadingDirection
import com.linxi.mandu.data.settings.RotationMode
import com.linxi.mandu.data.settings.ReaderSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.droidsonroids.gif.GifDrawable
import pl.droidsonroids.gif.GifImageView

/**
 * 页适配器：页模式与垂直/水平卷动共用。
 * 每个页/槽位按需异步解析（压缩包页解压到缓存后加载），回收时取消未完成加载。
 */
class PageAdapter(
    private val context: Context,
    private val scope: CoroutineScope,
    private val pageStore: PageStore,
    private val mode: ScrollMode,
    private val readingDirection: String,
    private val zoneTap: (Float, Float, Int, Int) -> Unit,
    private val longPress: () -> Unit,
    /** RTL：ViewPager2 保持 LTR，适配器内反转页序，手指右滑=下一页。 */
    private val reverseOrder: Boolean = false,
) : RecyclerView.Adapter<PageAdapter.Holder>() {

    enum class ScrollMode { PAGER, VERTICAL, HORIZONTAL }

    var onNeedPassword: (() -> Unit)? = null
    var onPageLoadError: ((Int, String) -> Unit)? = null
    var onZoneHint: (() -> Unit)? = null
    var onZoneTapHint: ((Float, Float, Int, Int) -> Unit)? = null

    private var book: BookEntity? = null
    private var pages: List<PageEntity> = emptyList()
    private var settings: ReaderSettings = ReaderSettings()
    private var displayPages: List<com.linxi.mandu.data.reader.DisplayPage> = emptyList()

    private val rtl: Boolean get() = readingDirection == ReadingDirection.RTL

    fun submit(
        newBook: BookEntity?,
        newPages: List<PageEntity>,
        newSettings: ReaderSettings,
        newDisplayPages: List<com.linxi.mandu.data.reader.DisplayPage> = emptyList(),
    ) {
        val oldCount = itemCount
        // 亮度只影响窗口，不影响页渲染；否则每次调亮度都会 notifyDataSetChanged 重载当前页
        val renderingSettings = newSettings.copy(
            brightnessMode = settings.brightnessMode,
            brightnessPercent = settings.brightnessPercent,
        )
        val settingsChanged = settings != renderingSettings
        book = newBook
        pages = newPages
        settings = newSettings
        displayPages = newDisplayPages
        val changed = oldCount != countFor(newPages.size) || settingsChanged
        if (changed) notifyDataSetChanged()
    }

    private fun countFor(size: Int): Int =
        if (mode == ScrollMode.VERTICAL && displayPages.isNotEmpty()) {
            displayPages.size
        } else {
            size
        }

    private fun positionOfPage(pageIndex: Int): Int =
        if (reverseOrder && pageIndex in pages.indices) pages.size - 1 - pageIndex else pageIndex

    private fun pageOfPosition(position: Int): Int =
        if (reverseOrder && position in pages.indices) pages.size - 1 - position else position

    /** 显示单元 → 逻辑页。 */
    fun pageOfItem(position: Int): Int? {
        if (mode == ScrollMode.VERTICAL && displayPages.isNotEmpty()) {
            return displayPages.getOrNull(position)?.pageIndex
        }
        if (position !in pages.indices) return null
        return pageOfPosition(position)
    }

    /** 逻辑页 → 第一个显示单元的 position。 */
    fun itemOfPage(pageIndex: Int): Int {
        if (mode == ScrollMode.VERTICAL && displayPages.isNotEmpty()) {
            val idx = displayPages.indexOfFirst { it.pageIndex == pageIndex }
            return if (idx >= 0) idx else 0
        }
        return positionOfPage(pageIndex)
    }

    override fun getItemCount(): Int = countFor(pages.size)

    inner class Holder(val frame: FrameLayout) : RecyclerView.ViewHolder(frame) {
        val jobs = mutableListOf<Job>()

        fun cancelAll() {
            jobs.forEach { it.cancel() }
            jobs.clear()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val frame = FrameLayout(context)
        frame.layoutParams = when (mode) {
            ScrollMode.PAGER -> RecyclerView.LayoutParams(MATCH, MATCH)
            ScrollMode.VERTICAL -> RecyclerView.LayoutParams(MATCH, ViewGroup.LayoutParams.WRAP_CONTENT)
            ScrollMode.HORIZONTAL -> RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, MATCH)
        }
        return Holder(frame)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.cancelAll()
        releaseViews(holder.frame)
        holder.frame.removeAllViews()
        holder.frame.setBackgroundColor(android.graphics.Color.BLACK)

        val display = if (mode == ScrollMode.VERTICAL && displayPages.isNotEmpty()) {
            displayPages.getOrNull(position) ?: return
        } else {
            com.linxi.mandu.data.reader.DisplayPage(pageOfPosition(position))
        }
        val gapPx = if (mode == ScrollMode.VERTICAL) {
            (settings.verticalPageGapDp * holder.frame.resources.displayMetrics.density).toInt()
        } else {
            0
        }
        val bottomPad = if (display.slice == com.linxi.mandu.data.reader.SLICE_TOP) 0 else gapPx
        holder.frame.setPadding(0, 0, 0, bottomPad)

        val tagKey = position
        holder.frame.tag = tagKey
        bindInto(holder.frame, display.pageIndex, tagKey, holder.jobs, display.slice, holder.frame)
    }

    /** 释放子视图中的大图资源（SSIV 分块位图 / GIF 帧 / 静态 GIF 首帧位图）。 */
    private fun releaseViews(container: ViewGroup) {
        for (i in 0 until container.childCount) {
            when (val child = container.getChildAt(i)) {
                is SubsamplingScaleImageView -> {
                    runCatching { child.recycle() }
                    (child.tag as? android.graphics.Bitmap)?.let { bmp ->
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
                is ImageView -> {
                    (child.drawable as? GifDrawable)?.stop()
                    child.setImageDrawable(null)
                }
                is ViewGroup -> releaseViews(child)
                else -> Unit
            }
        }
    }

    private fun bindInto(
        slot: FrameLayout,
        pageIndex: Int,
        tagKey: Int,
        jobs: MutableList<Job>,
        slice: Int = com.linxi.mandu.data.reader.SLICE_FULL,
        frame: FrameLayout? = null,
    ) {
        val host = frame ?: slot
        val tap: (Float, Float) -> Unit = { x, y -> dispatchZoneTap(slot, host, x, y) }
        val hint: (Float, Float) -> Unit = { x, y -> dispatchZoneHint(slot, host, x, y) }
        val book = book
        if (book == null || pageIndex !in pages.indices) {
            slot.addView(placeholder(slot.context, ""), FrameLayout.LayoutParams(MATCH, MATCH).apply { gravity = Gravity.CENTER })
            return
        }
        val page = pages[pageIndex]
        releaseViews(slot)
        slot.removeAllViews()
        slot.addView(placeholder(slot.context, "载入中…"), FrameLayout.LayoutParams(MATCH, MATCH).apply { gravity = Gravity.CENTER })

        jobs += scope.launch {
            val file = try {
                pageStore.resolvePageFile(book, page)
            } catch (e: PasswordRequiredException) {
                withContext(Dispatchers.Main) { onNeedPassword?.invoke() }
                null
            } catch (e: WrongPasswordException) {
                withContext(Dispatchers.Main) { onNeedPassword?.invoke() }
                null
            } catch (e: Exception) {
                null
            }
            if (file == null) {
                if (slot.tag == tagKey) {
                    withContext(Dispatchers.Main) {
                        slot.removeAllViews()
                        slot.addView(placeholder(slot.context, "无法载入此页"), FrameLayout.LayoutParams(MATCH, MATCH).apply { gravity = Gravity.CENTER })
                        onPageLoadError?.invoke(pageIndex, "无法载入此页")
                    }
                }
                return@launch
            }

            // 卷动模式：按图片比例设定条目尺寸（宽度铺满 / 高度铺满）
            if (mode == ScrollMode.VERTICAL || mode == ScrollMode.HORIZONTAL) {
                val dims = runCatching { pageStore.pageDimensions(book, page) }.getOrNull()
                if (dims != null && dims.x > 0 && dims.y > 0) {
                    withContext(Dispatchers.Main) {
                        val metrics = context.resources.displayMetrics
                        if (mode == ScrollMode.VERTICAL) {
                            val baseH = (metrics.widthPixels.toLong() * dims.y / dims.x).toInt().coerceAtLeast(1)
                            val h = if (slice == com.linxi.mandu.data.reader.SLICE_TOP ||
                                slice == com.linxi.mandu.data.reader.SLICE_BOTTOM
                            ) {
                                (baseH / 2f).toInt().coerceAtLeast(1)
                            } else {
                                baseH
                            }
                            resizeItem(slot, ViewGroup.LayoutParams.MATCH_PARENT, h)
                        } else {
                            val w = (metrics.heightPixels.toLong() * dims.x / dims.y).toInt().coerceAtLeast(1)
                            resizeItem(slot, w, ViewGroup.LayoutParams.MATCH_PARENT)
                        }
                    }
                }
            }

            val ratio = if (mode == ScrollMode.PAGER) imageRatio(file) else null
            val gifAnimated = page.mime == "image/gif" && settings.gifMode == GifMode.ANIMATED
            val halfPage = WidePagePolicy.shouldHalfPage(
                enabled = settings.splitWideHalfPage,
                readingMode = com.linxi.mandu.data.settings.ReadingMode.PAGE,
                mime = page.mime,
                ratio = ratio,
                thresholdPercent = settings.splitWideThresholdPercent,
            )
            val rotatePage = !gifAnimated && !halfPage && shouldRotatePage(ratio)
            val crop = if (!gifAnimated && settings.autoCropMargins) {
                runCatching { pageStore.cropFraction(book, page) }.getOrNull()
            } else {
                null
            }
            withContext(Dispatchers.Main) {
                if (slot.tag != tagKey) return@withContext
                slot.removeAllViews()
                if (gifAnimated) {
                    addGif(slot, file, tap, hint)
                } else {
                    addStaticImage(slot, file, page.mime, rotatePage, halfPage, rtl, slice, tap, crop, hint)
                }
            }
        }
    }

    /** 只读文件头取宽高比。 */
    private fun imageRatio(file: java.io.File): Float? {
        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        return opts.outWidth.toFloat() / opts.outHeight
    }

    /** 自动横竖屏模式：横图在竖屏里旋转 90° 显示（不改变界面方向）。 */
    private fun shouldRotatePage(ratio: Float?): Boolean {
        if (settings.rotationMode != RotationMode.AUTO_BY_RATIO) return false
        if (mode != ScrollMode.PAGER) return false
        if (ratio == null || ratio <= 1f) return false
        return (ratio - 1f) * 100f >= settings.autoRotateThresholdPercent
    }

    private fun placeholder(context: Context, text: String): TextView = TextView(context).apply {
        setText(text)
        setTextColor(0xFFAAAAAA.toInt())
        textSize = 14f
    }

    /**
     * 修改 RecyclerView 条目尺寸时必须复用原有 LayoutParams：
     * 新造 RecyclerView.LayoutParams 会丢掉其中记录的 ViewHolder 引用，导致布局 NPE。
     */
    private fun resizeItem(view: android.view.View, width: Int, height: Int) {
        val lp = view.layoutParams
        if (lp is RecyclerView.LayoutParams) {
            lp.width = width
            lp.height = height
        } else if (lp is ViewGroup.LayoutParams) {
            lp.width = width
            lp.height = height
        }
        view.layoutParams = lp
    }

    override fun onViewRecycled(holder: Holder) {
        holder.cancelAll()
        releaseViews(holder.frame)
        holder.frame.removeAllViews()
        super.onViewRecycled(holder)
    }

    private fun addStaticImage(
        container: FrameLayout,
        file: java.io.File,
        mime: String,
        rotate: Boolean = false,
        halfPage: Boolean = false,
        halfStartSecond: Boolean = false,
        slice: Int = com.linxi.mandu.data.reader.SLICE_FULL,
        zoneTapAt: (Float, Float) -> Unit,
        cropFraction: android.graphics.RectF? = null,
        tapHint: ((Float, Float) -> Unit)? = null,
    ) {
        val screenLandscape = container.resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val visualLandscape = if (rotate) !screenLandscape else screenLandscape
        val effectiveFit = settings.fitModeFor(visualLandscape)
        val image = ZoneTouchImageView(container.context).apply {
            this.halfPage = halfPage
            this.halfStartSecond = halfStartSecond
            this.verticalSlice = slice
            this.cropFraction = cropFraction
            this.anchor = settings.imageAnchor
            this.rtlFlow = rtl
            fitMode = when {
                mode == ScrollMode.VERTICAL -> FitMode.FIT_WIDTH
                mode == ScrollMode.HORIZONTAL -> FitMode.FIT_HEIGHT
                // 页模式按当前方向的对齐配置显示
                else -> effectiveFit
            }
            if (mode == ScrollMode.VERTICAL || mode == ScrollMode.HORIZONTAL) {
                isZoomEnabled = false
                isPanEnabled = false
                // 卷动模式：让外层 RecyclerView 接收滑动
                ignoreTouches = true
            } else if (mode == ScrollMode.PAGER && !halfPage && cropFraction == null && !rotate && mime != "image/gif") {
                val dm = resources.displayMetrics
                val fitRatio = imageRatio(file)
                val overflowX = effectiveFit == FitMode.FIT_HEIGHT && fitRatio != null &&
                    fitRatio * dm.heightPixels > dm.widthPixels * 1.01f
                if (overflowX) {
                    // 符合高度且横向溢出：先让 SSIV 平移，pager 暂停接收手势
                    fitOverflowX = true
                    isZoomEnabled = false
                    isPanEnabled = true
                    ignoreTouches = false
                } else {
                    isZoomEnabled = false
                    isPanEnabled = false
                    ignoreTouches = true
                }
            }
            onZoneTap = { x, y, _, _ -> zoneTapAt(x, y) }
            onZoneLongPress = { _, _ -> longPress() }
            onZoneTapHint = tapHint
            // 滑动翻页统一由 ReaderActivity.dispatchTouchEvent 处理，避免双重翻页
            if (mime == "image/gif") {
                // SSIV 不能直接解码 GIF；静态模式先解出首帧
                val bitmap = decodeGifFirstFrame(file)
                if (bitmap != null) {
                    tag = bitmap
                    setImage(ImageSource.bitmap(bitmap))
                } else {
                    setImage(ImageSource.uri(Uri.fromFile(file)))
                }
            } else {
                setImage(ImageSource.uri(Uri.fromFile(file)))
            }
            applyFit()
        }
        if (rotate) {
            image.rotationQuarterTurns = 1
            val dm = container.resources.displayMetrics
            // 自动模式锁定竖屏：长边为屏幕高、短边为屏幕宽
            val longSide = maxOf(dm.widthPixels, dm.heightPixels)
            val shortSide = minOf(dm.widthPixels, dm.heightPixels)
            val rotator = FrameLayout(container.context)
            rotator.rotation = 90f
            rotator.addView(image, FrameLayout.LayoutParams(MATCH, MATCH))
            // 尺寸必须在 addView 的 LayoutParams 里指定（否则会被 MATCH 覆盖）
            container.addView(rotator, FrameLayout.LayoutParams(longSide, shortSide, Gravity.CENTER))
        } else {
            container.addView(image, FrameLayout.LayoutParams(MATCH, MATCH))
        }
    }

    private fun decodeGifFirstFrame(file: java.io.File): android.graphics.Bitmap? {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 2048) sample *= 2
        val options = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        return android.graphics.BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun addGif(
        container: FrameLayout,
        file: java.io.File,
        zoneTapAt: (Float, Float) -> Unit,
        tapHint: ((Float, Float) -> Unit)? = null,
    ) {
        val zone = ZoneFrameLayout(container.context).apply {
            onZoneTap = { x, y -> zoneTapAt(x, y) }
            onZoneLongPress = { _, _ -> longPress() }
            onZoneTapHint = tapHint
        }
        val gif = GifImageView(container.context)
        val drawable = runCatching { GifDrawable(file) }.getOrNull()
        if (drawable != null) {
            gif.setImageDrawable(drawable)
            zone.addView(gif, FrameLayout.LayoutParams(MATCH, MATCH))
            container.addView(zone, FrameLayout.LayoutParams(MATCH, MATCH))
        } else {
            addStaticImage(container, file, "image/gif", false, false, false, com.linxi.mandu.data.reader.SLICE_FULL, zoneTapAt, null, tapHint)
        }
    }


    private fun dispatchZoneHint(slot: android.view.View, frame: FrameLayout, x: Float, y: Float) {
        if (frame.width <= 0 || frame.height <= 0) return
        val slotLoc = IntArray(2)
        val frameLoc = IntArray(2)
        slot.getLocationInWindow(slotLoc)
        frame.getLocationInWindow(frameLoc)
        onZoneTapHint?.invoke(
            x + slotLoc[0] - frameLoc[0],
            y + slotLoc[1] - frameLoc[1],
            frame.width,
            frame.height,
        )
    }

    private fun dispatchZoneTap(slot: android.view.View, frame: FrameLayout, x: Float, y: Float) {
        if (frame.width <= 0 || frame.height <= 0) return
        val slotLoc = IntArray(2)
        val frameLoc = IntArray(2)
        slot.getLocationInWindow(slotLoc)
        frame.getLocationInWindow(frameLoc)
        zoneTap(x + slotLoc[0] - frameLoc[0], y + slotLoc[1] - frameLoc[1], frame.width, frame.height)
    }

    companion object {
        private const val MATCH = FrameLayout.LayoutParams.MATCH_PARENT
    }
}
