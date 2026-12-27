---
title: 开始使用
order: 1
---

# 开始使用

dzhz-ui 是用 Compose Multiplatform 写成的控件库。目前还没有发布到 Maven，接口也还会变，要用就把源码接进自己的工程。

## 支持的平台

| 平台 | 要求 |
| --- | --- |
| 安卓 | 12（API 31）起；玻璃和光效从 15 起，更早的系统换成普通模糊或纯色 |
| 桌面 | JVM，Windows、macOS、Linux |
| 网页 | Wasm；浏览器有硬件加速的 WebGL 2 时才画玻璃 |
| iOS | arm64 真机和模拟器 |
| 鸿蒙 | HarmonyOS 5.0.5 起，ARM64 真机和 x86_64 模拟器，需单独的[鸿蒙工具链](#鸿蒙) |

五个平台都能编译，自动测试在桌面端跑。安卓已在真机使用，鸿蒙展示应用已在 x86_64 模拟器（API 24）运行，尚未验证 ARM64 真机。

库自己用的版本是 Kotlin 2.4.20、Compose Multiplatform 1.13.0、AGP 9.4.1、Gradle 9.6.1、JDK 21。应用的 Kotlin 和 Compose 版本尽量与它一致。

## 接入源码

先把源码放到应用旁边：

```bash
git clone https://github.com/xjtu-dzhz/compose-dzhz-ui.git
```

### 组合构建

推荐这种：库用自己的插件和版本目录，不影响应用的构建脚本。

在应用的 `settings.gradle.kts` 里：

```kotlin
includeBuild("../compose-dzhz-ui")
```

然后像普通依赖一样写，Gradle 会按坐标换成本地的源码：

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.dzhz:ui:0.1.0-alpha01")
            // 要显示 Markdown、公式、代码时再加
            implementation("io.github.dzhz:markdown:0.1.0-alpha01")
        }
    }
}
```

库里有安卓模块，构建时要找得到安卓 SDK：设好环境变量 `ANDROID_HOME`，或者在库的根目录放一份写着 `sdk.dir` 的 `local.properties`。

### 子项目

也可以把 `ui` 当成应用自己的一个模块：

```kotlin
include(":ui")
project(":ui").projectDir = file("../compose-dzhz-ui/ui")
```

```kotlin
commonMain.dependencies { implementation(project(":ui")) }
```

这时库的构建脚本跑在应用的工程里，要多做两件事：

- 应用根目录的 `build.gradle.kts` 用 `apply false` 声明库用到的插件，照库根目录的 `build.gradle.kts` 抄。
- `ui/build.gradle.kts` 里用到的 `libs.*`，在应用的 `gradle/libs.versions.toml` 里都要有同名的一项。

还要 `markdown` 时，用同样的写法加上 `:markdown`。它依赖 `:ui`，所以这个名字不能改。

## 最外面两层

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.theme.DzhzTheme

@Composable
fun App(dynamicColor: Boolean = false) = DzhzTheme(dynamicColor = dynamicColor) {
    GlassWindow(glass = glassEffectsSupported) {
        var taps by remember { mutableIntStateOf(0) }
        Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page).padding(24.dp), Alignment.Center) {
            PillButton(if (taps == 0) "点一下" else "点了 $taps 下", { taps++ }, primary = true)
        }
    }
}
```

- `DzhzTheme` 给出颜色、字体、触感和按压反馈，见[主题](/guide/theme)。
- `GlassWindow` 是窗口的根。对话框、面板、菜单都画在它里面，菜单的毛玻璃也从它取样。每个窗口包一次。

`glass` 决定页面用不用玻璃顶栏。`glassEffectsSupported` 说明这台设备画不画得动。

## 各平台的入口

安卓：

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}
```

桌面，另外依赖 `compose.desktop.currentOs`：

```kotlin
fun main() = singleWindowApplication(title = "示例") { App() }
```

桌面默认当作没有显卡加速，不画玻璃。窗口实际用的是显卡还是软件渲染，由应用登记；运行中可能会变，变了再登记一次：

```kotlin
fun main() = singleWindowApplication(title = "示例") {
    LaunchedEffect(window) {
        fun sync() {
            DesktopGraphics.accelerated = window.renderApi !in
                setOf(GraphicsApi.UNKNOWN, GraphicsApi.SOFTWARE_FAST, GraphicsApi.SOFTWARE_COMPAT)
        }
        window.onRenderApiChanged(::sync)
        sync()
    }
    App()
}
```

`DesktopGraphics` 在 `io.github.dzhz.ui.glass.live`，`GraphicsApi` 在 `org.jetbrains.skiko`。

网页：

```kotlin
@OptIn(ExperimentalComposeUiApi::class)
fun main() = ComposeViewport(document.body!!) { App() }
```

`document` 来自 `kotlinx.browser`，要另外依赖 `org.jetbrains.kotlinx:kotlinx-browser`。

iOS：

```kotlin
fun MainViewController() = ComposeUIViewController { App() }
```

## 记住设置

触感开关这类设置由库自己读写，默认只记在内存里，重启就没了。启动时、用到任何控件之前，给 `UiStore.open` 接上自己的存储：

```kotlin
UiStore.open = { name ->
    object : UiStore {
        override fun getBoolean(key: String, default: Boolean) = settings.getBoolean("$name.$key", default)
        override fun putBoolean(key: String, value: Boolean) = settings.putBoolean("$name.$key", value)
    }
}
```

`settings` 换成应用自己的键值存储。`UiStore` 在 `io.github.dzhz.ui.platform`，更多见[文字、日期与设置](/guide/words)。

## 许可证

库以 GPL-3.0 发布，`ui/glass/live`、`ui/glass/menu` 两个目录是 MPL 2.0。用在自己的应用里之前，先确认许可证合适。

## 鸿蒙

鸿蒙用单独的 [CPF-KMP-CMP](https://gitcode.com/CPF-KMP-CMP) 工程。以下示例使用 Kotlin `2.4.21-0.1.0`、Compose `1.12.0-0.1.0` 和 Skia。插件和仓库配置见 `demo-ohos/build.gradle.kts` 和 `demo-ohos/settings.gradle.kts`。

### 作为模块引入

在鸿蒙工程的 `settings.gradle.kts` 里加入控件库，路径按源码位置调整。

```kotlin
include(":dzhz-ui")
project(":dzhz-ui").projectDir = file("../compose-dzhz-ui/ui/ohos")
```

在应用的 `commonMain.dependencies` 里加 `implementation(project(":dzhz-ui"))`。这个模块支持 `ohosArm64` 和 `ohosX64`，只编译控件库。展示应用的 Markdown、公式字体和图标由 `demo-ohos/client` 单独处理。

宿主的 `libentry.so` 需要链接 `librawfile.z.so`，Compose 初始化时会调用其中的资源接口。链接器若移除未直接引用的库，请参考 `demo-ohos/host/entry/src/main/cpp/CMakeLists.txt` 保留这项依赖。运行 `bash demo-ohos/tools/build.sh --simulator` 可构建 x86_64 调试包。

| 依赖 | 鸿蒙如何引入 |
| --- | --- |
| `miuix-nav` | [团队版](https://github.com/xjtu-dzhz/miuix-ohos/tree/92c24e224920736d0bb9805f5eb9396f57c92dc0/harmony) `io.github.jimmywang0417:miuix-nav:0.9.5-ohos.1-SNAPSHOT`，传递引入核心、材质和圆角模块 |
| `material-color-utilities` | [团队版](https://github.com/xjtu-dzhz/material-color-utilities-ohos/tree/3a8f0a7fe34d6e9ad4ec01e2b5ec63d7f3eadb6d/harmony) `io.github.xjtu-dzhz:material-color-utilities:6.1.0-ohos.1`，只用配色核心库 |
| `graphics-shapes` | 复用 CPF 的 `org.jetbrains.androidx.graphics:graphics-shapes:1.1.0-0.1.0`，与 Material 3 共用一份 KLIB |

`demo-ohos/tools/link.sh` 默认运行 `demo-ohos/tools/team-libs.py`，按固定提交构建两个团队仓库的 ARM64 和 x86_64 产物，再发布到工程内的 `demo-ohos/build/team-maven`。直接运行 Gradle 前，先配置 `CPF_KOTLIN_NATIVE_HOME` 并在仓库根目录运行 `python3 demo-ohos/tools/team-libs.py`。清理该目录后需重新生成。

在其他鸿蒙工程里，参照 `demo-ohos/settings.gradle.kts` 的 `exclusiveContent` 配置，把仓库地址指向上面的 Maven 目录，保留根模块和两个架构的过滤规则。已有相同版本的团队产物时，可以用 `-PteamRepository=仓库路径或URL` 或 `-PteamRepository=mavenLocal`。通过构建脚本运行时，设置环境变量 `ORG_GRADLE_PROJECT_teamRepository` 就会跳过构建团队依赖。

### 宿主已经编译了这些依赖

如果应用已有上述三项依赖，直接在现有的三个源码集里引入库源码，跳过上面的模块接法。每个依赖只编译一次，避免 Kotlin/Native 链接时报 `already bound`。

```kotlin
val ui = rootProject.file("../compose-dzhz-ui/ui/src")
kotlin.sourceSets {
    for (name in listOf("commonMain", "skikoMain", "ohosMain")) {
        getByName(name).kotlin.srcDir(ui.resolve("$name/kotlin"))
    }
}
```

`skikoMain` 依赖 `commonMain`，`ohosMain` 依赖 `skikoMain`。这两层要分开，分别放平台声明和实现。其他依赖见 `ui/ohos/build.gradle.kts`。

### Markdown、公式和代码高亮

鸿蒙展示应用从 CPF 的 Maven 仓库直接解析下列依赖，Gradle 根据目标架构选择 KLIB。版本和打包任务见 `demo-ohos/client/build.gradle.kts`，版本选择可参考 [CPF 2.4 三方库清单](https://gitcode.com/CPF-KMP-CMP/docs/blob/main-2.4/zh-cn/深入开发/三方库.md)。

| 鸿蒙依赖 | 用途 |
| --- | --- |
| `org.jetbrains:markdown:0.7.7-0.1.0` | 按 GFM 识别标题、代码围栏、表格等块结构 |
| `org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.0-0.1.0` | 保存解析后的不可变块列表 |
| `io.github.huarangmeng:latex-renderer:1.4.7-0.1.0` | 公式解析、测量和排版，同时引入 parser 和 base |
| `dev.snipme:highlights:1.1.0-0.1.0-01` | 代码块的语法高亮 |

引入 `markdown/src/commonMain/kotlin` 时排除 `DefaultMarkdownBackend.kt`，在同一源码集中加入 `markdown/src/ohosMain/kotlin`。现有 Compose 组件继续负责行内样式、链接、图片和流式显示。CPF 的 LaTeX 1.4 没有 1.6 的行内公式接口，鸿蒙适配层用测量结果和窗口密度构建 Compose 占位符。

链接时 `copyLatexFonts` 从同版本、同架构的渲染器资源包提取字体。`tools/package.py` 将 `composeResources` 目录原样放入 HAP 的 `resources/rawfile`，`tools/verify.py` 核对全部 21 个字体文件的路径和内容。升级渲染器时需要同步检查资源目录和校验值。`demo-ohos/sources.lock` 只保留 Material 图标源码。

### 接入窗口

从 ArkTS 主窗口的 `getWindowProperties().id` 取得 `windowId`，在 Compose 入口包一层。完整调用见 `demo-ohos/host` 和 `Main.ohos.kt`。

```kotlin
import io.github.dzhz.ui.platform.ProvideOhosWindow

// 在 ComposeArkUIViewController 的内容里
ProvideOhosWindow(windowId) {
    App()
}
```

触感通过 Compose 的 `LocalHapticFeedback` 提供，应用需在 `module.json5` 声明 `ohos.permission.VIBRATE`。展示应用的 `TouchFeedback.ets` 为刻度、密集刻度、上下文点击、确认和拒绝选择系统预设。不支持预设时使用短振动。静音、退到后台或检测到没有振动器时跳过播放。

状态栏图标随主题变化，深色头图可以临时申请浅色图标。`KeepScreenOn(true)` 在窗口退到后台时暂停，最后一个使用者离开后释放。已有窗口实现的应用可继续传入 `LocalSkikoWindow`。

要让玻璃控件跟随当前显示屏，用带显示参数的重载。参考 `WindowMotion.ets` 监听窗口所在屏幕和触摸探索状态，在窗口销毁时取消监听。

```kotlin
import io.github.dzhz.ui.platform.OhosWindowEnvironment
import io.github.dzhz.ui.platform.ProvideOhosWindow

ProvideOhosWindow(
    windowId = windowId,
    refreshRate = refreshRate,             // Display.refreshRate，单位 Hz
    displayShortSideDp = shortSideDp,      // 屏幕短边像素数除以 densityPixels
    touchExploration = touchExploration,   // accessibility.isOpenTouchGuideSync()
    environment = OhosWindowEnvironment(
        seed = brandColor,                 // Color?，系统品牌色
        creasePx = crease,                 // IntRect?，相对窗口左上角的像素坐标
        pointer = hasPointer,
        fontWeightScale = weightScale,
    ),
) {
    App(dynamicColor = true)
}
```

原有的单参数调用继续使用 60 Hz、412 dp 和关闭触摸探索的默认值。两个入口都会把运行中的装饰动画帧率请求交给 CPF。网格渐变请求 30 帧，流光请求 60 帧。动画结束时撤销请求，实际帧率由系统决定。

`WindowEnvironment.ets` 从 ArkUI 主题读取品牌色，并将折痕裁到窗口内。启用 `dynamicColor` 后，手选 `seed` 和应用壁纸的 `wallpaperSeed` 仍优先于系统色。`TwoPane` 仅在页面已选择双栏、折痕贯穿布局且两侧至少各有 180 dp 时沿折痕分栏。竖折痕左右排列，横折痕上下排列。

`InteractionSettings.ets` 监听外设和系统配置。外接鼠标、触控板或完整键盘时，主题默认切换到指针模式。玻璃顶栏标题会跟随系统字重，正文仍使用 Compose 的字体设置。

如需回归宿主事件，设置 `OHOS_SDK_HOME` 指向 SDK 的 `openharmony` 目录，在仓库根目录执行 `node --test demo-ohos/tools/test-host.cjs`。这些用例用模拟事件验证监听和释放逻辑，不需要启动模拟器。

### 敏感内容

每个窗口只提供一个 `ProvideOhosWindow`。默认的 `privacy = null` 由宿主独占系统隐私开关。此时组件库无法实时得知宿主在窗口外的操作，菜单始终使用不透明背景。宿主自行确认系统保护生效后再显示敏感内容。

如需委托组件库管理，先声明并获得 `ohos.permission.PRIVACY_WINDOW`。在 UI 线程为每个原生窗口创建一个 `WindowHost`，将其 `environment` 传给上面的显示参数重载。重建页面或 Compose 控制器时沿用同一实例，原生窗口销毁后才调用 `close()`。委托期间，宿主统一通过 `request()` 提交需求。

```kotlin
import io.github.dzhz.ui.platform.OhosWindowEnvironment
import io.github.dzhz.ui.platform.OhosWindowPrivacy

class WindowHost(windowId: Int) {
    val privacy = OhosWindowPrivacy(windowId)
    val environment = OhosWindowEnvironment(privacy = privacy)

    fun protectWindow(enabled: Boolean) = privacy.request(enabled)
    fun retry() = privacy.sync()
    fun onWindowStageDestroy() = privacy.close()
}
```

- 保持初始值或调用 `privacy.request(false)` 时，只在存在 `Modifier.sensitive()` 时请求保护。确认保护之前，这些组件不绘制内容，页面上其他普通组件正常显示。展示应用只声明振动权限，使用非敏感示例，不具备系统防截屏权限。
- 调用 `privacy.request(true)` 时，宿主要求整窗保护。系统确认前不会挂载 `ProvideOhosWindow` 的内容。请把控制请求的状态和失败提示放在提供者外，避免内容暂时移出组合时丢失状态。
- `OhosWindowEnvironment.onPrivacyProtectionChanged` 返回 `OhosPrivacyStatus`。只有 `Protected` 表示已确认保护。`EnablePending` 表示开启尚未确认，`ReleasePending` 表示撤销尚未确认，`Idle` 表示当前没有待处理的委托请求。开启和撤销失败后均会延时重试三次，回到前台也会重新检查。如果仍未确认，可在 UI 线程调用 `privacy.sync()`，无需改变当前请求。

同一窗口的弹层可能画在敏感节点之外。开启保护尚未确认时，组件库会一并暂停该窗口内的覆盖层、提示、菜单和独立对话框的绘制。已有弹层保留组合，确认后恢复显示。此机制只覆盖组件库自己的绘制路径。自行创建弹窗时，等委托状态为 `Protected` 再组合敏感内容。CPF Compose UI `1.12.0-0.1.0` 默认通过 `CanvasLayersComposeScene` 在同一原生窗口绘制 `Dialog` 和 `Popup`。其他原生窗口需要单独确认各自的系统保护。

存在任何保护请求时，组件库都会停用菜单快照。宿主和最后一个敏感组件都解除请求后，组件库才会撤销自己开启的保护。窗口原本已开启的保护会保留。

### 图片和菜单

鸿蒙端按图片实际宽高限制输入，超过 6400 万像素时解码函数返回 `null`。API 18 起，至少 100 万像素、目标长宽缩至一半或更小的普通 JPEG 优先用 Image Kit 解码。带旋转或镜像方向的照片、非 sRGB 图片和透明图片沿用 Skia。系统解码失败或输出尺寸不符时也会回退。

壁纸按铺满窗口需要的尺寸解码。相同壁纸和窗口尺寸的请求共享解码任务。宿主收到内存警告后，在 UI 线程调用 `setOhosLowMemory(true)`，清除壁纸缓存，并将默认位图预算从 32 MiB 降至 8 MiB。默认图片缓存会在下次读写时收缩，正在显示的图片仍由页面持有。窗口回到前台时调用 `setOhosLowMemory(false)`。只想释放壁纸缓存时可单独调用 `clearWallpaperCaches()`。

`AppDropdownMenu` 在委托模式下打开时尝试读取一次本窗口画面，缩小到约十分之一宽高后用 Skia 直接模糊到显示位图。关闭、改变窗口大小或出现敏感内容时丢弃快照。API 17、隐私窗口、减弱动效或无法取到画面时，菜单使用不透明背景。

### 应用内一镜到底

页面与转场都由 Compose 绘制。卡片打开详情用 `rememberZoomOrigin`，把 `zoom.modifier` 放在外边距之后、背景之前。点击时调用 `zoom.open(route) { push(route) }`，在 `push` 中先调用 `ExpandOrigins.onPush` 再压栈。返回时 `PageHost` 会找到原卡片。嵌套导航只在最外层绘制一次，见 `ShowApp.kt` 和 `PageDemos.kt`。

如果卡片展开后是贴着页面顶部的通栏头图，可像 `TripPage.kt` 里的相册一样使用 `rememberHeaderZoomOrigin(shape, height)`。传入详情头图的高度，让封面按进度从卡片样式（0）过渡到头图样式（1）。两边的图案和标题对齐后再淡出封面。

从封面或周表格子直接打开 `RoundDialog` 时，弹窗会沿用点击位置和共享标题。异步打开或没有可用起点时，弹窗在中间出现。

鸿蒙宿主可参考 `WindowMotion.ets` 和 `Main.ohos.kt`，在主题外提供 `LocalWindowCornerRadiusPx` 和 `LocalReducedEffects`。API 23 起读取屏幕圆角并监听系统减弱动画设置。只有全屏窗口使用屏幕物理圆角（像素），分屏、旧系统或读取失败时传 0。减弱动效时跳过从卡片放大和弹窗变形。此方案仅用于应用内，不依赖跨应用共享元素协议。
