# 漫读（ManDu）设计说明（AI 开发用）

> 变更历史见 `CHANGELOG.md`；本文是当前实现的事实来源。README / docs/acceptance.md 里较旧的“双页、10 区、询问续读、文件丢失”等描述已过时，以本文为准。
> 目标：让后续 AI 在不读完整对话的情况下，快速理解架构、修改代码、避开已经踩过的坑。

## 1. 产品定位

- 自用 Android 本地漫画阅读器，交互参考 PerfectViewer（PV）。
- 核心诉求：大图/大 GIF 不卡死、翻页跟手、触摸区可配置、扫描快。
- 单 Activity 书架 + 独立 ReaderActivity；Compose 负责书架/设置/菜单/面板，View 系统负责阅读画面。
- 包名 `com.linxi.mandu`；minSdk 26，targetSdk 34，compileSdk 35；只保证自用设备（Honor/Huawei 等）可用。

## 2. 构建、测试、安装

本机固定环境：

```powershell
$env:JAVA_HOME='E:\learn\.tools\jdk17'
$env:ANDROID_HOME='E:\learn\.tools\android-sdk'
$env:GRADLE_USER_HOME='E:\learn\.tools\gradle-home'
cd E:\learn\ManDu
& E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat --console=plain assembleDebug
& E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat --console=plain assembleRelease
& E:\learn\.tools\gradle\gradle-8.9\bin\gradle.bat --console=plain testDebugUnitTest
```

- 产物：`app/build/outputs/apk/{debug,release}`，并复制到 `dist/ManDu-{debug,release}-1.0.apk`。
- release 与 debug 使用同一 `debug.keystore`，所以 `install -r` 在两者之间切换也**保留数据**。
- 安装优先：
  ```powershell
  adb -s <serial> install -r -g E:\learn\ManDu\dist\ManDu-release-1.0.apk
  ```
- 也可 `.\install.ps1 -Release -Start`（脚本会尝试 push+pm install，失败回退 adb install）。
- 单元测试当前 **50 项**，全部应通过。
- 不要用 `adb uninstall` 或清数据来“修复”问题：会丢书架/设置/进度。

### 设备连接经验

- USB 在 Honor/Huawei 上经常识别不到：开开发者选项 → USB 调试；插线选“传输文件”；允许调试弹窗。
- 无线调试：
  - 需要 **配对端口**（`adb pair IP:pairPort code`，端口/码每次变）和 **主调试端口**（`adb connect IP:mainPort`）两套端口；配对端口配对成功后会关闭，不能拿来 connect。
  - MagicOS 可能隐藏主端口；可以扫描手机网段端口，或看无线调试页面“IP 地址和端口”完整值。
  - 无线设备经常在命令间掉线；每次执行命令前 `adb connect` 一次，再把 connect 和 install 写在同一条命令里。
- 状态栏的“已连接到无线调试”悬浮通知会挡住 App 顶栏图标，自动化点击前先等它消失或上滑清除，否则会误点进系统“开发者选项”。

## 3. 源码地图

```
app/src/main/java/com/linxi/mandu
├── App.kt / MainActivity.kt / AppRoot.kt
├── data
│   ├── archive    归档抽象（zip4j/junrar/commons-compress），统一 ArchiveReader
│   ├── scanner    DirectoryWalker（定义“什么是一本漫画”）、LibraryScanner（入库）、进度
│   ├── db         Room：sources/books/pages/bookmarks/archive_secrets/scan_ignores
│   ├── library    LibraryRepository：扫描入口、打开计划/续读、书签、来源
│   ├── password   Keystore AES-GCM 密码保险箱
│   ├── reader     PageStore（解压/缓存）、CropDetector、DisplayPage、WidePagePolicy
│   └── settings   DataStore 设置、TouchZones、各种常量对象
└── ui
    ├── shelf      ShelfScreen / ShelfViewModel（书架、合集、自动一层同步）
    ├── sources    SourcesScreen（来源、密码、忽略清单）
    ├── settings   SettingsScreen（二级分页设置）
    ├── reader     ReaderActivity（手势/菜单/面板/ViewPager2）、ReaderViewModel、PageAdapter、ZoneViews、PageAnimations
    └── theme      ManDuTheme 调色板
```

### 应用入口

- `App.onCreate()` 创建 `AppContainer`（DB、Settings、Secrets、PageStore、LibraryRepository），单例。
- `MainActivity` 只负责 Compose：`AppRoot(container, initialRoute)`。
- `AppRoot` 用 `NavState(route, folderStack)` 切书架/来源/设置；`initialRoute` 支持从阅读器“文件浏览器”动作拉起来源页。
  - 书架文件夹是**层级栈**：根 → 00 → 01 时 `folderStack=[/…/00, /…/00/01]`，`collectionPath` 取栈顶。返回（系统返回键、顶栏返回箭头）只弹一层，退到根才交回系统退出 App。
  - 冷启动/Activity 重建时 `FolderTrail.stackFor(lastShelfPath, 来源根)` 反推整条链路，返回仍是一层层往上，不会从子文件夹直接跳根。
- 阅读器是独立 `ReaderActivity`，从书架 `ReaderActivity.start(context, bookId, page?)` 进入。

## 4. 数据模型

Room v1（`AppDatabase` 使用 `fallbackToDestructiveMigration`，**改实体/字段会清库**，自用可以接受；若需保数据必须写迁移）：

- `sources`：来源根目录、默认密码密文、lastScanAt。
- `books`：`(sourceId, path)` 唯一；`type=COMIC/COLLECTION`；`collectionPath` 表示所属合集；`pageCount/sizeBytes/dateModified` 用于扫描增量判断；`lastReadEntry/lastReadPage/lastReadTime` 续读；`status=OK/MISSING/EMPTY`。
- `pages`：主键 `(bookId,index)`，`entryPath` 为压缩包内条目名或文件夹图片绝对路径。
- `bookmarks`：`bookId + pageIndex + entryPath`。
- `archive_secrets`：按压缩包绝对路径记录密码密文。
- `scan_ignores`：损坏/读失败文件及原因。

重要约定：

- 文件夹漫画：`books.path` 是图片所在目录，`pages.entryPath` 是图片绝对路径。
- 压缩包漫画：`books.path` 是压缩包路径，`pages.entryPath` 是包内相对路径。
- 合集：`type=COLLECTION`、`pageCount=0`、`pages` 为空；成员通过 `collectionPath == 合集.path` 关联。
- 续读不按页码硬记，而按 `lastReadEntry` 映射到新页列表（`ResumeResolver`），页面增删后就近调整。

## 5. 扫描与自动同步（重点）

### 5.1 什么算一本漫画（DirectoryWalker）

- 目录**直接含图片** → 一本文件夹漫画（页 = 直接子图片，自然序）。
- 目录**不含直接图片**（只有子目录和/或压缩包）→ `BOOK_TYPE_COLLECTION`（合集），不产生页面；里面的压缩包、子文件夹都挂到该合集下（`collectionPath` = 合集路径），不会散落到父级。
  - 这条规则 `scanLevel`（一层扫描）和 `walk`（递归扫描）必须一致，否则同一目录在不同扫描方式下会“忽合忽散”。
- 压缩包：一个包 = 一本漫画，包内图片自然排序作为页。
- 支持 zip/cbz、rar/cbr（含 RAR5）、7z/cb7、tar/cbt；损坏/加密失败进入 ignored。
- 自然排序（`NaturalOrder`）处理数字文件名。

### 5.2 三种扫描入口

1. `LibraryScanner.scan(source)`：**全量递归**，手动“重新扫描来源/全部”用。
2. `LibraryScanner.scanRoot(source)` / `Repository.syncRoot(sourceId)`：
   - 根书架自动同步；只扫来源根目录**一层**。
   - 直属压缩包、直属含图文件夹漫画、直属纯文件夹（只建合集索引），不递归。
3. `LibraryScanner.scanLevelFolder(source, folderPath)` / `Repository.syncFolder(folderPath)`：
   - 进入某个合集时自动同步；只扫该文件夹**一层**，不递归子文件夹。
   - 直属合集只更新索引，其内部书籍等进入子文件夹再扫。

### 5.3 增量与跳过

- `isUnchanged(path, modified, size)`：数据库里已有该 path，且 `dateModified==modified && sizeBytes==size` 且页数有效 → 跳过内容解析。
- 压缩包不再打开枚举；文件夹漫画不再重建页列表。
- 但未变化项仍会在 `WalkResult.unchanged` 里记录“这次应归属的 collectionPath”；`persist`/`persistLevel` 对归属变化的行只更新 `collectionPath`（不重建页列表）。所以“重新扫描此文件夹”（递归）能修复以前散落在父级的成员。
- 只对新出现/修改时间或大小变化的项解析内容。
- `persist()` / `persistLevel()` 都会比较旧页列表，页未变则不删表重插。
- 失效处理：
  - 全量/层级扫描发现已入库但磁盘不存在的直属项：删除 pages、book、页面/缩略图缓存（`onDeleteBook -> pageStore.clearBook`）。
  - 删除直属合集时连带删除其 `path/` 子树索引/缓存。
  - **不再写 MISSING 冒充“文件丢失”**；`revalidateBook()`（直接打开一本书时）仍可能临时标记 MISSING，下一次扫描会删除。
  - `revalidateBook()` 发现页列表变化时，会把 `lastReadEntry / lastReadPage` 用 `ResumeResolver` 夹回有效范围并写库：书架进度条不会出现 5/4，续读不会落到越界页。打开书时若发生夹取，阅读器会提示“上次的进度页已不存在，已跳到第 N 页”。
  - 单页文件在阅读中丢失：`PageAdapter` 显示“无法载入此页”占位图，并回调 `onPageLoadError` 让阅读器 Toast 提示，不会闪退。

### 5.4 自动同步触发与范围

- `ShelfScreen` 的 `LaunchedEffect(collectionPath) -> vm.autoSync(collectionPath)`。
- `collectionPath == null`（根书架）：对每个来源 `syncRoot`，只扫一层。
- 非空：`syncFolder(collectionPath)`，只扫当前文件夹一层。
- **同一路径每个进程只自动同步一次**（`autoSyncedPaths` 集合）；应用一直开着时来回进出书架/文件夹不再扫描，重启应用才会重新扫描。
- 扫描进行中又进入别的路径：记到 `pendingAutoSync`，当前扫描结束后补扫一次，不会漏掉。
- 需要手动刷新时：长按书目 →「重新扫描此漫画 / 重新扫描此文件夹」——漫画走 `revalidateBook` 只校验这一本；合集走 `scanFolderDeep`（`LibraryScanner.scanFolder`）**递归整个文件夹子树**，不动来源里的其它目录；⋮ →「重新扫描全部来源」才递归整个来源。
- 书架/文件夹顶部下拉（两级）：第一档 `rescanCurrentLevel`——根书架对每个来源 `syncRoot`，文件夹 `syncFolder` 只扫一层；第二档 `deepScanCurrent`——根书架对每个来源 `scanSource`，文件夹 `scanFolderDeep` 递归子树。列表/网格都在顶部时由 Activity/Compose 手势接管，内容下移，顶部提示会随档位切换「重新扫描/深度扫描」。
- 进度通过 `ShelfViewModel.scanProgress` / SourcesScreen 本地状态展示：当前路径、目录数、文件数、发现本数、跳过数。
- 书架滚动位置：`AppRoot` 用 `rememberSaveable` 持有 `ShelfScrollMemory`，按「文件夹路径 + 视图模式」保存 `LazyGridState/LazyListState` 的 `firstVisibleItemIndex/offset`；`ShelfScreen` 在 `ON_PAUSE` 和 `onDispose` 保存，进入没有记录的新文件夹时回顶。`NavState` 也改为 `rememberSaveable`，Activity 重建后仍回到当前文件夹。
  - 进程被杀/重启后也要回到原处：`SettingsRepository` 持久化 `last_shelf_path/last_shelf_mode/last_shelf_index/last_shelf_offset`，`ShelfScreen` 在 `scrollRestored=true` 后随保存动作一起写 DataStore（列表还没铺开时不写，避免把位置误存成第 0 行）；`AppRoot` 冷启动时先用 `LibraryRepository.collectionExists(path)` 校验，再恢复 `nav.collectionPath` 并给 `ShelfScrollMemory` 预置位置。
- 扫描/删除互斥：`LibraryRepository.scanMutex` 包住 `syncRoot/syncFolder/scanFolderDeep/scanSource/deleteBooks/deleteFolderPage`，避免并发时扫描把删除项重新写回索引。
- 手动全量扫描仍走 `scanSource`，不要把它改成一层。

### 5.5 来源去重

- `LibraryRepository.addSource()` 先按 path 查重，存在则返回原 id。
- 添加 UI 也会检查并提示“已在来源中，已重新扫描”。

### 5.6 删除书籍（移入回收站）

- 删除 ≠ 永久删除：文件被**移动**到来源根目录下的 `.mandu_trash/`（同一挂载点，O(1) 重命名），条目旁边写 `<名字>.meta` 记录原始路径。
- 书架 ⋮ →「回收站」（`ui/common/TrashScreen.kt`）可恢复或清空；恢复后会自动重新扫描父目录重建索引。
- 扫描器跳过 `.` 开头的隐藏目录，回收站不会被当成合集扫进来。
- 入口：书架单项（详情弹窗）、书架多选、阅读器进度面板的删除按钮；三处统一走 `ui/common/ConfirmDeleteDialog`，确认后动手。
- 弹窗必须先展示影响范围：`LibraryRepository.previewDelete(ids)` 返回 `DeletePreview`（书目数、漫画/合集数、页数、体积、来源根目录跳过数、成员路径样例），由 `ShelfScreen` 异步加载后显示；合集列出前 6 个成员路径。
- `LibraryRepository.deleteBooks(ids, deleteFiles)`：
  - 合集连同 `path/` 子树的所有成员一起处理；
  - 删 DB：pages、bookmarks、archive_secrets（压缩包）、books；索引删除放在 `db.withTransaction` 内一次提交，避免删到一半书架残留；
  - 删缓存：`pageStore.clearBook(id)`；同时清被删项所有祖先合集的封面（`clearCover`），并 `pageStore.invalidateCovers()`；
  - 扫描/删除共用 `LibraryRepository.scanMutex`：扫描进行中删除会等扫描结束，防止扫描把刚删的文件夹重新写回索引；
  - 移动：只移动 `BookDeletion.plan()` 给出的目标路径本身，**绝不动上级目录**（旧版“删完清理空父目录”会连带删掉父文件夹，已移除）。
- 安全规则在 `data/library/BookDeletion.kt`（纯逻辑，单测覆盖）：
  - 书目路径与来源根目录重合时**不移动、也不删索引**（否则整库清空，且删除后扫描又重建）；
  - 父目录已在列表里时，子路径不重复处理；
  - 移动失败的书目**保留索引**，避免“文件还在、书架却没了”。
- `DeleteOutcome.summary()` 给 Snackbar/Toast 用：删除本数、移入回收站项数、跳过根目录数、失败数。

### 5.7 封面

- 单本漫画：`PageStore.cover()` 取第 1 页生成 `covers/<bookId>.jpg`（宽 400px，缺失时现生成）。
- 合集封面 `PageStore.collectionCover()`，按优先级：
  1. `bookDao.lastReadUnder(path + "/%")`：该文件夹子树里 `lastReadTime` 最大的书 → 用它的封面（满足“读过就用最后读过的那本”）；
  2. 否则 `CollectionCoverSelector.choose(children)`：读过的成员优先，其次按标题自然序取第一个漫画；
  3. 索引里没有成员（根书架快速扫描只给纯文件夹建了合集索引）→ `CollectionDiskPicker.firstComic()` 直接在磁盘找：当前目录按自然序第一个「含图文件夹 / 压缩包」，没有就下钻子文件夹（最多 2 层），再用它的第一页；
  4. 全都找不到（空文件夹/加密打不开）保持黄色文件夹占位。
- 合集封面缓存 `covers/<id>.jpg` + `covers/<id>.member`，marker 记签名：`id:<成员id>` 或 `fs:<路径>@<mtime>`；签名变化就重生成，所以“快速扫描封面”在进入过文件夹（成员入库）后会自动换成正式成员封面。
- 书架侧 `rememberCoverFile` 观察 `PageStore.coverVersion`：删除/扫描/删页后自增，重新调用 `cover()`；`AsyncImage` 用带代际的 `ImageRequest.memoryCacheKey`，避免 Coil 内存缓存继续显示被删文件夹的旧封面。`ON_RESUME` 也会刷新。


## 6. 阅读器架构

### 6.1 视图层

- 页模式：`ViewPager2`。
- 垂直卷动：纵向 `RecyclerView`（每页高度按宽度等比）。
- 水平卷动：横向 `RecyclerView`（`reverseLayout` 按阅读方向），固定符合高度。
- 单页内容：`ZoneTouchImageView`（继承 SubsamplingScaleImageView）或 GIF 的 `ZoneFrameLayout`。
- 覆盖层：Compose 菜单 `ReaderMenuSheet`、进度面板、书签/跳页/密码/设置；阅读画面本身不是 Compose。

### 6.2 页模式方向（关键）

- ViewPager2 **永远 LTR**，不要设置 `layoutDirection=RTL`。
- RTL 通过 `PageAdapter(reverseOrder=true)` 在适配器内反转：position 0 显示逻辑最后一页。
- 因此手指右滑 = position-1 = 逻辑下一页；LTR 手指左滑 = 下一页。
- `PageAdapter.itemOfPage(pageIndex)` / `pageOfItem(position)` 是唯一映射入口；增加页跳转/回调必须走它，否则 RTL 会反。
- 翻页提交统一 `applySubmit`：`target = adapter.itemOfPage(current)`；相邻页用 `setCurrentItem(target, true)` 播动画，非相邻/初始恢复用 false。

### 6.3 触摸分工（最容易改坏）

- 普通页（不旋转/不半页/不裁边/不溢出）：`ignoreTouches=true`。
  - ViewPager2 原生拖动/回弹/翻页；
  - Activity 负责单击分区、长按提示、双指缩放、下拉书签（跟手下移，松手过阈值才生效）。
- 符合高度且横向溢出页（`fitOverflowX=true`）：
  - `pager.isUserInputEnabled=false`，SSIV 平移当前页；
  - 拖到边缘后的下一次滑动，Activity 判定 `canPanHorizontally(dx)==false` 后 `turnPage`。
- 自动旋转页（`rotationQuarterTurns != 0`）：pager 输入关闭，Activity 横向滑动松手直接 turnPage。
- 半页页（halfPage）：pager 输入关闭，SSIV 接收；Activity 处理半页手势。
- 缩放态（Activity `ScaleGestureDetector` 驱动）：
  - pager 输入关闭；单指 MOVE 由 Activity 调 `panZoom`；
  - 单击退出缩放；缩放态禁止分区动作和长按提示。
- `ReaderSurfaceHolder.syncPagerInput()` 是 pager 输入开关的唯一入口；条件为：非溢出、非旋转、非半页、非缩放。
- Activity `dispatchTouchEvent` 里还有面板/顶栏命中保护：触摸起始在底部面板或顶栏时直接交给子层，不触发分区/翻页；点面板外空白关闭面板（不限按下时长）。

### 6.4 对齐/旋转/半页

- 对齐模式：`FIT_WIDTH/FIT_HEIGHT/ORIGINAL/SMART`。
- 横竖屏独立：`fitModePortrait` / `fitModeLandscape`；`ReaderSettings.fitModeFor(landscape)`。
- 页面实际用哪套：屏幕方向 XOR 页面是否旋转 90°（旋转后视觉方向变化）。
- `rotationMode=FOLLOW_SYSTEM/PORTRAIT/LANDSCAPE/LANDSCAPE_FLIP/AUTO_BY_RATIO`。
  - `AUTO_BY_RATIO` 只旋转页模式横图，界面保持竖屏；阈值 `autoRotateThresholdPercent`。
- 半页：`WidePagePolicy.shouldHalfPage`，宽高比超过阈值且开启时，左右半页显示；RTL 从右半开始。
- 自动裁边：`CropDetector` 四边背景色检测，收益不足不裁；`PageStore.cropFraction` 缓存。
- 纵向宽图拆分：仅文件夹漫画 `VerticalDisplayPlanner`，压缩包不拆。

### 6.5 翻页动画

- `PageAnimations` 用 ViewPager2 PageTransformer 实现：无 / 左右滑入 / 上下滑入 / 淡入淡出 / 左右翻转 / 书本近似。
- “无”只保证程序化跳页瞬切；原生拖动本身仍有跟手位移。
- 不要把动画和手势驱动混在一起；之前 fakeDrag 方案已废弃。

### 6.6 进度面板

- Compose 底部面板，`state.showingPanel`。
- 面板整体包在 `LocalLayoutDirection = Rtl/Ltr`（由阅读方向 + panelFlow 决定）。
- **缩略图列表**：放大到约 1/3 宽、当前页居中、LazyRow 强制 LTR + 显式反转数据（`reversePanel`），不要再套 `reverseLayout`。
- 进度条：自定义 `DotProgressSlider`，圆点拇指，高度 30dp，位于最底部；页码在两端，页码顺序随 `reversePanel` 交换（RTL：左总页数、右当前页）。
- 标题居中在缩略图下方；控制按钮 36dp 紧凑行，含「删页」和红色“删除书籍”按钮（删除书籍走统一确认弹窗）。
- 「删页」只支持图片文件夹漫画（`File(book.path).isDirectory`）：确认后直接删磁盘图片，重排 pages 索引，删除/前移书签，夹取续读进度，更新 pageCount/size/dateModified，并 `pageStore.clearBook` 清缓存。压缩包（zip/rar/7z/tar）不重打包，点击只 Toast 提示不支持；最后一页也不允许删（至少保留一页）。
- 面板外点击关闭：面板高度用 `onSizeChanged` 实测（`panelHeightPx`），不再用 340dp 估算；关闭判定**不限按下时长**，只要位移小就算点击。面板外滑动仍翻页且面板保持。
- 面板内空白点击由面板自身吞掉（`detectTapGestures`），不再穿透到下层页面触摸区触发翻页/分区动作。
- 自动隐藏默认 0（不隐藏）；新配置键 `panel_autohide_v2`，旧 3 秒默认不会继续生效。
- 面板内触摸保护依赖 `ACTION_DOWN` 时的 `touchInPanel` 计算；**删掉这段会导致面板按钮全部点不了**。

### 6.7 触摸分区（PV 11 区）

`TouchZones`：

- 列宽模式：
  - `PV`：28% / 44% / 28%（实测，默认）；
  - `WIDE_SIDES`：32% / 36% / 32%；
  - `EQUAL`：三列等宽。
- 行边界（相对可用画面高度）：0.164 / 0.421 / 0.608 / 0.835 / 0.999。
- 11 区：
  - 0-2 顶部三格；
  - 3 左侧大格（ROW1→ROW4），4/5 中列上两格，6 右侧大格（ROW1→ROW4）；
  - 7 中列“我的书柜”；
  - 8-10 底部三格。
- 默认动作：`FIT_WIDTH, FILE_BROWSER, FIT_HEIGHT, NEXT, SCREEN_DEFAULT, MENU, PREV, GO_SHELF, NEXT_BOOK, PANEL, PREV_BOOK`。
- **位置绝对固定，不随 RTL 镜像**；`regionAt` 不做左右翻转。
- 旧配置兼容已放弃：`zone_layout_version < 2` 时直接使用 `DEFAULT`；保存分区时写版本 2。不要再做 token 数量硬迁移。
- 设置对话框 `actionLabel()` 必须包含新增动作，否则显示“无”。
- 长按/单击提示覆盖层用 `regions()` 画 11 个矩形；`onlyRegion` 只画当前格；刘海 SAFE 时整体下移。

## 7. 设置与配置

DataStore 名 `mandu_settings`，`ReaderSettings` 是唯一配置模型。新增设置步骤：

1. `ReaderSettings` 加字段 + 默认值；
2. `SettingsRepository.settings` 读取 `p[Keys.X] ?: default`；
3. 加 `setX()`；
4. `Keys` 加 Preferences key；
5. UI（SettingsScreen / ReaderMenuSheet）加选项；
6. 如果影响页面布局/手势，确认要加入 ReaderContent 的 `key(...)` 重建条件（当前包含 mode/fitMode/imageAnchor/rotationMode/readingDirection/configuration orientation）。

注意事项：

- 旧 key 想改默认值又不想被旧值覆盖时，用新 key（如 panel_autohide_v2）。
- `onboarding_done`：首次启动引导是否已看过；只影响「书架为空且未看过」时是否自动弹，关掉即写 true，不参与其它逻辑。
- `openMode=ASK` 已废弃：读取时映射成 RESUME；默认续读，不弹询问。
- `launchMode` 默认 `LAST_READ`（继续上次阅读）：`AppRoot` 必须**等 DataStore 首帧**再判断，不能拿 `ReaderSettings()` 的默认值判断（旧实现因此永远读到 SHELF，冷启动从不续读）；没有阅读记录时留在书架。
- `last_shelf_*` 只用于冷启动恢复书架：`null` 表示根书架；恢复前校验文件夹仍存在，避免落进空目录。
- 关闭系统动画/无动画只影响程序化翻页，不影响拖动。
- 设置页是二级导航（主列表 → 子页），`initialSection` 可从阅读器菜单直达“阅读”。
- 设置主列表按使用场景分 5 组：阅读 / 书架 / 外观 / 操作与面板 / 通用。操作与面板合并触摸分区、点击/长按提示、进度面板；通用合并启动方式、密码、清理，避免“触摸操作/启动与打开”只有 2 项的碎片分组。
- 长按提示开关 `zoneLongPressHintEnabled`（默认 true）：关闭后不排长按 runnable，`showZoneHint(null)` 直接返回；点击区域提示不受影响。
- 设置页亮度滑块用自定义 `Slider` 的 thumb/track 槽：两端太阳图标、金色渐变轨道、圆形白滑块带金边。
- `brightnessMode`/`brightnessPercent`：`FOLLOW_SYSTEM` 时窗口 `screenBrightness=-1` 交还系统；`CUSTOM` 时按百分比覆盖窗口。左边缘滑动和 BRIGHT_UP/DOWN 分区动作会切到 `CUSTOM` 并把当前百分比写回设置；设置页「阅读 → 阅读亮度」也可直接切换/拖动。
- 亮度变化只影响窗口，不参与 `PageAdapter` 的 `settingsChanged` 比较（否则每次调亮度都会 `notifyDataSetChanged` 重载当前页）。

## 8. 密码与缓存

- `SecretsRepository`：Android Keystore AES-GCM 加密密码，存 `archive_secrets`；来源默认密码存 `sources.defaultPasswordCipher`。
- `PageStore`：
  - `cacheDir/mandu/pages/<bookId>/<index>.<ext>` 压缩包页解压缓存；按 `pageCacheMb` 做 LRU 淘汰；
  - `thumbs/` 书架/面板缩略图；`covers/` 合集封面；
  - `cropCache` 64 项内存缓存裁白边结果；
  - 文件夹漫画直接读原图，不解压。
- 删除书/来源/失效项时必须 `pageStore.clearBook(bookId)`，否则缓存残留。

## 9. 关键交互细节

- 书架顶栏（`ShelfScreen`）：标题 + 排序 + 视图切换 + 搜索 + 更多（⋮）。多选（复选）、源目录列表、添加来源、重新扫描全部来源、设置都收进 ⋮，避免顶栏一排图标。
- 书架搜索：`BookSearch.query(books, q, scopePath)`——标题/路径包含匹配（大小写不敏感），标题前缀优先，最多 300 条；根书架搜全库，进入文件夹后只搜该文件夹子树（`scopePath` 用路径前缀判断，`/lib/00/` 不会命中 `/lib/001/`）。结果点漫画直接进阅读器，点合集进文件夹；左上角返回或系统返回关闭。
- 书架多选：从 ⋮「复选（多选）」进入，顶栏切换为「已选 N 项 / 全选 / 删除 / 关闭」，卡片显示勾选圈。
- 长按封面 → 详情弹窗的「重新扫描此漫画 / 重新扫描此文件夹」只刷新这一项：合集走 `syncFolder` 扫该文件夹一层，漫画走 `revalidateBook` 校验页列表；不会重扫整个来源。刷新前会 `pageStore.clearCover` 让封面重建。
- 空书架：显示「书架还是空的」+ 说明 + **「添加漫画文件夹」按钮**（同一个权限/选目录流程）+「查看使用说明」入口；不要再写“点右下角 +”，书架没有悬浮按钮。
- 首次启动引导 `OnboardingDialog`：书架为空且 `onboarding_done=false` 时延迟 0.9s 自动弹一次（3 步：介绍 / 添加文件夹 / 阅读手势），跳过或看完写 `onboarding_done=true`；⋮ →「新手引导」可随时重看。
- 使用说明 `ui/help/HelpScreen`：全屏可滚动（添加目录、书架、阅读手势、封面、删除、常见问题），入口在 ⋮ →「使用说明」和空书架的「查看使用说明」。
- 阅读器默认无顶栏；菜单由触摸区 MENU 或分区打开。
- 菜单打开时 `readerOverlayOpen=true`，Activity 不处理页面手势；菜单内左右滑切 Tab、上下滚。
- 单击动作立即执行；区域提示只做视觉高亮（可配置 0.1–3s）；长按显示全部 3s，可用 `zoneLongPressHintEnabled` 关闭。
- 下拉书签：仅页模式、非缩放/溢出/旋转/半页。手指下拉时 pager 整体 `translationY` 跟手下移（阻尼 0.58，最多 34% 屏高），顶部提示随下移量淡入；下移量达到 84dp 后变金色「松开完成添加」并震动。松手只看当前下移量：达到阈值才 toggle 当前页书签；没拉够、或拉过又回拉到阈值以下再松手，阅读面回弹且不生效。已有书签时文案为「下拉/松开取消书签」。卷动模式的纵向拖动属于滚动，不参与该手势。
- 左边缘亮度：从左侧约 40dp（宽屏 6% 屏宽）内竖直拖动，向上变亮、向下变暗；跟手设置窗口 `screenBrightness`，中央 HUD 用 Material3 `CircularProgressIndicator` 圆环显示太阳图标和百分比，松手 0.9s 后淡出。开始拖动会自动切到「独立调节」并持久化；分区动作 BRIGHT_UP/DOWN 也走同一逻辑（±10%）。
- 系统返回键：阅读器 finish；书架子文件夹逐级上一级（`NavState.goUp()`，栈空才退出 App）；设置/来源返回书架。阅读器内先逐层关闭覆盖层（进度面板 → 阅读菜单 → 阅读设置），都没有才退出阅读器。
- 进度面板是**模态覆盖层**：面板外任何触摸（单击/拖动/多指）在 `ACTION_DOWN` 就被 `ReaderActivity.panelBlockTracking` 吃掉，单击只 `hidePanel()`，不会落到分区动作/翻页/滚动；面板根布局还有整屏透明遮罩兜底。`handleZone` 里再挡一层 `showingPanel || readerOverlayOpen`，因为 SSIV/GIF 会自己判定单击并直接调 `handleZone`，绕过 `dispatchTouchEvent`。面板/菜单打开时也不弹长按分区提示与区域点击提示；双指缩放同样不作用于被盖住的页面。
- 边缘向内滑退出（`EdgeBackGesture`）：起点在屏幕左/右最外侧 12dp 内、向中间滑 ≥ max(64dp, 屏宽 12%)、横向位移 > 纵向 1.8 倍、800ms 内完成时 finish 阅读器。与翻页/亮度/下拉书签互斥（缩放、面板、菜单、长按提示、多指时都不触发）；判定放在 `dispatchTouchEvent` 的 `ACTION_UP` 开头，早于 pager 翻页和分区动作。
- 启动续读：`AppRoot` 收到真实设置后，`launchMode=LAST_READ` 且 `mostRecentlyRead()` 有进度页的书时直接 `ReaderActivity.start(id)`，期间用主题背景遮住书架（回到 MainActivity 的 `ON_RESUME` 揭开，最多 1.5s 兜底）。
- 文件浏览器分区动作会 finish ReaderActivity 并用 `MainActivity.EXTRA_INITIAL_ROUTE="SOURCES"` 打开来源页。
- 打开书籍默认续读（`OpenMode.RESUME`），不问；无进度从第 1 页。

## 10. 已踩过的坑（重要）

1. **双页功能已彻底移除**：`PAGER_DOUBLE`、双页 mapping、`doublePage` 设置字段、`SpreadMapping`、`PageStepper` 均已删除；不要再恢复。
2. **RTL 不要交给 ViewPager2 layoutDirection**：会和 fakeDrag/手动方向叠加成双重反转；统一 LTR + reverseOrder。
3. **fakeDrag 方案已废弃**：曾用于“先平移再翻页”，在 RTL/边缘/阈值上反复出问题；现在只用原生 pager + 溢出手动接管。
4. **SSIV 会吞触摸**：普通页要 `ignoreTouches=true` 才能让 pager 收到拖动；溢出/旋转/半页则反过来由 SSIV/Activity 接管，并关闭 pager 输入。
5. **不要重复反转缩略图**：面板已提供 RTL LayoutDirection；缩略图列表强制 LTR + 手动反转 + `scrollToItem` 居中，三者只能有一套。
6. **进度面板命中计算不能丢**：`touchInPanel` 必须在 `ACTION_DOWN` 计算并早返回，否则面板按钮会被“点外部关闭面板”吞掉。
7. **旧触摸配置迁移是坑**：token 数量/顺序多次变化；现在用版本号直接重置，不要再写复杂迁移。
8. **fitMode 修改要重建 pager**：仅 notifyDataSetChanged 可能不生效；`ReaderContent` 的 key 要包含影响布局的设置和屏幕方向。
9. **自动换行/旋转后 onPageSelected 可能误报**：用 `suppress`/`guardUntil` 短暂屏蔽并恢复 current，避免“横屏退一页”。
10. **扫描全量递归太慢**：自动同步只扫一层；不要为了“发现新内容”递归整个来源。
11. **书架页没有订阅 sources**：`scanAll()` 曾用 `sources.value` 得到空列表；必须 `library.sources.first()`。
12. **删除文件不要保留 MISSING**：扫描时直接删索引+缓存；只有直接打开旧书时才可能临时标 MISSING。
13. **删单页只动文件夹漫画**：压缩包不做重打包；删页要同时重排 pages 索引、书签 pageIndex、续读进度，并清该书页/缩略图/封面缓存，不能只删文件。
13. **无动画/动画不能混手势**：翻页动画只通过 PageTransformer；不要用动画驱动触摸。
14. **单元测试不要依赖 android.graphics**：JVM 测试会 “not mocked”，用纯数据类（如 `CropBox`）而不是 `RectF`。
15. **无线调试端口分两种**：pair 端口配对后关闭，必须用主端口 connect；MagicOS 可能不显示主端口，需要扫描/复制。
16. **`adb install -r -g` 保留数据**：不要卸载；debug/release 同签名可互覆盖。
17. **状态栏无线调试通知会挡 UI**：自动化点击前等它消失。
18. **Panel 自动隐藏默认值变更**：用新 key 避免旧默认 3 秒继续生效。
19. **页码/缩略图方向统一由 `reversePanel` 派生**：RTL+LTR 两套方向只留一个来源，避免各自反转。
20. **Room v1 destructive migration**：改 schema 会清库；需要保数据必须加 Migration，别默认以为数据还在。
21. **屏幕旋转恢复页也要做 RTL 映射**：`onRotationChanged` 若直接用 `state.current` 调 `setCurrentItem`，在 reverseOrder 下会跳到错误页；必须 `adapter.itemOfPage(current)`。
22. **BOOK 动画不要读 `pager.layoutDirection`**：pager 恒为 LTR，RTL 书页轴会错；要显式传阅读方向给 `PageAnimations.apply`。
23. **`TouchZones.parse` 已不做旧 token 迁移**：长度不等于 11 直接回 DEFAULT；不要再加 9/10/15 分支，否则会二次迁移。

## 11. 修改检查清单

改阅读器手势/翻页：

- 普通页、溢出页、旋转页、半页、缩放态五种情况都要过一遍；
- RTL 和 LTR 都试；
- 单击分区、长按提示、下拉书签、双指缩放、面板按钮都不应回归；
- 翻页后页码/缩略图/标题/进度条同步。

改触摸区：

- `regions()` 11 个矩形无空洞、无重叠；
- 设置对话框与实际命中一致（位置固定，不镜像）；
- `actionLabel` 有新动作文字；
- 旧配置版本重置逻辑不破坏新配置保存。

改扫描：

- 根书架/进入文件夹/手动全量三种范围；
- 新增、删除、改名、压缩包改大小、合集删除；
- 未变化项不解析内容；
- 删除缓存确实清理；
- 进度文案正常。

改设置：

- 默认值迁移策略（新 key / 版本号）；
- pager key 是否要加；
- 深色/浅色、RTL、刘海 SAFE 下 UI 正常。

## 12. 当前已知限制

- 页模式普通页双指缩放由 Activity 驱动，缩放后只能单指平移，不能拖动翻页；单击退出缩放。
- 没有真正的纸张卷页效果，只有近似 PageTransformer。
- “无翻页动画”无法让手指拖动过程完全无位移。
- 半页 + 缩放边界只做了“缩放态不误翻页”，没有更复杂的边缘回弹。
- 书架合集封面依赖成员封面，空合集显示占位。
- 扫描进度是不确定进度，没有精确百分比（避免预遍历）。
- 自动同步默认 60 秒防抖，快速连续进出同一目录不会重复扫。
- `fitOverflowX` 的判定用 displayMetrics 估算，刘海 SAFE 模式页面实际高度更小，极端比例下可能把“其实不溢出”的页当成溢出；如需精修，应改为布局完成后按实际 view 尺寸判定。
- swipe/panState/clipPan/双页等废弃入口已在本轮清理；若后续发现同名旧接口，先确认是否被新代码调用再删除。
