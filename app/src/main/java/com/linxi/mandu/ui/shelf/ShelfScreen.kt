package com.linxi.mandu.ui.shelf

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.State
import androidx.compose.ui.res.painterResource
import com.linxi.mandu.R
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linxi.mandu.AppContainer
import com.linxi.mandu.data.db.BOOK_STATUS_OK
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.library.BookSearch
import com.linxi.mandu.data.library.DeletePreview
import com.linxi.mandu.data.scanner.NaturalOrder
import com.linxi.mandu.data.settings.ReaderSettings
import com.linxi.mandu.data.settings.ShelfViewMode
import com.linxi.mandu.data.settings.ListDensity
import com.linxi.mandu.ui.Route
import com.linxi.mandu.ui.common.ConfirmDeleteDialog
import com.linxi.mandu.ui.common.FolderPickerDialog
import com.linxi.mandu.ui.common.TrashScreen
import com.linxi.mandu.ui.help.HelpScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
private fun ShelfPullIndicator(
    stage: Int,
    offset: Float,
    root: Boolean,
    modifier: Modifier = Modifier,
) {
    if (offset <= 0.5f) return
    val deep = stage >= 2
    val armed = stage >= 1
    val accent = if (deep) Color(0xFFE8B44A) else MaterialTheme.colorScheme.primary
    val title = when {
        deep -> if (root) "松开深度扫描全部来源" else "松开深度扫描当前文件夹"
        armed -> if (root) "松开重新扫描书架" else "松开重新扫描当前文件夹"
        else -> if (root) "下拉重新扫描书架" else "下拉重新扫描当前文件夹"
    }
    val subtitle = when {
        deep -> if (root) "递归扫描全部来源与子目录" else "递归扫描该文件夹的子目录"
        armed -> if (root) "只扫各来源根目录一层" else "只扫当前文件夹一层"
        else -> "继续下拉可深度扫描"
    }
    Surface(
        modifier = modifier.padding(top = 10.dp).widthIn(max = 360.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        border = BorderStroke(
            1.dp,
            if (armed) accent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (armed) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun buildShelfItems(
    books: List<BookEntity>,
    collectionPath: String?,
    settings: ReaderSettings,
): List<BookEntity> {
    val filtered = books.filter { it.collectionPath == collectionPath }
    val sorted = when (settings.shelfSort) {
        "MODIFIED" -> filtered.sortedBy { it.dateModified }
        "ADDED" -> filtered.sortedBy { it.dateAdded }
        "SIZE" -> filtered.sortedBy { it.sizeBytes }
        "LAST_READ" -> filtered.sortedBy { it.lastReadTime }
        "RANDOM" -> filtered.shuffled()
        else -> filtered.sortedWith { a, b -> NaturalOrder.compareNames(a.title, b.title) }
    }.let { if (settings.shelfSortDesc) it.reversed() else it }

    // 不显示分组标题，只保证合集与漫画各自成块（前后顺序由设置决定）
    val packs = sorted.filter { it.type == BOOK_TYPE_COLLECTION }
    val comics = sorted.filter { it.type != BOOK_TYPE_COLLECTION }
    return if (settings.packFirst) packs + comics else comics + packs
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfScreen(
    container: AppContainer,
    collectionPath: String?,
    scrollMemory: ShelfScrollMemory,
    onOpenBook: (BookEntity, Int?) -> Unit,
    onOpenCollection: (String) -> Unit,
    onBackFromCollection: () -> Unit,
    onNavigate: (Route) -> Unit,
) {
    val context = LocalContext.current
    val vm: ShelfViewModel = viewModel(
        factory = viewModelFactory { initializer { ShelfViewModel(container.library, container.pageStore) } }
    )
    val books by vm.allBooks.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val scanProgress by vm.scanProgress.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle(ReaderSettings())
    val scope = rememberCoroutineScope()

    var showPicker by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showHelp by remember { mutableStateOf(false) }
    var showTrash by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<BookEntity?>(null) }
    // 多选删除
    var selectionMode by remember { mutableStateOf(false) }
    val picked = remember { mutableStateMapOf<Long, BookEntity>() }
    var showMultiDelete by remember { mutableStateOf(false) }
    // 单项删除确认（详情弹窗里点删除后弹出）
    var pendingDelete by remember { mutableStateOf<BookEntity?>(null) }
    var deletePreview by remember { mutableStateOf<DeletePreview?>(null) }
    var multiPreview by remember { mutableStateOf<DeletePreview?>(null) }
    val togglePick: (BookEntity) -> Unit = { book ->
        if (picked.containsKey(book.id)) picked.remove(book.id) else picked[book.id] = book
    }

    // 删除确认弹窗的影响范围统计（异步查库，弹窗打开后补上）
    LaunchedEffect(pendingDelete?.id) {
        val id = pendingDelete?.id
        deletePreview = null
        if (id != null) {
            deletePreview = runCatching { vm.previewDelete(listOf(id)) }.getOrNull()
        }
    }
    LaunchedEffect(showMultiDelete) {
        multiPreview = null
        if (showMultiDelete) {
            multiPreview = runCatching { vm.previewDelete(picked.keys.toList()) }.getOrNull()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val memberCounts = remember(books) {
        books.groupBy { it.collectionPath ?: "" }.mapValues { entry -> entry.value.size }
    }

    LaunchedEffect(collectionPath) {
        vm.autoSync(collectionPath)
    }

    // 首次启动（还没看过引导、书架也还是空的）自动弹一次引导；已有书的不打扰
    LaunchedEffect(settings.onboardingDone) {
        if (settings.onboardingDone) return@LaunchedEffect
        delay(900)
        if (!settings.onboardingDone && books.isEmpty()) showOnboarding = true
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.all { it }) showPicker = true
    }
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
            showPicker = true
        }
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                showPicker = true
            } else {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                runCatching { settingsLauncher.launch(intent) }
            }
        } else {
            val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
            if (read == PackageManager.PERMISSION_GRANTED) {
                showPicker = true
            } else {
                permissionLauncher.launch(
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                )
            }
        }
    }

    val shelfItems = remember(books, collectionPath, settings.shelfSort, settings.shelfSortDesc, settings.packFirst) {
        buildShelfItems(books, collectionPath, settings)
    }

    // 下拉刷新/深度扫描：列表在顶部时接管向下拖动
    val pullGridState = rememberLazyGridState()
    val pullListState = rememberLazyListState()
    var pullOffset by remember { mutableFloatStateOf(0f) }
    var pullStage by remember { mutableIntStateOf(0) }
    var pullVisible by remember { mutableStateOf(false) }
    val pullDensity = LocalDensity.current

    // 每个文件夹/视图模式记住滚动位置；从设置、阅读器回来时恢复
    var scrollRestored by remember(collectionPath, settings.shelfViewMode) { mutableStateOf(false) }
    // 同时持久化到 DataStore：进程被系统杀掉/重启后也能回到上次的文件夹和位置，
    // 而不是每次都从根书架第一行开始。
    var lastPersistedShelf by remember { mutableStateOf<String?>(null) }
    val persistShelf: (String?, String, Int, Int) -> Unit = { path, mode, index, offset ->
        val key = "${path ?: ""}\u0001$mode\u0001$index\u0001$offset"
        if (key != lastPersistedShelf) {
            lastPersistedShelf = key
            // 用应用级 scope：onDispose 时组合的 scope 已被取消，普通 launch 可能丢写
            container.settings.persistLastShelf(path, mode, index, offset)
        }
    }
    val saveScroll = {
        // 列表还没加载/还没恢复完就保存，会把「冷启动自动进阅读器」时
        // 尚未铺开的书架误存成第 0 行，反而丢掉上次的位置。
        if (scrollRestored) {
            val index: Int
            val offset: Int
            if (settings.shelfViewMode == ShelfViewMode.LIST) {
                index = pullListState.firstVisibleItemIndex
                offset = pullListState.firstVisibleItemScrollOffset
            } else {
                index = pullGridState.firstVisibleItemIndex
                offset = pullGridState.firstVisibleItemScrollOffset
            }
            scrollMemory.put(collectionPath, settings.shelfViewMode, index, offset)
            persistShelf(collectionPath, settings.shelfViewMode, index, offset)
        }
    }
    LaunchedEffect(collectionPath, settings.shelfViewMode, shelfItems.size) {
        if (scrollRestored || shelfItems.isEmpty()) return@LaunchedEffect
        val saved = scrollMemory.get(collectionPath, settings.shelfViewMode)
        val index = (saved?.first ?: 0).coerceIn(0, shelfItems.lastIndex)
        val offset = if (saved != null && index == saved.first) saved.second else 0
        if (settings.shelfViewMode == ShelfViewMode.LIST) {
            pullListState.scrollToItem(index, offset)
        } else {
            pullGridState.scrollToItem(index, offset)
        }
        scrollRestored = true
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, collectionPath, settings.shelfViewMode) {
        val observer = LifecycleEventObserver { _, event ->
            // 打开阅读器/切到后台时也保存，Activity 被回收后还能恢复
            if (event == Lifecycle.Event.ON_PAUSE) saveScroll()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            saveScroll()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selectionMode) "已选 ${picked.size} 项"
                        else collectionPath?.let { File(it).name } ?: "漫读",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (selectionMode) {
                        IconButton(onClick = { selectionMode = false; picked.clear() }) {
                            Icon(Icons.Default.Close, contentDescription = "退出多选")
                        }
                    } else if (collectionPath != null) {
                        IconButton(onClick = onBackFromCollection) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    }
                },
                actions = {
                    if (selectionMode) {
                        TextButton(onClick = {
                            if (shelfItems.isNotEmpty() && picked.size == shelfItems.size) {
                                picked.clear()
                            } else {
                                shelfItems.forEach { picked[it.id] = it }
                            }
                        }) {
                            Text(
                                if (shelfItems.isNotEmpty() && picked.size == shelfItems.size) "全不选" else "全选",
                            )
                        }
                        IconButton(
                            onClick = { if (picked.isNotEmpty()) showMultiDelete = true },
                            enabled = picked.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除所选",
                                tint = if (picked.isEmpty()) Color.Gray else MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                    Box {
                        IconButton(onClick = { sortMenuOpen = true }) {
                            Icon(Icons.Default.Sort, contentDescription = "排序", tint = MaterialTheme.colorScheme.primary)
                        }
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            listOf(
                                "TITLE" to "标题",
                                "MODIFIED" to "修改时间",
                                "ADDED" to "添加时间",
                                "SIZE" to "大小",
                                "LAST_READ" to "最近阅读",
                                "RANDOM" to "随机",
                            ).forEach { (value, label) ->
                                DropdownMenuItem(
                                    text = { Text(if (settings.shelfSort == value) "✓ $label" else label) },
                                    onClick = {
                                        scope.launch {
                                            container.settings.setShelfSort(value)
                                            sortMenuOpen = false
                                        }
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (settings.shelfSortDesc) "降序 ✓" else "升序") },
                                onClick = {
                                    scope.launch {
                                        container.settings.setShelfSortDesc(!settings.shelfSortDesc)
                                        sortMenuOpen = false
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (settings.packFirst) "合集在前 ✓" else "漫画在前") },
                                onClick = {
                                    scope.launch {
                                        container.settings.setPackFirst(!settings.packFirst)
                                        sortMenuOpen = false
                                    }
                                },
                            )
                        }
                    }
                    IconButton(onClick = {
                        scope.launch {
                            val next = if (settings.shelfViewMode == ShelfViewMode.GRID) ShelfViewMode.LIST else ShelfViewMode.GRID
                            container.settings.setShelfViewMode(next)
                        }
                    }) {
                        Icon(
                            if (settings.shelfViewMode == ShelfViewMode.GRID) Icons.Default.ViewList else Icons.Default.GridView,
                            contentDescription = "切换视图",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = { searchQuery = ""; showSearch = true }) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "搜索漫画",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Box {
                        IconButton(onClick = { moreMenuOpen = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "更多",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        DropdownMenu(expanded = moreMenuOpen, onDismissRequest = { moreMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("复选（多选）") },
                                onClick = {
                                    moreMenuOpen = false
                                    selected = null
                                    selectionMode = true
                                    picked.clear()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("源目录列表") },
                                onClick = {
                                    moreMenuOpen = false
                                    onNavigate(Route.SOURCES)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("添加来源…") },
                                onClick = {
                                    moreMenuOpen = false
                                    requestStorageAccess()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("重新扫描全部来源") },
                                onClick = {
                                    moreMenuOpen = false
                                    vm.scanAll()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("使用说明") },
                                onClick = {
                                    moreMenuOpen = false
                                    showHelp = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("新手引导") },
                                onClick = {
                                    moreMenuOpen = false
                                    showOnboarding = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("回收站") },
                                onClick = {
                                    moreMenuOpen = false
                                    showTrash = true
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("设置") },
                                onClick = {
                                    moreMenuOpen = false
                                    onNavigate(Route.SETTINGS)
                                },
                            )
                        }
                    }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (scanning) {
                Column(Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    scanProgress?.let { p ->
                        Text(
                            "扫描中：${p.sourceName} · ${p.currentPath}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                        Text(
                            "已检查 ${p.dirsVisited} 个目录 / ${p.filesSeen} 个文件 · 发现 ${p.booksFound} 本 · 跳过未变化 ${p.unchangedSkipped} 个",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(
                        collectionPath,
                        settings.shelfViewMode,
                        scanning,
                        selectionMode,
                        showSearch,
                        showPicker,
                        showHelp,
                        showTrash,
                        showOnboarding,
                        selected?.id,
                        pendingDelete?.id,
                        showMultiDelete,
                    ) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (scanning || selectionMode || showSearch || showPicker ||
                                showHelp || showTrash || showOnboarding || selected != null ||
                                pendingDelete != null || showMultiDelete
                            ) {
                                return@awaitEachGesture
                            }
                            val atTop = if (settings.shelfViewMode == ShelfViewMode.LIST) {
                                pullListState.firstVisibleItemIndex == 0 &&
                                    pullListState.firstVisibleItemScrollOffset == 0
                            } else {
                                pullGridState.firstVisibleItemIndex == 0 &&
                                    pullGridState.firstVisibleItemScrollOffset == 0
                            }
                            if (!atTop) return@awaitEachGesture

                            val shallowPx = with(pullDensity) { 64.dp.toPx() }
                            val deepPx = with(pullDensity) { 150.dp.toPx() }
                            val maxPx = with(pullDensity) { 240.dp.toPx() }
                            var started = false
                            var stage = 0
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                if (event.changes.size > 1) {
                                    started = false
                                    break
                                }
                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y
                                if (!started) {
                                    if (dy < 0f || abs(dx) > abs(dy) * 1.5f) break
                                    if (dy > viewConfiguration.touchSlop && dy > abs(dx) * 1.2f) {
                                        started = true
                                        pullVisible = true
                                    }
                                }
                                if (started) {
                                    change.consume()
                                    val offset = (dy * 0.55f).coerceIn(0f, maxPx)
                                    pullOffset = offset
                                    stage = when {
                                        offset >= deepPx -> 2
                                        offset >= shallowPx -> 1
                                        else -> 0
                                    }
                                    pullStage = stage
                                }
                            }
                            if (started) {
                                val scanStage = stage
                                pullVisible = true
                                scope.launch {
                                    animate(
                                        initialValue = pullOffset,
                                        targetValue = 0f,
                                        animationSpec = tween(durationMillis = 220),
                                    ) { value, _ ->
                                        pullOffset = value
                                    }
                                    pullVisible = false
                                    pullStage = 0
                                }
                                if (scanStage == 1) vm.rescanCurrentLevel(collectionPath)
                                if (scanStage == 2) vm.deepScanCurrent(collectionPath)
                            }
                        }
                    },
            ) {
                Box(Modifier.fillMaxSize().offset { IntOffset(0, pullOffset.roundToInt()) }) {
            if (shelfItems.isEmpty()) {
                Box(
                    Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            modifier = Modifier.size(72.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("书架还是空的", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "添加一个存放漫画的文件夹就能开始：\n图片文件夹、zip / rar / 7z 压缩包都支持",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = requestStorageAccess) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("添加漫画文件夹")
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { showHelp = true }) {
                            Text("查看使用说明")
                        }
                    }
                }
            } else if (settings.shelfViewMode == ShelfViewMode.LIST) {
                val listSpacing = when (settings.listDensity) {
                    ListDensity.SMALL -> 6.dp
                    ListDensity.LARGE -> 14.dp
                    else -> 10.dp
                }
                val thumbW = when (settings.listDensity) {
                    ListDensity.SMALL -> 48.dp
                    ListDensity.LARGE -> 68.dp
                    else -> 56.dp
                }
                val thumbH = when (settings.listDensity) {
                    ListDensity.SMALL -> 64.dp
                    ListDensity.LARGE -> 92.dp
                    else -> 76.dp
                }
                val rowPad = when (settings.listDensity) {
                    ListDensity.SMALL -> 2.dp
                    ListDensity.LARGE -> 6.dp
                    else -> 4.dp
                }
                LazyColumn(
                    state = pullListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(listSpacing),
                ) {
                    shelfItems.forEach { book ->
                        item(key = book.id) {
                            val itemSelected = picked.containsKey(book.id)
                            val onTap = {
                                if (selectionMode) togglePick(book) else if (book.type == BOOK_TYPE_COLLECTION) onOpenCollection(book.path) else onOpenBook(book, null)
                            }
                            val onPress = { if (selectionMode) togglePick(book) else selected = book }
                            if (book.type == BOOK_TYPE_COLLECTION) {
                                ListBookRow(
                                    container = container,
                                    book = book,
                                    memberCount = memberCounts[book.path] ?: 0,
                                    showProgress = settings.showProgressBadge,
                                    thumbW = thumbW,
                                    thumbH = thumbH,
                                    rowPadding = rowPad,
                                    selectionMode = selectionMode,
                                    selected = itemSelected,
                                    onClick = onTap,
                                    onLongClick = onPress,
                                )
                            } else {
                                ListBookRow(
                                    container = container,
                                    book = book,
                                    showProgress = settings.showProgressBadge,
                                    thumbW = thumbW,
                                    thumbH = thumbH,
                                    rowPadding = rowPad,
                                    selectionMode = selectionMode,
                                    selected = itemSelected,
                                    onClick = onTap,
                                    onLongClick = onPress,
                                )
                            }
                        }
                    }
                }
            } else {
                val spacing = settings.gridSpacingDp.dp
                val columns = if (settings.gridColumns <= 0) GridCells.Adaptive(112.dp) else GridCells.Fixed(settings.gridColumns)
                LazyVerticalGrid(
                    state = pullGridState,
                    columns = columns,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    shelfItems.forEach { book ->
                        item(key = book.id) {
                            val itemSelected = picked.containsKey(book.id)
                            val onTap = {
                                if (selectionMode) togglePick(book) else if (book.type == BOOK_TYPE_COLLECTION) onOpenCollection(book.path) else onOpenBook(book, null)
                            }
                            val onPress = { if (selectionMode) togglePick(book) else selected = book }
                            if (book.type == BOOK_TYPE_COLLECTION) {
                                CollectionGridCard(
                                    container = container,
                                    book = book,
                                    memberCount = memberCounts[book.path] ?: 0,
                                    selectionMode = selectionMode,
                                    selected = itemSelected,
                                    onClick = onTap,
                                    onLongClick = onPress,
                                )
                            } else {
                                GridBookCard(
                                    container = container,
                                    book = book,
                                    showProgress = settings.showProgressBadge,
                                    selectionMode = selectionMode,
                                    selected = itemSelected,
                                    onClick = onTap,
                                    onLongClick = onPress,
                                )
                            }
                        }
                    }
                }
            }
                }
                if (pullVisible) {
                    ShelfPullIndicator(
                        stage = pullStage,
                        offset = pullOffset,
                        root = collectionPath == null,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }

    if (showSearch) {
        BookSearchOverlay(
            container = container,
            books = books,
            query = searchQuery,
            scopePath = collectionPath,
            onQueryChange = { searchQuery = it },
            onClose = { showSearch = false },
            onOpenBook = { book ->
                showSearch = false
                onOpenBook(book, null)
            },
            onOpenCollection = { path ->
                showSearch = false
                onOpenCollection(path)
            },
        )
    }

    if (showHelp) {
        HelpScreen(onBack = { showHelp = false })
    }

    if (showOnboarding) {
        OnboardingDialog(
            onAddFolder = { requestStorageAccess() },
            onDone = {
                showOnboarding = false
                scope.launch { container.settings.setOnboardingDone(true) }
            },
        )
    }

    if (showTrash) {
        TrashScreen(container = container, onBack = { showTrash = false })
    }

    if (showPicker) {
        FolderPickerDialog(
            startDir = Environment.getExternalStorageDirectory(),
            onDismiss = { showPicker = false },
            onPick = { dir ->
                showPicker = false
                vm.addAndScan(dir.absolutePath, dir.name)
            },
        )
    }

    selected?.let { book ->
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(72.dp, 96.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    ) {
                        if (book.type == BOOK_TYPE_COLLECTION) {
                            CollectionIcon(container, book, Modifier.fillMaxSize())
                        } else {
                            CoverImage(container, book, Modifier.fillMaxSize(), ContentScale.Crop)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            book.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            buildString {
                                if (book.type == BOOK_TYPE_COLLECTION) {
                                    append("合集 · ${memberCounts[book.path] ?: 0} 本")
                                } else {
                                    append("${book.pageCount} 页")
                                }
                                if (book.isEncrypted) append(" · 加密")
                                if (book.status != BOOK_STATUS_OK) append(" · 文件丢失")
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            book.path,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (book.lastReadTime > 0 && book.pageCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (book.lastReadPage + 1).toFloat() / book.pageCount },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = Color(0xFF4CAF50),
                        trackColor = Color(0x33000000),
                    )
                    Text(
                        "读到 ${book.lastReadPage + 1}/${book.pageCount}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                DetailSection("阅读")
                if (book.lastReadTime > 0 && book.pageCount > 0) {
                    SheetAction("继续阅读（第 ${book.lastReadPage + 1} 页）") {
                        selected = null
                        onOpenBook(book, null)
                    }
                }
                SheetAction("从头开始阅读") {
                    selected = null
                    onOpenBook(book, 0)
                }

                DetailSection("管理")
                SheetAction(if (book.type == BOOK_TYPE_COLLECTION) "重新扫描此文件夹" else "重新扫描此漫画") {
                    selected = null
                    vm.rescan(book)
                }
                SheetAction("清理失效书目") {
                    selected = null
                    vm.cleanMissing()
                }

                DetailSection("危险操作")
                SheetAction("删除书籍（移入回收站）") {
                    selected = null
                    pendingDelete = book
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    pendingDelete?.let { book ->
        ConfirmDeleteDialog(
            title = "删除《${book.title}》",
            message = buildString {
                append("路径：\n${book.path}\n\n")
                val preview = deletePreview
                if (preview == null) {
                    append("正在统计影响范围…")
                } else {
                    append("影响范围：共 ${preview.books} 项")
                    if (preview.collections > 0) {
                        append("（${preview.comics} 本漫画 + ${preview.collections} 个合集）")
                    }
                    append("，${preview.pages} 页，${formatSize(preview.sizeBytes)}")
                    if (preview.skippedRoots > 0) {
                        append("\n其中 ${preview.skippedRoots} 项是来源根目录，会跳过")
                    }
                    if (book.type == BOOK_TYPE_COLLECTION) {
                        val children = preview.samplePaths.filter { it != book.path }
                        if (children.isNotEmpty()) {
                            append("\n\n将一并移入回收站：")
                            children.forEach { p ->
                                append("\n· ${p.removePrefix(book.path).trimStart('/')}")
                            }
                            if (preview.books - 1 > children.size) {
                                append("\n· …等共 ${preview.books - 1} 项")
                            }
                        }
                    }
                }
                append("\n\n可在「更多 → 回收站」里恢复。")
            },
            confirmText = "移入回收站",
            onConfirm = {
                pendingDelete = null
                vm.deleteBook(book.id, deleteFiles = true)
            },
            onDismiss = { pendingDelete = null },
        )
    }

    if (showMultiDelete) {
        ConfirmDeleteDialog(
            title = "删除 ${picked.size} 项",
            message = buildString {
                append("已选路径：")
                picked.values.take(5).forEach { b -> append("\n· ${b.path}") }
                if (picked.size > 5) append("\n· …等 ${picked.size} 项")
                val preview = multiPreview
                append("\n\n")
                if (preview == null) {
                    append("正在统计影响范围…")
                } else {
                    append("影响范围：共 ${preview.books} 项")
                    if (preview.collections > 0) {
                        append("（${preview.comics} 本漫画 + ${preview.collections} 个合集）")
                    }
                    append("，${preview.pages} 页，${formatSize(preview.sizeBytes)}")
                }
                append("\n\n可在「更多 → 回收站」里恢复。")
            },
            confirmText = "移入回收站",
            onConfirm = {
                val ids = picked.keys.toList()
                showMultiDelete = false
                selectionMode = false
                picked.clear()
                vm.deleteBooks(ids, deleteFiles = true)
            },
            onDismiss = { showMultiDelete = false },
        )
    }
}

/** 体积显示：GB/MB/KB 自适应。 */
private fun formatSize(bytes: Long): String {
    val gb = 1024.0 * 1024 * 1024
    val mb = 1024.0 * 1024
    return when {
        bytes >= gb -> String.format(Locale.getDefault(), "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.getDefault(), "%.1f MB", bytes / mb)
        else -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    }
}

@Composable
private fun DetailSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 2.dp),
    )
}

@Composable
private fun SheetAction(label: String, onClick: () -> Unit) {    Text(
        label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    )
}

private data class CoverFile(val file: File?, val version: Long)

@Composable
private fun rememberCoverFile(container: AppContainer, book: BookEntity): State<CoverFile> {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val coverVersion by container.pageStore.coverVersion.collectAsStateWithLifecycle()
    var resumeTick by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val cover = remember(book.id, book.pageCount, book.status, book.needsPassword, resumeTick, coverVersion) {
        mutableStateOf(CoverFile(null, coverVersion))
    }
    LaunchedEffect(book.id, book.pageCount, book.status, book.needsPassword, resumeTick, coverVersion) {
        cover.value = CoverFile(
            file = runCatching { container.pageStore.cover(book) }.getOrNull(),
            version = coverVersion,
        )
    }
    return cover
}

/** 合集用「文件夹」样式显示：文件夹底板 + 铺满文件夹内页的成员封面。 */
@Composable
private fun CollectionIcon(
    container: AppContainer,
    book: BookEntity,
    modifier: Modifier,
) {
    val cover by rememberCoverFile(container, book)
    val context = LocalContext.current
    val request = remember(cover.file, cover.version) {
        cover.file?.let { file ->
            ImageRequest.Builder(context)
                .data(file)
                .memoryCacheKey("shelf-cover:${file.absolutePath}:${cover.version}")
                .build()
        }
    }
    BoxWithConstraints(modifier) {
        val w = maxWidth
        val h = maxHeight
        Image(
            painter = painterResource(R.drawable.bg_collection_folder),
            contentDescription = book.title,
            // 铺满整张卡片（与漫画封面等高），不再上下留白
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = w * 0.085f,
                        end = w * 0.085f,
                        top = h * 0.355f,
                        bottom = h * 0.10f,
                    )
                    .clip(RoundedCornerShape(2.dp)),
            )
        }
        if (book.isEncrypted) {
            Icon(
                Icons.Default.Lock,
                contentDescription = "加密",
                modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(14.dp),
                tint = Color(0xFFFFD166),
            )
        }
        if (book.status != BOOK_STATUS_OK) {
            Box(Modifier.fillMaxSize().background(Color(0x88000000))) {
                Text(
                    if (book.status == "MISSING") "文件丢失" else "空",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

@Composable
private fun CoverImage(container: AppContainer, book: BookEntity, modifier: Modifier, contentScale: ContentScale) {
    val cover by rememberCoverFile(container, book)
    val context = LocalContext.current
    val request = remember(cover.file, cover.version) {
        cover.file?.let { file ->
            ImageRequest.Builder(context)
                .data(file)
                .memoryCacheKey("shelf-cover:${file.absolutePath}:${cover.version}")
                .build()
        }
    }
    Box(modifier) {
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = book.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        } else {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(
                    Icons.Default.Folder,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.Center).size(28.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (book.isEncrypted) {
            Icon(
                Icons.Default.Lock,
                contentDescription = "加密",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(16.dp),
                tint = Color(0xFFFFD166),
            )
        }
        if (book.status != BOOK_STATUS_OK) {
            Box(Modifier.fillMaxSize().background(Color(0x88000000))) {
                Text(
                    if (book.status == "MISSING") "文件丢失" else "空",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

@Composable
private fun ProgressOverlay(book: BookEntity, show: Boolean) {
    if (!show || book.lastReadTime <= 0 || book.pageCount <= 0) return
    Column(Modifier.fillMaxWidth().padding(4.dp), verticalArrangement = Arrangement.Bottom) {
        LinearProgressIndicator(
            progress = { (book.lastReadPage + 1).toFloat() / book.pageCount },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = Color(0xFF4CAF50),
            trackColor = Color(0x66000000),
        )
        Text(
            "${book.lastReadPage + 1}/${book.pageCount}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridBookCard(
    container: AppContainer,
    book: BookEntity,
    showProgress: Boolean,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(8.dp)),
        ) {
            CoverImage(container, book, Modifier.fillMaxSize(), ContentScale.Crop)
            if (showProgress) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                    ProgressOverlay(book, true)
                }
            }
            if (selectionMode) SelectionBadge(selected)
        }
        Text(
            book.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectionGridCard(
    container: AppContainer,
    book: BookEntity,
    memberCount: Int,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f),
            contentAlignment = Alignment.Center,
        ) {
            CollectionIcon(
                container = container,
                book = book,
                modifier = Modifier.fillMaxSize(),
            )
            if (selectionMode) SelectionBadge(selected)
        }
        Text(
            if (memberCount > 0) "${book.title} · ${memberCount} 本" else book.title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListBookRow(
    container: AppContainer,
    book: BookEntity,
    showProgress: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    memberCount: Int = 0,
    thumbW: androidx.compose.ui.unit.Dp = 56.dp,
    thumbH: androidx.compose.ui.unit.Dp = 76.dp,
    rowPadding: androidx.compose.ui.unit.Dp = 4.dp,
    selectionMode: Boolean = false,
    selected: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = rowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(thumbW, thumbH)
                .clip(RoundedCornerShape(6.dp)),
        ) {
            if (book.type == BOOK_TYPE_COLLECTION) {
                CollectionIcon(container, book, Modifier.fillMaxSize())
            } else {
                CoverImage(container, book, Modifier.fillMaxSize(), ContentScale.Crop)
            }
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(book.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                buildString {
                    if (book.type == BOOK_TYPE_COLLECTION) {
                        append("合集 · ${memberCount} 本")
                    } else {
                        append("${book.pageCount} 页")
                    }
                    if (book.isEncrypted) append(" · 加密")
                    if (book.status != BOOK_STATUS_OK) append(" · 文件丢失")
                },
                style = MaterialTheme.typography.bodySmall,
            )
            if (showProgress && book.lastReadTime > 0 && book.pageCount > 0) {
                LinearProgressIndicator(
                    progress = { (book.lastReadPage + 1).toFloat() / book.pageCount },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp),
                    color = Color(0xFF4CAF50),
                    trackColor = Color(0x33000000),
                )
            }
        }
        if (selectionMode) {
            SelectionMark(selected, Modifier.padding(start = 10.dp))
        }
    }
}

/** 多选模式下封面上的选中标记：选中打勾并压暗，未选中显示空心圈。 */
@Composable
private fun SelectionBadge(selected: Boolean) {
    Box(Modifier.fillMaxSize()) {
        if (selected) {
            Box(Modifier.fillMaxSize().background(Color(0x55000000)))
        }
        SelectionMark(selected, Modifier.align(Alignment.TopEnd).padding(6.dp))
    }
}

@Composable
private fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier) {
    if (selected) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = "已选择",
            tint = Color(0xFF4CAF50),
            modifier = modifier.size(24.dp),
        )
    } else {
        Box(
            modifier
                .size(24.dp)
                .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
        )
    }
}

@Composable
private fun BookSearchOverlay(
    container: AppContainer,
    books: List<BookEntity>,
    query: String,
    scopePath: String?,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onOpenBook: (BookEntity) -> Unit,
    onOpenCollection: (String) -> Unit,
) {
    BackHandler(onBack = onClose)
    val results = remember(books, query, scopePath) { BookSearch.query(books, query, scopePath) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    singleLine = true,
                    placeholder = { Text("搜索漫画标题 / 路径") },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "清空")
                            }
                        }
                    },
                )
            }
            when {
                query.isBlank() -> Text(
                    if (scopePath == null) {
                        "输入关键字搜索整个书架（标题或路径）"
                    } else {
                        "输入关键字搜索「${File(scopePath).name}」内的漫画"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                results.isEmpty() -> Text(
                    "没有匹配的漫画",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    textAlign = TextAlign.Center,
                )
                else -> {
                    Text(
                        "找到 ${results.size} 本",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(results, key = { it.id }) { book ->
                            SearchResultRow(
                                container = container,
                                book = book,
                                onClick = {
                                    if (book.type == BOOK_TYPE_COLLECTION) {
                                        onOpenCollection(book.path)
                                    } else {
                                        onOpenBook(book)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(container: AppContainer, book: BookEntity, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp, 62.dp).clip(RoundedCornerShape(4.dp))) {
            if (book.type == BOOK_TYPE_COLLECTION) {
                CollectionIcon(container, book, Modifier.fillMaxSize())
            } else {
                CoverImage(container, book, Modifier.fillMaxSize(), ContentScale.Crop)
            }
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                book.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    val parent = File(book.path).parentFile?.name
                    if (!parent.isNullOrBlank()) append(parent)
                    if (book.type == BOOK_TYPE_COLLECTION) {
                        append(" · 合集")
                    } else {
                        if (!parent.isNullOrBlank()) append(" · ")
                        append("${book.pageCount} 页")
                    }
                    if (book.status != BOOK_STATUS_OK) append(" · 文件丢失")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class OnboardingStep(val title: String, val body: String)

private val ONBOARDING_STEPS = listOf(
    OnboardingStep(
        "欢迎使用漫读",
        "漫读是纯本地漫画阅读器：直接读手机里的图片文件夹和压缩包，不上传、不联网。\n\n" +
            "先导入一个漫画文件夹，就能在书架上看到内容。",
    ),
    OnboardingStep(
        "第一步：添加漫画文件夹",
        "把漫画放在手机的一个文件夹里（里面可以是子文件夹，也可以是 zip / rar / 7z 压缩包）。\n\n" +
            "点下面的按钮选择该文件夹；第一次会申请「所有文件访问权限」，需要允许才能扫描。\n\n" +
            "以后想再加，点右上角「更多」→「添加来源…」。",
    ),
    OnboardingStep(
        "怎么阅读",
        "· 左右滑动翻页\n" +
            "· 点击屏幕分区执行动作（默认两侧翻页、中间菜单）\n" +
            "· 长按屏幕显示触摸区\n" +
            "· 底部进度面板可跳页、删除\n" +
            "· 下拉过阈值再松手：加/取消书签\n" +
            "· 左侧边缘上下滑：调阅读亮度\n" +
            "· 书架顶部下拉：重扫当前层 / 深度扫描\n" +
            "· 进度面板「删页」：删当前页（仅文件夹漫画）\n\n" +
            "更多细节见「更多」→「使用说明」。",
    ),
)

@Composable
private fun OnboardingDialog(onAddFolder: () -> Unit, onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val last = step == ONBOARDING_STEPS.lastIndex
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(ONBOARDING_STEPS[step].title) },
        text = {
            Column {
                Text(ONBOARDING_STEPS[step].body, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    "${step + 1}/${ONBOARDING_STEPS.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (last) {
                    onDone()
                    onAddFolder()
                } else {
                    step++
                }
            }) {
                Text(if (last) "去添加漫画文件夹" else "下一步")
            }
        },
        dismissButton = {
            TextButton(onClick = onDone) { Text(if (step == 0) "跳过" else "关闭") }
        },
    )
}

