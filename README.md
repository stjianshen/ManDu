# 漫读 ManDu

<p>
  <a href="https://github.com/stjianshen/ManDu/releases/latest"><img alt="GitHub Release" src="https://img.shields.io/github/v/release/stjianshen/ManDu?style=flat-square"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
  <img alt="Kotlin 2.0" src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
</p>

**漫读（ManDu）** 是一个本地优先的 Android 漫画阅读器：直接读取设备上的图片文件夹或压缩包，不依赖在线书源，也不需要导入书库。界面与手势参考 PerfectViewer，重点打磨大图、大 GIF 与长条漫画的阅读体验。

## 下载安装

- 前往 [Releases](https://github.com/stjianshen/ManDu/releases/latest) 下载最新 APK（当前为 `ManDu-release-1.0.apk`）。
- 最低要求 **Android 8.0（API 26）**。
- 安装时按系统提示允许“安装未知应用”；首次启动后，在书架添加漫画来源目录并授予文件访问权限。
- 1.0 的 release 包使用仓库内的开发签名证书（`debug.keystore`），与 debug 包同签名，两者可以覆盖安装并保留数据。该证书**仅用于侧载测试，不适用于应用商店发布**。
- 删除的漫画会先移到来源根目录的 `.mandu_trash/`，可在书架「⋮ → 回收站」恢复。升级或重装前，重要的阅读进度与书签建议自行备份。

### 病毒扫描

`ManDu-release-1.0.apk`（SHA-256 `ac63dd115bbeefe1d0c7f004941eacc7f4ce314fd33dbd035855e34e6dc19a29`）已于 2026-12-25 提交 [VirusTotal](https://www.virustotal.com/gui/file/ac63dd115bbeefe1d0c7f004941eacc7f4ce314fd33dbd035855e34e6dc19a29) 做多引擎扫描：

- 页面显示 **0 / 66 家安全厂商报毒**；详细统计为 0 malicious、0 suspicious、66 undetected，另有 1 个引擎超时、7 个引擎不支持该文件类型（共 74 个引擎条目）。
- VirusTotal 的多引擎结果仅供参考，不能保证文件绝对安全；请优先从本仓库 Releases 下载并核对 SHA-256。提交 VirusTotal 的样本会分享给安全社区；应用本身未申请网络权限。

![VirusTotal 扫描结果：0 / 66 家安全厂商报毒](assets/virustotal-1.0.0.png)

## 功能

### 书架与来源

- 多个本地来源；自动识别图片文件夹漫画与压缩包：**zip/cbz、rar/cbr（含 RAR5）、7z/cb7、tar/cbt**。
- 加密压缩包：密码框可切换显示明文；可记住密码，密码用 Android Keystore 的 AES-GCM 加密保存在本机。
- 网格/列表视图；网格列数（3–9 或自动）、网格间距、列表密度；按标题、时间、大小、最近阅读或随机排序。
- 合集以文件夹卡片显示，封面取合集成员的封面；长按可看详情、多选、搜索。
- 删除前预览影响范围并确认；移入回收站后可单条恢复或清空。删除单页只支持文件夹漫画，压缩包不会重新打包。
- 书架顶部下拉：第一档重扫当前层，继续下拉进行深度扫描（根书架扫描全部来源，文件夹扫描其子目录）。打开目录时自动同步只扫一层，内容未变化则跳过。

### 阅读

- 三种模式：**单页（带跟手翻页动画）/ 连续纵向 / 水平卷动**。
- LTR / RTL；对齐宽度、高度、原始、智能；横竖屏独立对齐；「自动横竖屏」只旋转图片，界面保持竖屏（仅单页模式）。
- **宽图半页**：宽图先显示半屏，滑到边缘再翻页（RTL 从右半开始）；**宽图上下拆分**（仅文件夹漫画的纵向模式）。
- 自动裁白边（逐页检测、带收益阈值、按页缓存）、可选的翻页动画、页间距。
- 大图使用 SubsamplingScaleImageView 分块加载；GIF 使用 android-gif-drawable，并可选择“大 GIF 静态首帧”。
- 进度面板：缩略图、当前页居中、页码、圆点进度条；点缩略图跳转，可开关联动；文件夹漫画可在这里删除当前页（最后一页不允许删）。
- 导航：直接输入页码跳转；书签；最近阅读；下拉屏幕添加/取消当前页书签。
- 打开时校验外部文件变化；续读位置失效就近回退，也可选择从第一页开始。
- 默认「继续上次阅读」：冷启动直接回到最近读的那本、那一页；可在设置改为停在书架。书架会记住上次所在文件夹和滚动位置。

### 手势与菜单

- 11 区 PV 触摸布局（列宽可选 28/44/28、32/36/32 或等宽），可逐区指定动作；**单击**显示所点区域的动作提示，**长按**显示全部区域。位置固定，不随 RTL 镜像。
- 单页模式普通页由 ViewPager2 原生跟手翻页；溢出/旋转/半页/缩放页由图片控件接管，并支持双指缩放。
- 从屏幕左/右最外侧 12dp 向内长滑可退出阅读器。缩放、菜单、面板、长按、多指时不会误触发。
- 左侧边缘上下滑调整阅读亮度（跟随系统或在阅读器内独立调节）；可关闭长按提示、自动隐藏进度面板等。
- 阅读菜单：阅读 / 导航 / 书签 / 最近阅读 四个 Tab；进度面板、菜单、阅读设置、阅读器依次响应系统返回键。
- 外观：6 套主题配色，跟随系统深色模式；菜单透明度可调；阅读页刘海屏可选全屏或限制高度。

### 隐私

- **应用未申请网络权限**。书架、设置、进度、书签与密码等数据都保存在本机；应用不会上传或同步你的漫画与阅读数据。
- 应用申请文件访问权限，仅用于读取你选择的漫画来源目录，以及在删除/回收站操作时移动对应文件。

## 从源码构建

环境要求：

- JDK 17
- Android SDK Platform 35、Build-Tools 35.0.0（`ANDROID_HOME` 指向 SDK，或在 `local.properties` 中写 `sdk.dir=...`）
- 无需单独安装 Gradle，仓库包含 Gradle Wrapper 8.9

```powershell
# Windows PowerShell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleRelease
```

```bash
# Linux / macOS
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

构建产物位于 `app/build/outputs/apk/`：

| 变体 | 路径 |
| --- | --- |
| Debug | `app/build/outputs/apk/debug/app-debug.apk` |
| Release | `app/build/outputs/apk/release/app-release.apk` |

> `assembleRelease` 默认使用仓库里的 `debug.keystore` 签名，方便侧载更新。要发布到应用商店或面向更广用户分发，请替换为你自己的正式签名证书，并妥善保管。

当前共 **109 项 JVM 单元测试**，可用 `testDebugUnitTest` 运行。部分 Android 手势与 UI 相关功能仍需真机验证。

## 项目结构

```text
app/src/main/java/com/linxi/mandu/
├── data/
│   ├── archive/    # zip / rar / 7z / tar 读取与编码处理
│   ├── scanner/    # 目录遍历、漫画识别、自然排序、入库
│   ├── db/         # Room 实体与 DAO
│   ├── library/    # 书库：扫描、续读、删除、回收站、页删除
│   ├── reader/     # 页缓存、缩略图、裁白边、宽图策略
│   ├── password/   # Keystore 密码保险箱
│   └── settings/   # DataStore 设置与触摸区
└── ui/
    ├── shelf/      # 书架与文件夹层级
    ├── sources/    # 来源管理
    ├── reader/     # 阅读器（ViewPager2/RecyclerView + SSIV + Compose 覆盖层）
    ├── settings/   # 二级设置页
    └── ...         # 回收站、帮助、主题、通用组件
```

## 文档

- [设计说明](docs/DESIGN.md)：架构、数据模型、阅读器与手势设计
- [开发约定与避坑指南](AGENTS.md)：不可破坏的约定、常见任务、调试提示
- [变更记录](CHANGELOG.md)：每个版本的改动、原因与验证
- [真机验收记录](docs/acceptance.md)

## 反馈

遇到问题或有建议，欢迎在 [GitHub Issues](https://github.com/stjianshen/ManDu/issues) 反馈。提交问题时请写明设备型号、Android 版本、复现步骤和期望结果；请勿附带包含个人内容的书架截图。

## 许可证

本仓库暂未声明开源许可证，代码公开供查阅、学习与反馈。如需在其它项目中复用，请先通过 Issues 联系作者。漫画、图片等阅读内容不随仓库分发。
