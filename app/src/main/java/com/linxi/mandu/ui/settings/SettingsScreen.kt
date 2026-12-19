package com.linxi.mandu.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linxi.mandu.AppContainer
import com.linxi.mandu.data.db.ArchiveSecretEntity
import com.linxi.mandu.data.settings.BrightnessMode
import com.linxi.mandu.data.settings.FitMode
import com.linxi.mandu.data.settings.GifMode
import com.linxi.mandu.data.settings.LaunchMode
import com.linxi.mandu.data.settings.ListDensity
import com.linxi.mandu.data.settings.NotchMode
import com.linxi.mandu.data.settings.OpenMode
import com.linxi.mandu.data.settings.ReadingDirection
import com.linxi.mandu.data.settings.ReadingMode
import com.linxi.mandu.data.settings.ReaderSettings
import com.linxi.mandu.data.settings.RotationMode
import com.linxi.mandu.data.settings.ShelfSort
import com.linxi.mandu.data.settings.ShelfViewMode
import com.linxi.mandu.data.settings.TouchZones
import com.linxi.mandu.data.settings.ZoneAction
import com.linxi.mandu.ui.theme.ThemePalettes
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit, initialSection: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(ReaderSettings())

    var optionDialog by remember { mutableStateOf<OptionDialog?>(null) }
    var showPasswordManager by remember { mutableStateOf(false) }
    var editingZone by remember { mutableStateOf<Int?>(null) }
    var openSection by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(initialSection) }
    androidx.activity.compose.BackHandler(enabled = openSection != null) { openSection = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(openSection ?: "设置") },
                navigationIcon = {
                    IconButton(onClick = { if (openSection != null) openSection = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            if (openSection == null) {
                item { Spacer(Modifier.height(8.dp)) }
                item { ClickRow("阅读", "亮度、阅读模式、方向、缩放、旋转、宽图、裁边、预加载") { openSection = "阅读" } }
                item { ClickRow("书架", "视图、排序、网格列数/间距、列表密度") { openSection = "书架" } }
                item { ClickRow("外观", "主题、顶栏、刘海屏、菜单透明度") { openSection = "外观" } }
                item { ClickRow("操作与面板", "触摸分区、点击/长按提示、进度面板行为") { openSection = "操作与面板" } }
                item { ClickRow("通用", "启动、打开方式、密码、清理失效书目") { openSection = "通用" } }
            }
            if (openSection == "外观") {
                item {
                    OptionRow("主题配色", ThemePalettes.label(settings.themePalette)) {
                        optionDialog = OptionDialog(
                            "主题配色",
                            ThemePalettes.all,
                            settings.themePalette,
                        ) { v -> scope.launch { container.settings.setThemePalette(v) } }
                    }
                }
                item {
                    SwitchRow("显示阅读器顶栏（标题/页码）", settings.showReaderTopBar) {
                        scope.launch { container.settings.setShowReaderTopBar(it) }
                    }
                }
                item {
                    OptionRow(
                        "阅读页刘海屏",
                        if (settings.notchMode == NotchMode.SAFE) "限制高度（刘海区域黑色）" else "全屏（延伸到刘海两侧）",
                    ) {
                        optionDialog = OptionDialog(
                            "阅读页刘海屏",
                            listOf(
                                NotchMode.FULL to "全屏（延伸到刘海两侧）",
                                NotchMode.SAFE to "限制高度（刘海区域黑色）",
                            ),
                            settings.notchMode,
                        ) { v -> scope.launch { container.settings.setNotchMode(v) } }
                    }
                }
                item {
                    OptionRow("菜单透明度", "${settings.menuOpacityPercent}%") {
                        optionDialog = OptionDialog(
                            "菜单透明度",
                            listOf(10, 20, 30, 45, 60, 75, 90, 100).map { "$it%" to "$it%" },
                            "${settings.menuOpacityPercent}%",
                        ) { v -> scope.launch { container.settings.setMenuOpacity(v.substringBefore("%").toIntOrNull() ?: 60) } }
                    }
                }
            }
            if (openSection == "书架") {
            item {
                SwitchRow("显示阅读进度", settings.showProgressBadge) {
                    scope.launch { container.settings.setShowProgressBadge(it) }
                }
            }
            item {
                OptionRow("视图", if (settings.shelfViewMode == ShelfViewMode.GRID) "网格" else "列表") {
                    optionDialog = OptionDialog(
                        "视图",
                        listOf(ShelfViewMode.GRID to "网格", ShelfViewMode.LIST to "列表"),
                        settings.shelfViewMode,
                    ) { v -> scope.launch { container.settings.setShelfViewMode(v) } }
                }
            }
            item {
                OptionRow("排序", sortLabel(settings.shelfSort)) {
                    optionDialog = OptionDialog(
                        "排序",
                        listOf(
                            ShelfSort.TITLE to "标题",
                            ShelfSort.MODIFIED to "修改时间",
                            ShelfSort.ADDED to "添加时间",
                            ShelfSort.SIZE to "大小",
                            ShelfSort.LAST_READ to "最近阅读",
                            ShelfSort.RANDOM to "随机",
                        ),
                        settings.shelfSort,
                    ) { v -> scope.launch { container.settings.setShelfSort(v) } }
                }
            }
            if (settings.shelfViewMode == ShelfViewMode.GRID) {
            item {
                OptionRow("网格列数", if (settings.gridColumns <= 0) "自动" else "${settings.gridColumns} 列") {
                    optionDialog = OptionDialog(
                        "网格列数",
                        listOf(0 to "自动", 3 to "3 列", 4 to "4 列", 5 to "5 列", 6 to "6 列", 7 to "7 列", 8 to "8 列", 9 to "9 列")
                            .map { (n, label) -> n.toString() to label },
                        settings.gridColumns.toString(),
                    ) { v -> scope.launch { container.settings.setGridColumns(v.toIntOrNull() ?: 0) } }
                }
            }
            item {
                OptionRow("网格间距", "${settings.gridSpacingDp} dp") {
                    optionDialog = OptionDialog(
                        "网格间距",
                        listOf(4, 6, 8, 10, 12, 16).map { "$it dp" to "$it dp" },
                        "${settings.gridSpacingDp} dp",
                    ) { v -> scope.launch { container.settings.setGridSpacing(v.substringBefore(" ").toIntOrNull() ?: 8) } }
                }
            }
            }
            if (settings.shelfViewMode == ShelfViewMode.LIST) {
            item {
                OptionRow("列表密度", listDensityLabel(settings.listDensity)) {
                    optionDialog = OptionDialog(
                        "列表密度",
                        listOf(ListDensity.SMALL to "小", ListDensity.MEDIUM to "中", ListDensity.LARGE to "大"),
                        settings.listDensity,
                    ) { v -> scope.launch { container.settings.setListDensity(v) } }
                }
            }
            }

            }

            if (openSection == "阅读") {
            item {
                OptionRow(
                    "阅读亮度",
                    if (settings.brightnessMode == BrightnessMode.FOLLOW_SYSTEM) {
                        "跟随系统"
                    } else {
                        "独立调节 · ${settings.brightnessPercent}%"
                    },
                ) {
                    optionDialog = OptionDialog(
                        "阅读亮度",
                        listOf(
                            BrightnessMode.FOLLOW_SYSTEM to "跟随系统",
                            BrightnessMode.CUSTOM to "独立调节",
                        ),
                        settings.brightnessMode,
                    ) { v -> scope.launch { container.settings.setBrightnessMode(v) } }
                }
            }
            if (settings.brightnessMode == BrightnessMode.CUSTOM) {
                item {
                    BrightnessSliderRow(settings.brightnessPercent) { percent ->
                        scope.launch { container.settings.setBrightnessPercent(percent) }
                    }
                }
            }
            item {
                OptionRow("阅读模式", readingModeLabel(settings.readingMode)) {
                    optionDialog = OptionDialog(
                        "阅读模式",
                        listOf(
                            ReadingMode.PAGE to "页模式（左右翻页）",
                            ReadingMode.VERTICAL to "垂直卷动",
                            ReadingMode.HORIZONTAL to "水平卷动",
                        ),
                        settings.readingMode,
                    ) { v -> scope.launch { container.settings.setReadingMode(v) } }
                }
            }
            item {
                SwitchRow("宽图半页浏览（单页模式）", settings.splitWideHalfPage) {
                    scope.launch { container.settings.setSplitWideHalfPage(it) }
                }
            }
            if (settings.splitWideHalfPage) {
                item {
                    OptionRow("宽图切半阈值", "${settings.splitWideThresholdPercent}%") {
                        optionDialog = OptionDialog(
                            "宽图切半阈值",
                            listOf("10" to "10%", "25" to "25%", "50" to "50%"),
                            settings.splitWideThresholdPercent.toString(),
                        ) { v -> scope.launch { container.settings.setSplitWideThreshold(v.toIntOrNull() ?: 25) } }
                    }
                }
            }
            item {
                OptionRow("阅读方向", if (settings.readingDirection == ReadingDirection.RTL) "从右到左（日漫）" else "从左到右") {
                    optionDialog = OptionDialog(
                        "阅读方向",
                        listOf(ReadingDirection.RTL to "从右到左（日漫）", ReadingDirection.LTR to "从左到右"),
                        settings.readingDirection,
                    ) { v -> scope.launch { container.settings.setReadingDirection(v) } }
                }
            }
            item {
                OptionRow("进度条方向", if (settings.panelFlow == "SAME") "跟随阅读方向" else "与阅读方向相反") {
                    optionDialog = OptionDialog(
                        "进度条方向",
                        listOf("SAME" to "跟随阅读方向（同开页方向）", "OPPOSITE" to "与阅读方向相反"),
                        settings.panelFlow,
                    ) { v -> scope.launch { container.settings.setPanelFlow(v) } }
                }
            }
            item {
                OptionRow("纵向页间距", if (settings.verticalPageGapDp <= 0) "无缝" else "${settings.verticalPageGapDp} dp") {
                    optionDialog = OptionDialog(
                        "纵向页间距",
                        listOf("0" to "无缝", "4" to "4 dp", "8" to "8 dp", "12" to "12 dp"),
                        settings.verticalPageGapDp.toString(),
                    ) { v -> scope.launch { container.settings.setVerticalPageGap(v.toIntOrNull() ?: 0) } }
                }
            }
            item {
                SwitchRow("自动裁白边（逐页检测）", settings.autoCropMargins) {
                    scope.launch { container.settings.setAutoCropMargins(it) }
                }
            }
            item {
                SwitchRow("纵向宽图上下拆分（仅文件夹漫画）", settings.verticalSplitWide) {
                    scope.launch { container.settings.setVerticalSplitWide(it) }
                }
            }
            item {
                OptionRow("图片对齐锚点", imageAnchorLabel(settings.imageAnchor)) {
                    optionDialog = OptionDialog(
                        "图片对齐锚点",
                        listOf(
                            "CENTER" to "页面中心（默认）",
                            "LEFT" to "左对齐（看左半）",
                            "RIGHT" to "右对齐（看右半）",
                            "TOP" to "顶部对齐（看上半）",
                            "BOTTOM" to "底部对齐（看下半）",
                            "FLOW" to "按阅读方向（日漫右对齐）",
                        ),
                        settings.imageAnchor,
                    ) { v -> scope.launch { container.settings.setImageAnchor(v) } }
                }
            }
            item {
                OptionRow("翻页动画", com.linxi.mandu.ui.reader.PageAnimations.label(settings.pageAnimation)) {
                    optionDialog = OptionDialog(
                        "翻页动画",
                        com.linxi.mandu.ui.reader.PageAnimations.options,
                        settings.pageAnimation,
                    ) { v -> scope.launch { container.settings.setPageAnimation(v) } }
                }
            }
            item {
                val landscapeNow = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
                OptionRow("缩放对齐", fitLabel(settings.fitModeFor(landscapeNow))) {
                    optionDialog = OptionDialog(
                        "缩放对齐",
                        listOf(
                            FitMode.FIT_WIDTH to "对齐宽度",
                            FitMode.FIT_HEIGHT to "对齐高度",
                            FitMode.ORIGINAL to "原始尺寸",
                            FitMode.SMART to "智能（短边适应）",
                        ),
                        settings.fitMode,
                    ) { v -> scope.launch { container.settings.setFitModeFor(landscapeNow, v) } }
                }
            }
            item {
                OptionRow("旋转", rotationLabel(settings.rotationMode)) {
                    optionDialog = OptionDialog(
                        "旋转",
                        listOf(
                            RotationMode.FOLLOW_SYSTEM to "跟随系统",
                            RotationMode.PORTRAIT to "锁定竖屏",
                            RotationMode.LANDSCAPE to "锁定横屏",
                            RotationMode.LANDSCAPE_FLIP to "锁定横屏（180°翻转）",
                            RotationMode.AUTO_BY_RATIO to "按页面比例自动（只旋转图片）",
                        ),
                        settings.rotationMode,
                    ) { v -> scope.launch { container.settings.setRotationMode(v) } }
                }
            }
            item {
                OptionRow("自动切换阈值", "${settings.autoRotateThresholdPercent}%") {
                    optionDialog = OptionDialog(
                        "自动切换阈值",
                        listOf("3" to "3%", "5" to "5%", "10" to "10%"),
                        settings.autoRotateThresholdPercent.toString(),
                    ) { v -> scope.launch { container.settings.setAutoRotateThreshold(v.toIntOrNull() ?: 5) } }
                }
            }
            item {
                OptionRow("大 GIF 模式", if (settings.gifMode == GifMode.STATIC) "静态首帧" else "动画") {
                    optionDialog = OptionDialog(
                        "大 GIF 模式",
                        listOf(GifMode.ANIMATED to "动画", GifMode.STATIC to "静态首帧（省内存）"),
                        settings.gifMode,
                    ) { v -> scope.launch { container.settings.setGifMode(v) } }
                }
            }
            item {
                OptionRow("预加载页数", "±${settings.preloadCount} 页") {
                    optionDialog = OptionDialog(
                        "预加载页数",
                        listOf("1" to "±1 页", "2" to "±2 页"),
                        settings.preloadCount.toString(),
                    ) { v -> scope.launch { container.settings.setPreloadCount(v.toIntOrNull() ?: 1) } }
                }
            }
            item {
                OptionRow("页缓存上限", "${settings.pageCacheMb} MB") {
                    optionDialog = OptionDialog(
                        "页缓存上限",
                        listOf("256" to "256 MB", "512" to "512 MB", "1024" to "1024 MB"),
                        settings.pageCacheMb.toString(),
                    ) { v -> scope.launch { container.settings.setPageCacheMb(v.toIntOrNull() ?: 512) } }
                }
            }
            }

            if (openSection == "操作与面板") {
            item { ClickRow("触摸分区", "PV 布局，可逐区指定动作") { editingZone = -1 } }
            item {
                SwitchRow("点击时显示该区域功能", settings.zoneTapHintEnabled) {
                    scope.launch { container.settings.setZoneTapHint(it) }
                }
            }
            if (settings.zoneTapHintEnabled) {
                item {
                    OptionRow("区域提示时长", zoneHintMillisLabel(settings.zoneTapHintMillis)) {
                        optionDialog = OptionDialog(
                            "区域提示时长",
                            listOf(
                                "100" to "0.1 秒",
                                "200" to "0.2 秒",
                                "500" to "0.5 秒",
                                "800" to "0.8 秒",
                                "1000" to "1 秒",
                                "2000" to "2 秒",
                                "3000" to "3 秒",
                            ),
                            settings.zoneTapHintMillis.toString(),
                        ) { v -> scope.launch { container.settings.setZoneTapHintMillis(v.toIntOrNull() ?: 800) } }
                    }
                }
            }
            item {
                SwitchRow("长按显示触摸区域", settings.zoneLongPressHintEnabled) {
                    scope.launch { container.settings.setZoneLongPressHint(it) }
                }
            }
            item {
                OptionRow(
                    "触摸区域宽度",
                    TouchZones.widthOptions().firstOrNull { it.first == settings.zoneWidthMode }?.second ?: "黄金比例",
                ) {
                    optionDialog = OptionDialog(
                        "触摸区域宽度",
                        TouchZones.widthOptions(),
                        settings.zoneWidthMode,
                    ) { v -> scope.launch { container.settings.setZoneWidthMode(v) } }
                }
            }
            item {
                OptionRow("缩略图预加载数量", "±${settings.progressPanelPageCount / 2} 页") {
                    optionDialog = OptionDialog(
                        "缩略图预加载数量",
                        listOf("11" to "±5 页", "21" to "±10 页", "41" to "±20 页", "101" to "±50 页"),
                        settings.progressPanelPageCount.toString(),
                    ) { v -> scope.launch { container.settings.setPanelPageCount(v.toIntOrNull() ?: 21) } }
                }
            }
            item {
                OptionRow("自动隐藏", autoHideLabel(settings.progressPanelAutoHideSeconds)) {
                    optionDialog = OptionDialog(
                        "自动隐藏",
                        listOf(
                            "0" to "不自动隐藏（默认）",
                            "1" to "1 秒",
                            "2" to "2 秒",
                            "3" to "3 秒",
                            "5" to "5 秒",
                        ),
                        settings.progressPanelAutoHideSeconds.toString(),
                    ) { v -> scope.launch { container.settings.setPanelAutoHide(v.toIntOrNull() ?: 0) } }
                }
            }
            item {
                SwitchRow("缩略图拖动联动进度条", settings.thumbStripLinkage) {
                    scope.launch { container.settings.setThumbStripLinkage(it) }
                }
            }
            item {
                SwitchRow("进度条拖动实时翻页", settings.seekLivePreview) {
                    scope.launch { container.settings.setSeekLivePreview(it) }
                }
            }
            }

            if (openSection == "通用") {
            item {
                OptionRow("启动后进入", if (settings.launchMode == LaunchMode.LAST_READ) "继续上次阅读" else "书架") {
                    optionDialog = OptionDialog(
                        "启动后进入",
                        listOf(
                            LaunchMode.LAST_READ to "继续上次阅读（默认）",
                            LaunchMode.SHELF to "书架",
                        ),
                        settings.launchMode,
                    ) { v -> scope.launch { container.settings.setLaunchMode(v) } }
                }
            }
            item {
                OptionRow("打开书籍时", openModeLabel(settings.openMode)) {
                    optionDialog = OptionDialog(
                        "打开书籍时",
                        listOf(
                            OpenMode.RESUME to "从上次继续（默认）",
                            OpenMode.FIRST to "总是从第一页开始",
                        ),
                        settings.openMode,
                    ) { v -> scope.launch { container.settings.setOpenMode(v) } }
                }
            }
            item {
                SwitchRow("记住密码", settings.rememberPasswords) {
                    scope.launch { container.settings.setRememberPasswords(it) }
                }
            }
            item { ClickRow("密码管理", if (settings.rememberPasswords) "已记住的压缩包密码" else "记住密码已关闭") { showPasswordManager = true } }
            item {
                ClickRow("清理失效书目", "移除已丢失的漫画记录") {
                    scope.launch {
                        runCatching { container.library.cleanMissing() }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }

    optionDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { optionDialog = null },
            title = { Text(dialog.title) },
            text = {
                Column {
                    dialog.options.forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                dialog.onSelect(value)
                                optionDialog = null
                            }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = value == dialog.selected, onClick = {
                                dialog.onSelect(value)
                                optionDialog = null
                            })
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { optionDialog = null }) { Text("关闭") } },
        )
    }

    if (showPasswordManager) {
        PasswordManagerDialog(container) { showPasswordManager = false }
    }

    if (editingZone != null) {
        TouchZoneDialog(container, settings.touchZones, settings.zoneWidthMode, onDismiss = { editingZone = null })
    }
}

private data class OptionDialog(
    val title: String,
    val options: List<Pair<String, String>>,
    val selected: String,
    val onSelect: (String) -> Unit,
)

private fun sortLabel(value: String): String = when (value) {
    ShelfSort.MODIFIED -> "修改时间"
    ShelfSort.ADDED -> "添加时间"
    ShelfSort.SIZE -> "大小"
    ShelfSort.LAST_READ -> "最近阅读"
    ShelfSort.RANDOM -> "随机"
    else -> "标题"
}

private fun listDensityLabel(value: String): String = when (value) {
    ListDensity.SMALL -> "小"
    ListDensity.LARGE -> "大"
    else -> "中"
}

private fun openModeLabel(value: String): String = when (value) {
    OpenMode.RESUME -> "总是续读"
    OpenMode.FIRST -> "总是从头"
    else -> "询问（续读/从头）"
}

private fun readingModeLabel(value: String): String = when (value) {
    ReadingMode.VERTICAL -> "垂直卷动"
    ReadingMode.HORIZONTAL -> "水平卷动"
    else -> "页模式（左右翻页）"
}

private fun imageAnchorLabel(anchor: String): String = when (anchor) {
    "LEFT" -> "左对齐"
    "RIGHT" -> "右对齐"
    "TOP" -> "顶部对齐"
    "BOTTOM" -> "底部对齐"
    "FLOW" -> "按阅读方向"
    else -> "页面中心"
}

private fun fitLabel(value: String): String = when (value) {
    FitMode.FIT_HEIGHT -> "对齐高度"
    FitMode.ORIGINAL -> "原始尺寸"
    FitMode.SMART -> "智能（短边适应）"
    else -> "对齐宽度"
}

private fun rotationLabel(value: String): String = when (value) {
    RotationMode.PORTRAIT -> "锁定竖屏"
    RotationMode.LANDSCAPE -> "锁定横屏"
    RotationMode.LANDSCAPE_FLIP -> "锁定横屏（180°翻转）"
    RotationMode.AUTO_BY_RATIO -> "按页面比例自动（只旋转图片）"
    else -> "跟随系统"
}

private fun zoneHintMillisLabel(ms: Int): String = if (ms % 1000 == 0) "${ms / 1000} 秒" else String.format(java.util.Locale.US, "%.1f 秒", ms / 1000f)

private fun autoHideLabel(value: Int): String = when (value) {
    0 -> "不自动隐藏"
    1 -> "1 秒"
    2 -> "2 秒"
    5 -> "5 秒"
    else -> "3 秒"
}

@Composable
private fun section(title: String, expanded: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(start = 16.dp, top = 20.dp, bottom = 4.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "折叠" else "展开",
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrightnessSliderRow(percent: Int, onCommit: (Int) -> Unit) {
    var value by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    val gold = Color(0xFFE8B44A)
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("亮度", Modifier.weight(1f))
            Text(
                "${value.roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.BrightnessLow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
            Slider(
                value = value,
                onValueChange = { value = it },
                onValueChangeFinished = { onCommit(value.roundToInt()) },
                valueRange = 1f..100f,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                thumb = {
                    Box(
                        Modifier
                            .size(24.dp)
                            .shadow(6.dp, CircleShape)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .border(2.dp, gold, CircleShape),
                    )
                },
                track = { state ->
                    val span = (state.valueRange.endInclusive - state.valueRange.start)
                        .coerceAtLeast(0.001f)
                    val fraction = ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF8A6A2B), gold),
                                    ),
                                ),
                        )
                    }
                },
            )
            Icon(
                Icons.Default.BrightnessHigh,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            "松手后生效，仅影响阅读页",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun OptionRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ClickRow(label: String, detail: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun PasswordManagerDialog(container: AppContainer, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val secrets by produceState<List<ArchiveSecretEntity>>(initialValue = emptyList(), container) {
        value = runCatching { container.secrets.listSecrets() }.getOrDefault(emptyList())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("密码管理") },
        text = {
            if (secrets.isEmpty()) {
                Text("还没有记住任何压缩包密码")
            } else {
                LazyColumn(Modifier.height(320.dp)) {
                    secrets.forEach { secret ->
                        item(key = secret.archivePath) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(secret.archivePath, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        container.secrets.deleteArchivePassword(secret.archivePath)
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "删除密码")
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

@Composable
private fun TouchZoneDialog(container: AppContainer, current: String, widthMode: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val zones = remember(current) { TouchZones.parse(current).toMutableStateList() }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var cover by remember { mutableStateOf<java.io.File?>(null) }

    LaunchedEffect(Unit) {
        cover = try {
            val last = container.library.mostRecentlyRead()
            if (last != null && last.pageCount > 0) container.pageStore.cover(last) else null
        } catch (e: Exception) {
            null
        }
    }

    val actions = listOf(
        ZoneAction.PREV to "上一页（顺向/逆向由阅读方向决定）",
        ZoneAction.NEXT to "下一页",
        ZoneAction.PAGE_NEXT_2 to "前进 2 页",
        ZoneAction.PAGE_PREV_2 to "后退 2 页",
        ZoneAction.PAGE_NEXT_5 to "前进 5 页",
        ZoneAction.PAGE_PREV_5 to "后退 5 页",
        ZoneAction.PAGE_NEXT_10 to "前进 10 页",
        ZoneAction.PAGE_PREV_10 to "后退 10 页",
        ZoneAction.NEXT_BOOK to "下个文件夹/压缩文件",
        ZoneAction.PREV_BOOK to "上个文件夹/压缩文件",
        ZoneAction.GO_SHELF to "进入书架",
        ZoneAction.MENU to "主菜单（显示/隐藏工具栏）",
        ZoneAction.PANEL to "进度面板",
        ZoneAction.FIT_WIDTH to "符合宽度",
        ZoneAction.FIT_HEIGHT to "符合高度",
        ZoneAction.ROTATE_TOGGLE to "切换横/竖屏",
        ZoneAction.SCREEN_DEFAULT to "屏幕方向：默认（跟随系统）",
        ZoneAction.FILE_BROWSER to "文件浏览器",
        ZoneAction.BRIGHT_UP to "放大亮度",
        ZoneAction.BRIGHT_DOWN to "降低亮度",
        ZoneAction.NONE to "无",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(12.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("设定触摸区域功能", style = MaterialTheme.typography.titleMedium)
                Text(
                    "PV 末世实测布局：列 28%/44%/28%；顶行和底行等高；中带两侧各一格，中列分「屏幕方向」「主菜单」，其下仅中列「我的书柜」。",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1A1A1A)),
                ) {
                    val w = maxWidth
                    val h = maxHeight
                    if (cover != null) {
                        AsyncImage(
                            model = cover,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.8f,
                        )
                    }
                    val edges = TouchZones.regions(widthMode)
                    edges.forEach { region ->
                        Box(
                            Modifier
                                .offset(x = w * region.left, y = h * region.top)
                                .width(w * (region.right - region.left))
                                .height(h * (region.bottom - region.top))
                                .border(1.dp, Color.White.copy(alpha = 0.6f))
                                .background(
                                    if (editingIndex == region.id) {
                                        Color.White.copy(alpha = 0.28f)
                                    } else {
                                        Color.Black.copy(alpha = 0.22f)
                                    },
                                )
                                .clickable { editingIndex = region.id },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                actionLabel(zones[region.id]),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(4.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(onClick = {
                        zones.clear()
                        zones.addAll(TouchZones.DEFAULT.split(','))
                    }) { Text("恢复默认") }
                    TextButton(onClick = {
                        scope.launch { container.settings.setTouchZones(zones.joinToString(",")) }
                        onDismiss()
                    }) { Text("保存") }
                }
            }
        }
    }

    editingIndex?.let { index ->
        AlertDialog(
            onDismissRequest = { editingIndex = null },
            title = { Text("区域 ${index + 1} 功能") },
            text = {
                LazyColumn(Modifier.height(420.dp)) {
                    items(actions) { (value, label) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    zones[index] = value
                                    editingIndex = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = zones[index] == value, onClick = null)
                            Text(label, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { editingIndex = null }) { Text("关闭") } },
        )
    }
}

private fun actionLabel(action: String): String = when (action) {
    ZoneAction.PREV -> "上一页"
    ZoneAction.NEXT -> "下一页"
    ZoneAction.PREV_BOOK -> "上一本"
    ZoneAction.NEXT_BOOK -> "下一本"
    ZoneAction.MENU -> "菜单"
    ZoneAction.PANEL -> "进度面板"
    ZoneAction.FIT_WIDTH -> "对齐宽度"
    ZoneAction.FIT_HEIGHT -> "对齐高度"
    ZoneAction.ROTATE_TOGGLE -> "横/竖屏"
    ZoneAction.GO_SHELF -> "进入书架"
    ZoneAction.SCREEN_DEFAULT -> "屏幕方向：默认"
    ZoneAction.FILE_BROWSER -> "文件浏览器"
    ZoneAction.BRIGHT_UP -> "亮度+"
    ZoneAction.BRIGHT_DOWN -> "亮度-"
    else -> "无"
}
