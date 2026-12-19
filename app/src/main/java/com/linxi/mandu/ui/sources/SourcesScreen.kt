package com.linxi.mandu.ui.sources

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linxi.mandu.AppContainer
import com.linxi.mandu.data.db.ScanIgnoreEntity
import com.linxi.mandu.data.db.SourceEntity
import com.linxi.mandu.data.scanner.ScanProgress
import com.linxi.mandu.ui.common.FolderPickerDialog
import kotlinx.coroutines.launch
import java.io.File
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sources by container.library.sources.collectAsStateWithLifecycle(emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    var scanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf<ScanProgress?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<SourceEntity?>(null) }
    var moreFor by remember { mutableStateOf<SourceEntity?>(null) }
    var passwordFor by remember { mutableStateOf<SourceEntity?>(null) }
    var ignoredFor by remember { mutableStateOf<SourceEntity?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            message = null
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted -> if (granted.values.all { it }) showPicker = true }
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) showPicker = true
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) showPicker = true
            else runCatching {
                settingsLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    )
                )
            }
        } else {
            val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
            if (read == PackageManager.PERMISSION_GRANTED) showPicker = true
            else permissionLauncher.launch(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("来源目录") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = requestStorageAccess) {
                        Icon(Icons.Default.Add, contentDescription = "添加来源")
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
                            "已检查 ${p.dirsVisited} 个目录 / ${p.filesSeen} 个文件 · 发现 ${p.booksFound} 本",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }
            if (sources.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("还没有来源目录", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("点右上角 + 添加漫画文件夹", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(sources) { source ->
                        SourceCard(
                            source = source,
                            scanning = scanning,
                            onScan = {
                                scope.launch {
                                    scanning = true
                                    try {
                                        val report = container.library.scanSource(source.id) { scanProgress = it }
                                        message = "扫描完成：${report.summary()}"
                                    } catch (e: Exception) {
                                        message = "扫描失败：${e.message}"
                                    } finally {
                                        scanning = false
                                        scanProgress = null
                                    }
                                }
                            },
                            onMore = { moreFor = source },
                            onDelete = { confirmDelete = source },
                        )
                    }
                }
            }
        }
    }

    if (showPicker) {
        FolderPickerDialog(
            startDir = Environment.getExternalStorageDirectory(),
            onDismiss = { showPicker = false },
            onPick = { dir ->
                showPicker = false
                scope.launch {
                    try {
                        val existing = container.library.findSourceByPath(dir.absolutePath)
                        val id = existing ?: container.library.addSource(dir.name, dir.absolutePath)
                        val report = container.library.scanSource(id) { scanProgress = it }
                        message = if (existing != null) {
                            "该文件夹已在来源中，已重新扫描：${report.summary()}"
                        } else {
                            "已添加：${report.summary()}"
                        }
                    } catch (e: Exception) {
                        message = "添加失败：${e.message}"
                    } finally {
                        scanProgress = null
                    }
                }
            },
        )
    }

    confirmDelete?.let { source ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("删除来源") },
            text = { Text("删除「${source.name}」及其书目记录？不会删除源文件。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = null
                    scope.launch {
                        container.library.removeSource(source.id)
                        message = "已删除来源"
                    }
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("取消") }
            },
        )
    }

    moreFor?.let { source ->
        SourceMenuDialog(
            source = source,
            onDismiss = { moreFor = null },
            onSetPassword = {
                moreFor = null
                passwordFor = source
            },
            onShowIgnored = {
                moreFor = null
                ignoredFor = source
            },
        )
    }

    passwordFor?.let { source ->
        SourcePasswordDialog(
            source = source,
            onDismiss = { passwordFor = null },
            onSave = { pwd ->
                scope.launch {
                    container.library.saveSourceDefaultPassword(
                        source.id,
                        if (pwd.isBlank()) null else pwd.toCharArray(),
                    )
                    message = if (pwd.isBlank()) "已清除默认密码" else "已保存默认密码"
                }
            },
        )
    }

    ignoredFor?.let { source ->
        IgnoredDialog(container = container, source = source, onDismiss = { ignoredFor = null })
    }
}

@Composable
private fun SourceCard(
    source: SourceEntity,
    scanning: Boolean,
    onScan: () -> Unit,
    onMore: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(source.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row {
                    IconButton(onClick = onScan, enabled = !scanning) {
                        Icon(Icons.Default.Refresh, contentDescription = "重新扫描")
                    }
                    IconButton(onClick = onMore) {
                        Icon(Icons.Default.MoreVert, contentDescription = "更多")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "删除")
                    }
                }
            }
            Text(
                source.path,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "上次扫描：" + if (source.lastScanAt > 0) Date(source.lastScanAt).toString() else "从未",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SourceMenuDialog(
    source: SourceEntity,
    onDismiss: () -> Unit,
    onSetPassword: () -> Unit,
    onShowIgnored: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(source.name) },
        text = {
            Column {
                Text(
                    "设置默认密码",
                    Modifier.fillMaxWidth().clickable { onSetPassword() }.padding(vertical = 12.dp),
                )
                Text(
                    "查看忽略清单",
                    Modifier.fillMaxWidth().clickable { onShowIgnored() }.padding(vertical = 12.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
private fun SourcePasswordDialog(
    source: SourceEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("来源默认密码") },
        text = {
            Column {
                Text("同一来源目录下的加密压缩包会优先尝试这个密码。", style = MaterialTheme.typography.bodySmall)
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
            TextButton(onClick = { onSave(password); onDismiss() }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun IgnoredDialog(
    container: AppContainer,
    source: SourceEntity,
    onDismiss: () -> Unit,
) {
    val ignored by produceState<List<ScanIgnoreEntity>>(initialValue = emptyList(), source.id) {
        container.library.ignoredFor(source.id).collect { value = it }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("忽略清单") },
        text = {
            if (ignored.isEmpty()) {
                Text("没有忽略项")
            } else {
                Column(Modifier.height(300.dp)) {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth()) {
                        items(ignored) { item ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Text(item.path, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                Text(item.reason, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}
