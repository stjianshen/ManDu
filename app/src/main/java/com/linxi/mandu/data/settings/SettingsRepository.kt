package com.linxi.mandu.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.manduDataStore: DataStore<Preferences> by preferencesDataStore("mandu_settings")

/** 阅读器/书架全部可配置项。 */
data class ReaderSettings(
    val launchMode: String = LaunchMode.LAST_READ,
    val openMode: String = OpenMode.RESUME,
    /** 上次停留的书架文件夹（null = 根书架）与滚动位置，冷启动恢复用。 */
    val lastShelfPath: String? = null,
    val lastShelfMode: String = ShelfViewMode.GRID,
    val lastShelfIndex: Int = 0,
    val lastShelfOffset: Int = 0,
    val shelfViewMode: String = ShelfViewMode.GRID,
    val shelfSort: String = ShelfSort.TITLE,
    val shelfSortDesc: Boolean = false,
    val packFirst: Boolean = true,
    val readingMode: String = ReadingMode.PAGE,
    val gridColumns: Int = 0, // 0 = 自动
    val gridSpacingDp: Int = 8,
    val listDensity: String = ListDensity.MEDIUM,
    val showProgressBadge: Boolean = true,
    val showReaderTopBar: Boolean = false,
    /** 阅读亮度：跟随系统，或用 [brightnessPercent] 独立覆盖。 */
    val brightnessMode: String = BrightnessMode.FOLLOW_SYSTEM,
    val brightnessPercent: Int = 80,
    val menuOpacityPercent: Int = 60,
    val themePalette: String = "DEFAULT",
    val panelFlow: String = "SAME",
    val zoneWidthMode: String = TouchZones.WIDTH_PV,
    val notchMode: String = "FULL",
    val splitWideHalfPage: Boolean = true,
    val splitWideThresholdPercent: Int = 25,
    val verticalPageGapDp: Int = 0,
    val verticalSplitWide: Boolean = false,
    val autoCropMargins: Boolean = false,
    val zoneTapHintEnabled: Boolean = true,
    val zoneTapHintMillis: Int = 800,
    /** 长按屏幕显示 11 个触摸区；可关闭，避免误触/遮挡。 */
    val zoneLongPressHintEnabled: Boolean = true,
    val imageAnchor: String = "CENTER",
    val pageAnimation: String = "SLIDE_H",
    val readingDirection: String = ReadingDirection.RTL,
    val fitMode: String = FitMode.FIT_WIDTH,
    /** 竖屏/横屏各自的对齐方式；未设置时回落到 fitMode。 */
    val fitModePortrait: String = FitMode.FIT_WIDTH,
    val fitModeLandscape: String = FitMode.FIT_WIDTH,
    val rotationMode: String = RotationMode.FOLLOW_SYSTEM,
    val autoRotateThresholdPercent: Int = 5,
    val gifMode: String = GifMode.ANIMATED,
    val preloadCount: Int = 1,
    val pageCacheMb: Int = 512,
    val rememberPasswords: Boolean = true,
    val progressPanelPageCount: Int = 21, // 以当前页为中心显示多少页
    val progressPanelAutoHideSeconds: Int = 0, // 0 = 常驻，默认不自动隐藏
    val thumbStripLinkage: Boolean = false,
    val seekLivePreview: Boolean = false,
    val touchZones: String = TouchZones.DEFAULT,
    /** 首次启动引导是否已看过；看过后不再自动弹。 */
    val onboardingDone: Boolean = false,
) {
    fun fitModeFor(landscape: Boolean): String =
        if (landscape) fitModeLandscape else fitModePortrait
}

object LaunchMode {
    const val SHELF = "SHELF"
    const val LAST_READ = "LAST_READ"
}

object OpenMode {
    const val ASK = "ASK"
    const val RESUME = "RESUME"
    const val FIRST = "FIRST"
}

object ShelfViewMode {
    const val GRID = "GRID"
    const val LIST = "LIST"
}

object ShelfSort {
    const val TITLE = "TITLE"
    const val MODIFIED = "MODIFIED"
    const val ADDED = "ADDED"
    const val SIZE = "SIZE"
    const val LAST_READ = "LAST_READ"
    const val RANDOM = "RANDOM"
}

object ReadingMode {
    const val PAGE = "PAGE"
    const val VERTICAL = "VERTICAL"
    const val HORIZONTAL = "HORIZONTAL"
}

/** 阅读器亮度：跟随系统 / 独立百分比。 */
object BrightnessMode {
    const val FOLLOW_SYSTEM = "FOLLOW_SYSTEM"
    const val CUSTOM = "CUSTOM"
}

object ListDensity {
    const val SMALL = "SMALL"
    const val MEDIUM = "MEDIUM"
    const val LARGE = "LARGE"
}

object ReadingDirection {
    const val RTL = "RTL"
    const val LTR = "LTR"
}

object FitMode {
    const val FIT_WIDTH = "FIT_WIDTH"
    const val FIT_HEIGHT = "FIT_HEIGHT"
    const val ORIGINAL = "ORIGINAL"
    const val SMART = "SMART"
}

object RotationMode {
    const val FOLLOW_SYSTEM = "FOLLOW_SYSTEM"
    const val PORTRAIT = "PORTRAIT"
    const val LANDSCAPE = "LANDSCAPE"
    const val LANDSCAPE_FLIP = "LANDSCAPE_FLIP"
    const val AUTO_BY_RATIO = "AUTO_BY_RATIO"
}

object GifMode {
    const val ANIMATED = "ANIMATED"
    const val STATIC = "STATIC"
}

/** 阅读页刘海屏处理：FULL=画面延伸到刘海两侧；SAFE=刘海区域留黑，画面从刘海下方开始。 */
object NotchMode {
    const val FULL = "FULL"
    const val SAFE = "SAFE"
}

/** 触摸分区动作。 */
object ZoneAction {
    const val NONE = "NONE"
    const val PREV = "PREV"
    const val NEXT = "NEXT"
    const val PREV_BOOK = "PREV_BOOK"
    const val NEXT_BOOK = "NEXT_BOOK"
    const val MENU = "MENU"
    const val PANEL = "PANEL"
    const val BRIGHT_UP = "BRIGHT_UP"
    const val BRIGHT_DOWN = "BRIGHT_DOWN"
    const val FIT_WIDTH = "FIT_WIDTH"
    const val FIT_HEIGHT = "FIT_HEIGHT"
    const val GO_SHELF = "GO_SHELF"
    const val PAGE_NEXT_2 = "PAGE_NEXT_2"
    const val PAGE_PREV_2 = "PAGE_PREV_2"
    const val PAGE_NEXT_5 = "PAGE_NEXT_5"
    const val PAGE_PREV_5 = "PAGE_PREV_5"
    const val PAGE_NEXT_10 = "PAGE_NEXT_10"
    const val PAGE_PREV_10 = "PAGE_PREV_10"
    const val ROTATE_TOGGLE = "ROTATE_TOGGLE"
    const val SCREEN_DEFAULT = "SCREEN_DEFAULT"
    const val FILE_BROWSER = "FILE_BROWSER"
}

/**
 * 3x3 分区默认映射（行优先，9 个 token）：
 * 左上 PREV / 上中 MENU / 右上 NEXT
 * 左中 PREV / 中央 MENU / 右中 NEXT
 * 左下 PREV / 下中 PANEL（进度面板）/ 右下 NEXT
 */
object TouchZones {
    data class ZoneRegion(
        val id: Int,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    )

    const val WIDTH_PV = "PV"
    const val WIDTH_EQUAL = "EQUAL"
    const val WIDTH_WIDE_SIDES = "WIDE_SIDES"

    fun widthOptions(): List<Pair<String, String>> = listOf(
        WIDTH_PV to "PV 布局（实测 28% / 44% / 28%）",
        WIDTH_WIDE_SIDES to "两侧更宽（32% / 36% / 32%）",
        WIDTH_EQUAL to "三列等宽",
    )

    // 依据 PV 截图的网格线实测（相对可用画面高度）
    private const val ROW1 = 0.164f
    private const val ROW2 = 0.421f
    private const val ROW3 = 0.608f
    private const val ROW4 = 0.835f
    private const val BOTTOM = 0.999f

    private fun columns(widthMode: String): Pair<Float, Float> = when (widthMode) {
        WIDTH_WIDE_SIDES -> 0.32f to 0.68f
        WIDTH_EQUAL -> 1f / 3f to 2f / 3f
        else -> 0.279f to 0.721f
    }

    /**
     * 11 个区域：
     * 顶部 3 格；中带左/右各 1 大格，中列分 2 格；
     * 其下只有中列 1 格（我的书柜），两侧留空；
     * 底部 3 格。
     */
    fun regions(widthMode: String = WIDTH_PV): List<ZoneRegion> {
        val (right1, left2) = columns(widthMode)
        return listOf(
            ZoneRegion(0, 0f, 0f, right1, ROW1),
            ZoneRegion(1, right1, 0f, left2, ROW1),
            ZoneRegion(2, left2, 0f, 1f, ROW1),
            ZoneRegion(3, 0f, ROW1, right1, ROW4),
            ZoneRegion(4, right1, ROW1, left2, ROW2),
            ZoneRegion(5, right1, ROW2, left2, ROW3),
            ZoneRegion(6, left2, ROW1, 1f, ROW4),
            ZoneRegion(7, right1, ROW3, left2, ROW4),
            ZoneRegion(8, 0f, ROW4, right1, BOTTOM),
            ZoneRegion(9, right1, ROW4, left2, BOTTOM),
            ZoneRegion(10, left2, ROW4, 1f, BOTTOM),
        )
    }

    val COUNT = 11

    val DEFAULT: String = listOf(
        ZoneAction.FIT_WIDTH, ZoneAction.FILE_BROWSER, ZoneAction.FIT_HEIGHT,
        ZoneAction.NEXT,
        ZoneAction.SCREEN_DEFAULT, ZoneAction.MENU,
        ZoneAction.PREV,
        ZoneAction.GO_SHELF,
        ZoneAction.NEXT_BOOK, ZoneAction.PANEL, ZoneAction.PREV_BOOK,
    ).joinToString(",")

    fun parse(encoded: String): List<String> {
        // 不再兼容历史 token 数量/顺序；旧配置由 zone_layout_version 重置
        val tokens = encoded.split(',').map { it.trim() }
        return if (tokens.size == COUNT) tokens else DEFAULT.split(',')
    }

    fun regionAt(x: Float, y: Float, w: Int, h: Int, rtl: Boolean, widthMode: String = WIDTH_PV): Int {
        if (w <= 0 || h <= 0) return 9
        val nx = (x / w).coerceIn(0f, 0.9999f)
        val ny = (y / h).coerceIn(0f, 0.9999f)
        return regions(widthMode).firstOrNull { r ->
            nx >= r.left && nx < r.right && ny >= r.top && ny < r.bottom
        }?.id ?: -1
    }
}
class SettingsRepository(private val context: Context) {

    /** 应用级写盘 scope：书架离开组合/暂停时也要落盘，不能跟 UI coroutine 一起被取消。 */
    private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: Flow<ReaderSettings> = context.manduDataStore.data.map { p ->
        ReaderSettings(
            launchMode = p[Keys.LAUNCH_MODE] ?: LaunchMode.LAST_READ,
            lastShelfPath = p[Keys.LAST_SHELF_PATH]?.takeIf { it.isNotBlank() },
            lastShelfMode = p[Keys.LAST_SHELF_MODE] ?: ShelfViewMode.GRID,
            lastShelfIndex = (p[Keys.LAST_SHELF_INDEX] ?: 0).coerceAtLeast(0),
            lastShelfOffset = (p[Keys.LAST_SHELF_OFFSET] ?: 0).coerceAtLeast(0),
            openMode = (p[Keys.OPEN_MODE] ?: OpenMode.RESUME).let {
                if (it == OpenMode.ASK) OpenMode.RESUME else it
            },
            shelfViewMode = p[Keys.SHELF_VIEW_MODE] ?: ShelfViewMode.GRID,
            shelfSort = p[Keys.SHELF_SORT] ?: ShelfSort.TITLE,
            shelfSortDesc = p[Keys.SHELF_SORT_DESC] ?: false,
            packFirst = p[Keys.PACK_FIRST] ?: true,
            readingMode = p[Keys.READING_MODE] ?: ReadingMode.PAGE,
            gridColumns = p[Keys.GRID_COLUMNS] ?: 0,
            gridSpacingDp = p[Keys.GRID_SPACING] ?: 8,
            listDensity = p[Keys.LIST_DENSITY] ?: ListDensity.MEDIUM,
            showProgressBadge = p[Keys.SHOW_PROGRESS] ?: true,
            showReaderTopBar = p[Keys.SHOW_READER_TOP_BAR] ?: false,
            brightnessMode = p[Keys.BRIGHTNESS_MODE] ?: BrightnessMode.FOLLOW_SYSTEM,
            brightnessPercent = (p[Keys.BRIGHTNESS_PERCENT] ?: 80).coerceIn(1, 100),
            menuOpacityPercent = p[Keys.MENU_OPACITY] ?: 60,
            themePalette = p[Keys.THEME_PALETTE] ?: "DEFAULT",
            panelFlow = p[Keys.PANEL_FLOW] ?: "SAME",
            zoneWidthMode = p[Keys.ZONE_WIDTH_MODE].let { saved ->
                if (saved == TouchZones.WIDTH_WIDE_SIDES || saved == TouchZones.WIDTH_EQUAL) saved
                else TouchZones.WIDTH_PV
            },
            notchMode = p[Keys.NOTCH_MODE] ?: "FULL",
            splitWideHalfPage = p[Keys.SPLIT_WIDE_HALF] ?: true,
            splitWideThresholdPercent = p[Keys.SPLIT_WIDE_THRESHOLD] ?: 25,
            verticalPageGapDp = p[Keys.VERTICAL_PAGE_GAP] ?: 0,
            verticalSplitWide = p[Keys.VERTICAL_SPLIT_WIDE] ?: false,
            autoCropMargins = p[Keys.AUTO_CROP_MARGINS] ?: false,
            zoneTapHintEnabled = p[Keys.ZONE_TAP_HINT] ?: true,
            zoneTapHintMillis = p[Keys.ZONE_TAP_HINT_MILLIS] ?: 800,
            zoneLongPressHintEnabled = p[Keys.ZONE_LONG_PRESS_HINT] ?: true,
            imageAnchor = p[Keys.IMAGE_ANCHOR] ?: "CENTER",
            pageAnimation = p[Keys.PAGE_ANIMATION] ?: "SLIDE_H",
            readingDirection = p[Keys.READING_DIRECTION] ?: ReadingDirection.RTL,
            fitMode = p[Keys.FIT_MODE] ?: FitMode.FIT_WIDTH,
            fitModePortrait = p[Keys.FIT_MODE_PORTRAIT] ?: p[Keys.FIT_MODE] ?: FitMode.FIT_WIDTH,
            fitModeLandscape = p[Keys.FIT_MODE_LANDSCAPE] ?: p[Keys.FIT_MODE] ?: FitMode.FIT_WIDTH,
            rotationMode = p[Keys.ROTATION_MODE] ?: RotationMode.FOLLOW_SYSTEM,
            autoRotateThresholdPercent = p[Keys.AUTO_ROTATE_THRESHOLD] ?: 5,
            gifMode = p[Keys.GIF_MODE] ?: GifMode.ANIMATED,
            preloadCount = p[Keys.PRELOAD_COUNT] ?: 1,
            pageCacheMb = p[Keys.PAGE_CACHE_MB] ?: 512,
            rememberPasswords = p[Keys.REMEMBER_PASSWORDS] ?: true,
            progressPanelPageCount = p[Keys.PANEL_PAGE_COUNT] ?: 21,
            progressPanelAutoHideSeconds = p[Keys.PANEL_AUTOHIDE_V2] ?: 0,
            thumbStripLinkage = p[Keys.THUMB_LINKAGE] ?: false,
            seekLivePreview = p[Keys.SEEK_LIVE_PREVIEW] ?: false,
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            touchZones = if ((p[Keys.ZONE_LAYOUT_VERSION] ?: 0) < 2) {
                TouchZones.DEFAULT
            } else {
                p[Keys.TOUCH_ZONES] ?: TouchZones.DEFAULT
            },
        )
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.manduDataStore.edit(block)
    }

    suspend fun setLaunchMode(value: String) = edit { it[Keys.LAUNCH_MODE] = value }

    /** [setLastShelf] 的 fire-and-forget 版本，供 UI 生命周期回调使用。 */
    fun persistLastShelf(path: String?, mode: String, index: Int, offset: Int) {
        writeScope.launch { setLastShelf(path, mode, index, offset) }
    }

    /** 记录书架当前文件夹与滚动位置，供下次冷启动恢复（path=null 表示根书架）。 */
    suspend fun setLastShelf(path: String?, mode: String, index: Int, offset: Int) = edit {
        if (path.isNullOrBlank()) {
            it.remove(Keys.LAST_SHELF_PATH)
        } else {
            it[Keys.LAST_SHELF_PATH] = path
        }
        it[Keys.LAST_SHELF_MODE] = mode
        it[Keys.LAST_SHELF_INDEX] = index.coerceAtLeast(0)
        it[Keys.LAST_SHELF_OFFSET] = offset.coerceAtLeast(0)
    }
    suspend fun setOpenMode(value: String) = edit { it[Keys.OPEN_MODE] = value }
    suspend fun setShelfViewMode(value: String) = edit { it[Keys.SHELF_VIEW_MODE] = value }
    suspend fun setShelfSort(value: String) = edit { it[Keys.SHELF_SORT] = value }
    suspend fun setShelfSortDesc(value: Boolean) = edit { it[Keys.SHELF_SORT_DESC] = value }
    suspend fun setPackFirst(value: Boolean) = edit { it[Keys.PACK_FIRST] = value }
    suspend fun setReadingMode(value: String) = edit { it[Keys.READING_MODE] = value }

    suspend fun setGridColumns(value: Int) = edit { it[Keys.GRID_COLUMNS] = value }
    suspend fun setGridSpacing(value: Int) = edit { it[Keys.GRID_SPACING] = value }
    suspend fun setListDensity(value: String) = edit { it[Keys.LIST_DENSITY] = value }
    suspend fun setShowProgressBadge(value: Boolean) = edit { it[Keys.SHOW_PROGRESS] = value }

    suspend fun setShowReaderTopBar(value: Boolean) = edit { it[Keys.SHOW_READER_TOP_BAR] = value }

    suspend fun setBrightnessMode(value: String) = edit {
        it[Keys.BRIGHTNESS_MODE] = if (value == BrightnessMode.CUSTOM) value else BrightnessMode.FOLLOW_SYSTEM
    }

    suspend fun setBrightnessPercent(value: Int) = edit {
        it[Keys.BRIGHTNESS_PERCENT] = value.coerceIn(1, 100)
    }

    suspend fun setMenuOpacity(value: Int) = edit { it[Keys.MENU_OPACITY] = value.coerceIn(20, 100) }

    suspend fun setThemePalette(value: String) = edit { it[Keys.THEME_PALETTE] = value }

    suspend fun setPanelFlow(value: String) = edit { it[Keys.PANEL_FLOW] = value }

    suspend fun setZoneWidthMode(value: String) = edit { it[Keys.ZONE_WIDTH_MODE] = value }

    suspend fun setNotchMode(value: String) = edit { it[Keys.NOTCH_MODE] = value }

    suspend fun setSplitWideHalfPage(value: Boolean) = edit { it[Keys.SPLIT_WIDE_HALF] = value }

    suspend fun setSplitWideThreshold(value: Int) = edit { it[Keys.SPLIT_WIDE_THRESHOLD] = value }


    suspend fun setVerticalPageGap(value: Int) = edit { it[Keys.VERTICAL_PAGE_GAP] = value.coerceIn(0, 24) }

    suspend fun setVerticalSplitWide(value: Boolean) = edit { it[Keys.VERTICAL_SPLIT_WIDE] = value }

    suspend fun setAutoCropMargins(value: Boolean) = edit { it[Keys.AUTO_CROP_MARGINS] = value }

    suspend fun setZoneTapHint(value: Boolean) = edit { it[Keys.ZONE_TAP_HINT] = value }

    suspend fun setZoneTapHintMillis(value: Int) = edit { it[Keys.ZONE_TAP_HINT_MILLIS] = value.coerceIn(50, 5000) }

    suspend fun setZoneLongPressHint(value: Boolean) = edit { it[Keys.ZONE_LONG_PRESS_HINT] = value }

    suspend fun setImageAnchor(value: String) = edit { it[Keys.IMAGE_ANCHOR] = value }

    suspend fun setPageAnimation(value: String) = edit { it[Keys.PAGE_ANIMATION] = value }
    suspend fun setReadingDirection(value: String) = edit { it[Keys.READING_DIRECTION] = value }

    suspend fun setFitMode(value: String) = edit { it[Keys.FIT_MODE] = value }

    suspend fun setFitModeFor(landscape: Boolean, value: String) = edit {
        it[Keys.FIT_MODE] = value
        if (landscape) it[Keys.FIT_MODE_LANDSCAPE] = value else it[Keys.FIT_MODE_PORTRAIT] = value
    }
    suspend fun setRotationMode(value: String) = edit { it[Keys.ROTATION_MODE] = value }
    suspend fun setAutoRotateThreshold(value: Int) = edit { it[Keys.AUTO_ROTATE_THRESHOLD] = value }
    suspend fun setGifMode(value: String) = edit { it[Keys.GIF_MODE] = value }
    suspend fun setPreloadCount(value: Int) = edit { it[Keys.PRELOAD_COUNT] = value }
    suspend fun setPageCacheMb(value: Int) = edit { it[Keys.PAGE_CACHE_MB] = value }
    suspend fun setRememberPasswords(value: Boolean) = edit { it[Keys.REMEMBER_PASSWORDS] = value }
    suspend fun setPanelPageCount(value: Int) = edit { it[Keys.PANEL_PAGE_COUNT] = value }
    suspend fun setPanelAutoHide(value: Int) = edit { it[Keys.PANEL_AUTOHIDE_V2] = value }
    suspend fun setThumbStripLinkage(value: Boolean) = edit { it[Keys.THUMB_LINKAGE] = value }
    suspend fun setSeekLivePreview(value: Boolean) = edit { it[Keys.SEEK_LIVE_PREVIEW] = value }
    suspend fun setOnboardingDone(value: Boolean) = edit { it[Keys.ONBOARDING_DONE] = value }
    suspend fun setTouchZones(value: String) = edit {
        it[Keys.TOUCH_ZONES] = value
        it[Keys.ZONE_LAYOUT_VERSION] = 2
    }

    private object Keys {
        val LAUNCH_MODE = stringPreferencesKey("launch_mode")
        val OPEN_MODE = stringPreferencesKey("open_mode")
        val LAST_SHELF_PATH = stringPreferencesKey("last_shelf_path")
        val LAST_SHELF_MODE = stringPreferencesKey("last_shelf_mode")
        val LAST_SHELF_INDEX = intPreferencesKey("last_shelf_index")
        val LAST_SHELF_OFFSET = intPreferencesKey("last_shelf_offset")
        val SHELF_VIEW_MODE = stringPreferencesKey("shelf_view_mode")
        val SHELF_SORT = stringPreferencesKey("shelf_sort")
        val SHELF_SORT_DESC = booleanPreferencesKey("shelf_sort_desc")
        val PACK_FIRST = booleanPreferencesKey("pack_first")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_SPACING = intPreferencesKey("grid_spacing")
        val LIST_DENSITY = stringPreferencesKey("list_density")
        val SHOW_PROGRESS = booleanPreferencesKey("show_progress")
        val SHOW_READER_TOP_BAR = booleanPreferencesKey("show_reader_top_bar")
        val BRIGHTNESS_MODE = stringPreferencesKey("brightness_mode")
        val BRIGHTNESS_PERCENT = intPreferencesKey("brightness_percent")
        val MENU_OPACITY = intPreferencesKey("menu_opacity")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val PANEL_FLOW = stringPreferencesKey("panel_flow")
        val ZONE_WIDTH_MODE = stringPreferencesKey("zone_width_mode")
        val NOTCH_MODE = stringPreferencesKey("notch_mode")
        val SPLIT_WIDE_HALF = booleanPreferencesKey("split_wide_half")
        val SPLIT_WIDE_THRESHOLD = intPreferencesKey("split_wide_threshold")
        val VERTICAL_PAGE_GAP = intPreferencesKey("vertical_page_gap")
        val VERTICAL_SPLIT_WIDE = booleanPreferencesKey("vertical_split_wide")
        val AUTO_CROP_MARGINS = booleanPreferencesKey("auto_crop_margins")
        val ZONE_TAP_HINT = booleanPreferencesKey("zone_tap_hint")
        val ZONE_TAP_HINT_MILLIS = intPreferencesKey("zone_tap_hint_millis")
        val ZONE_LONG_PRESS_HINT = booleanPreferencesKey("zone_long_press_hint")
        val IMAGE_ANCHOR = stringPreferencesKey("image_anchor")
        val PAGE_ANIMATION = stringPreferencesKey("page_animation")
        val READING_DIRECTION = stringPreferencesKey("reading_direction")
        val FIT_MODE = stringPreferencesKey("fit_mode")
        val FIT_MODE_PORTRAIT = stringPreferencesKey("fit_mode_portrait")
        val FIT_MODE_LANDSCAPE = stringPreferencesKey("fit_mode_landscape")
        val ROTATION_MODE = stringPreferencesKey("rotation_mode")
        val AUTO_ROTATE_THRESHOLD = intPreferencesKey("auto_rotate_threshold")
        val GIF_MODE = stringPreferencesKey("gif_mode")
        val PRELOAD_COUNT = intPreferencesKey("preload_count")
        val PAGE_CACHE_MB = intPreferencesKey("page_cache_mb")
        val REMEMBER_PASSWORDS = booleanPreferencesKey("remember_passwords")
        val PANEL_PAGE_COUNT = intPreferencesKey("panel_page_count")
        val PANEL_AUTOHIDE = intPreferencesKey("panel_autohide")
        val PANEL_AUTOHIDE_V2 = intPreferencesKey("panel_autohide_v2")
        val THUMB_LINKAGE = booleanPreferencesKey("thumb_linkage")
        val SEEK_LIVE_PREVIEW = booleanPreferencesKey("seek_live_preview")
        val TOUCH_ZONES = stringPreferencesKey("touch_zones")
        val ZONE_LAYOUT_VERSION = intPreferencesKey("zone_layout_version")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
