# RiveAnimation

`:rive` 是独立的 Compose 播放模块。应用按需添加 `implementation("io.github.dzhz:rive:0.1.0-alpha01")`。使用源码时，像 `:ui` 一样通过 `includeBuild` 引入本仓库。`:rive` 依赖 `:ui`，单独引用 `:ui` 或 `:markdown` 不会带入 Rive。角色文件、静态图、事件和属性名由应用管理。

## 创建素材来源

| 平台 | 和应用相同的运行时 | 在对应平台的组合中创建 |
| --- | --- | --- |
| Android | rive-android 11.17.2 | `remember(resources) { androidRiveSource(RiveFileSource.RawRes(R.raw.progress, resources)) }` |
| 桌面 | Rive-CMP 0.7.0 | `remember(file) { desktopRiveSource { file.readBytes() } }` |
| Web / Wasm | @rive-app/canvas-advanced 2.61.0 | `remember { webRiveSource("assets/progress.riv") }` |
| HarmonyOS | @ohos/rive 1.0.4 | `remember(host) { host.source("rive/progress.riv") }` |
| iOS 或没有运行时 | 由宿主提供适配器 | 传 `null` 使用静态内容 |

同一来源可以放在多处。Android 共用无音频工作线程，最后一处退出时释放，指针事件交给 Compose。桌面按目标系统引入原生包，共用素材字节，画板与模型独立释放。网页共用下载中的请求和文件，最后一个实例退出后取消下载或释放文件。鸿蒙需完成[宿主接线](ohos/host/README.md)。

使用自包含的 `.riv`，将要播放的画板及状态机设为首个和默认项。具名 ViewModel 要有默认实例。声明会写入的数值和触发器，缺少必需属性或类型不符时显示静态内容。未声明、不可用或类型不符的可选输入会被忽略。

鸿蒙默认使用放在 Compose 下方的原生纹理。对于渐变或图片背景上的页内装饰，可改用 [`host.transparentSource(path)`](ohos/host/README.md#kotlin)。同窗浮层出现时会隐藏整个动画，弹窗内部或需要局部遮挡时仍使用 `host.source`。

## 两个独立的进度指示器

假设应用有一个名为 Progress 的模型，包含数值 value 和触发器 reset。下面两次调用共用素材，各自控制进度。用 `io.github.dzhz.ui.rive` 包下的接口。

```kotlin
private val progress = RiveBinding(
    viewModelName = "Progress",
    required = mapOf("value" to RiveProperty.NUMBER, "reset" to RiveProperty.TRIGGER),
)

@Composable
fun Indicator(source: RiveSource?, value: Float) {
    var session by remember(source) { mutableStateOf<RiveSession?>(null) }
    LaunchedEffect(session, value) { session?.number("value", value) }
    RiveAnimation(
        source, progress,
        modifier = Modifier.size(96.dp).clickable { session?.fire("reset") },
        onReady = { session = it },
        fallback = { Text("${value.toInt()}%") },
    )
}

@Composable
fun TwoIndicators(source: RiveSource?) {
    Row {
        Indicator(source, 20f)
        Indicator(source, 70f)
    }
}
```

- 请给播放器可测量的尺寸。窗口内没有可见像素时不加载。加载期间显示占位内容，失败时释放播放器并回退。可用 `key(retryCount)` 包住组件重试。
- 在界面线程写入。每帧同名数值只提交最后一次，`fire` 会先提交已有数值。连续触发按调用顺序送达。
- 播放需要 `playing`、前台生命周期、窗口可见区域和页面可见性同时允许，页面转场中暂停。暂停时保留末次数值，丢弃一次性事件。减弱动效时卸载，恢复后重新交付会话。窗口使用 `DzhzTheme` 时会接收系统减动效设置，嵌套提供 `LocalReducedEffects` 时应保留外层的限制。
- 对持续变化的输入，例如视线和音量，每个会话各建一个业务驱动器。首次就绪时将初值写入并补画静态帧。用 `LaunchedEffect(session, session?.isPlaying)` 只在播放中推进。运动时等待 `withFrameNanos`，休息时按需要降低采样频率。恢复时重置计时，单次推进最多 0.1 秒。静态资源只需要在事件发生时写入，无需轮询。
- `RiveSource.Render` 是平台接入点。新适配器应在首帧完成后返回可用属性与独立的 `RiveSink`，在加载或绘制失败时报告失败，离开组合时释放资源并丢弃过期回调。

## 验证

```sh
./gradlew :rive:jvmTest :rive:compileKotlinWasmJs :rive:assembleAndroidMain
node --test rive/ohos/host/rive.test.mjs
```

JVM 测试包含不依赖素材的双实例、输入顺序、可见性和静态回退。可把环境变量 `DZHZ_RIVE_TEST_ASSET` 指到应用已有的 `pidai_cat.riv`，另跑三项原生渲染和释放测试。仓库不分发测试素材。鸿蒙桥接测试使用 Node.js 24，实际渲染还要用宿主 HAP 验证。
