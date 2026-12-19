package com.linxi.mandu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linxi.mandu.AppContainer
import com.linxi.mandu.data.settings.LaunchMode
import com.linxi.mandu.data.settings.ReaderSettings
import com.linxi.mandu.ui.reader.ReaderActivity
import com.linxi.mandu.ui.settings.SettingsScreen
import com.linxi.mandu.ui.shelf.ShelfScreen
import com.linxi.mandu.ui.shelf.ShelfScrollMemory
import com.linxi.mandu.ui.sources.SourcesScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Composable
fun AppRoot(container: AppContainer, initialRoute: String? = null) {
    val context = LocalContext.current
    val nav = rememberSaveable(saver = NavState.Saver) {
        NavState(
            when (initialRoute) {
                "SOURCES" -> Route.SOURCES
                "SETTINGS" -> Route.SETTINGS
                else -> Route.SHELF
            },
        )
    }
    val shelfScroll = rememberSaveable(saver = ShelfScrollMemory.Saver) {
        ShelfScrollMemory()
    }

    // DataStore 首帧还没发出真实设置时不能按默认值做判断：
    // 旧实现直接读 ReaderSettings()，启动模式恒为「书架」，
    // 导致「继续上次阅读」在冷启动时永远不生效。
    val settingsOrNull by remember(container) {
        container.settings.settings.map { it as ReaderSettings? }
    }.collectAsStateWithLifecycle(initialValue = null)
    val settings = settingsOrNull

    var startupHandled by rememberSaveable { mutableStateOf(false) }
    // 自动进入阅读器前先盖一层背景，避免书架闪一下；回到 MainActivity 时揭开
    var startupCover by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) startupCover = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 阅读器起不来时的兜底，最多盖 1.5s
    LaunchedEffect(startupCover) {
        if (startupCover) {
            delay(1500)
            startupCover = false
        }
    }
    LaunchedEffect(settings) {
        val s = settings ?: return@LaunchedEffect
        if (startupHandled) return@LaunchedEffect
        startupHandled = true
        // 从「文件浏览器」/设置等入口进来时不抢启动
        if (initialRoute != null) return@LaunchedEffect

        // 恢复上次停留的书架文件夹与滚动位置；文件夹已不存在就回根书架。
        // 同时反推整条层级链（/lib/00/01 → [/lib/00, /lib/00/01]），这样返回是一层层往上，
        // 而不是像旧版那样一个 collectionPath 直接跳回根。
        val savedPath = s.lastShelfPath
        if (savedPath != null && nav.collectionPath == null) {
            val exists = runCatching { container.library.collectionExists(savedPath) }
                .getOrDefault(false)
            if (exists) {
                val roots = runCatching {
                    container.library.sources.first().map { it.path }
                }.getOrDefault(emptyList())
                // 中间某一层已经删掉/移出索引时跳过它，返回落到最近的现存上层
                val chain = FolderTrail.stackFor(savedPath, roots).filter { path ->
                    runCatching { container.library.collectionExists(path) }.getOrDefault(false)
                }
                nav.restoreFolders(chain.ifEmpty { listOf(savedPath) })
                shelfScroll.put(savedPath, s.lastShelfMode, s.lastShelfIndex, s.lastShelfOffset)
            }
        }

        // 启动后直接进入上次阅读的位置（默认）；没有进度就留在书架
        if (s.launchMode == LaunchMode.LAST_READ) {
            val last = runCatching { container.library.mostRecentlyRead() }.getOrNull()
            if (last != null && last.pageCount > 0) {
                startupCover = true
                ReaderActivity.start(context, last.id)
            }
        }
    }

    // 设置未就绪/正在进阅读器时先铺一层背景，避免「书架闪一下」
    if (settings == null || startupCover) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    BackHandler(enabled = nav.route != Route.SHELF) {
        nav.route = Route.SHELF
    }
    // 子文件夹返回上一层（栈里还有更浅的一层就回它），到根后不再拦截，交回系统退出 App
    BackHandler(enabled = nav.route == Route.SHELF && nav.collectionPath != null) {
        nav.goUp()
    }

    when (nav.route) {
        Route.SHELF -> ShelfScreen(
            container = container,
            collectionPath = nav.collectionPath,
            scrollMemory = shelfScroll,
            onOpenBook = { book, page -> ReaderActivity.start(context, book.id, page) },
            onOpenCollection = { path -> nav.openFolder(path) },
            onBackFromCollection = { nav.goUp() },
            onNavigate = { nav.route = it },
        )

        Route.SOURCES -> SourcesScreen(
            container = container,
            onBack = { nav.route = Route.SHELF },
        )

        Route.SETTINGS -> SettingsScreen(
            container = container,
            onBack = { nav.route = Route.SHELF },
        )
    }
}
