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
| 鸿蒙 | HarmonyOS 5.0.5 起，arm64；要用单独的工具链，见[鸿蒙](#鸿蒙) |

五个平台都能编译，自动测试在桌面端跑。目前只有安卓在真机上用过，鸿蒙还没有在设备上运行过。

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

官方的 Kotlin 和 Compose 不支持鸿蒙，要用 [CPF-KMP-CMP](https://gitcode.com/CPF-KMP-CMP) 的移植版，它对应 Compose 1.12，不能和其他平台放在同一个 Gradle 工程里。`demo-ohos` 是一个完整的例子：

- `client/build.gradle.kts` 直接引用库的源码：`ui`、`markdown` 的 `commonMain`，加上 `ui` 的 `skikoMain` 和 `ohosMain`。
- `sources.lock` 列出没有鸿蒙版的依赖，构建时下载源码一起编。
- `host` 是 ArkTS 外壳，只负责显示 Compose 界面。

触感、状态栏深浅和屏幕常亮要在外壳里调用系统接口，实现 `SkikoWindow` 后经 `LocalSkikoWindow` 传入。
