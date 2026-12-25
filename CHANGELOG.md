# 漫读（ManDu）Changelog

> 记录规则：每次改代码/资源/文档，都在本文件**顶部**追加当天条目。
> 每条至少写清：**改了什么、为什么改、影响范围、怎么验证**。
> 只写“优化/修复”不算记录；要能让人从条目追溯到具体问题和决策。

格式建议：

```markdown
## YYYY-MM-DD
### Added / Changed / Fixed / Removed / Docs
- 改了什么。
  - 原因：为什么要改（现象、旧实现的坑、用户反馈）。
  - 影响：涉及文件/功能/设置项。
  - 验证：构建/单测/真机项。
```

---

## 2026-12-25

### Docs（补充 v1.0.0 发布包 VirusTotal 扫描结果）
- `README.md` 新增「病毒扫描」小节，记录 2026-12-25 对 `ManDu-release-1.0.apk`（SHA-256 `ac63dd115bbeefe1d0c7f004941eacc7f4ce314fd33dbd035855e34e6dc19a29`）的 VirusTotal 报告：页面显示 **0 / 66 家安全厂商报毒**（详细统计 0 malicious、0 suspicious、66 undetected、1 timeout、7 type-unsupported）；新增报告截图 `assets/virustotal-1.0.0.png`，并注明多引擎结果仅供参考、仍需核对 SHA-256。
  - 原因：公开分享的 APK 需要可核对的第三方安全扫描结果；cangku.moe 稿件 230605 也因缺少 VirusTotal 结果被退回（退回理由「请增加 https://www.virustotal.com/gui/ 病毒扫描结果」），需要同步补全。
  - 影响：仅文档与扫描证据；未改代码、资源、构建配置或应用行为，APK 未重新构建，`versionName 1.0 / versionCode 1`、`v1.0.0` tag 与 Release 附件保持不变。同日 cangku.moe 文章 230605 的正文新增「六、病毒扫描结果」并重新提交审核。
  - 验证：VirusTotal 报告页截图、`/ui/files/<sha256>` 返回的 `last_analysis_stats` 为 `{malicious:0, suspicious:0, undetected:66, timeout:1, type-unsupported:7}`，文件大小 14,831,636 字节、SHA-256 与本地发布包一致，扫描时间 2026-12-25 21:07（UTC+8）；`git diff --check` 通过。未改代码，无需重跑单测或重新构建 APK。

## 2026-12-19

### Docs / Changed（公开 GitHub 仓库与 v1.0.0 首发准备）
- 重写 `README.md` 为公开仓库版本：按「下载安装 / 功能 / 从源码构建 / 项目结构 / 文档 / 反馈 / 许可证」重组，去掉本机盘符路径与“自用”措辞；补充 Android 8.0+、开发签名仅用于侧载、Gradle Wrapper 构建命令，以及应用未申请网络权限等说明。
  - 原因：原 README 是作者本机工作笔记（`E:\learn\...`、本机 Gradle 路径、早已删除的双页里程碑条目），外部读者无法照着构建，也不适合作为 GitHub 项目首页。
  - 影响：仅文档；代码、运行时行为、设置默认值均未变，`docs/DESIGN.md` 无需更新。
- 新增 Gradle Wrapper（`gradlew`、`gradlew.bat`、`gradle/wrapper/*`，Gradle 8.9，`distributionSha256Sum` 固定官方校验值）与 `.gitattributes`（统一换行与二进制标记）；`.gitignore` 增补 `.kotlin/`、`.android_tool/`、`.tmp/`、`.tmp_yc/`、`dist/`、`*.apk`、`*.aab`、`*.idsig`。
  - 原因：原仓库没有 Wrapper，只能依赖作者本机安装的 Gradle；临时目录、APK 与 `dist/` 也不应进入源码历史。
  - 影响：只涉及构建入口与仓库整理，不改变应用行为。
- 公开前脱敏 `CHANGELOG.md` 中 3 处局域网无线调试地址（改为「局域网无线调试」）；在本文件顶部补记本次发布。
- 发布：公开仓库 `https://github.com/stjianshen/ManDu`（默认分支 `main`，首次提交并打标签 `v1.0.0`）；GitHub Release `v1.0.0` 的附件为 `ManDu-release-1.0.apk` 与 `SHA256SUMS.txt`。仓库暂未添加开源许可证。
- 验证：
  - `gradlew --no-daemon --console=plain --rerun-tasks --no-build-cache -Pkotlin.compiler.execution.strategy=in-process testDebugUnitTest`（`TEMP` 指向工作区内 `.tmp/temp`）：**BUILD SUCCESSFUL in 1m 41s**，25 个任务实际执行；21 个测试套件 **109 项，0 失败 / 0 错误 / 0 跳过**（结果时间戳 2026-12-19）。
  - `gradlew testDebugUnitTest assembleRelease`：**BUILD SUCCESSFUL**；`app/build/outputs/apk/release/app-release.apk` 与 `dist/ManDu-release-1.0.apk` 的 SHA-256 均为 `AC63DD115BBEEFE1D0C7F004941EACC7F4CE314FD33DBD035855E34E6DC19A29`（14,831,636 字节）。
  - `apksigner verify`：APK Signature Scheme v2 验证通过，单签名证书 `CN=ManDu Debug, O=ManDu, C=CN`；`aapt2 dump badging`：`com.linxi.mandu`、versionName `1.0`、versionCode `1`、targetSdk 34，权限列表无 `INTERNET`。
  - 已发布的 GitHub 仓库与 Release 可匿名访问；附件下载后的 SHA-256 与本地发布包一致（`SHA256SUMS.txt` 同时记录）。

## 2026-12-13

### Fixed（进度面板打开时的单击/遮挡关系：面板外点击只关面板，绝不再触发分区动作）
- 进度面板改成真正意义上的**模态覆盖层**（`ui/reader/ReaderActivity.kt`）：
  - 面板外的触摸在 `ACTION_DOWN` 就被 `panelBlockTracking` 整段吃掉：单击只关面板，拖动/多指也不会再漏给下层 pager/SSIV。旧实现只在 `ACTION_UP` 里判定单击，而且 `touchInPanel` 依赖 `panelHeightPx`（面板刚打开未测量时为 -1，会用 340dp 估算），这个窗口期/高度误差会把面板外点击漏成分区动作。
  - `handleZone` 增加最后一道闸门：`showingPanel || readerOverlayOpen` 时直接 return。SSIV/GIF 会自己判定单击并直接调 `handleZone`，绕过 `dispatchTouchEvent` 的拦截——这是用户看到「进度面板还在，但点击触发了单击触摸区」的根因。
  - 面板外单击统一走 `vm.hidePanel()`（不再 `togglePanel`），避免状态不同步时又把面板打开。
  - `ReaderBottomPanel` 根布局增加整屏透明遮罩：单击关闭面板并挡住下层页面（双保险，覆盖未测量/估算高度的那一帧）。
  - 面板/菜单/弹窗打开时不再弹长按分区提示和区域点击提示（提示层原来画在面板之上，会盖住面板）。
  - 双指缩放不再作用于被面板盖住的页面（`onScaleBegin` 检查 `showingPanel`）。
  - 系统返回键改为逐层关闭：进度面板 → 阅读菜单 → 阅读设置 → 退出阅读器（原来直接退出阅读器）。
- 影响：`ReaderActivity.kt`（dispatchTouchEvent / handleZone / showZoneHint / onScaleBegin / ReaderBottomPanel / ReaderContent 的 BackHandler）、`docs/DESIGN.md` 手势与返回说明、`AGENTS.md` 约定 7。
- 验证：
  - `testDebugUnitTest` **109 项全过**（无新增单测：改动都在 Android 触摸分发/Compose 层，核心闸门是 `handleZone` 的两行守卫）；
  - `assembleDebug` / `assembleRelease` 成功；release 包已 `-r` 覆盖安装到真机（保留书架与设置，`lastUpdateTime` 已更新）；
  - 真机 BRM-AN00（局域网无线调试，1440×3104）：
    - 点下中打开进度面板（`桜桃喵 NO.228 心跳不息 [58P 1.47GB]`、第 48 页）；
    - 点面板外顶部中央（zone 1 = MENU）→ 面板关闭、没弹菜单、页码仍 48；
    - 面板开着点左中（zone 3 = PREV）→ 面板关闭、页码仍 48、没翻页；
    - 面板开着按系统返回 → 面板关闭，仍停在 `ReaderActivity`；
    - 用户此前手动复测同样反馈无问题。

### Fixed（书架文件夹逐级返回，不再从子文件夹直接回根）
- 书架文件夹导航从「单个 `collectionPath`」改成**层级栈**（`ui/NavState.kt` + 新增 `ui/FolderTrail.kt` + `ui/AppRoot.kt`）：
  - `NavState` 新增 `folderStack`（根 → 00 → 01），`collectionPath` 取栈顶；`openFolder()` 压栈/截断到已存在的祖先，`goUp()` 只弹一层。
  - `AppRoot` 的系统返回与 `ShelfScreen` 顶栏返回箭头都走 `goUp()`；只有回到根书架（栈空）才不拦截、交回系统退出 App。
  - 冷启动/Activity 重建：用 `FolderTrail.stackFor(lastShelfPath, 来源根)` 把 `/来源/00/01` 反推成 `[/来源/00, /来源/00/01]`，并逐层用 `collectionExists` 过滤已删除的中间层；恢复后返回仍然是一层层往上。
  - 原因：旧实现只有一个 `collectionPath`，返回一律置 `null`，所以 `根 → 00 → 01` 在 01 返回会直接跳根；用户预期的「返回上一层」不存在。阅读器退出（边缘内滑 / 系统返回）仍然只是 `finish()` 回 MainActivity，落点由这条链路决定，重建后也不会掉根。
- 新增单测 `FolderTrailTest` 9 项：一层/两层还原、来源根本身、跨来源根、嵌套来源根取最长、尾斜杠、逐层进出、重复祖先截断、同名前缀兄弟目录不算父子。
- 文档：`docs/DESIGN.md` 应用入口与系统返回两处改为层级栈说明；`AGENTS.md` 新增约定 22（文件夹必须是层级栈）并把单测数改为 109；`README.md` 同步 109。
- 验证：
  - `testDebugUnitTest` **109 项全过**（原 100 + 新增 9）；
  - `assembleDebug` / `assembleRelease` 成功，`dist/ManDu-debug-1.0.apk`、`dist/ManDu-release-1.0.apk` 已覆盖为新包（release 包内 `classes2.dex` 已确认含 `FolderTrail`）；
  - 真机 BRM-AN00：根书架 → `00` → `NO.095 - 疯猫ss - OL真爱本子[125P-2.59GB]` → 打开子项 `ol` → 边缘向内滑（x 4→900px，260ms）→ 回到 `NO.095` 文件夹（标题与退出前一致，不是根）；随后连续系统返回：`NO.095` → `00` → `漫读`（根）→ 再返回退出 App。用户此前手动复测同样反馈无问题。

## 2026-12-07

### Added / Fixed（冷启动直接续读 + 边缘滑动退出 + 书架位置跨进程记忆）
- **启动直接进入上次阅读（默认）**（`ui/AppRoot.kt` + `data/settings/SettingsRepository.kt`）：
  - 旧实现用 `collectAsStateWithLifecycle(initialValue = ReaderSettings())` 读设置，`LaunchedEffect` 第一次组合时 DataStore 还没发出真实值，`launchMode` 恒为默认的 `SHELF`，所以「继续上次阅读」在冷启动时**永远不生效**，每次都停在书架。现在先收集成 `ReaderSettings?`，等首帧真实设置到达后再判断；`launchMode` 默认值改为 `LAST_READ`。
  - 有 `mostRecentlyRead()`（`lastReadTime > 0` 且 `pageCount > 0`）时直接 `ReaderActivity.start(id)`，由阅读器按 `openMode=RESUME` 回到上次那一页；没有记录或 `initialRoute`（文件浏览器/设置入口）时留在书架。
  - 自动进入阅读器期间用主题背景遮住书架，避免「书架闪一下」；MainActivity `ON_RESUME` 揭开，最多 1.5s 兜底。
- **屏幕边缘向中间滑退出阅读器**（新增 `ui/reader/EdgeBackGesture.kt` + `ReaderActivity.dispatchTouchEvent`）：
  - 起点在屏幕最左/最右 12dp 内、向中间滑 ≥ max(64dp, 屏宽 12%)、横向 > 纵向 1.8 倍、800ms 内完成时 `finish()` 回书架；缩放、面板、菜单、长按提示、多指时都不触发。
  - 判定放在 `ACTION_UP` 最前面，早于 pager 翻页与分区动作；`ACTION_CANCEL`/多指/`onPause` 都会复位。
- **书架文件夹与滚动位置跨进程记忆**（`SettingsRepository` 新增 `last_shelf_path/mode/index/offset`，`ShelfScreen` 保存、`AppRoot` 恢复）：
  - 旧实现只有 `ShelfScrollMemory`（`rememberSaveable`），进程被杀/重启后 `NavState` 和滚动都回根书架第一行，即用户说的「每次都是 root 位置」。
  - `ShelfScreen` 在 `scrollRestored=true` 后随 `ON_PAUSE`/`onDispose` 保存，避免冷启动自动进阅读器时把还没铺开的列表误存成第 0 行；`AppRoot` 冷启动用 `LibraryRepository.collectionExists(path)` 校验文件夹仍存在后再恢复并给 `ShelfScrollMemory` 预置位置。
  - 写盘用 `SettingsRepository.persistLastShelf` + 应用级 `writeScope`：进入设置/来源时 `ShelfScreen` 离开组合，`rememberCoroutineScope` 会被取消，普通 `launch` 可能把这次保存丢掉。
- 文案/文档：设置「启动后进入」把「继续上次阅读（默认）」放前面；`HelpScreen` 增加启动续读、书架位置、边缘滑动退出说明；同步 `docs/DESIGN.md`、`AGENTS.md`（单测 92 → 100，新增约定 19–21）、`README.md`。
- 新增单测 `EdgeBackGestureTest` 8 项（左/右边缘触发、中间起点、反方向、超时、纵向、距离不足、边缘识别）。
- 验证：
  - `assembleDebug` / `assembleRelease` 成功；`testDebugUnitTest` **100 项全过**（新增 8 项）；更新 `dist/ManDu-release-1.0.apk` 并 `-r` 覆盖安装（保留数据）。
  - 真机 BRM-AN00（局域网无线调试，1440×3104）：
    - `am force-stop` 后冷启动：栈顶直接是 `ReaderActivity`，不是书架；进度面板显示第 8 页（不是第 1 页）；
    - 中部右滑（RTL 下一页）仍正常翻到第 9 页，未误退出；
    - 左边缘 8→760px、右边缘 1432→700px 向内滑 260ms：回到 MainActivity 书架；短距离 8→200px 不退出；
    - 进入 `00` 文件夹滚动到 `NO.002…` 一带后回桌面、force-stop、冷启动 → 直接进阅读器；边缘滑出后书架仍是 `00` 同一行（截图哈希与退出前一致），`NO.010` 进度角标 8/23 → 9/23；
    - 从 `00` 打开 ⋮ →「设置」（ShelfScreen 离开组合）→ force-stop → 冷启动自动进阅读器 → 边缘滑出：书架仍回到 `00` 同一行，证明 onDispose 的写盘不会被 UI scope 取消。

## 2026-12-06

### Fixed（删除漫画/文件夹后索引与封面缓存不即时）
- `LibraryRepository.deleteBooks`：
  - pages/bookmarks/archive_secrets/books 的删除放进 `db.withTransaction`，一次提交，避免删到一半书架残留；
  - 删除后清掉被删项**所有祖先合集**的封面（`pageStore.clearCover`），并 `pageStore.invalidateCovers()`；
  - 扫描与删除共用 `scanMutex`，防止扫描进行中删除文件夹后又被扫描写回索引；`syncRoot/syncFolder/scanFolderDeep/scanSource/deleteFolderPage` 同样受该锁保护。
- `PageStore` 新增 `coverVersion` 代际；书架 `rememberCoverFile` 观察它并在变化时重新取封面；`AsyncImage` 使用带代际的 `ImageRequest.memoryCacheKey`，绕开 Coil 对同一文件路径的旧内存缓存。
- 删除单页（`deleteFolderPage`）、页列表变化（`revalidateBook`）、扫描/清理缺失后也会使封面代际失效；父合集封面会被清掉。
- 原因：删除文字索引是即时的，但父文件夹封面仍由 `covers/<id>.jpg` + Coil 内存缓存提供；删除子漫画/子文件夹后父卡片继续显示被删项的封面，看起来“文件夹还在书架上”。另外扫描与删除并发时，扫描可能在删除后把路径重新入库。
- 影响：`LibraryRepository`、`PageStore`、`ShelfScreen`、`AGENTS`（新增约定 18）、`docs/DESIGN.md`。
- 验证：真机 BRM-AN00，用临时合集 `00_zz_cover_test`（红/蓝两个子漫画）：
  - 父卡片 2 本、封面红色；删除红色子漫画后立刻变蓝色、1 本；
  - 删除含 2 本漫画的临时合集：卡片立刻消失，提示「已删除 3 本，1 项移入回收站」；
  - 删除空文件夹/单本漫画卡片同样立即消失；临时目录与回收站条目已清理；
  - `assembleDebug` / `assembleRelease` 成功，`testDebugUnitTest` 92 项全过；release 包已覆盖并安装。

### Fixed（书架文件夹/滚动位置在设置、阅读器往返后丢失）
- 新增 `ShelfScrollMemory`（`ui/shelf/ShelfScrollMemory.kt`）：按「文件夹路径 + 视图模式」保存 `LazyGridState/LazyListState` 的 `firstVisibleItemIndex/offset`；`AppRoot` 用 `rememberSaveable` 持有，`ShelfScreen` 在 `ON_PAUSE` 和 `onDispose` 保存，回到同一文件夹时恢复；进入没有记录的新文件夹回到顶部。
- `NavState` 改为 `rememberSaveable`（自定义 Saver），Activity 重建/从阅读器返回后仍停留在原文件夹，不再掉回根目录。
- 原因：`nav` 和 `LazyGridState` 都是普通 `remember`；进入设置时 ShelfScreen 整个离开组合，滚动状态被销毁；阅读器/后台导致 Activity 重建时当前文件夹也会丢失。
- 影响：`AppRoot`、`NavState`、`ShelfScreen`、新增 `ShelfScrollMemory`、README/DESIGN。
- 验证：真机 BRM-AN00：
  - 00 文件夹滚到「杂图 / 樱桃喵 NO.211」一带 → 进设置再返回，仍是 00 且同一行；
  - 从该位置打开漫画再返回，仍是同一位置；
  - 进入未访问过的 001 从顶部开始；再回 00 仍恢复原来的深度；
  - `assembleDebug` / `assembleRelease` 成功，`testDebugUnitTest` 92 项全过；release 包已覆盖并安装。

### Added（书架下拉两档扫描 + 进度面板删当前页）
- 书架/文件夹顶部下拉两档（`ShelfScreen` + `ShelfViewModel`）：
  - 第一档 `rescanCurrentLevel`：根书架对每个来源 `syncRoot`，文件夹 `syncFolder` 只扫当前一层；
  - 第二档 `deepScanCurrent`：根书架 `scanSource` 全部递归，文件夹 `scanFolderDeep` 递归子树；
  - 只在列表/网格顶部接管向下拖动，内容下移并在顶部显示对应提示（「松开重新扫描书架/当前文件夹」→「松开深度扫描…」）；未到阈值或拉回后松手回弹不触发；扫描中、多选、搜索、弹窗打开时不接管。
- 进度面板新增「删页」（`ReaderBottomPanel` + `ReaderViewModel.deleteCurrentPage` + `LibraryRepository.deleteFolderPage`）：
  - 仅图片文件夹漫画；确认弹窗显示文件路径、所在漫画、页码/总页数、文件大小和不可恢复警告；
  - 删除后重排 pages 索引、书签 pageIndex、续读进度，更新 pageCount/size/dateModified，`pageStore.clearBook` 清缓存，阅读器停在同位置的后一页；
  - 最后一页不允许删（至少保留一页）；压缩包不重打包，点击「删页」只 Toast 提示不支持。
  - 新增 `PageDeletion` 纯逻辑 + `PageDeletionTest` 4 项。
- 原因：用户希望书架下拉像书签一样分两档扫描；进度面板原来只能删整本，文件夹漫画需要删单页，而压缩包重打包（尤其 RAR/加密包）风险太高。
- 影响：`ShelfScreen`、`ShelfViewModel`、`ReaderActivity`、`ReaderViewModel`、`LibraryRepository`、`Daos`、新增 `PageDeletion`、`README`、`HelpScreen`、`AGENTS`（单测数 92 + 新约定）、`docs/DESIGN.md`。
- 验证：真机 BRM-AN00（1440×3104）：
  - 书架下拉第一档显示「松开重新扫描书架 / 只扫各来源根目录一层」，松手后提示「新增 1 本」；
  - 用临时文件夹漫画 3 页实测：删页 3→2→1，磁盘文件逐张删除，阅读器自动停到下一页，面板同步；最后一页删除被拒绝、文件保留；
  - 临时漫画目录已删除并重扫清理索引（搜索无结果）；
  - `assembleDebug` / `assembleRelease` 成功，`testDebugUnitTest` 92 项全过；release 包已覆盖 `dist/ManDu-release-1.0.apk` 并安装。

### Changed（设置分组重排 + 亮度滑块重做 + 长按提示开关）
- 设置主列表按使用场景重排为 5 组，去掉原来的 4 个碎片组：
  - **阅读**：亮度、阅读模式/方向、翻页/缩放/旋转、宽图/裁边、GIF/预加载/缓存；
  - **书架**：视图、排序、网格列数/间距、列表密度、阅读进度；
  - **外观**：主题、顶栏、刘海屏、菜单透明度；
  - **操作与面板**：原「触摸操作」+「进度面板」合并（触摸分区、点击/长按提示、触摸区宽度、缩略图预加载、自动隐藏、拖动联动）；
  - **通用**：原「启动与打开」+「维护」合并（启动后进入、打开书籍方式、记住密码、密码管理、清理失效）。
- 新增「长按显示触摸区域」开关（`zoneLongPressHintEnabled`，默认 true）：关闭后长按不排提示 runnable，`showZoneHint(null)` 直接返回；点击区域提示不受影响。
- 阅读亮度滑块重做：使用 Material3 `Slider` 的自定义 thumb/track 槽——两端太阳图标、金色渐变轨道、圆形白滑块带金边和阴影、百分比实时跟随；替换原来那条又粗又直的默认进度条。
- 原因：用户反馈设置里的亮度进度条太丑、长按触摸区无法关闭、分组太碎（触摸操作/启动与打开只有两项）。左边缘 HUD 保留上一条的 Material3 圆环。
- 顺手修正「PV 末世」→「PV 布局」。
- 影响：`SettingsScreen`、`SettingsRepository`、`ReaderActivity`（长按门控）、`HelpScreen`、`README.md`、`docs/DESIGN.md`。
- 验证：真机 BRM-AN00 截图确认 5 组布局、新亮度滑块在 30%/74%/100% 时圆形滑块不被裁切、长按开关可 off/on；`assembleDebug` / `assembleRelease` 成功，`testDebugUnitTest` 88 项全过；release 包已覆盖 `dist/ManDu-release-1.0.apk` 并安装。

### Changed（亮度 HUD：横条 → Material3 圆环）
- 用户反馈横条进度条太丑，左边缘亮度提示改为 Material3 `CircularProgressIndicator` 圆环 HUD：
  - 圆环内放太阳图标和百分比，下面「亮度」；外层 `Surface` 圆角卡 + 1dp 细边框 + 阴影；
  - 百分比用 `animateFloatAsState`（90ms）平滑跟随，避免松手/快速拖动时跳变；
  - 只替换视觉层，手势、持久化、跟随系统/独立调节逻辑不变。
- 原因：原横条是手写 Box 填充，视觉单薄、像临时控件；改用成熟 Material3 组件和系统 HUD 式圆环。
- 影响：`ReaderActivity.BrightnessOverlay`、`docs/DESIGN.md`。
- 验证：真机 BRM-AN00 截图确认 46% 圆环（太阳图标/百分比/「亮度」齐全）；`assembleDebug` / `testDebugUnitTest` 88 项全过；release 包已覆盖并安装。

### Added（阅读亮度：跟随系统 / 独立调节 + 左边缘手势）
- 新增阅读亮度设置（`data/settings/SettingsRepository.kt`）：`brightnessMode`（`FOLLOW_SYSTEM` 默认 / `CUSTOM`）+ `brightnessPercent`（1–100，默认 80）；设置 →「阅读」顶部新增「阅读亮度」，独立调节时显示滑块（松手生效，仅影响阅读页）。
- 阅读器按设置应用窗口亮度（`ReaderActivity.applyBrightnessSetting` + `ReaderContent` 的 `LaunchedEffect`）：跟随系统时 `screenBrightness=-1` 交还系统；独立调节时按百分比覆盖，打开/切换设置即时生效。
- 左边缘上下滑调亮度：`BrightnessGesture` 判定左侧 40dp（宽屏 6% 屏宽）以内，竖直拖动向上变亮、向下变暗；拖约 55% 屏高走完 100%。跟手改窗口亮度，中央 HUD（Material3 圆环，见上一条）显示太阳图标和百分比，松手 0.9s 后淡出。
  - 手势开始自动切到「独立调节」；松手把最终百分比写回设置；双指、系统取消、`onPause` 都会收尾。
  - 分区动作 `BRIGHT_UP` / `BRIGHT_DOWN` 改为 ±10% 并同样持久化 + 显示中央提示，不再只改当前窗口。
- `PageAdapter.submit` 的 settings 比较忽略亮度字段：亮度变化只影响窗口，不再 `notifyDataSetChanged` 重载当前页。
- 文案/文档：`HelpScreen`、`ShelfScreen` 快捷提示、`docs/DESIGN.md` 6.3 与设置说明、`AGENTS.md` 单测数量更新为 88。
- 验证：`assembleDebug` / `assembleRelease` 成功；`testDebugUnitTest` **88 项全过**（新增 `BrightnessGestureTest` 5 项）；真机 BRM-AN00（1440×3104，600dpi）实测：
  - 左边缘上滑：中央浮层随拖动显示 41%→59%→98% 等百分比，跟手变亮；松手后亮度设置切为「独立调节」；
  - 设置页把滑块拖到 51% 后，`dumpsys window` 中阅读器窗口出现 `sbrt=0.51`；切回「跟随系统」后该覆盖消失；
  - 亮度调整后下拉书签仍正常（「松开完成添加」→书签角标 + Toast），测试书签已清理；
  - 最终 release 包已覆盖 `dist/ManDu-release-1.0.apk` 并安装到真机（保留数据）。

### Changed（下拉书签：跟手下移 + 松手阈值确认）
- 下拉书签重做（`ui/reader/ReaderActivity.kt`）：页模式下手指下拉时 pager 整体 `translationY` 跟手下移（`BookmarkPull`：阻尼 0.58、最多 34% 屏高），顶部提示层随下移量淡入；下移量达到 84dp 后变金色「松开完成添加」并触发一次震动。
  - 松手时只看**当前**下移量：过阈值才 `toggleBookmark()`；没拉够、或拉过又回拉到阈值以下再松手，220ms 回弹且不改书签。
  - 已有书签时提示「下拉取消书签 / 松开取消书签」，保留原来的 toggle 语义。
  - 只在页模式、非缩放/溢出/旋转/半页、无菜单/面板覆盖时接管；下拉开始会收起顶栏并暂停 pager 手势，结束回到 `syncPagerInput()` 的原状态。卷动模式的纵向拖动仍是滚动，不参与。
  - 双指落下时先撤销下拉再交 `ScaleGestureDetector`，避免 `onScaleBegin` 刚关掉的 pager 又被 sync 回来；横竖屏切换后按当前屏幕重算阈值/最大位移；`onPause` 复位，避免回弹动画中断后把位移/禁用状态留在阅读器里。
  - 原因：旧实现只在 `ACTION_UP` 判断「纵向位移 >15% 屏高且 <900ms」，过程中没有任何反馈，容易误触或不知道有没有生效；参考小说阅读器的跟手下拉 + 松手确认。
- 新增纯数值逻辑 `ui/reader/BookmarkPull.kt` 与 `BookmarkPullTest`（7 项）：阻尼换算、最大位移、小窗口下仍能到阈值、阈值、回拉取消、进度夹取。
- 文案同步：`HelpScreen`、`ShelfScreen` 快捷提示、`docs/DESIGN.md` 6.3/手势说明；`AGENTS.md` 单测数量更新为 83。
- 验证：`assembleDebug` / `assembleRelease` 均成功；`testDebugUnitTest` 83 项全过（新增 7 项）；发布包已覆盖 `dist/ManDu-release-1.0.apk` 并真机安装（保留数据）；真机 BRM-AN00（1440×3104，600dpi）实测：
  - 长距离下拉过阈值：页面整体下移，提示变金色「松开完成添加」，松手后出现书签角标 +「已添加当前页书签」；
  - 已建书签时同样下拉：文案「松开取消书签」，松手移除书签；
  - 下拉距离不足（500px）松手：页面回弹，书签不变、无提示；
  - 横向滑动翻页与单击菜单在改动后仍正常。

### Added（删除确认弹窗：先看清楚再删）
- 删除确认弹窗现在展示**完整影响范围**（`LibraryRepository.previewDelete` + `DeletePreview`）：
  - 被删除的完整路径；
  - 本次会移除的书目数（漫画 / 合集分别计数）、总页数、总体积；
  - 合集会列出将一并删除的前 6 个成员路径，超出显示“…等共 N 项”；
  - 多选删除列出已选路径和合计影响；
  - 若选中来源根目录，提示“会被跳过”的项数。
- 原因：上次误删 `00` 时弹窗只有一个书名和路径，看不到合集内部规模，无法判断影响面。
- 影响：`ShelfScreen` 打开弹窗时异步查库统计；删除流程不变（仍走 `TrashStore` 移入回收站）。
- 验证：`testDebugUnitTest` 78 项全过；`assembleDebug` 成功。

### Fixed（07 号事故：删子文件夹把 00 连带删掉）
- **删除操作不再清理上级目录**：`LibraryRepository.deleteBooks` 里原来有一段“删完目录后向上清理变空的父目录”，会把变空的父文件夹直接删掉；再叠加一次扫描，父目录及其全部子项索引都会被清空。现已移除，删除只作用于选中路径本身。
  - 影响：`BookDeletion` 的 `parentChainForCleanup` 一并删除（含对应单测）；`deleteBooks` 只对 `BookDeletion.plan()` 给出的路径执行操作。
- **移动失败保留索引**：`TrashStore.move` 失败时不再删除该书目的 DB 记录（否则文件还在、书架却没了，下次扫描又冒出来）。

### Added（回收站，避免再次误删无法挽回）
- 删除改为**移入回收站**：文件移动到来源根目录下 `.mandu_trash/`（同一挂载点，O(1) 重命名），每个条目旁边写 `.meta` 记录原始路径；新增 `data/library/TrashStore.kt`。
- 书架 ⋮ →「回收站」（`ui/common/TrashScreen.kt`）：列出条目、单条恢复、清空（清空前确认）；恢复后自动重新扫描父目录重建索引。
- 扫描器跳过 `.` 开头的隐藏目录，`.mandu_trash` 不会被当成合集扫进书架。
- 删除确认弹窗：合集会显示成员数，按钮改为「移入回收站」，并提示可在「更多 → 回收站」恢复。
- 新增单测 `TrashStoreTest`（5 项）：移动/列出、恢复回原路径、同名加后缀、来源外不移动、清空。

### 验证
- `testDebugUnitTest` **78 项全过**；`assembleDebug` / `assembleRelease` 成功，`dist\ManDu-release-1.0.apk` 已更新。
- 真机 UI 验证受阻：漫读开着**应用锁（人脸/指纹）**，自动化点不进去，删除→回收站→恢复这条链路需要手动验证。

### Fixed
- 「4.27」这类**同时含压缩包和子文件夹**的目录扫描后只算 1 本（`DirectoryWalker`）：
  - 原因：`walk` 的 `isPack` 判定是“无压缩包 && 无图片 && 有子目录”，4.27 有压缩包 → 不算合集 → 它的压缩包/子目录漫画 `collectionPath=null` 散落到根书架；而 `scanLevel` 又把它当合集，两套规则互相打架，卡片只统计到 1 个直属合集。
  - 影响：`isPack` 改为“没有直接图片”（与 `scanLevel` 一致）。不含直接图片的目录一律是合集，里面的压缩包/子目录都挂在它下面。
- 未变化的成员不会更新归属（4.27 深度扫描后仍只有 1 本）：
  - 原因：`isUnchanged` 命中时只记路径、不记目标 collectionPath，`persist` 直接跳过，旧行保持 `collectionPath=null`。
  - 影响：`WalkResult.unchanged` 由 `Set<String>` 改为 `Map<String, String?>`；`persist`/`persistLevel` 对归属变化的行只更新 `collectionPath`，不重建页列表。深度扫描因此能修复历史散落数据。

### Changed
- 长按文件夹的「重新扫描此文件夹」改成**深度递归扫描**（`LibraryRepository.scanFolderDeep` → `LibraryScanner.scanFolder`），不再只扫一层；漫画的「重新扫描此漫画」仍是 `revalidateBook`。
- 单测 69 → **73**（新增：混合目录成为合集、只含压缩包的目录成为合集、未变化文件夹漫画/压缩包仍携带 collectionPath）。
- 同步 `docs/DESIGN.md`（5.1 分类规则、5.3 未变化项归属修正）与 `AGENTS.md`（单测数）。

### 验证（4.27 / 深度扫描）
- 真机：4.27 深度扫描前直属子项 1 本、19 个成员 `collectionPath=null` 散落在根书架；扫描后直属子项 20 本（19 漫画 + 1 子合集），散落为 0，卡片显示「4.27 · 20 本」，根书架不再出现重复卡片。
- `testDebugUnitTest` 73 项全过；`assembleDebug` 成功。

### Fixed
- 上次进度页被删除后，进度数据不再越界（`LibraryRepository.revalidateBook`）：
  - 原因：页数变少只更新了 `pageCount`，没修 `lastReadPage/lastReadEntry`；书架进度条按 `(lastReadPage+1)/pageCount` 画，会出现 5/4 这种脏数据，续读只能靠打开时临时夹取。
  - 影响：`revalidateBook` 发现页列表变化时用 `ResumeResolver` 把进度夹到有效范围并写库；打开书、长按「重新扫描此漫画」都会走这段逻辑。打开时若发生夹取，提示「上次的进度页已不存在，已跳到第 N 页」。
  - 不会闪退：整本没页时 `planOpen` 抛“没有可显示的页面”→ 阅读器显示「无法打开」错误页（可返回书架）；单页丢失显示「无法载入此页」占位。
- 阅读器接上 `PageAdapter.onPageLoadError`：某页文件缺失时 Toast「第 N 页：无法载入此页（文件可能已被删除）」，之前只显示占位图无提示。

### 验证（删页/续读）
- 单测 69 项全过（`ResumeResolverTest` 已覆盖“页标识消失→按上次页码夹取”“越界夹到最后一页”）；`assembleDebug` 成功。
- 说明：真机完整复现（塞测试漫画→读到最后一页→删页→重开）因手机当时在用未做，逻辑路径为 `planOpen → revalidateBook（夹取并写库）→ ResumeResolver → PageAdapter 占位兜底`。

### Changed
- 自动同步改成「每个进程、每个路径只扫一次」（`ShelfViewModel.autoSync`）：用 `autoSyncedPaths` 集合替代原来的 60 秒防抖。
  - 原因：应用一直开着时来回进出书架/文件夹会反复扫描（60 秒后又扫），软件常驻场景下几乎不会有新增，纯浪费时间。
  - 影响：冷启动第一次进书架扫根目录；每个文件夹第一次进入扫一层；之后来回切换不再扫描。扫描进行中又进入别的路径会记进 `pendingAutoSync`，当前扫描结束后补扫一次，不会漏。
- 长按详情的扫描项从「重新扫描来源」改成「重新扫描此漫画 / 重新扫描此文件夹」：
  - 原因：原来点一下等于 `scanAll()` 递归全部来源，范围太大、太慢。
  - 影响：合集走 `library.syncFolder(path)` 只扫该文件夹一层；漫画走 `library.revalidateBook(book)` 只校验这一本的页列表/文件状态；两者都会先 `pageStore.clearCover` 让封面重建。要刷全部内容仍用 ⋮ →「重新扫描全部来源」。
- `ShelfViewModel` 构造去掉未使用的 `settings`，新增 `pageStore`（用于刷新封面缓存）。
- 同步 `AGENTS.md`（扫描约定补充「每进程每路径只扫一次」）与 `docs/DESIGN.md`（5.4 自动同步、9 长按重扫）。

### 验证（扫描）
- 真机：冷启动后进 00 再返回、再进 00，`sources.lastScanAt` 保持不变（不重复扫描）；长按 00 →「重新扫描此文件夹」后 `lastScanAt` 更新。
- 长按漫画 →「重新扫描此漫画」会提示「已刷新「xxx」：N 页」（压缩包需要密码时提示先打开输入密码）。
- `assembleDebug` / `assembleRelease` 成功；单测仍 69 项全过。

### Added
- 空书架引导：`ShelfScreen` 空态从“点右下角 +”改成图标 + 说明 + **「添加漫画文件夹」按钮**（走同一套权限/选目录流程）+「查看使用说明」；书架其实没有悬浮按钮，旧文案是误导。
- 首次启动引导 `OnboardingDialog`（3 步：欢迎 / 添加漫画文件夹 / 阅读手势）：
  - 书架为空且 `onboarding_done=false` 时延迟 0.9s 自动弹一次；跳过/看完写 `onboarding_done=true`，不会反复打扰；
  - 已有书的用户不弹；⋮ →「新手引导」可随时重看。
- 使用说明 `ui/help/HelpScreen`：全屏可滚动，覆盖添加目录、书架操作、阅读手势、封面规则、删除与数据、常见问题；入口为 ⋮ →「使用说明」和空书架链接。
- ⋮ 菜单新增「使用说明」「新手引导」两项。
- 新增设置 `onboarding_done`（`ReaderSettings.onboardingDone` + DataStore key + setter）。

### Changed
- 说明文案里的 `⋮` 改成「更多」，避免部分字体把该符号渲染成冒号。

### Fixed
- 使用说明页按系统返回键会直接退出 App：`HelpScreen` 缺 `BackHandler`，已补；现在返回键只关闭说明页。
  - 验证：真机 ⋮ →「使用说明」→ 返回键回到书架。

### Added
- 书架顶栏重做（参照 PV）：只保留「排序 / 视图 / 搜索 / 更多(⋮)」四个动作，多选、源目录列表、添加来源、重新扫描全部来源、设置都收进 ⋮ 弹层。
  - 原因：顶栏一排 5 个图标太挤，来源/多选/设置使用频率低于排序和搜索。
  - 影响：`ShelfScreen` TopAppBar；多选模式下的顶栏（已选 N 项 / 全选 / 删除 / 关闭）不变。
- 新增书架搜索 `BookSearchOverlay` + 纯逻辑 `data/library/BookSearch.kt`：
  - 标题或路径包含匹配（大小写不敏感），标题以关键字开头的排前面，最多 300 条；
  - 根书架搜全库；进入文件夹后只搜该文件夹子树（`/lib/00/` 不会误命中 `/lib/001/`）；
  - 结果点漫画直接进阅读器、点合集进文件夹；左上角后退或系统返回关闭。
- 新增单测 `BookSearchTest`（5 项）：空关键字、标题/路径命中、前缀优先、子树限定、同前缀兄弟目录不误命中。

### Changed
- 删除书架里不可达的死代码：`showMenu` 底部菜单、`showSortDialog` 排序对话框、`MenuGroup/MenuItem/shelfSortLabel`（此前没有任何入口能触发）。
- 单测 64 → 69 项；同步 `AGENTS.md`（单测数量）与 `docs/DESIGN.md`（第 9 节补充书架顶栏与搜索交互）。

### Added
- 合集封面支持「快速扫描」与「最后读过」两种来源（`PageStore.collectionCover` + 新增 `data/reader/CollectionDiskPicker.kt`）。
  - 原因：根书架自动同步只扫一层，纯文件夹只建合集索引、不递归成员，`children` 为空 → 没有封面，书架一片黄色空文件夹。
  - 影响：
    - 该文件夹子树里 `lastReadTime` 最大的书 → 用它的封面（“读过就用最后读过的那本”）；
    - 索引里没有成员时，`CollectionDiskPicker.firstComic()` 直接在磁盘按自然序找第一个漫画（含图文件夹 / 压缩包，最多下钻 2 层），取第一页渲染封面；
    - 封面 marker 签名从“成员 id”改为 `id:<成员id>` / `fs:<路径>@<mtime>`，成员或磁盘内容变化自动重生成；旧封面会重生成一次。
- 新增 DAO `BookDao.lastReadUnder(prefix)`（LIKE + ESCAPE），按目录前缀取最后读过的书。
- 新增单测 `CollectionDiskPickerTest`（6 项）：自然序取第一个含图文件夹、跳过空文件夹识别压缩包、下钻深度限制、`firstImage` 自然序、空目录返回 null。
- 删除书籍现在会真正删除本地文件（`LibraryRepository.deleteBooks` + 新增 `data/library/BookDeletion.kt`）。
  - 原因：旧 `deleteBook` 只删 DB、页缓存和缩略图，磁盘文件还在，下次自动扫描又冒出来；用户反馈“删除功能只删缓存”。
  - 影响：文件夹漫画整目录递归删除、压缩包删单文件；合集连同成员一起删；删 bookmarks / 压缩包密码记录；删完向上清理空目录。来源根目录命中的书目跳过（不删文件也不删索引），避免误删整个来源。
- 阅读器进度面板新增“删除书籍”按钮（红色垃圾桶，控制行最右），删除后回到书架。
- 书架新增多选删除：顶栏“多选”进入选择模式（勾选、全选/全不选、删除、退出），删除前统一确认。
- 新增通用确认弹窗 `ui/common/ConfirmDeleteDialog.kt`，阅读器删除与书架单项/多选删除共用。
- 新增单测 `BookDeletionTest`（8 项）：来源根目录保护、父子路径去重、同名前缀、空目录清理链、删除结果摘要。

### Fixed
- 书架合集卡片不再长期空白：进入过文件夹（成员入库）后，`fs:` 封面会自动换成正式成员封面。
  - 原因：之前合集封面只认 `children`，快速扫描的目录永远没有成员。
  - 验证：真机 `covers/1977.member` = `id:1978`，`1977.jpg` 与 `1978.jpg` md5 一致；多处 `fs:` 封面（3863/3864/…）在首次渲染后生成。
- 进度面板外的点击现在只关闭面板，不再穿透成翻页/分区动作（`ReaderActivity.dispatchTouchEvent`）。
  - 原因：旧代码用固定 340dp 估算面板高度，且只在“按下 <300ms 的快点击”时关闭面板；落在估算误差带或稍慢的点击会漏给下层页面触发触摸区动作，面板关不掉（自动隐藏又是 0）。
  - 影响：面板高度改为 Compose `onSizeChanged` 实测（`panelHeightPx`），关闭判定只看位移、不限按下时长，并顺带取消长按提示的挂起回调。
- 面板内空白处的点击被面板自身吞掉（`ReaderBottomPanel` 加 `detectTapGestures`），不再穿透到 SSIV 触发分区。
  - 原因：面板内非交互区域没有 pointerInput，事件落到下层 pager 页面。
- 书架详情弹窗“删除（含缓存）”改为“删除书籍（含本地文件）”，先确认后删除。

### Changed
- 单测 50 → 64 项（删除 8 + 封面 6）；同步 `AGENTS.md`（单测数量、新增约定 14「删书默认连本地文件、必须走确认弹窗」）与 `docs/DESIGN.md`（新增 5.6 删除书籍规则、5.7 封面规则，更新 6.3/6.6 面板命中说明）。
- 真机验证用的构建注意点：`%TEMP%` 下 adb.log / Kotlin 编译临时文件无写权限，构建与 adb 命令改用 `TEMP=E:\learn\.tools\tmp`、`TEMP=E:\learn\.tools\adbtmp`。

### 验证
- `testDebugUnitTest` 69 项全过；`assembleDebug`、`assembleRelease` 成功。
- 真机（荣耀 BRM_AN00 / Android 17，局域网无线调试）：
  - 书架顶栏只剩 排序/视图/搜索/⋮；⋮ 里是 复选（多选）、源目录列表、添加来源…、重新扫描全部来源、设置。
  - 搜索：根书架搜 "art" 得到 36 本（含合集与漫画）；进入 00 后搜 "no" 只返回 00 子树内容；点结果直接进阅读器 / 进文件夹。
  - 面板内空白点击无反应、页面不翻；面板外点击直接关面板且不翻页。
  - 书架多选删除测试漫画：确认弹窗 → 删除 → 目录消失、DB 记录消失。
  - 阅读器进度面板删除按钮：确认弹窗 → 删除 → 自动回到书架，目录与记录均消失。
  - 快速扫描的合集（01/1.2/03/3.15/4.18/4.27/9…）首次渲染即出封面；空文件夹保持占位。
  - 读过文件夹的封面取最后读过的那本：`covers/1977.member`=`id:1978` 且两张 jpg md5 相同。
- 引导/说明（真机）：
  - ⋮ →「使用说明」能打开使用说明页并滚动阅读；
  - ⋮ →「新手引导」能打开 3 步引导，可翻页、可关闭；
  - 空书架态与首次自动弹窗在本机（已有书库）无法直接触发，逻辑条件是 `books.isEmpty() && !onboardingDone`，需首次安装或清数据后才能看到。

### Docs
- 新增 `CHANGELOG.md`，并在 `AGENTS.md` 增加“每次修改必须留 Changelog”的强制规则。
  - 原因：项目多轮反复修改，后来者无法从代码看出某次改动的原因和验证方式，容易再次踩坑。
  - 影响：仅文档/流程；本文件按“改了什么/为什么/影响/验证”记录，后续每次修改都要在顶部追加。
  - 验证：人工按历史对话回填 2026-11-21、11-22、12-04、12-06 的主要变更。
- 新增 `docs/DESIGN.md`（架构、数据模型、扫描、阅读器手势、触摸区、面板、踩坑、检查清单）与根目录 `AGENTS.md`（AI 开发指南）。
  - 原因：项目经过多轮反复修改，README/acceptance 已有过时描述，后续 AI 难以快速理解现状。
  - 影响：仅文档；README 更新了 11 区触摸、进度面板、续读默认、50 项测试等过时内容，并加文档入口；acceptance 标记为历史文档。
  - 验证：人工校对当前源码与文档一致。

### Fixed（方向/映射审计）
- 屏幕旋转恢复页改用 `adapter.itemOfPage(state.current)`，不再直接 `setCurrentItem(state.current)`。
  - 原因：ViewPager2 恒为 LTR + `reverseOrder`，逻辑页号与 position 是反的；直接设置会在 RTL 跳到错误页。
- `PageAnimations.BOOK` 不再读 `pager.layoutDirection` 判断书轴，改为显式传入阅读方向。
  - 原因：pager 永远是 LTR，旧代码导致 RTL 书本翻页轴一直在左边。
- `TouchZones.parse` 只接受 11 个 token，其余长度直接回 `DEFAULT`。
  - 原因：旧的 9/10/15 token 迁移分支会在配置已经重置后再次重排，属于“二次迁移”风险。

### Removed（彻底清理历史包袱）
- 删除 `PageStepper.kt`、`SpreadMapping.kt`、`PagePanState.kt` 及 `PageStepperTest`、`SpreadMappingTest`。
- 删除双页残留：`doublePage` / `doublePageCoverAlone` / `spreadGapDp` 设置字段、对应 DataStore key/setter、`ZoneAction.TOGGLE_DOUBLE` 及 UI 文案、`WidePagePolicy.doublePage` 参数。
- 删除废弃手势入口：`PageAdapter.swipe/panState/panFraction/onPanChanged`、`ReaderActivity` 两份 `handleSwipe` 与 `panState`、`ZoneViews.onSwipe/handleSwipe/clipPan/panByScreen/centerFraction/debugState` 等。
  - 原因：这些都是 fakeDrag/双页/旧方向逻辑的残骸；留着容易被后续 AI 误接，重新引入方向反转、回弹、状态残留。
  - 影响：仅删除无调用代码；`pageStep` 简化为 1。
  - 验证：`assembleDebug`/`assembleRelease` 成功；单测从 63 项降为 **50 项**（删除的 13 项均为双页/步进测试），全部通过。

### Changed
- 单测数量同步为 50；README/DESIGN/AGENTS 中所有 63、双页残留、旧 swipe/panState 描述均已更新。
- 新增本 Changelog 与 AGENTS.md 的强制记录规则。

---

## 2026-12-04

### Fixed（扫描/同步）
- `scanAll()` 不再用 `sources.value`，改用 `library.sources.first()`。
  - 原因：书架页没有订阅 `sources.stateIn(WhileSubscribed)`，`.value` 始终为空，导致“重新扫描全部来源”实际扫 0 个。
- 来源添加按 path 去重；已存在时返回原来源并重新扫描，不再插入重复记录。
- 扫描发现磁盘上已删除的书/合集时，直接删除索引+页面/缩略图缓存，不再保留 `MISSING` “文件丢失”条目；删除合集时连带其子树。
- 扫描进度显示：当前路径、目录数、文件数、发现本数、跳过未变化数。
- 扫描速度：未变化压缩包按 mtime+size 跳过内容解析；未变化文件夹漫画跳过页列表重建；页列表未变化不删表重插。
- 自动同步范围多次收窄，最终为：
  - 根书架：每个来源只扫根目录一层（直属压缩包、文件夹漫画、纯文件夹索引），不递归；
  - 进入某个文件夹：只扫该文件夹一层，不进入子文件夹；
  - 同一路径 60 秒防抖；
  - 手动“重新扫描来源/全部”仍全量递归。
  - 原因：递归扫描 `00` 等大目录会遍历上千文件，明显卡顿；用户要求增量/删除为主、已有跳过、只扫一层。

### Added / Changed（阅读器）
- 横竖屏独立对齐：`fitModePortrait` / `fitModeLandscape`，按“屏幕方向 XOR 页面是否旋转”选择；切换设置/方向时重建 ViewPager2（`ReaderContent.key` 包含 fit/anchor/rotation/direction/屏幕方向）。
- 页模式双指缩放：Activity `ScaleGestureDetector` 驱动；缩放时暂停 pager，单指平移、单击退出；缩放态禁止分区动作与长按提示。
- 溢出页/旋转页/半页页的 pager 输入关闭，由 SSIV/Activity 接管；`syncPagerInput()` 统一开关；半页缩放态不误翻页。
- PV 11 区触摸布局落地：
  - 列 28%/44%/28%（实测）、另有 32/36/32 与等宽；
  - 行 0.164/0.421/0.608/0.835/0.999；
  - 顶部 3 格、两侧大格贯通中部、中列屏幕方向/主菜单/我的书柜、底部 3 格；
  - 位置固定不随 RTL 镜像；旧配置用 `zone_layout_version` 直接重置为默认，不再兼容旧 token；
  - 设置对话框补齐文件浏览器/屏幕方向等动作标签。
- 进度面板按 PV 重排：
  - 缩略图约 1/3 宽、当前页始终居中；
  - 漫画名居中在缩略图下方；
  - 控制按钮缩小到 36dp；
  - 页码分列进度条两端，进度条 30dp 放最底部；
  - 面板外点击关闭，面板外滑动仍翻页且面板保持；
  - 自动隐藏默认关闭，新增 `panel_autohide_v2` 避免旧 3 秒默认继续生效。
- 面板按钮全部点不了的修复：恢复 `ACTION_DOWN` 的 `touchInPanel` 计算与早返回。
  - 原因：之前把该判定弄丢，所有面板内点击都被当成“面板外点击”立即关闭面板。
- 缩略图方向与进度条统一：
  - 面板整体用 `LocalLayoutDirection` 处理 RTL；
  - 缩略图列表强制 LTR + 手动反转数据 + 居中滚动；
  - 修复 `reverseLayout` 与 RTL 布局叠加造成的双重翻转。
- 首次/连续进入文件夹的自动同步进度与静默失败策略；来源页与书架页都有进度展示。
- 删除书架右下角悬浮“添加来源”按钮；来源列表右上角 + 已足够。
- 打开书籍默认续读，不再弹“续读/从头”询问；设置只保留“总是续读 / 总是从第一页”。

---

## 2026-11-22

### Removed
- 彻底移除双页功能（UI、菜单、设置、双页映射、双页手势）。原因：双页与 RTL、点击分区、对齐方式、翻页步进反复冲突，收益低于维护成本。
- 水平卷动/垂直卷动对齐语义固定：水平=符合高度，垂直=符合宽度；页模式的对齐设置只作用于页模式。

### Changed（页模式手势重做）
- 页模式改为 ViewPager2 **原生跟手**：pager 恒 LTR，RTL 用适配器 `reverseOrder` 反转页序，手指右滑=下一页。
- 普通页 `ignoreTouches=true`，拖动全部交给 pager；Activity 负责点击分区/长按提示/双指缩放/下拉书签。
- 溢出页（符合高度且横向超出）pager 输入关闭，SSIV 先平移；到边缘后的下一次滑动才由 Activity 翻页。
- 自动旋转页/半页页单独接管，避免与 pager 抢手势。
- 翻页提交统一走 `adapter.itemOfPage`；相邻页用 `setCurrentItem(target, true)` 播动画。
- 删除 fakeDrag、手动 `setScaleAndCenter` 平移等方案。原因：曾出现闪烁、回弹、RTL 双重反转、只动一点、残留状态等大量问题。

### Fixed（反复调试过的现象）
- 手动平移每帧 `setScaleAndCenter` 导致闪烁 → 改用 SSIV 原生平移/Activity 平移。
- ViewPager2 抢先拦截触摸导致图片不跟手 → 普通页 `ignoreTouches`，溢出页反向关闭 pager。
- RTL fakeDrag 方向与页序相反 → 最终放弃 fakeDrag，统一 LTR+reverseOrder。
- 滑动后回弹/只移动一点 → 去掉阈值回弹，松手提交；修正 RTL 方向。
- 手指触碰页面被自动居中 → 记录 lastCenter、避免 fallback 到图片中心。
- 裁切容器方案黑屏 → 回退，改用 SSIV 原生渲染。
- 自动旋转页只能点分区不能滑 → Activity 识别旋转页并直接 `turnPage`。
- 首页/末页按钮图标在 RTL 下看起来反 → 仅交换图标，保持动作语义。

### Added
- 翻页动画：无 / 左右滑入 / 上下滑入 / 淡入淡出 / 左右翻转 / 书本近似（PageTransformer）。
- 触摸提示时长可选 0.1/0.2/0.5/0.8/1/2/3 秒；长按显示全部区域。
- 进度面板/顶栏触摸保护；面板外点击关闭、外部滑动翻页。

---

## 2026-11-21 及更早（初始版本）

- 搭建 Kotlin + Compose + View 系统混合架构：
  - Room 数据层（来源/书/页/书签/密码/忽略清单）；
  - DataStore 设置；
  - zip/cbz、rar/cbr（含 RAR5）、7z/cb7、tar/cbt 归档抽象；
  - SubsamplingScaleImageView 大图分块、android-gif-drawable GIF、Coil 缩略图；
  - PageStore 页解压/缓存/缩略图/裁切缓存；
  - Keystore AES-GCM 密码保险箱。
- 书架：封面、进度角标、网格/列表、排序、合集文件夹样式、长按详情。
- 阅读器：页模式/垂直卷动/水平卷动、RTL、对齐、自动旋转、半页、裁白边、书签、续读、密码框。
- 设置：外观/书架/启动/阅读/触摸操作/进度面板/维护二级分页；主题配色；刘海 FULL/SAFE。
- 真机验收记录（Mate 30 / HarmonyOS 4.2）见 `docs/acceptance.md`（历史文档）。
- 此阶段曾实现双页、旧 10/11 区触摸、旧进度面板；这些后续已被 2026-11-22 / 12-04 的方案替换。
