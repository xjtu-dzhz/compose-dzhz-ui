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
fun App() = DzhzTheme {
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
| `miuix-nav` | 校验并编译 0.9.5-rc03 的导航、材质和圆角源码，适配 Compose 1.12 的状态接口 |
| `material-color-utilities` | 校验并编译 6.1.0 的配色算法，用 Kotlin 数据类代替 Poko 生成的代码 |
| `graphics-shapes` | 复用 CPF 的 `org.jetbrains.androidx.graphics:graphics-shapes:1.1.0-0.1.0`，与 Material 3 共用一份 KLIB |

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

### 接入窗口

从 ArkTS 主窗口的 `getWindowProperties().id` 取得 `windowId`，在 Compose 入口包一层。完整调用见 `demo-ohos/host` 和 `Main.ohos.kt`。

```kotlin
import io.github.dzhz.ui.platform.ProvideOhosWindow

// 在 ComposeArkUIViewController 的内容里
ProvideOhosWindow(windowId) {
    DzhzTheme { App() }
}
```

触感使用 Compose 的系统反馈，应用需在 `module.json5` 声明 `ohos.permission.VIBRATE`。展示应用在 API 19 及以上检查振动器列表。没有振动器时，宿主在 `ProvideOhosWindow` 外提供空的 `LocalHapticFeedback`，避免模拟器反复请求振动。

状态栏图标随主题变化，深色头图可以临时申请浅色图标。`KeepScreenOn(true)` 在窗口退到后台时暂停，最后一个使用者离开后释放。已有窗口实现的应用可继续传入 `LocalSkikoWindow`。

### 应用内一镜到底

页面与转场都由 Compose 绘制。卡片打开详情用 `rememberZoomOrigin`，把 `zoom.modifier` 放在外边距之后、背景之前。点击时调用 `zoom.open(route) { push(route) }`，在 `push` 中先调用 `ExpandOrigins.onPush` 再压栈。返回时 `PageHost` 会找到原卡片。嵌套导航只在最外层绘制一次，见 `ShowApp.kt` 和 `PageDemos.kt`。

如果卡片展开后是贴着页面顶部的通栏头图，可像 `TripPage.kt` 里的相册一样使用 `rememberHeaderZoomOrigin(shape, height)`。传入详情头图的高度，让封面按进度从卡片样式（0）过渡到头图样式（1）。两边的图案和标题对齐后再淡出封面。

从封面或周表格子直接打开 `RoundDialog` 时，弹窗会沿用点击位置和共享标题。异步打开或没有可用起点时，弹窗在中间出现。

鸿蒙宿主可参考 `WindowMotion.ets` 和 `Main.ohos.kt`，在主题外提供 `LocalWindowCornerRadiusPx` 和 `LocalReducedEffects`。API 23 起监听窗口、显示屏和系统减弱动画设置。只有全屏窗口使用屏幕物理圆角（像素），分屏、旧系统或读取失败时传 0。减弱动效时跳过从卡片放大和弹窗变形。此方案仅用于应用内，不依赖跨应用共享元素协议。
