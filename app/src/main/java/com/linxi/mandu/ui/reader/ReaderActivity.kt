package com.linxi.mandu.ui.reader

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.asPaddingValues
import com.linxi.mandu.data.settings.NotchMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import coil.compose.AsyncImage
import com.linxi.mandu.App
import com.linxi.mandu.AppContainer
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.db.BookmarkEntity
import com.linxi.mandu.data.db.PageEntity
import com.linxi.mandu.data.settings.BrightnessMode
import com.linxi.mandu.data.settings.ReadingDirection
import com.linxi.mandu.data.settings.ReadingMode
import com.linxi.mandu.data.settings.RotationMode
import com.linxi.mandu.data.settings.TouchZones
import com.linxi.mandu.data.settings.ZoneAction
import com.linxi.mandu.ui.reader.PageAdapter.ScrollMode
import com.linxi.mandu.ui.common.ConfirmDeleteDialog
import com.linxi.mandu.ui.theme.ManDuTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

class ReaderActivity : ComponentActivity() {

    lateinit var vm: ReaderViewModel
    lateinit var container: AppContainer
    internal var readerHolder: ReaderSurfaceHolder? = null
    internal var zoneHintTick by androidx.compose.runtime.mutableIntStateOf(0)
    internal var zoneHintRegion by androidx.compose.runtime.mutableStateOf<Int?>(null)
    /** 进度面板实测高度（像素）；-1 表示尚未测量。 */
    internal var panelHeightPx: Int = -1
    private val uiHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var longPressRunnable: Runnable? = null
    private var longFired = false
    private var scaling = false
    private var panLastX = 0f
    private var panLastY = 0f
    private var touchInPanel = false
    private var touchInTopBar = false
    /** 进度面板打开时，面板以外的这次触摸只用于关面板（不交给页面）。 */
    private var panelBlockTracking = false

    private val scaleDetector by lazy {
        android.view.ScaleGestureDetector(
            this,
            object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScaleBegin(detector: android.view.ScaleGestureDetector): Boolean {
                    if (!::vm.isInitialized) return false
                    val s = vm.state.value
                    if (s.settings.readingMode != ReadingMode.PAGE || readerOverlayOpen) return false
                    // 进度面板打开时页面是“被盖住”的，双指不应缩放背后的页面
                    if (s.showingPanel) return false
                    if (readerHolder?.currentImageForZoom() == null) return false
                    scaling = true
                    readerHolder?.beginZoom()
                    return true
                }

                override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                    readerHolder?.zoomBy(detector.scaleFactor)
                    return true
                }

                override fun onScaleEnd(detector: android.view.ScaleGestureDetector) {
                    scaling = false
                    readerHolder?.syncPagerInput()
                }
            },
        )
    }

    fun showZoneHint(region: Int? = null) {
        if (::vm.isInitialized) {
            val s = vm.state.value
            // 面板/菜单/弹窗打开时不弹分区提示：提示层画在面板之上，会盖住面板内容
            if (s.showingPanel || readerOverlayOpen) return
            // region == null 表示长按提示；可在设置里关闭，避免遮挡页面
            if (region == null && !s.settings.zoneLongPressHintEnabled) return
        }
        zoneHintRegion = region
        zoneHintTick++
    }
    internal var readerOverlayOpen: Boolean = false

    private var touchDownX = 0f
    private var touchDownY = 0f
    private var touchDownAt = 0L
    private var touchCanceled = false
    /** 本次按下起点在屏幕最外侧，抬起时再判断是否是「边缘向内滑退出」。 */
    private var edgeBackTracking = false

    // ---- 下拉书签：手势状态 + 提示层读取的状态 ----
    /** 阅读面当前下移量（px），Compose 提示层直接读它做淡入/缩放。 */
    internal var bookmarkPullOffset by mutableFloatStateOf(0f)
    /** 是否已拉过阈值（松手会生效）。 */
    internal var bookmarkPullArmed by mutableStateOf(false)
    /** 提示层是否显示（手势开始到回弹结束）。 */
    internal var bookmarkPullVisible by mutableStateOf(false)
    /** 当前页已有书签 → 下拉是「取消」而不是「添加」。 */
    internal var bookmarkPullRemoving by mutableStateOf(false)

    // 每次手势都按当前屏幕重新计算，横竖屏切换后阈值/最大位移也跟着变
    private val bookmarkPullSpec: BookmarkPull
        get() {
            val dm = resources.displayMetrics
            return BookmarkPull(
                thresholdPx = BookmarkPull.THRESHOLD_DP * dm.density,
                maxOffsetPx = dm.heightPixels * BookmarkPull.MAX_FRACTION,
            )
        }
    private val gestureSlopPx by lazy { ViewConfiguration.get(this).scaledTouchSlop.toFloat() }
    private var bookmarkPullTracking = false
    private var bookmarkPullActive = false
    private var bookmarkPullStartY = 0f
    private var bookmarkPullArmedBefore = false
    private var bookmarkPullAnimator: ValueAnimator? = null

    // ---- 左边缘亮度手势 ----
    /** 中央亮度提示是否显示、当前百分比。 */
    internal var brightnessOverlayVisible by mutableStateOf(false)
    internal var brightnessOverlayPercent by mutableIntStateOf(50)
    private var brightnessHideRunnable: Runnable? = null
    private var brightnessTracking = false
    private var brightnessActive = false
    private var brightnessStartY = 0f
    private var brightnessStartPercent = 50
    private var brightnessLastPercent = 50

    /** 当前页是否已有书签（决定下拉提示文案）。 */
    private fun currentPageBookmarked(): Boolean {
        if (!::vm.isInitialized) return false
        val state = vm.state.value
        val entry = state.pages.getOrNull(state.current)?.entryPath ?: return false
        return vm.bookmarks.value.any { it.entryPath == entry }
    }

    /**
     * 页模式、非缩放、非溢出/旋转/半页且没有面板覆盖时，下拉才接管。
     * 卷动模式的纵向拖动属于滚动，不参与书签手势。
     */
    private fun canStartBookmarkPull(state: ReaderViewModel.UiState?): Boolean {
        if (state == null) return false
        if (state.settings.readingMode != ReadingMode.PAGE) return false
        if (readerOverlayOpen || state.showingPanel) return false
        if (scaling) return false
        val holder = readerHolder ?: return false
        if (holder.isZoomed() || holder.isCurrentHalfPage()) return false
        if (holder.currentPageRotated() || holder.currentPageOverflows()) return false
        return true
    }

    private fun startBookmarkPull(fingerY: Float) {
        longPressRunnable?.let { uiHandler.removeCallbacks(it) }
        longPressRunnable = null
        bookmarkPullTracking = false
        bookmarkPullActive = true
        bookmarkPullStartY = fingerY
        bookmarkPullRemoving = currentPageBookmarked()
        bookmarkPullArmed = false
        bookmarkPullArmedBefore = false
        bookmarkPullOffset = 0f
        bookmarkPullVisible = true
        readerHolder?.beginBookmarkPull()
        // 一拉就开始阅读：顶栏还开着时顺带收起来，避免提示被顶栏压住
        if (::vm.isInitialized && vm.state.value.showingBars) vm.hideBars()
    }

    private fun updateBookmarkPull(rawDy: Float) {
        val offset = bookmarkPullSpec.offsetFor(rawDy)
        val armed = bookmarkPullSpec.shouldTrigger(offset)
        bookmarkPullOffset = offset
        bookmarkPullArmed = armed
        readerHolder?.applyBookmarkPullOffset(offset)
        if (armed != bookmarkPullArmedBefore) {
            bookmarkPullArmedBefore = armed
            if (armed) hapticTick()
        }
    }

    /** 松手：按当前下移量决定是否切换书签，然后让阅读面回弹。 */
    private fun finishBookmarkPull(trigger: Boolean) {
        bookmarkPullActive = false
        bookmarkPullTracking = false
        bookmarkPullArmed = false
        bookmarkPullArmedBefore = false
        animateBookmarkPullBack()
        if (trigger) {
            hapticTick()
            vm.toggleBookmark()
        }
    }

    private fun animateBookmarkPullBack() {
        val from = bookmarkPullOffset
        if (from <= 0f) {
            bookmarkPullVisible = false
            readerHolder?.applyBookmarkPullOffset(0f)
            readerHolder?.endBookmarkPull()
            return
        }
        val animator = ValueAnimator.ofFloat(from, 0f).apply {
            duration = 220L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { animation ->
                val value = animation.animatedValue as Float
                bookmarkPullOffset = value
                readerHolder?.applyBookmarkPullOffset(value)
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    // 被新的手势取消时，bookmarkPullAnimator 已经换掉/清空，别再收尾
                    if (bookmarkPullAnimator !== animation) return
                    bookmarkPullAnimator = null
                    bookmarkPullOffset = 0f
                    bookmarkPullArmed = false
                    bookmarkPullVisible = false
                    readerHolder?.applyBookmarkPullOffset(0f)
                    readerHolder?.endBookmarkPull()
                }
            })
        }
        bookmarkPullAnimator = animator
        animator.start()
    }

    /** 立即取消（新手指按下 / 双指 / 系统取消）：回到原位，不触发书签。 */
    private fun cancelBookmarkPull() {
        // 没有下拉状态时别去碰 pager：否则双指缩放刚把 pager 关掉，这里又会 sync 回来
        if (bookmarkPullAnimator == null && !bookmarkPullActive &&
            bookmarkPullOffset == 0f && !bookmarkPullVisible
        ) {
            return
        }
        val animator = bookmarkPullAnimator
        bookmarkPullAnimator = null
        animator?.cancel()
        bookmarkPullActive = false
        bookmarkPullTracking = false
        bookmarkPullArmed = false
        bookmarkPullArmedBefore = false
        bookmarkPullOffset = 0f
        bookmarkPullVisible = false
        readerHolder?.applyBookmarkPullOffset(0f)
        readerHolder?.endBookmarkPull()
    }

    private fun hapticTick() {
        window.decorView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** 分区动作「亮度 +/-」：以当前亮度为基准增减，切到独立调节并显示中央百分比。 */
    internal fun adjustBrightnessBy(deltaPercent: Int) {
        val next = (currentBrightnessPercent() + deltaPercent)
            .coerceIn(BrightnessGesture.MIN_PERCENT, BrightnessGesture.MAX_PERCENT)
        applyWindowBrightness(next)
        showBrightnessOverlay(next, autoHide = true)
        lifecycleScope.launch {
            container.settings.setBrightnessMode(BrightnessMode.CUSTOM)
            container.settings.setBrightnessPercent(next)
        }
    }

    /** 按设置应用阅读亮度：跟随系统时把窗口覆盖交还给系统（-1）。 */
    fun applyBrightnessSetting(mode: String, percent: Int) {
        val target = if (mode == BrightnessMode.CUSTOM) {
            percent.coerceIn(BrightnessGesture.MIN_PERCENT, BrightnessGesture.MAX_PERCENT) / 100f
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        setWindowBrightness(target)
    }

    private fun applyWindowBrightness(percent: Int) {
        setWindowBrightness(
            percent.coerceIn(BrightnessGesture.MIN_PERCENT, BrightnessGesture.MAX_PERCENT) / 100f,
        )
    }

    private fun setWindowBrightness(value: Float) {
        val attrs = window.attributes
        if (attrs.screenBrightness == value) return
        attrs.screenBrightness = value
        window.attributes = attrs
    }

    /** 手势起点亮度：优先当前窗口覆盖，其次自定义值，最后读系统。 */
    private fun currentBrightnessPercent(): Int {
        val override = window.attributes.screenBrightness
        if (override >= 0f) {
            return (override * 100f).roundToInt().coerceIn(BrightnessGesture.MIN_PERCENT, BrightnessGesture.MAX_PERCENT)
        }
        val settings = if (::vm.isInitialized) vm.state.value.settings else null
        if (settings?.brightnessMode == BrightnessMode.CUSTOM) {
            return settings.brightnessPercent.coerceIn(BrightnessGesture.MIN_PERCENT, BrightnessGesture.MAX_PERCENT)
        }
        return systemBrightnessPercent()
    }

    private fun systemBrightnessPercent(): Int {
        // Display.getBrightnessInfo() 不在公开 SDK；用系统设置里的当前亮度（0~255）
        val raw = runCatching {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        return (raw * 100f / 255f).roundToInt()
            .coerceIn(BrightnessGesture.MIN_PERCENT, BrightnessGesture.MAX_PERCENT)
    }

    private fun startBrightnessGesture(fingerY: Float) {
        brightnessActive = true
        brightnessTracking = false
        longPressRunnable?.let { uiHandler.removeCallbacks(it) }
        longPressRunnable = null
        brightnessStartY = fingerY
        brightnessLastPercent = brightnessStartPercent
        applyWindowBrightness(brightnessLastPercent)
        showBrightnessOverlay(brightnessLastPercent, autoHide = false)
    }

    private fun updateBrightnessGesture(deltaY: Float) {
        val fullRange = resources.displayMetrics.heightPixels * BrightnessGesture.FULL_SWIPE_FRACTION
        val percent = BrightnessGesture.percentAfterDrag(
            startPercent = brightnessStartPercent,
            deltaY = deltaY,
            fullRangePx = fullRange,
        )
        if (percent == brightnessLastPercent) return
        brightnessLastPercent = percent
        applyWindowBrightness(percent)
        brightnessOverlayPercent = percent
        brightnessOverlayVisible = true
    }

    /** 松手：保留当前亮度，切到独立调节并持久化，提示延迟收起。 */
    private fun finishBrightnessGesture() {
        if (!brightnessActive) {
            brightnessTracking = false
            return
        }
        brightnessActive = false
        brightnessTracking = false
        val percent = brightnessLastPercent.coerceIn(
            BrightnessGesture.MIN_PERCENT,
            BrightnessGesture.MAX_PERCENT,
        )
        scheduleBrightnessOverlayHide()
        lifecycleScope.launch {
            container.settings.setBrightnessMode(BrightnessMode.CUSTOM)
            container.settings.setBrightnessPercent(percent)
        }
    }

    private fun showBrightnessOverlay(percent: Int, autoHide: Boolean) {
        brightnessHideRunnable?.let { uiHandler.removeCallbacks(it) }
        brightnessHideRunnable = null
        brightnessOverlayPercent = percent
        brightnessOverlayVisible = true
        if (autoHide) scheduleBrightnessOverlayHide()
    }

    private fun scheduleBrightnessOverlayHide() {
        brightnessHideRunnable?.let { uiHandler.removeCallbacks(it) }
        val runnable = Runnable {
            brightnessOverlayVisible = false
            brightnessHideRunnable = null
        }
        brightnessHideRunnable = runnable
        uiHandler.postDelayed(runnable, 900L)
    }

    private fun hideBrightnessOverlay() {
        brightnessHideRunnable?.let { uiHandler.removeCallbacks(it) }
        brightnessHideRunnable = null
        brightnessOverlayVisible = false
    }


    /**
     * 在 Activity 层统一识别横向滑动翻页。
     * 子视图（SSIV/GIF）可能会消费掉 ACTION_UP，导致页内自定义滑动收不到事件；
     * 由 dispatchTouchEvent 先拿事件最可靠。
     */
    /** 刘海安全区模式下，阅读画面整体下移，触摸坐标也要扣掉这段高度。 */
    private fun notchInsetPx(): Int {
        val mode = if (::vm.isInitialized) vm.state.value.settings.notchMode else NotchMode.FULL
        if (mode != NotchMode.SAFE) return 0
        return window.decorView.rootWindowInsets?.displayCutout?.safeInsetTop ?: 0
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // 双指下落：先收掉下拉/亮度，再让 ScaleGestureDetector 决定是否关闭 pager；
        // 反过来做会把 onScaleBegin 刚关掉的 pager 又 sync 回来。
        if (ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            cancelBookmarkPull()
            finishBrightnessGesture()
        }
        if (::vm.isInitialized) runCatching { scaleDetector.onTouchEvent(ev) }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchDownX = ev.x
                touchDownY = ev.y
                touchDownAt = android.os.SystemClock.uptimeMillis()
                panLastX = ev.x
                panLastY = ev.y
                touchCanceled = false
                longFired = false
                edgeBackTracking = false
                panelBlockTracking = false
                cancelBookmarkPull()
                if (brightnessActive) finishBrightnessGesture()
                hideBrightnessOverlay()
                brightnessTracking = false
                bookmarkPullTracking = false
                val st = if (::vm.isInitialized) vm.state.value else null
                val density = resources.displayMetrics.density
                val panelPx = 340f * density
                val topBarPx = 72f * density
                // 面板高度以实测为准（不同机型/字号差别很大），没测到才退回估算值
                val panelTop = if (panelHeightPx > 0) {
                    (resources.displayMetrics.heightPixels - panelHeightPx).toFloat()
                } else {
                    resources.displayMetrics.heightPixels - panelPx
                }
                touchInPanel = st != null && st.showingPanel && ev.y >= panelTop
                touchInTopBar = st != null && st.showingBars && st.settings.showReaderTopBar && ev.y < topBarPx
                if (touchInPanel || touchInTopBar) {
                    longPressRunnable?.let { uiHandler.removeCallbacks(it) }
                    longPressRunnable = null
                    return super.dispatchTouchEvent(ev)
                }
                // 进度面板打开时，面板以外的触摸只用来关闭面板：
                // 既不触发分区动作，也不把翻页/滚动漏给下层页面。
                // SSIV/GIF 自己判定的单击不经过这里（它们会直接调 handleZone），
                // 那边还有 handleZone 里的面板/弹层兜底。
                if (st != null && st.showingPanel) {
                    panelBlockTracking = true
                    return true
                }
                // 左边缘垂直拖动优先调亮度；这条边不再参与下拉书签
                brightnessTracking = st != null && !readerOverlayOpen && !st.showingPanel &&
                    ev.x <= BrightnessGesture.edgeWidthPx(resources.displayMetrics.widthPixels, density)
                // 屏幕最外侧向内滑 = 退出阅读器（左右边缘都支持），与翻页/亮度手势区分
                edgeBackTracking = st != null && !readerOverlayOpen && !st.showingPanel &&
                    readerHolder?.isZoomed() != true &&
                    EdgeBackGesture.startsAtEdge(
                        ev.x,
                        resources.displayMetrics.widthPixels,
                        density,
                    )
                brightnessStartPercent = currentBrightnessPercent()
                bookmarkPullTracking = !brightnessTracking && canStartBookmarkPull(st)
                // 卷动模式下图片不消费触摸，长按由 Activity 识别：显示触摸分区 3 秒
                val s0 = if (::vm.isInitialized) vm.state.value else null
                val pageModeTap = s0 != null && s0.settings.readingMode == ReadingMode.PAGE &&
                    readerHolder?.currentIgnoresTouches() == true
                val scrollMode = s0 != null && s0.settings.readingMode != ReadingMode.PAGE
                if ((scrollMode || pageModeTap) && !readerOverlayOpen && s0?.showingPanel != true &&
                    s0.settings.zoneLongPressHintEnabled &&
                    readerHolder?.isZoomed() != true
                ) {
                    longPressRunnable?.let { uiHandler.removeCallbacks(it) }
                    val runnable = Runnable {
                        if (readerHolder?.isZoomed() == true) return@Runnable
                        longFired = true
                        showZoneHint()
                    }
                    longPressRunnable = runnable
                    uiHandler.postDelayed(runnable, 500)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (touchInPanel || touchInTopBar) return super.dispatchTouchEvent(ev)
                if (panelBlockTracking) return true
                if (brightnessTracking && !brightnessActive && ev.pointerCount == 1) {
                    val dx = ev.x - touchDownX
                    val dy = ev.y - touchDownY
                    if (kotlin.math.abs(dy) > gestureSlopPx &&
                        kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.2f
                    ) {
                        startBrightnessGesture(ev.y)
                    }
                }
                if (brightnessActive) {
                    updateBrightnessGesture(ev.y - brightnessStartY)
                    return true
                }
                if (!scaling && readerHolder?.isZoomed() == true && !readerOverlayOpen && ev.pointerCount == 1) {
                    readerHolder?.panZoom(ev.x - panLastX, ev.y - panLastY)
                    panLastX = ev.x
                    panLastY = ev.y
                    return true
                }
                if (longPressRunnable != null &&
                    (kotlin.math.abs(ev.x - touchDownX) > 30 || kotlin.math.abs(ev.y - touchDownY) > 30)
                ) {
                    longPressRunnable?.let { uiHandler.removeCallbacks(it) }
                    longPressRunnable = null
                }
                if (bookmarkPullTracking && !bookmarkPullActive && ev.pointerCount == 1) {
                    val dx = ev.x - touchDownX
                    val dy = ev.y - touchDownY
                    if (dy > gestureSlopPx && dy > kotlin.math.abs(dx) * 1.25f) {
                        startBookmarkPull(ev.y)
                    }
                }
                if (bookmarkPullActive) {
                    updateBookmarkPull(ev.y - bookmarkPullStartY)
                    return true
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                touchCanceled = true
                // 多指手势开始后，即使抬起一根手指也不再接管为下拉/亮度
                bookmarkPullTracking = false
                brightnessTracking = false
                edgeBackTracking = false
                longPressRunnable?.let { uiHandler.removeCallbacks(it) }
                longPressRunnable = null
                // 面板打开时仍由 Activity 吃掉，别让第二根手指把事件漏给页面
                if (panelBlockTracking) return true
            }
            MotionEvent.ACTION_UP -> {
                if (touchInPanel || touchInTopBar) {
                    touchInPanel = false
                    touchInTopBar = false
                    return super.dispatchTouchEvent(ev)
                }
                if (panelBlockTracking) {
                    panelBlockTracking = false
                    val dm = resources.displayMetrics
                    val dx = ev.x - touchDownX
                    val dy = ev.y - touchDownY
                    // 面板外的点击只负责关闭面板；拖动/多指不改面板状态，也不漏给页面
                    if (!touchCanceled && !longFired &&
                        kotlin.math.abs(dx) < dm.widthPixels * 0.08f &&
                        kotlin.math.abs(dy) < dm.heightPixels * 0.08f
                    ) {
                        vm.hidePanel()
                    }
                    return true
                }
                if (edgeBackTracking) {
                    edgeBackTracking = false
                    val dt = android.os.SystemClock.uptimeMillis() - touchDownAt
                    val dm = resources.displayMetrics
                    if (!touchCanceled && !longFired && !brightnessActive && !bookmarkPullActive &&
                        EdgeBackGesture.shouldExit(
                            downX = touchDownX,
                            dx = ev.x - touchDownX,
                            dy = ev.y - touchDownY,
                            durationMs = dt,
                            widthPx = dm.widthPixels,
                            density = dm.density,
                        )
                    ) {
                        finish()
                        return true
                    }
                }
                if (brightnessActive) {
                    finishBrightnessGesture()
                    return true
                }
                brightnessTracking = false
                if (bookmarkPullActive) {
                    finishBookmarkPull(bookmarkPullArmed)
                    return true
                }
                bookmarkPullTracking = false
                if (!scaling && readerHolder?.isZoomed() == true && !readerOverlayOpen) {
                    val dxz = ev.x - touchDownX
                    val dyz = ev.y - touchDownY
                    if (kotlin.math.abs(dxz) < 20f && kotlin.math.abs(dyz) < 20f) {
                        readerHolder?.resetZoom()
                    }
                    return true
                }
                longPressRunnable?.let { uiHandler.removeCallbacks(it) }
                longPressRunnable = null
                if (longFired) {
                    longFired = false
                    return true
                }
                if (!touchCanceled && ::vm.isInitialized && !readerOverlayOpen) {
                    val state = vm.state.value
                    val dx = ev.x - touchDownX
                    val dy = ev.y - touchDownY
                    val dt = android.os.SystemClock.uptimeMillis() - touchDownAt
                    val metrics = resources.displayMetrics
                    // 进度面板打开时：面板外的点击只负责关闭面板，不再触发触摸区分区动作。
                    // （正常情况下 ACTION_DOWN 已经被 panelBlockTracking 吃掉，这里是兜底：
                    //   面板在本次手势中途打开/状态不同步时，也绝不能落到分区动作里。）
                    if (state.showingPanel && !touchInPanel &&
                        kotlin.math.abs(dx) < metrics.widthPixels * 0.08f &&
                        kotlin.math.abs(dy) < metrics.heightPixels * 0.08f
                    ) {
                        // 这次点击只用于关闭面板，别让长按提示/分区动作顺带触发
                        longPressRunnable?.let { uiHandler.removeCallbacks(it) }
                        longPressRunnable = null
                        vm.hidePanel()
                        return true
                    }
                    val pagerMode = state.settings.readingMode == ReadingMode.PAGE
                    val zoomed = readerHolder?.isZoomed() == true
                    val rawHorizontal = pagerMode &&
                        dt < 900 &&
                        kotlin.math.abs(dx) > metrics.widthPixels * 0.12f &&
                        kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.5f
                    if (rawHorizontal) {
                        val rtl = state.settings.readingDirection == ReadingDirection.RTL
                        val forward = if (rtl) dx > 0 else dx < 0
                        when (if (zoomed) ZoneTouchImageView.HALF_NONE else readerHolder?.halfPageGesture(forward) ?: ZoneTouchImageView.HALF_NONE) {
                            ZoneTouchImageView.HALF_CONSUMED -> Unit
                            ZoneTouchImageView.HALF_TURN_FORWARD -> readerHolder?.turnPage(true)
                            ZoneTouchImageView.HALF_TURN_BACKWARD -> readerHolder?.turnPage(false)
                            // 溢出页：SSIV 已平移；到边缘后再滑才翻页
                            else -> {
                                if (!zoomed && readerHolder?.currentPageOverflows() == true &&
                                    readerHolder?.isCurrentHalfPage() != true
                                ) {
                                    val canPan = readerHolder?.canPanHorizontally(dx) == true
                                    if (!canPan) readerHolder?.turnPage(forward)
                                } else if (readerHolder?.currentPageRotated() == true && !zoomed) {
                                    readerHolder?.turnPage(forward)
                                }
                            }
                        }
                    } else if ((!pagerMode || readerHolder?.currentIgnoresTouches() == true) &&
                        !readerOverlayOpen &&
                        !zoomed &&
                        dt < 300 &&
                        kotlin.math.abs(dx) < metrics.widthPixels * 0.08f &&
                        kotlin.math.abs(dy) < metrics.heightPixels * 0.06f
                    ) {
                        // 卷动模式：图片不消费触摸（保证滚动），点击分区在这里处理
                        val density = resources.displayMetrics.density
                        val topBarPx = 72f * density
                        val bottomPanelPx = 220f * density
                        val inTopBar = state.showingBars && ev.y < topBarPx
                        val inPanel = state.showingPanel && ev.y > metrics.heightPixels - bottomPanelPx
                        val inNotchBlack = ev.y < notchInsetPx()
                        if (!inTopBar && !inPanel && !inNotchBlack) {
                            readerHolder?.handleScreenTap(ev.x, ev.y - notchInsetPx(), metrics.widthPixels, metrics.heightPixels)
                        }
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                edgeBackTracking = false
                panelBlockTracking = false
                cancelBookmarkPull()
                finishBrightnessGesture()
            }
        }
        return super.dispatchTouchEvent(ev)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as App).container
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // 全屏沉浸：阅读器始终隐藏系统栏，避免切换书籍/菜单时状态栏漏出
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // 允许绘制到刘海区域（刘海覆盖内容，换取真正的全屏）
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (android.os.Build.VERSION.SDK_INT >= 30) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        val insets = WindowCompat.getInsetsController(window, window.decorView)
        insets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets.hide(WindowInsetsCompat.Type.systemBars())

        val bookId = intent.getLongExtra(EXTRA_BOOK_ID, -1L)
        // 屏幕旋转/重建后恢复当前页；否则会按上次保存的进度打开（表现为「倒退一页」）
        val restored = savedInstanceState?.getInt(KEY_CURRENT_PAGE, -1)?.takeIf { it >= 0 }
        val forced = restored
            ?: if (intent.hasExtra(EXTRA_START_PAGE)) intent.getIntExtra(EXTRA_START_PAGE, 0) else null

        vm = ViewModelProvider(
            this,
            viewModelFactory {
                initializer {
                    ReaderViewModel(
                        library = container.library,
                        settingsRepo = container.settings,
                        pageStore = container.pageStore,
                        bookId = bookId,
                        forcedStartPage = forced,
                    )
                }
            },
        )[ReaderViewModel::class.java]

        lifecycleScope.launch {
            vm.orientationRequests.collect { landscape ->
                val target = if (landscape) {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
                if (requestedOrientation != target) requestedOrientation = target
            }
        }

        setContent {
            ManDuTheme {
                ReaderContent(container = container, vm = vm, onBack = { finish() })
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            WindowCompat.getInsetsController(window, window.decorView)
                .hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::vm.isInitialized) outState.putInt(KEY_CURRENT_PAGE, vm.state.value.current)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::vm.isInitialized) readerHolder?.onRotationChanged(vm.state.value)
    }

    override fun onDestroy() {
        val animator = bookmarkPullAnimator
        bookmarkPullAnimator = null
        animator?.cancel()
        brightnessHideRunnable?.let { uiHandler.removeCallbacks(it) }
        brightnessHideRunnable = null
        super.onDestroy()
    }

    override fun onPause() {
        // 回弹动画/下拉/亮度提示不要带出阅读器：暂停时直接复位
        edgeBackTracking = false
        cancelBookmarkPull()
        finishBrightnessGesture()
        hideBrightnessOverlay()
        super.onPause()
    }

    companion object {
        const val EXTRA_BOOK_ID = "book_id"
        const val EXTRA_START_PAGE = "start_page"
        private const val KEY_CURRENT_PAGE = "current_page"

        fun start(context: Context, bookId: Long, forcedStartPage: Int? = null) {
            val intent = Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_BOOK_ID, bookId)
                if (forcedStartPage != null) putExtra(EXTRA_START_PAGE, forcedStartPage)
            }
            context.startActivity(intent)
        }
    }
}

@Composable
fun ReaderContent(container: AppContainer, vm: ReaderViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val state by vm.state.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val recentBooks by produceState(initialValue = emptyList<BookEntity>(), container) {
        value = runCatching { container.library.recentBooks(20) }.getOrDefault(emptyList())
    }
    var showReaderMenu by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showReaderSettings by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeletePageConfirm by remember { mutableStateOf(false) }
    val zoneTick = (activity as? ReaderActivity)?.zoneHintTick ?: 0
    val zoneRegion = (activity as? ReaderActivity)?.zoneHintRegion
    val notchInsetFraction = if (state.settings.notchMode == NotchMode.SAFE) {
        val px = activity.window.decorView.rootWindowInsets?.displayCutout?.safeInsetTop ?: 0
        px.toFloat() / activity.resources.displayMetrics.heightPixels.coerceAtLeast(1)
    } else {
        0f
    }
    var showZoneHint by remember { mutableStateOf(false) }
    LaunchedEffect(zoneTick) {
        if (zoneTick > 0) {
            showZoneHint = true
            val duration = if (zoneRegion != null) {
                state.settings.zoneTapHintMillis.coerceIn(50, 5000).toLong()
            } else {
                3000L
            }
            delay(duration)
            showZoneHint = false
        }
    }

    // 阅读亮度：跟随系统时交还系统；独立调节时给窗口设置百分比覆盖
    LaunchedEffect(state.settings.brightnessMode, state.settings.brightnessPercent) {
        (activity as? ReaderActivity)?.applyBrightnessSetting(
            state.settings.brightnessMode,
            state.settings.brightnessPercent,
        )
    }
    val openSibling: (Int) -> Unit = { delta ->
        activity.lifecycleScope.launch {
            val book = vm.state.value.book ?: return@launch
            val target = runCatching { container.library.siblingBook(book, delta) }.getOrNull()
            if (target == null) {
                android.widget.Toast.makeText(
                    activity,
                    if (delta < 0) "已经是第一本了" else "已经是最后一本了",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
                return@launch
            }
            showReaderMenu = false
            ReaderActivity.start(activity, target.id)
            activity.finish()
        }
    }
    val holder = remember(state.settings.readingMode) {
        val h = ReaderSurfaceHolder(
            activity = activity,
            vm = vm,
            container = container,
            onMenu = { showReaderMenu = true },
            onSibling = openSibling,
            onZoneHint = { (activity as? ReaderActivity)?.showZoneHint() },
            onZoneTapHint = { region -> (activity as? ReaderActivity)?.showZoneHint(region) },
        )
        (activity as? ReaderActivity)?.readerHolder = h
        h
    }
    val scope = rememberCoroutineScope()
    var showBookmarks by remember { mutableStateOf(false) }
    // 让 Activity 在分发触摸时知道是否有弹窗覆盖，避免误触分区
    androidx.compose.runtime.SideEffect {
        (activity as? ReaderActivity)?.readerOverlayOpen =
            showReaderMenu || showJumpDialog || showReaderSettings || showBookmarks ||
                showDeleteConfirm || showDeletePageConfirm || state.askingResume || state.needsPassword
    }

    // 沉浸式：阅读器内系统栏始终保持隐藏（工具栏用刘海安全距离内缩）
    LaunchedEffect(Unit) {
        val window = activity.window
        val controller: WindowInsetsControllerCompat = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    // 固定旋转模式随设置变化应用；
    // 「按页面比例自动」不再旋转界面，固定竖屏，横图由 PageAdapter 旋转图片本身
    LaunchedEffect(state.settings.rotationMode) {
        activity.requestedOrientation = when (state.settings.rotationMode) {
            RotationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            RotationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            RotationMode.LANDSCAPE_FLIP -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    // 顶栏自动隐藏
    LaunchedEffect(state.showingBars) {
        if (state.showingBars) {
            delay(4000)
            vm.hideBars()
        }
    }

    // 面板关闭后清掉实测高度，下次打开重新测量
    LaunchedEffect(state.showingPanel) {
        if (!state.showingPanel) (activity as? ReaderActivity)?.panelHeightPx = -1
    }

    // 系统返回键：先关覆盖层（进度面板/菜单/阅读设置），没有覆盖层才退出阅读器。
    // 阅读设置内部的二级页 BackHandler 在它自己的组合里注册，会优先于这里。
    BackHandler(enabled = state.showingPanel) { vm.hidePanel() }
    BackHandler(enabled = showReaderMenu) { showReaderMenu = false }
    BackHandler(enabled = showReaderSettings) { showReaderSettings = false }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            state.error != null -> ErrorView(state.error ?: "") { onBack() }
            state.loading || state.book == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
            else -> {
                val mode = state.settings.readingMode
                // 阅读模式变化时必须重建 AndroidView（factory 只在首次调用）
                androidx.compose.runtime.key(
                    mode,
                    state.settings.fitMode,
                    state.settings.imageAnchor,
                    state.settings.rotationMode,
                    state.settings.readingDirection,
                    androidx.compose.ui.platform.LocalConfiguration.current.orientation,
                ) {
                    val safeNotch = state.settings.notchMode == NotchMode.SAFE
                    val notchTop = if (safeNotch) {
                        WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
                    } else {
                        0.dp
                    }
                    Box(Modifier.fillMaxSize().padding(top = notchTop)) {
                        if (mode == ReadingMode.PAGE) {
                            AndroidView(
                                factory = { ctx -> holder.createPager(ctx) },
                                update = { holder.submit(state) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            AndroidView(
                                factory = { ctx -> holder.createRecycler(ctx, mode == ReadingMode.HORIZONTAL) },
                                update = { holder.submit(state) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        // 下拉书签 / 亮度提示：盖在阅读面上，但仍在顶栏/面板之下
                        (activity as? ReaderActivity)?.let { reader ->
                            BookmarkPullOverlay(reader)
                            BrightnessOverlay(reader)
                        }
                    }
                }

                if (state.showingBars && state.settings.showReaderTopBar) {
                    ReaderTopBar(
                        state = state,
                        onBack = onBack,
                        onMenu = { showReaderMenu = true },
                    )
                }
                if (state.showingPanel) {
                    ReaderBottomPanel(
                        container = container,
                        vm = vm,
                        state = state,
                        onDeleteBook = { showDeleteConfirm = true },
                        onDeletePage = {
                            val book = vm.state.value.book
                            if (book != null && !File(book.path).isDirectory) {
                                android.widget.Toast.makeText(
                                    context,
                                    "压缩包暂不支持删除单页；请删除整本或使用文件夹漫画",
                                    android.widget.Toast.LENGTH_LONG,
                                ).show()
                            } else {
                                showDeletePageConfirm = true
                            }
                        },
                        onPanelHeight = { h -> (activity as? ReaderActivity)?.panelHeightPx = h },
                    )
                }
                val badgePages = listOf(state.current)
                val pageBookmarked = badgePages.any { idx ->
                    state.pages.getOrNull(idx)?.entryPath?.let { entry ->
                        bookmarks.any { it.entryPath == entry }
                    } == true
                }
                if (pageBookmarked) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                        Icon(
                            Icons.Default.Bookmark,
                            contentDescription = "当前页已加书签",
                            tint = Color(0xFFFFD166),
                            modifier = Modifier
                                .padding(top = 16.dp, end = 14.dp)
                                .width(26.dp)
                                .height(26.dp),
                        )
                    }
                }
                if (showZoneHint) {
                    ZoneHintOverlay(
                        touchZones = state.settings.touchZones,
                        widthMode = state.settings.zoneWidthMode,
                        rtl = state.settings.readingDirection == ReadingDirection.RTL,
                        onlyRegion = zoneRegion,
                        topInsetFraction = notchInsetFraction,
                    )
                }
                if (showReaderSettings) {
                    com.linxi.mandu.ui.settings.SettingsScreen(
                        container = container,
                        onBack = { showReaderSettings = false },
                        initialSection = "阅读",
                    )
                }
                if (showReaderMenu) {
                    ReaderMenuSheet(
                        state = state,
                        vm = vm,
                        bookmarks = bookmarks,
                        recentBooks = recentBooks,
                        onDismiss = { showReaderMenu = false },
                        onShelf = { showReaderMenu = false; onBack() },
                        onSibling = openSibling,
                        onJumpToPage = {
                            showReaderMenu = false
                            showJumpDialog = true
                        },
                        onOpenSettings = { showReaderSettings = true },
                        onOpenRecent = { book ->
                            ReaderActivity.start(activity, book.id)
                            activity.finish()
                        },
                        onJumpBookmark = { bm ->
                            vm.goTo(bm.pageIndex)
                            showReaderMenu = false
                        },
                        onDeleteBookmark = { id -> vm.deleteBookmark(id) },
                    )
                }
            }
        }
    }

    if (state.needsPassword) {
        PasswordDialog(
            onConfirm = { vm.submitPassword(it) },
            onDismiss = { onBack() },
        )
    }
    if (state.askingResume) {
        ResumeDialog(
            resumeIndex = state.resumeIndex,
            adjusted = state.adjusted,
            onResume = { vm.confirmResume(true) },
            onFirst = { vm.confirmResume(false) },
        )
    }
    if (showBookmarks) {
        BookmarkDialog(
            bookmarks = bookmarks,
            onJump = { pageIndex ->
                showBookmarks = false
                vm.goTo(pageIndex)
            },
            onDelete = { vm.deleteBookmark(it) },
            onDismiss = { showBookmarks = false },
        )
    }
    if (showJumpDialog) {
        JumpPageDialog(
            current = state.current,
            total = state.pages.size,
            onJump = { pageIndex ->
                showJumpDialog = false
                vm.goTo(pageIndex)
            },
            onDismiss = { showJumpDialog = false },
        )
    }
    if (showDeletePageConfirm) {
        val book = state.book
        val page = state.pages.getOrNull(state.current)
        if (book != null && page != null) {
            ConfirmDeleteDialog(
                title = "删除第 ${state.current + 1} 页",
                message = buildString {
                    append("文件：\n${page.entryPath}\n\n")
                    append("所在漫画：${book.title}（第 ${state.current + 1}/${state.pages.size} 页）\n")
                    append("文件大小：${readerFormatSize(page.size)}\n\n")
                    append("删除后会从当前漫画移除这一页，其余页、书签和进度会自动重排。\n")
                    append("这是直接删除磁盘图片，不进入回收站，无法恢复。")
                },
                confirmText = "删除此页",
                onConfirm = {
                    showDeletePageConfirm = false
                    vm.deleteCurrentPage()
                },
                onDismiss = { showDeletePageConfirm = false },
            )
        }
    }
    if (showDeleteConfirm) {
        val book = state.book
        ConfirmDeleteDialog(
            title = "删除《${book?.title ?: ""}》",
            message = buildString {
                append("路径：\n${book?.path ?: ""}\n\n")
                if (book != null) {
                    append("影响范围：1 本漫画，${book.pageCount} 页，${readerFormatSize(book.sizeBytes)}")
                }
                append("\n\n将移入回收站（来源根目录下的 .mandu_trash），")
                append("可在书架「更多 → 回收站」里恢复。")
            },
            confirmText = "移入回收站",
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    val msg = vm.deleteCurrentBook()
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    onBack()
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
    state.message?.let { msg ->
        LaunchedEffect(msg) {
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            vm.consumeMessage()
        }
    }
}

/**
 * 下拉书签提示：阅读面被下拉时浮在顶部。
 * 提示随下移量淡入/放大；拉过阈值后变金色，文案改成「松开…」。
 */
@Composable
private fun BookmarkPullOverlay(activity: ReaderActivity) {
    if (!activity.bookmarkPullVisible) return
    val offset = activity.bookmarkPullOffset
    val armed = activity.bookmarkPullArmed
    val removing = activity.bookmarkPullRemoving
    val density = LocalDensity.current
    val thresholdPx = with(density) { BookmarkPull.THRESHOLD_DP.dp.toPx() }
    val progress = if (thresholdPx > 0f) (offset / thresholdPx).coerceIn(0f, 1f) else 0f
    val alpha = if (thresholdPx > 0f) (offset / (thresholdPx * 0.45f)).coerceIn(0f, 1f) else 0f
    val gold = Color(0xFFE8B44A)
    val label = when {
        removing && armed -> "松开取消书签"
        removing -> "下拉取消书签"
        armed -> "松开完成添加"
        else -> "下拉添加书签"
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(top = 24.dp)
                .offset(y = with(density) { (offset * 0.18f).toDp() })
                .alpha(alpha)
                .scale(0.88f + 0.12f * progress)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.58f))
                .border(
                    1.dp,
                    if (armed) gold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                    RoundedCornerShape(24.dp),
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (armed) gold else Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (armed) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    tint = if (armed) Color(0xFF201A0E) else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                color = if (armed) gold else Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = if (armed) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

/**
 * 左边缘调亮度时的中央 HUD：Material3 圆环进度 + 太阳图标 + 百分比。
 * 用 AnimatedVisibility 做淡入淡出，松手后延迟收起。
 */
@Composable
private fun BrightnessOverlay(activity: ReaderActivity) {
    AnimatedVisibility(
        visible = activity.brightnessOverlayVisible,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        val gold = Color(0xFFFFD166)
        val progress by androidx.compose.animation.core.animateFloatAsState(
            targetValue = activity.brightnessOverlayPercent / 100f,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 90),
            label = "brightness",
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Black.copy(alpha = 0.72f),
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                ) {
                    Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = gold,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeWidth = 6.dp,
                            strokeCap = StrokeCap.Round,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.BrightnessHigh,
                                contentDescription = null,
                                tint = gold,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${activity.brightnessOverlayPercent}%",
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "亮度",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

internal class ReaderSurfaceHolder(
    private val activity: ComponentActivity,
    private val vm: ReaderViewModel,
    private val container: AppContainer,
    private val onMenu: () -> Unit,
    private val onSibling: (Int) -> Unit,
    private val onZoneHint: () -> Unit,
    private val onZoneTapHint: (Int) -> Unit,
) {
    private var pager: ViewPager2? = null
    private var recycler: RecyclerView? = null
    private var adapter: PageAdapter? = null
    private var suppress = false
    private var guardUntil = 0L
    private var lastReloadTick = 0
    /** 下拉书签进行中：pager 暂停手势，避免和下拉/点击抢事件。 */
    private var bookmarkPullHolding = false
    private var lastSettings: com.linxi.mandu.data.settings.ReaderSettings? = null
    private var pendingState: ReaderViewModel.UiState? = null
    private var pendingSubmit = false

    /** 把数据集更新/定位投递到视图消息队列，避免在 RecyclerView 布局过程中改数据导致崩溃。 */
    fun submit(state: ReaderViewModel.UiState) {
        pendingState = state
        if (pendingSubmit) return
        val view: View? = pager ?: recycler
        if (view == null) {
            applySubmit(state)
            return
        }
        pendingSubmit = true
        view.post {
            pendingSubmit = false
            pendingState?.let { applySubmit(it) }
        }
    }

    private fun applySubmit(state: ReaderViewModel.UiState) {
        val settingsChanged = lastSettings != null && lastSettings != state.settings
        lastSettings = state.settings
        if (settingsChanged || state.reloadTick != lastReloadTick) {
            // 数据/设置刷新会让 RecyclerView 重发 onPageSelected，短暂屏蔽避免页码被改
            guardUntil = android.os.SystemClock.uptimeMillis() + 700
        }
        adapter?.submit(state.book, state.pages, state.settings, state.displayPages)
        pager?.let {
            PageAnimations.apply(
                it,
                state.settings.pageAnimation,
                state.settings.readingDirection == ReadingDirection.RTL,
            )
        }
        if (state.reloadTick != lastReloadTick) {
            lastReloadTick = state.reloadTick
            adapter?.notifyDataSetChanged()
        }
        if (state.settings.readingMode == ReadingMode.PAGE) {
            val p = pager ?: return
            val target = adapter?.itemOfPage(state.current) ?: state.current
            if (target != p.currentItem && target < adapterItemCount()) {
                val adjacent = kotlin.math.abs(target - p.currentItem) == 1
                val animate = adjacent && state.settings.pageAnimation != PageAnimations.NONE
                suppress = true
                p.setCurrentItem(target, animate)
                suppress = false
            }
            p.post { syncPagerInput() }
        } else {
            val r = recycler ?: return
            val lm = r.layoutManager as? LinearLayoutManager ?: return
            val target = adapter?.itemOfPage(state.current) ?: state.current
            if (lm.findFirstVisibleItemPosition() != target && target < adapterItemCount()) {
                suppress = true
                lm.scrollToPosition(target)
                suppress = false
            }
        }
    }

    private fun adapterItemCount(): Int = adapter?.itemCount ?: 0

    /** 刘海安全区模式下，触摸区域坐标需要扣掉顶部刘海高度。 */
    private fun notchInsetPx(): Int {
        if (vm.state.value.settings.notchMode != NotchMode.SAFE) return 0
        return activity.window.decorView.rootWindowInsets?.displayCutout?.safeInsetTop ?: 0
    }

    /** 卷动模式下由 Activity 转发的点击分区。 */
    fun currentIgnoresTouches(): Boolean = currentImage()?.ignoreTouches == true

    fun currentImageForZoom(): ZoneTouchImageView? = currentImage()

    fun beginZoom() {
        pager?.isUserInputEnabled = false
    }

    fun zoomBy(factor: Float) {
        currentImage()?.scaleBy(factor)
    }

    fun panZoom(dx: Float, dy: Float) {
        currentImage()?.panByScreen2D(dx, dy)
    }

    fun resetZoom() {
        currentImage()?.resetZoomToFit()
        syncPagerInput()
    }

    fun currentPageOverflows(): Boolean = currentImage()?.fitOverflowX == true

    fun currentPageRotated(): Boolean = (currentImage()?.rotationQuarterTurns ?: 0) % 4 != 0

    fun currentVisualLandscape(): Boolean {
        val screenLandscape = activity.resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val rotated = (currentImage()?.rotationQuarterTurns ?: 0) % 4 != 0
        return screenLandscape != rotated
    }

    fun canPanHorizontally(dx: Float): Boolean = currentImage()?.canPanHorizontally(dx) == true

    fun syncPagerInput() {
        val p = pager ?: return
        if (bookmarkPullHolding) {
            p.isUserInputEnabled = false
            return
        }
        p.isUserInputEnabled = !currentPageOverflows() && !currentPageRotated() &&
            !isZoomed() && !isCurrentHalfPage()
    }

    /** 下拉书签开始：暂停 pager 手势。 */
    fun beginBookmarkPull() {
        bookmarkPullHolding = true
        pager?.isUserInputEnabled = false
    }

    /** 阅读面整体下移（只动 pager；卷动模式不参与该手势）。 */
    fun applyBookmarkPullOffset(offsetPx: Float) {
        pager?.translationY = offsetPx
    }

    /** 下拉书签结束：复位位移并恢复 pager 的常规手势状态。 */
    fun endBookmarkPull() {
        bookmarkPullHolding = false
        pager?.translationY = 0f
        syncPagerInput()
    }

    fun handleScreenTap(x: Float, y: Float, w: Int, h: Int) = handleZone(x, y, w, h)

    private fun currentImage(): ZoneTouchImageView? {
        val p = pager ?: return null
        val rv = p.getChildAt(0) as? RecyclerView ?: return null
        val vh = rv.findViewHolderForAdapterPosition(p.currentItem) ?: return null
        return findHalfOrImage(vh.itemView)
    }

    private fun findHalfOrImage(v: View): ZoneTouchImageView? = when (v) {
        is ZoneTouchImageView -> v
        is android.view.ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { findHalfOrImage(v.getChildAt(it)) }
        else -> null
    }

    fun isCurrentHalfPage(): Boolean {
        val p = pager ?: return false
        val rv = p.getChildAt(0) as? RecyclerView ?: return false
        val vh = rv.findViewHolderForAdapterPosition(p.currentItem) ?: return false
        return findHalfPage(vh.itemView) != null
    }

    /** 当前页是否被用户放大（放大时横向滑动应交给图片拖拽，不翻页）。 */
    fun isZoomed(): Boolean {
        val p = pager ?: return false
        val rv = p.getChildAt(0) as? RecyclerView ?: return false
        val vh = rv.findViewHolderForAdapterPosition(p.currentItem) ?: return false
        return findZoomed(vh.itemView)
    }

    fun halfPageGesture(forward: Boolean): Int {
        val p = pager ?: return ZoneTouchImageView.HALF_NONE
        val rv = p.getChildAt(0) as? RecyclerView ?: return ZoneTouchImageView.HALF_NONE
        val vh = rv.findViewHolderForAdapterPosition(p.currentItem) ?: return ZoneTouchImageView.HALF_NONE
        return findHalfPage(vh.itemView)?.halfPageGesture(forward) ?: ZoneTouchImageView.HALF_NONE
    }

    private fun findHalfPage(v: View): ZoneTouchImageView? = when (v) {
        is ZoneTouchImageView -> v.takeIf { it.halfPage }
        is android.view.ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { findHalfPage(v.getChildAt(it)) }
        else -> null
    }

    /** 半页到底后按方向翻页（与滑动翻页同一套步进）。 */
    fun turnPage(forward: Boolean) {
        val s = vm.state.value
        val last = s.pages.lastIndex.coerceAtLeast(0)
        if (forward) {
            vm.goTo((s.current + pageStep(s, forward = true)).coerceAtMost(last))
        } else {
            vm.goTo((s.current - pageStep(s, forward = false)).coerceAtLeast(0))
        }
    }

    private fun findZoomed(v: View): Boolean = when (v) {
        is ZoneTouchImageView -> v.isZoomedBeyondFit()
        is android.view.ViewGroup -> (0 until v.childCount).any { findZoomed(v.getChildAt(it)) }
        else -> false
    }

    /**
     * 屏幕旋转后：ViewPager2/RecyclerView 可能重发 onPageSelected（导致「倒退一页」）。
     * 这里忽略回调，并把视图恢复为当前的逻辑页。
     */
    fun onRotationChanged(state: ReaderViewModel.UiState) {
        guardUntil = android.os.SystemClock.uptimeMillis() + 1200
        val view: View? = pager ?: recycler
        view?.post {
            suppress = true
            val p = pager
            if (p != null && state.settings.readingMode == ReadingMode.PAGE) {
                val target = adapter?.itemOfPage(state.current) ?: state.current
                if (target < adapterItemCount() && p.currentItem != target) {
                    p.setCurrentItem(target, false)
                }
            } else {
                val lm = recycler?.layoutManager as? LinearLayoutManager
                val target = adapter?.itemOfPage(state.current) ?: state.current
                if (lm != null && target < adapterItemCount()) lm.scrollToPosition(target)
            }
            guardUntil = android.os.SystemClock.uptimeMillis() + 400
            view.post { suppress = false }
        }
    }

    private fun pageStep(@Suppress("UNUSED_PARAMETER") s: ReaderViewModel.UiState, @Suppress("UNUSED_PARAMETER") forward: Boolean): Int = 1

    private fun handleZone(x: Float, y: Float, w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val s = vm.state.value
        // 面板/菜单/弹窗打开时不执行分区动作：SSIV/GIF 自己判定的单击会直接调到这里，
        // 只靠 dispatchTouchEvent 拦不住，这里是最后一道闸门。
        if (s.showingPanel || (activity as? ReaderActivity)?.readerOverlayOpen == true) return
        val land = currentVisualLandscape()
        val rtl = s.settings.readingDirection == ReadingDirection.RTL
        val index = TouchZones.regionAt(x, y, w, h, rtl, s.settings.zoneWidthMode)
        if (index !in 0 until TouchZones.COUNT) return
        val last = s.pages.lastIndex.coerceAtLeast(0)
        when (TouchZones.parse(s.settings.touchZones)[index]) {
            ZoneAction.PREV -> vm.goTo((s.current - pageStep(s, forward = false)).coerceAtLeast(0))
            ZoneAction.NEXT -> vm.goTo((s.current + pageStep(s, forward = true)).coerceAtMost(last))
            ZoneAction.PAGE_PREV_2 -> vm.goTo((s.current - 2).coerceAtLeast(0))
            ZoneAction.PAGE_NEXT_2 -> vm.goTo((s.current + 2).coerceAtMost(last))
            ZoneAction.PAGE_PREV_5 -> vm.goTo((s.current - 5).coerceAtLeast(0))
            ZoneAction.PAGE_NEXT_5 -> vm.goTo((s.current + 5).coerceAtMost(last))
            ZoneAction.PAGE_PREV_10 -> vm.goTo((s.current - 10).coerceAtLeast(0))
            ZoneAction.PAGE_NEXT_10 -> vm.goTo((s.current + 10).coerceAtMost(last))
            ZoneAction.PREV_BOOK -> onSibling(-1)
            ZoneAction.NEXT_BOOK -> onSibling(1)
            ZoneAction.PANEL -> vm.togglePanel()
            ZoneAction.FIT_WIDTH -> vm.setFitModeFor(
                land,
                com.linxi.mandu.data.settings.FitMode.FIT_WIDTH,
            )
            ZoneAction.FIT_HEIGHT -> vm.setFitModeFor(
                land,
                com.linxi.mandu.data.settings.FitMode.FIT_HEIGHT,
            )
            ZoneAction.SCREEN_DEFAULT -> vm.setRotationMode(RotationMode.FOLLOW_SYSTEM)
            ZoneAction.ROTATE_TOGGLE -> vm.setRotationMode(
                if (s.settings.rotationMode == RotationMode.LANDSCAPE) {
                    RotationMode.PORTRAIT
                } else {
                    RotationMode.LANDSCAPE
                },
            )
            ZoneAction.GO_SHELF -> activity.finish()
            ZoneAction.FILE_BROWSER -> {
                activity.startActivity(
                    android.content.Intent(activity, com.linxi.mandu.MainActivity::class.java)
                        .putExtra(com.linxi.mandu.MainActivity.EXTRA_INITIAL_ROUTE, "SOURCES")
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                activity.finish()
            }
            ZoneAction.BRIGHT_UP -> (activity as? ReaderActivity)?.adjustBrightnessBy(10)
            ZoneAction.BRIGHT_DOWN -> (activity as? ReaderActivity)?.adjustBrightnessBy(-10)
            ZoneAction.MENU -> onMenu()
            else -> vm.toggleBars()
        }
    }

    fun createPager(context: Context): ViewPager2 {
        val s = vm.state.value.settings
        val a = PageAdapter(
            context = context,
            scope = activity.lifecycleScope,
            pageStore = container.pageStore,
            mode = ScrollMode.PAGER,
            readingDirection = s.readingDirection,
            zoneTap = { x, y, w, h -> handleZone(x, y, w, h) },
            longPress = { onZoneHint() },
            reverseOrder = s.readingDirection == ReadingDirection.RTL,
        ).apply {
            onNeedPassword = { vm.onPagePasswordRequired() }
            onPageLoadError = { index, msg -> vm.onPageLoadError(index, msg) }
            onZoneHint = onZoneHint
            onZoneTapHint = { x, y, w, h ->
                val s = vm.state.value
                if (s.settings.zoneTapHintEnabled) {
                    val rtl = s.settings.readingDirection == ReadingDirection.RTL
                    onZoneTapHint(com.linxi.mandu.data.settings.TouchZones.regionAt(x, y, w, h, rtl, s.settings.zoneWidthMode))
                }
            }
        }
        adapter = a
        val p = ViewPager2(context).apply {
            adapter = a
            offscreenPageLimit = s.preloadCount.coerceIn(1, 3)
            // 始终用 LTR：RTL 通过适配器反转页序，保证“手指右滑 = 下一页”
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    if (suppress || android.os.SystemClock.uptimeMillis() < guardUntil) return
                    val currentState = vm.state.value
                    val page = a.pageOfItem(position) ?: position
                    vm.onPageSelected(page)
                    syncPagerInput()
                }
            })
        }
        PageAnimations.apply(p, s.pageAnimation, s.readingDirection == ReadingDirection.RTL)
        pager = p
        return p
    }

    fun createRecycler(context: Context, horizontal: Boolean): RecyclerView {
        val s = vm.state.value.settings
        val a = PageAdapter(
            context = context,
            scope = activity.lifecycleScope,
            pageStore = container.pageStore,
            mode = if (horizontal) ScrollMode.HORIZONTAL else ScrollMode.VERTICAL,
            readingDirection = s.readingDirection,
            zoneTap = { x, y, w, h -> handleZone(x, y, w, h) },
            longPress = { onZoneHint() },
        ).apply {
            onNeedPassword = { vm.onPagePasswordRequired() }
            onPageLoadError = { index, msg -> vm.onPageLoadError(index, msg) }
            onZoneHint = onZoneHint
            onZoneTapHint = { x, y, w, h ->
                val s = vm.state.value
                if (s.settings.zoneTapHintEnabled) {
                    val rtl = s.settings.readingDirection == ReadingDirection.RTL
                    onZoneTapHint(com.linxi.mandu.data.settings.TouchZones.regionAt(x, y, w, h, rtl, s.settings.zoneWidthMode))
                }
            }
        }
        adapter = a
        val lm = LinearLayoutManager(context, if (horizontal) RecyclerView.HORIZONTAL else RecyclerView.VERTICAL, false)
        lm.reverseLayout = horizontal && s.readingDirection == ReadingDirection.RTL
        val r = RecyclerView(context).apply {
            layoutManager = lm
            adapter = a
            setHasFixedSize(false)
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                    if (suppress) return
                    val centerView = rv.findChildViewUnder(rv.width / 2f, rv.height / 2f) ?: return
                    val pos = rv.getChildAdapterPosition(centerView)
                    if (pos == RecyclerView.NO_POSITION) return
                    val page = a.pageOfItem(pos)
                    if (page != null && page != vm.state.value.current) vm.onPageSelected(page)
                }
            })
        }
        recycler = r
        return r
    }
}

@Composable
private fun ErrorView(message: String, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("无法打开", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text(message, color = Color(0xFFAAAAAA), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text("返回书架", color = Color.White) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderMenuSheet(
    state: ReaderViewModel.UiState,
    vm: ReaderViewModel,
    bookmarks: List<BookmarkEntity>,
    recentBooks: List<BookEntity>,
    onDismiss: () -> Unit,
    onShelf: () -> Unit,
    onSibling: (Int) -> Unit,
    onJumpToPage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecent: (BookEntity) -> Unit,
    onJumpBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
) {
    val s = state.settings
    val menuLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    var tab by remember { mutableIntStateOf(0) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val swipeThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.82f)
                .clickable { }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragX = 0f },
                        onHorizontalDrag = { change, amount ->
                            dragX += amount
                            change.consume()
                        },
                        onDragEnd = {
                            if (dragX < -swipeThreshold) {
                                tab = (tab + 1).coerceAtMost(3)
                            } else if (dragX > swipeThreshold) {
                                tab = (tab - 1).coerceAtLeast(0)
                            }
                        },
                    )
                },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = (s.menuOpacityPercent.coerceIn(10, 100)) / 100f),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("菜单", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(positions[tab]),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                ) {
                    listOf("阅读", "导航", "书签", "最近阅读").forEachIndexed { index, title ->
                        Tab(
                            selected = tab == index,
                            onClick = { tab = index },
                            text = { Text(title, color = if (tab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        0 -> Column(Modifier.verticalScroll(rememberScrollState())) {
                            ReaderMenuGroup("阅读模式")
                            ReaderMenuOption("页模式（左右翻页）", s.readingMode == ReadingMode.PAGE) { vm.setReadingMode(ReadingMode.PAGE) }
                            ReaderMenuOption("垂直卷动", s.readingMode == ReadingMode.VERTICAL) { vm.setReadingMode(ReadingMode.VERTICAL) }
                            ReaderMenuOption("水平卷动", s.readingMode == ReadingMode.HORIZONTAL) { vm.setReadingMode(ReadingMode.HORIZONTAL) }
                            ReaderMenuGroup("阅读方向")
                            ReaderMenuOption("从右到左（日漫）", s.readingDirection == ReadingDirection.RTL) { vm.setReadingDirection(ReadingDirection.RTL) }
                            ReaderMenuOption("从左到右", s.readingDirection == ReadingDirection.LTR) { vm.setReadingDirection(ReadingDirection.LTR) }
                            ReaderMenuGroup("进度条方向")
                            ReaderMenuOption("跟随阅读方向（同开页方向）", s.panelFlow == "SAME") { vm.setPanelFlow("SAME") }
                            ReaderMenuOption("与阅读方向相反", s.panelFlow == "OPPOSITE") { vm.setPanelFlow("OPPOSITE") }
                            ReaderMenuGroup("显示")
                            ReaderMenuOption("对齐宽度", s.fitModeFor(menuLandscape) == com.linxi.mandu.data.settings.FitMode.FIT_WIDTH) { vm.setFitModeFor(menuLandscape, com.linxi.mandu.data.settings.FitMode.FIT_WIDTH) }
                            ReaderMenuOption("对齐高度", s.fitModeFor(menuLandscape) == com.linxi.mandu.data.settings.FitMode.FIT_HEIGHT) { vm.setFitModeFor(menuLandscape, com.linxi.mandu.data.settings.FitMode.FIT_HEIGHT) }
                            ReaderMenuOption("原始尺寸", s.fitModeFor(menuLandscape) == com.linxi.mandu.data.settings.FitMode.ORIGINAL) { vm.setFitModeFor(menuLandscape, com.linxi.mandu.data.settings.FitMode.ORIGINAL) }
                            ReaderMenuOption("智能（短边适应）", s.fitModeFor(menuLandscape) == com.linxi.mandu.data.settings.FitMode.SMART) { vm.setFitModeFor(menuLandscape, com.linxi.mandu.data.settings.FitMode.SMART) }
                            ReaderMenuOption("锚点：页面中心", s.imageAnchor == "CENTER") { vm.setImageAnchor("CENTER") }
                            ReaderMenuOption("锚点：左对齐", s.imageAnchor == "LEFT") { vm.setImageAnchor("LEFT") }
                            ReaderMenuOption("锚点：右对齐", s.imageAnchor == "RIGHT") { vm.setImageAnchor("RIGHT") }
                            ReaderMenuOption("锚点：顶部", s.imageAnchor == "TOP") { vm.setImageAnchor("TOP") }
                            ReaderMenuOption("锚点：底部", s.imageAnchor == "BOTTOM") { vm.setImageAnchor("BOTTOM") }
                            ReaderMenuOption("锚点：按阅读方向", s.imageAnchor == "FLOW") { vm.setImageAnchor("FLOW") }
                            ReaderMenuOption("自动裁白边：开", s.autoCropMargins) { vm.setAutoCropMargins(true) }
                            ReaderMenuOption("自动裁白边：关", !s.autoCropMargins) { vm.setAutoCropMargins(false) }
                            ReaderMenuGroup("宽图")
                            ReaderMenuOption("宽图半页浏览：开", s.splitWideHalfPage) { vm.setSplitWideHalfPage(true) }
                            ReaderMenuOption("宽图半页浏览：关", !s.splitWideHalfPage) { vm.setSplitWideHalfPage(false) }
                            ReaderMenuOption("切半阈值 10%", s.splitWideThresholdPercent == 10) { vm.setSplitWideThreshold(10) }
                            ReaderMenuOption("切半阈值 25%", s.splitWideThresholdPercent == 25) { vm.setSplitWideThreshold(25) }
                            ReaderMenuOption("切半阈值 50%", s.splitWideThresholdPercent == 50) { vm.setSplitWideThreshold(50) }
                            ReaderMenuGroup("旋转")
                            ReaderMenuOption("自动（只旋转图片）", s.rotationMode == RotationMode.AUTO_BY_RATIO) { vm.setRotationMode(RotationMode.AUTO_BY_RATIO) }
                            ReaderMenuOption("跟随系统", s.rotationMode == RotationMode.FOLLOW_SYSTEM) { vm.setRotationMode(RotationMode.FOLLOW_SYSTEM) }
                            ReaderMenuOption("锁定竖屏", s.rotationMode == RotationMode.PORTRAIT) { vm.setRotationMode(RotationMode.PORTRAIT) }
                            ReaderMenuOption("锁定横屏", s.rotationMode == RotationMode.LANDSCAPE) { vm.setRotationMode(RotationMode.LANDSCAPE) }
                        }
                        1 -> Column(Modifier.verticalScroll(rememberScrollState())) {
                            ReaderMenuAction(Icons.Default.Home, "我的书柜") { onDismiss(); onShelf() }
                            ReaderMenuAction(Icons.AutoMirrored.Filled.ArrowBack, "上一本") { onDismiss(); onSibling(-1) }
                            ReaderMenuAction(Icons.AutoMirrored.Filled.ArrowForward, "下一本") { onDismiss(); onSibling(1) }
                            ReaderMenuAction(Icons.Default.FirstPage, "回到第一页") { vm.goTo(0); onDismiss() }
                            ReaderMenuAction(Icons.Default.List, "跳转到页…") { onDismiss(); onJumpToPage() }
                            ReaderMenuAction(Icons.Default.Tune, "进度面板") { vm.togglePanel(); onDismiss() }
                            ReaderMenuAction(Icons.Default.Tune, "阅读设置…") { onDismiss(); onOpenSettings() }
                            ReaderMenuAction(Icons.Default.Bookmark, "插入/取消当前页书签") { vm.toggleBookmark() }
                        }
                        2 -> {
                            if (bookmarks.isEmpty()) {
                                Text("当前书还没有书签", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                LazyColumn {
                                    items(bookmarks) { bm ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "第 ${bm.pageIndex + 1} 页",
                                                Modifier.weight(1f).clickable { onJumpBookmark(bm) }.padding(vertical = 12.dp),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "删除书签", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            if (recentBooks.isEmpty()) {
                                Text("还没有阅读记录", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                LazyColumn {
                                    items(recentBooks) { book ->
                                        Column(
                                            Modifier.fillMaxWidth().clickable { onOpenRecent(book) }.padding(vertical = 10.dp),
                                        ) {
                                            Text(book.title, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "读到 ${book.lastReadPage + 1}/${book.pageCount} 页",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun ZoneHintOverlay(
    touchZones: String,
    widthMode: String,
    rtl: Boolean,
    onlyRegion: Int?,
    topInsetFraction: Float,
) {
    val actions = com.linxi.mandu.data.settings.TouchZones.parse(touchZones)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (onlyRegion == null) 0.22f else 0.08f)),
    ) {
        val w = maxWidth
        val h = maxHeight
        val areaTop = h * topInsetFraction
        val areaH = h - areaTop
        com.linxi.mandu.data.settings.TouchZones.regions(widthMode).forEach { region ->
            if (onlyRegion != null && region.id != onlyRegion) return@forEach
            val left = region.left
            val right = region.right
            Box(
                Modifier
                    .offset(x = w * left, y = areaTop + areaH * region.top)
                    .width(w * (right - left))
                    .height(areaH * (region.bottom - region.top))
                    .border(if (onlyRegion != null) 2.dp else 1.dp, Color(0xCC55D7FF))
                    .background(Color(if (onlyRegion != null) 0x334A90FF else 0x223D8BFF)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    zoneActionLabel(actions[region.id]),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(4.dp),
                )
            }
        }
    }
}

private fun zoneActionLabel(action: String): String = when (action) {
    "NONE" -> "无"
    "SCREEN_DEFAULT" -> "屏幕方向：默认"
    "FILE_BROWSER" -> "文件浏览器"
    "PREV" -> "上一页"
    "NEXT" -> "下一页"
    "PREV_BOOK" -> "上一本"
    "NEXT_BOOK" -> "下一本"
    "MENU" -> "菜单"
    "PANEL" -> "进度面板"
    "FIT_WIDTH" -> "符合宽度"
    "FIT_HEIGHT" -> "符合高度"
    "ROTATE_TOGGLE" -> "横/竖屏"
    "GO_SHELF" -> "进入书架"
    "PAGE_NEXT_2" -> "前进2页"
    "PAGE_PREV_2" -> "后退2页"
    "PAGE_NEXT_5" -> "前进5页"
    "PAGE_PREV_5" -> "后退5页"
    "PAGE_NEXT_10" -> "前进10页"
    "PAGE_PREV_10" -> "后退10页"
    "BRIGHT_UP" -> "亮度+"
    "BRIGHT_DOWN" -> "亮度-"
    else -> action
}

@Composable
private fun ReaderMenuGroup(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 2.dp),
    )
}

@Composable
private fun ReaderMenuAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.height(20.dp),
        )
        Text(
            label,
            Modifier.padding(start = 12.dp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ReaderMenuOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (selected) "✓" else " ",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(24.dp),
        )
        Text(
            label,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ReaderTopBar(
    state: ReaderViewModel.UiState,
    onBack: () -> Unit,
    onMenu: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Surface(color = Color.Black.copy(alpha = 0.8f), modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                }
                Text(
                    state.book?.title ?: "",
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val pageLabel = "\u2066${state.current + 1}/${state.pages.size}\u2069"
                Text(
                    pageLabel,
                    color = Color(0xFFCCCCCC),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                IconButton(onClick = onMenu) {
                    Icon(Icons.Default.Menu, contentDescription = "菜单", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ReaderBottomPanel(
    container: AppContainer,
    vm: ReaderViewModel,
    state: ReaderViewModel.UiState,
    onDeleteBook: () -> Unit,
    onDeletePage: () -> Unit,
    onPanelHeight: (Int) -> Unit,
) {
    val pages = state.pages
    val book = state.book ?: return
    if (pages.isEmpty()) return
    var sliderValue by remember { mutableFloatStateOf(state.current.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state.current) {
        if (!dragging) sliderValue = state.current.toFloat()
    }

    LaunchedEffect(state.showingPanel, lastInteraction) {
        val seconds = state.settings.progressPanelAutoHideSeconds
        if (seconds <= 0) return@LaunchedEffect
        delay(seconds * 1000L)
        if (System.currentTimeMillis() - lastInteraction >= seconds * 1000L) vm.hidePanel()
    }

    // 打开面板时按“预加载数量”预热附近缩略图
    LaunchedEffect(state.showingPanel, state.current) {
        if (!state.showingPanel) return@LaunchedEffect
        val half = (state.settings.progressPanelPageCount / 2).coerceIn(1, 50)
        val from = (state.current - half).coerceAtLeast(0)
        val to = (state.current + half).coerceAtMost(pages.lastIndex)
        for (i in from..to) {
            if (i == state.current) continue
            try {
                container.pageStore.thumbnail(book, pages[i], 120)
            } catch (_: Exception) {
                // 缩略图失败不影响阅读
            }
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        // 面板外的透明遮罩：单击只关闭面板，同时挡住下层页面。
        // Activity 的 panelHeightPx 有“尚未测量/估算高度”的窗口，不能只靠它兜底。
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures(onTap = { vm.hidePanel() }) },
        )
        Surface(
            color = Color.Black.copy(alpha = 0.88f),
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { onPanelHeight(it.height) }
                // 面板空白处的点击在这里吞掉：否则会穿透到下层页面触摸区，变成翻页/分区动作
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
        ) {
            val readingRtl = state.settings.readingDirection == ReadingDirection.RTL
            val rtlFlow = if (state.settings.panelFlow == "SAME") readingRtl else !readingRtl
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtlFlow) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
            Column(Modifier.navigationBarsPadding().fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                val rtlPanel = state.settings.readingDirection == ReadingDirection.RTL
                val sameFlow = state.settings.panelFlow != "OPPOSITE"
                val reversePanel = rtlPanel == sameFlow

                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                val orderedPages = if (reversePanel) pages.reversed() else pages
                BoxWithConstraints(Modifier.fillMaxWidth().height(200.dp)) {
                    val viewportWidth = maxWidth
                    val itemWidth = (viewportWidth - 16.dp) / 3
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    LaunchedEffect(state.current, pages.size, reversePanel) {
                        val pos = if (reversePanel) pages.size - 1 - state.current else state.current
                        if (pos in orderedPages.indices) {
                            val offsetPx = -with(density) {
                                ((viewportWidth - itemWidth) / 2).toPx()
                            }.toInt()
                            listState.animateScrollToItem(pos, offsetPx)
                        }
                    }
                    LaunchedEffect(listState) {
                        androidx.compose.runtime.snapshotFlow { listState.isScrollInProgress }
                            .collect { scrolling ->
                                if (scrolling) lastInteraction = System.currentTimeMillis()
                            }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        LazyRow(
                            state = listState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(orderedPages) { page ->
                                ThumbItem(
                                    container = container,
                                    book = book,
                                    page = page,
                                    width = itemWidth,
                                    selected = page.index == state.current,
                                    onClick = {
                                        lastInteraction = System.currentTimeMillis()
                                        vm.goTo(page.index)
                                    },
                                )
                            }
                        }
                    }
                }

                Text(
                    book.title,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { lastInteraction = System.currentTimeMillis(); vm.goTo(0) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            if (rtlFlow) Icons.Default.LastPage else Icons.Default.FirstPage,
                            contentDescription = "第一页",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            lastInteraction = System.currentTimeMillis()
                            vm.goTo((state.current - 1).coerceAtLeast(0))
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "上一页", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    IconButton(
                        onClick = {
                            lastInteraction = System.currentTimeMillis()
                            vm.goTo((state.current + 1).coerceAtMost(pages.lastIndex))
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "下一页", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    IconButton(
                        onClick = { lastInteraction = System.currentTimeMillis(); vm.goTo(pages.lastIndex) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            if (rtlFlow) Icons.Default.FirstPage else Icons.Default.LastPage,
                            contentDescription = "最后一页",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    TextButton(
                        onClick = {
                            lastInteraction = System.currentTimeMillis()
                            onDeletePage()
                        },
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            "删页",
                            color = Color(0xFFFFB74D),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    IconButton(
                        onClick = {
                            lastInteraction = System.currentTimeMillis()
                            onDeleteBook()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除书籍",
                            tint = Color(0xFFFF7A7A),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (reversePanel) "\u2066${pages.size}\u2069" else "\u2066${state.current + 1}\u2069",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    DotProgressSlider(
                        value = sliderValue,
                        maxValue = (pages.size - 1).coerceAtLeast(0).toFloat(),
                        enabled = pages.size > 1,
                        reverse = reversePanel,
                        onChange = { v ->
                            dragging = true
                            sliderValue = v
                            lastInteraction = System.currentTimeMillis()
                            if (state.settings.seekLivePreview) vm.goTo(v.toInt())
                        },
                        onChangeFinished = {
                            dragging = false
                            lastInteraction = System.currentTimeMillis()
                            vm.goTo(sliderValue.toInt())
                        },
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    )
                    Text(
                        if (reversePanel) "\u2066${state.current + 1}\u2069" else "\u2066${pages.size}\u2069",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                }
            }
            }
        }
    }
}

@Composable
private fun ThumbItem(
    container: AppContainer,
    book: BookEntity,
    page: PageEntity,
    width: androidx.compose.ui.unit.Dp,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val file by produceState<File?>(initialValue = null, page.index) {
        value = runCatching { container.pageStore.thumbnail(book, page, 240) }.getOrNull()
    }
    val border = if (selected) {
        Modifier.border(2.dp, Color(0xFFFFD166), RoundedCornerShape(4.dp))
    } else {
        Modifier
    }
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .then(border)
            .clickable(onClick = onClick),
    ) {
        if (file != null) {
            AsyncImage(
                model = file,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF333333)))
        }
    }
}

@Composable
private fun PasswordDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("需要密码") },
        text = {
            Column {
                Text("这个压缩包有密码，输入后会自动记住。")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    visualTransformation = if (visible) {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (visible) "隐藏密码" else "显示密码",
                            )
                        }
                    },
                    label = { Text("密码") },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (password.isNotBlank()) onConfirm(password) }) { Text("打开") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun JumpPageDialog(
    current: Int,
    total: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("跳转到页") },
        text = {
            Column {
                Text("共 $total 页，当前第 ${current + 1} 页", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { v ->
                        text = v.filter { it.isDigit() }.take(6)
                        error = null
                    },
                    label = { Text("页码（1-$total）") },
                    singleLine = true,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = text.toIntOrNull()
                if (n == null || n < 1 || n > total) {
                    error = "请输入 1 到 $total 之间的页码"
                } else {
                    onJump(n - 1)
                }
            }) { Text("跳转") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ResumeDialog(
    resumeIndex: Int,
    adjusted: Boolean,
    onResume: () -> Unit,
    onFirst: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onFirst,
        title = { Text("继续阅读？") },
        text = {
            Column {
                Text("上次读到第 ${resumeIndex + 1} 页。")
                if (adjusted) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "检测到页面有变化，已调整到最近的可用页。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onResume) { Text("续读") } },
        dismissButton = { TextButton(onClick = onFirst) { Text("从第一页开始") } },
    )
}

@Composable
private fun BookmarkDialog(
    bookmarks: List<BookmarkEntity>,
    onJump: (Int) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("书签") },
        text = {
            if (bookmarks.isEmpty()) {
                Text("还没有书签。点击顶部书签图标可添加当前页。")
            } else {
                Column(Modifier.height(300.dp)) {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth()) {
                        items(bookmarks) { bookmark ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onJump(bookmark.pageIndex) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "第 ${bookmark.pageIndex + 1} 页" + if (bookmark.note.isNotBlank()) " · ${bookmark.note}" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onDelete(bookmark.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "删除书签")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

/** 圆点进度条：比 M3 默认的竖条 thumb 更紧凑。 */
@androidx.compose.runtime.Composable
private fun DotProgressSlider(
    value: Float,
    maxValue: Float,
    enabled: Boolean,
    reverse: Boolean = false,
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
) {
    val activeColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    var widthPx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val thumbRadius = with(density) { 9.dp.toPx() }
    val trackHeight = with(density) { 6.dp.toPx() }
    fun valueAt(x: Float): Float {
        val inner = (widthPx - thumbRadius * 2f).coerceAtLeast(1f)
        val raw = ((x - thumbRadius) / inner).coerceIn(0f, 1f)
        return (if (reverse) 1f - raw else raw) * maxValue
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(enabled, maxValue) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onChange(valueAt(offset.x))
                    onChangeFinished()
                }
            }
            .pointerInput(enabled, maxValue) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { onChange(valueAt(it.x)) },
                    onDragEnd = { onChangeFinished() },
                    onDragCancel = { onChangeFinished() },
                ) { change, _ ->
                    change.consume()
                    onChange(valueAt(change.position.x))
                }
            },
    ) {
        val cy = size.height / 2f
        val left = thumbRadius
        val right = size.width - thumbRadius
        val trackW = (right - left).coerceAtLeast(1f)
        drawRoundRect(
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f),
            topLeft = Offset(left, cy - trackHeight / 2f),
            size = Size(trackW, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f),
        )
        val frac = if (maxValue > 0f) (value / maxValue).coerceIn(0f, 1f) else 0f
        val shown = if (reverse) 1f - frac else frac
        val cx = left + trackW * shown
        if (reverse) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(cx, cy - trackHeight / 2f),
                size = Size((right - cx).coerceAtLeast(0f), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
        } else {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(left, cy - trackHeight / 2f),
                size = Size((cx - left).coerceAtLeast(0f), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
        }
        drawCircle(color = androidx.compose.ui.graphics.Color.White, radius = thumbRadius, center = Offset(cx, cy))
        drawCircle(color = activeColor, radius = thumbRadius * 0.55f, center = Offset(cx, cy))
    }
}
/** 体积显示：GB/MB/KB 自适应（删除确认弹窗用）。 */
private fun readerFormatSize(bytes: Long): String {
    val gb = 1024.0 * 1024 * 1024
    val mb = 1024.0 * 1024
    return when {
        bytes >= gb -> String.format(java.util.Locale.getDefault(), "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(java.util.Locale.getDefault(), "%.1f MB", bytes / mb)
        else -> String.format(java.util.Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    }
}
