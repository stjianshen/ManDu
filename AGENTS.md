# AGENTS.md — ManDu 项目开发指南

本文件给后续 AI/开发者快速上手。详细设计见 `docs/DESIGN.md`；两者冲突时以 `docs/DESIGN.md` 为准。

## 项目

- 路径：`E:\learn\ManDu`
- Android 本地漫画阅读器（Kotlin + Compose + View 系统）
- 包名 `com.linxi.mandu`；minSdk 26 / target 34 / compile 35
- 关键依赖：Room、DataStore、ViewPager2、SubsamplingScaleImageView 3.10.0、android-gif-drawable、Coil、zip4j/junrar/commons-compress。

## 变更记录（强制）

**每次修改代码、资源或文档，都必须在 `CHANGELOG.md` 顶部追加一条记录，再结束本次任务。**

- 同一天有多次修改就继续往当天小节里加，最新条目放最上面；
- 每条必须包含：**改了什么 / 为什么改 / 影响范围 / 怎么验证**；
- 不要只写“优化”“修复”“完善”这类无法追溯的句子；
- 涉及行为/架构/设置默认值的变更，同时同步 `docs/DESIGN.md`；
- 修改 `AGENTS.md` 本身也要在 Changelog 留一条；
- 最终回复前检查：`CHANGELOG.md` 是否已更新，构建/测试结论是否写进条目。

推荐格式：

```markdown
## YYYY-MM-DD
### Fixed
- 修复 XXX（文件/功能）。
  - 原因：现象、旧实现为什么错。
  - 影响：...
  - 验证：assembleDebug / testDebugUnitTest / 真机项。
```

## 构建 / 测试

```powershell
$env:JAVA_HOME='E:\learn\.tools\jdk17'
$env:ANDROID_HOME='E:\learn\.tools\android-sdk'
$env:GRADLE_USER_HOME='E:\learn\.tools\gradle-home'
cd E:\learn\ManDu

& E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat --console=plain assembleDebug
& E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat --console=plain assembleRelease
& E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat --console=plain testDebugUnitTest
```

- 当前单测 **109 项**，改核心逻辑必须保持全过。
- APK：`app/build/outputs/apk/...`；发布包在 `dist/ManDu-release-1.0.apk`。
- 安装：
  ```powershell
  adb -s <serial> install -r -g E:\learn\ManDu\dist\ManDu-release-1.0.apk
  ```
- 不要卸载/清数据；`-r` 覆盖会保留书架与设置。
- `install.ps1` 可用：`.\install.ps1 -Release -Start`。

### 设备

- USB 不稳时用无线调试：先 `adb pair IP:pairPort code`，再 `adb connect IP:mainPort`；两个端口不同。
- 每次命令前重新 `adb connect`，并把 connect 与 install 放同一条命令。
- 状态栏“已连接到无线调试”通知会挡住 App 顶栏，自动化点击前先等它消失。

## 目录速查

- `data/scanner/DirectoryWalker.kt`：什么算一本漫画、自然排序、一层/递归遍历、未变化跳过。
- `data/scanner/LibraryScanner.kt`：全量/根一层/目录一层扫描 + 入库 + 失效删除。
- `data/library/LibraryRepository.kt`：来源去重、扫描入口、打开计划、续读、书签。
- `data/settings/SettingsRepository.kt`：所有设置、`TouchZones`、动作常量。
- `data/reader/PageStore.kt`：页解压/缓存/缩略图/裁边缓存。
- `ui/reader/ReaderActivity.kt`：手势分发、菜单、进度面板、pager/RecyclerView 创建。
- `ui/reader/PageAdapter.kt`：页视图、RTL 反转、fit/rotate/half/crop、触摸分工。
- `ui/reader/ZoneViews.kt`：SSIV/GIF 触摸、缩放、分区点击。
- `ui/shelf/*`：书架与自动同步触发。
- `ui/settings/SettingsScreen.kt`：二级设置页、触摸区编辑器。

## 不可破坏的约定

1. **ViewPager2 永远 LTR**；RTL 用 `PageAdapter(reverseOrder=true)` 反转页序。
   - 页↔position 必须用 `adapter.itemOfPage()` / `pageOfItem()`。
   - 手指右滑 = 下一页（RTL 语义）。
2. **不要恢复双页**：`PAGER_DOUBLE`、`doublePage` 设置字段、`SpreadMapping`、`PageStepper` 均已删除。
3. **不要恢复 fakeDrag 混合手势**：现在普通页交 pager，溢出/旋转/半页/缩放交 SSIV/Activity，并用 `syncPagerInput()` 切换。
4. **普通页 `ignoreTouches=true`**；否则 SSIV 会吞拖动，pager 收不到。
5. **缩放态**：pager 关闭、单击退出缩放、禁止分区动作和长按提示。
6. **缩略图不要双重反转**：面板已有 RTL LayoutDirection；缩略图列表强制 LTR + 手动反转 + 居中滚动。
7. **面板触摸保护**：`touchInPanel` 必须在 `ACTION_DOWN` 计算并早返回，否则按钮点不了；进度面板打开时，面板外的触摸由 `panelBlockTracking` 在 `ACTION_DOWN` 整段吃掉（单击只关面板，拖动/多指不漏给页面）。`handleZone` 里还必须再挡一层 `showingPanel || readerOverlayOpen`——SSIV/GIF 会自己判定单击并直接调 `handleZone`，只靠 `dispatchTouchEvent` 拦不住，这是「面板还在却触发了分区动作」的漏点。
8. **触摸区位置固定，不随 RTL 镜像**；旧配置用 `zone_layout_version` 直接重置为默认，不要再写 token 迁移。
9. **fitMode 变化要重建 pager**：`ReaderContent` 的 `key(...)` 包含 mode/fit/anchor/rotation/direction/屏幕方向。
10. **扫描自动同步只扫一层**：根书架扫各来源根目录；进文件夹只扫该文件夹一层；未变化内容跳过；失效直接删索引+缓存，不留 MISSING。**同一路径每个进程只自动扫一次**（`autoSyncedPaths`），来回切换不再扫；手动刷新走长按详情里的「重新扫描」或 ⋮ 全量扫描。
11. **手动全量扫描**才递归整个来源。
12. **Room v1 是 destructive migration**：改实体字段会清库；需保数据必须写 Migration。
13. **删除书/来源/失效项必须 `pageStore.clearBook`**。
14. **删书 = 移入回收站**：走 `LibraryRepository.deleteBooks(ids, deleteFiles=true)`，文件移到来源根下的 `.mandu_trash/`（`TrashStore`），恢复入口是 ⋮ →「回收站」。**只移动选中路径本身，绝不删除/清理上级目录**（旧版“删空父目录”逻辑已移除，见 2026-12-06 事故）；来源根目录绝不处理；移动失败要保留索引。所有删除操作必须先过 `ConfirmDeleteDialog` 确认，且弹窗要用 `previewDelete` 展示路径、影响本数/页数/体积。
15. **新增设置**：`ReaderSettings` + 读取 + setter + Keys + UI；旧默认变更用新 key。
16. **新增分区动作**：`ZoneAction` + `handleZone` + `actionLabel`（设置对话框）+ `zoneActionLabel`（提示层）。
17. **删单页只支持文件夹漫画**：压缩包（zip/rar/7z/tar）不重打包；删页必须同步重排 pages 索引、书签 pageIndex、续读进度，并 `pageStore.clearBook`，最后一页不允许删。
18. **删除/扫描互斥 + 封面代际**：扫描与 `deleteBooks` 共用 `scanMutex`；索引删除在事务内。删除后要清所有祖先合集封面并 `pageStore.invalidateCovers()`；UI 的 `rememberCoverFile` 依赖 `coverVersion` 和带版本的 Coil `memoryCacheKey`，不能只删缓存文件，否则父文件夹仍显示被删项封面。
19. **启动判断必须等 DataStore 首帧**：`AppRoot` 不能用 `ReaderSettings()` 默认值判断 `launchMode`；否则「继续上次阅读」（默认）永远被默认的 SHELF 抢先，冷启动只到书架。`launchMode=LAST_READ` 时直接进 `mostRecentlyRead()`，没有记录才留在书架。
20. **书架位置要跨进程持久化**：`ShelfScrollMemory` 只活到进程；`last_shelf_*` 写 DataStore 才能重启后回到原文件夹/行。保存前必须等 `scrollRestored`（列表未铺开就存会写成第 0 行），恢复前用 `collectionExists` 校验。
21. **边缘向内滑退出**：`EdgeBackGesture` 只在屏幕最外侧 12dp 内、向内长滑时 finish；判定放在 `ACTION_UP` 最前面，缩放/面板/菜单/长按/多指都不触发，别把它并进翻页或下拉书签的阈值里。
22. **书架文件夹是层级栈**：`NavState.folderStack` 保存「根 → 00 → 01」整条链路，返回只弹一层（`FolderTrail.pop`），栈空才交回系统退出 App；不要再改回单个 `collectionPath` 直接置 `null`。冷启动/Activity 重建用 `FolderTrail.stackFor(lastShelfPath, 来源根)` 反推链路，恢复后仍然逐级返回。

## 常见任务

### 加一个设置项

1. `ReaderSettings` 字段与默认值；
2. `SettingsRepository.settings` 读取 `p[Keys.X] ?: default`；
3. `setX()`；
4. `Keys` 加 key；
5. `SettingsScreen` / `ReaderMenuSheet` UI；
6. 若影响阅读布局，把字段加入 `ReaderContent` 的 pager `key(...)`；
7. 需要迁移旧值就加版本/新 key。

### 改扫描规则

- 全量：`LibraryScanner.scan` + `DirectoryWalker.walk`；
- 自动根/目录：`scanRoot` / `scanLevelFolder` + `DirectoryWalker.scanLevel`；
- 跳过判断：`isUnchanged`（mtime+size+页数）；
- 失效删除：`persistLevel` / `persist` 的 missing 逻辑 + `onDeleteBook`；
- 进度：`ScanProgress` 回调。

### 改翻页手势

先列清楚当前页属于哪类：普通 / 溢出 / 旋转 / 半页 / 缩放。  
改完至少验证：RTL/LTR、单击分区、长按提示、双指缩放、面板按钮、下拉书签。

## 调试命令

```powershell
adb logcat -d -s AndroidRuntime:E
adb logcat -d -s ManDuPan:V ManDuDrag:V
adb shell uiautomator dump /sdcard/ui.xml
adb pull /sdcard/ui.xml
adb exec-out screencap -p > shot.png
```

- 日志 tag 之前用过 `ManDuPan` / `ManDuDrag`；生产代码已清理，需要时临时加。
- 截图/临时脚本可放 `E:\learn\.tools\shots`、`E:\learn\.tools`。

## 已踩坑速记

- 旧触摸 token（9/10/11/15）顺序混乱 → 已用版本重置，不再兼容。
- `sources.stateIn(WhileSubscribed)` 在书架未订阅时 `.value` 为空 → scanAll 用 `library.sources.first()`。
- 删除文件后保留 MISSING 会导致书架残留 → 扫描直接删。
- 面板点外关闭时若 `touchInPanel` 未初始化，会把面板内按钮也关掉。
- 缩略图 `reverseLayout` + `LocalLayoutDirection Rtl` 会双重反转。
- 无线调试 pair 端口 ≠ connect 端口，且会变。
- 屏幕旋转恢复页要用 `adapter.itemOfPage(current)`；直接 `setCurrentItem(current)` 在 RTL reverseOrder 下会错页。
- `PageAnimations.BOOK` 不要读 `pager.layoutDirection`（恒 LTR），应传入阅读方向。
- `TouchZones.parse` 已只接受 11 token，其他长度回 DEFAULT，不要再写旧 token 迁移。
- JVM 单测里 `RectF` 等 android.graphics 会 not mocked，用纯数据类。
