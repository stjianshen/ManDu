package com.linxi.mandu.ui.help

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class HelpBlock(val title: String, val lines: List<String>)

private val HELP_BLOCKS = listOf(
    HelpBlock(
        "1. 先添加漫画文件夹",
        listOf(
            "书架空的时候，点中间的「添加漫画文件夹」；已经导入过的话，点右上角「更多」→「添加来源…」。",
            "第一次会申请「所有文件访问权限」，需要允许，否则无法扫描手机上的漫画。",
            "选择一个存放漫画的文件夹，它会成为一个「来源」：里面的压缩包算一本漫画，放满图片的文件夹也算一本，只含子文件夹的文件夹会成为「合集」。",
            "支持 zip/cbz、rar/cbr、7z/cb7、tar/cbt 压缩包和图片文件夹；加密压缩包在第一次打开时输入密码。",
        ),
    ),
    HelpBlock(
        "2. 书架",
        listOf(
            "排序图标：标题 / 修改时间 / 添加时间 / 大小 / 最近阅读 / 随机，可切升降序和「合集在前」。",
            "视图图标：网格 / 列表切换。",
            "搜索图标：按标题或路径搜索；在文件夹里搜索时只搜当前文件夹里的内容。",
            "长按封面：查看详情、继续阅读、从头开始、重新扫描（此漫画 / 此文件夹；文件夹会递归子目录）、删除。",
            "「更多」→「复选（多选）」：勾选多本后统一删除；删除会连本地文件一起删，会先弹窗确认。",
            "「更多」→「源目录列表」：查看/添加来源、重新扫描。",
            "在书架/文件夹顶部下拉：第一档重新扫描当前层；继续下拉到第二档深度扫描（根书架=全部来源，文件夹=递归子目录）。",
            "退出阅读器或杀掉进程后重开：回到上次停留的文件夹和滚动位置，不会每次都回根书架。",
        ),
    ),
    HelpBlock(
        "3. 阅读器手势",
        listOf(
            "左右滑动翻页（阅读方向为日漫右到左时，手指右滑是下一页）。",
            "从屏幕最左/最右边缘向中间滑：退出阅读器回到书架（默认启动就是上次阅读，退出即回书架原位置）。",
            "点击屏幕分区执行动作：默认左/右侧翻页、中间打开菜单，顶部两角切换对齐方式。",
            "长按屏幕会显示 11 个触摸区，再点一次可看到该区域的动作名；可在 设置 → 操作与面板 关闭长按提示。",
            "双指缩放后单指拖动查看细节，单击退出缩放。",
            "下拉页面：跟手下移，拉过阈值再松手才加/取消书签。",
            "在左侧边缘上下滑动：调节阅读亮度，屏幕中央显示百分比；设置 →「阅读」里可选跟随系统或独立调节。",
            "底部进度面板：缩略图跳页、底部滑块拖动、左侧「删页」删除当前页（仅图片文件夹；压缩包不支持），红色垃圾桶删除整本。",
            "菜单里的「阅读设置」可改卷动模式、阅读方向、翻页动画、触摸区映射等。",
        ),
    ),
    HelpBlock(
        "4. 封面是怎么来的",
        listOf(
            "没进过的文件夹：取里面第一个漫画的第一页做封面。",
            "读过的文件夹：用你最后读过的那本书做封面。",
            "空文件夹没有内容可做封面，会显示黄色文件夹。",
        ),
    ),
    HelpBlock(
        "5. 删除与数据",
        listOf(
            "删除书籍会把文件移入该来源目录下的 .mandu_trash/（回收站），确认弹窗会显示路径和合集成员数。",
            "误删可以在「更多 → 回收站」里恢复；清空回收站才是永久删除。",
            "删除只作用于你选中的那一本/那个文件夹，不会连带删除它的上级文件夹。",
            "来源根目录本身不会被删除，避免一次清空整个书库。",
            "删除来源只移除书架索引，不删磁盘文件（在来源页操作）。",
        ),
    ),
    HelpBlock(
        "6. 常见问题",
        listOf(
            "书架没内容：确认给了「所有文件访问权限」，并确认所选文件夹里有图片、压缩包或子文件夹。",
            "封面不更新：读过或重新扫描后会自动刷新；也可以在来源页手动重新扫描。",
            "扫描很慢：根书架只扫一层，进文件夹才扫该文件夹；手动「重新扫描全部来源」才会递归整个来源。",
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            TopAppBar(
                title = { Text("使用说明") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            ) {
                items(HELP_BLOCKS) { block ->
                    Text(
                        block.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
                    )
                    block.lines.forEach { line ->
                        Text(
                            "· $line",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                item { Text("", modifier = Modifier.padding(top = 24.dp)) }
            }
        }
    }
}

