package com.linxi.mandu.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.linxi.mandu.AppContainer
import com.linxi.mandu.data.library.BookDeletion
import com.linxi.mandu.data.library.TrashStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 回收站：列出各来源 `.mandu_trash/` 里的条目，可恢复或清空。
 * 删除书籍时文件是移动到这里，而不是永久删除。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(container: AppContainer, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<TrashStore.Entry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    suspend fun reload() {
        entries = withContext(Dispatchers.IO) { TrashStore.list(container.library.sourceRoots()) }
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            TopAppBar(
                title = { Text("回收站") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (entries.isNotEmpty()) {
                        TextButton(onClick = { showClearConfirm = true }) { Text("清空") }
                    }
                },
            )
            Text(
                "删除的漫画会先放在各来源目录的 .mandu_trash/ 里，恢复不需要重新扫描；清空后不可恢复。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            when {
                loading -> Text("读取中…", modifier = Modifier.padding(16.dp))
                entries.isEmpty() -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("回收站是空的", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "删除书籍后可以在这里恢复",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    items(entries, key = { it.file.absolutePath }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${File(entry.originalPath).parentFile?.name ?: ""} · ${timeFormat.format(Date(entry.deletedAt))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { TrashStore.restore(entry) }
                                    if (ok) {
                                        reindexAfterRestore(container, entry.originalPath)
                                        reload()
                                        message = "已恢复「${entry.name}」"
                                    } else {
                                        message = "恢复失败：原目录不可写"
                                    }
                                }
                            }) { Text("恢复") }
                        }
                    }
                }
            }
            message?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDeleteDialog(
            title = "清空回收站",
            message = "将永久删除回收站里的 ${entries.size} 项，此操作不可恢复。",
            confirmText = "清空",
            onConfirm = {
                showClearConfirm = false
                scope.launch {
                    val n = withContext(Dispatchers.IO) {
                        TrashStore.clear(container.library.sourceRoots())
                    }
                    reload()
                    message = "已清空 $n 项"
                }
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}

/** 恢复后把文件重新索引：父目录是来源根就扫根，否则扫该层。 */
private suspend fun reindexAfterRestore(container: AppContainer, originalPath: String) {
    val parent = File(originalPath).parentFile?.absolutePath ?: return
    runCatching {
        val roots = container.library.sourceRoots()
        val isRoot = roots.any { BookDeletion.normalize(it) == BookDeletion.normalize(parent) }
        if (isRoot) {
            val id = container.library.findSourceByPath(parent) ?: return@runCatching
            container.library.syncRoot(id)
        } else {
            container.library.syncFolder(parent)
        }
    }
}
