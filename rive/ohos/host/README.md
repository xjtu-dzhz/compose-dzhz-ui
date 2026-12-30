# 鸿蒙 Rive 宿主接入

每个 Compose 宿主各持有一对 `OhosRiveHost` 和 `RiveSurfaces`。两端用同一个 `hostId`，同时运行的宿主 ID 要互不相同。每次播放分配一个新的负整数 token。不同宿主可以使用相同的 token。命令和事件都在 UI 线程按顺序传递。

## 准备宿主

- 在宿主的 `entry/oh-package.json5` 中将 `@ohos/rive` 固定为 `1.0.4`，提交 OHPM 锁文件。使用与 Kotlin 端匹配的 `@cpf-kmp-cmp/compose`。将 [RiveSurface.ets](RiveSurface.ets) 复制到宿主的 `entry/src/main/ets/pages/`，可在构建暂存目录完成复制。
- 将自包含的 `.riv` 放在 `entry/src/main/resources/rawfile/` 下。示例路径为 `rive/sample.riv`。使用英文字母、数字、下划线、点和短横线命名。加载器关闭网络资源请求。选择第一个画板、第一台状态机和指定 ViewModel 的默认实例。
- 官方包 `@ohos/rive@1.0.4` 提供 ARM64 的 `libohos_rive.so`。x86_64 模拟器需另备同版本、面向 OHOS 编译的动态库并放入 `entry/libs/x86_64/`。仅有静态占位图不能证明模拟器已渲染动画。没有可用运行时时，宿主应省去该 ArkTS 接入并向 `RiveAnimation` 传入 `source = null`。
- 应用分发时保留 Rive 的 MIT 声明和所用素材的许可。若要缩小 HAP，只在一次性打包目录中裁去 OHPM 安装的 `@ohos/rive/src/main/resources/rawfile/` 示例资源。保留应用自己的 `rawfile`。

## Kotlin

在鸿蒙独立 Gradle 工程中把 `:rive` 指向本仓库的 `rive/ohos`，并按 `demo-ohos/settings.gradle.kts` 配置 `:ui`。只有使用 Rive 的宿主模块才添加 `implementation(project(":rive"))`。采用源码集合的宿主应同时引入 `rive/src/commonMain/kotlin` 和 `rive/src/ohosMain/kotlin`，并避免编译两份适配器。

默认的 `host.source(path, background = cardColor)` 把纹理放在 Compose 下方，适合纯色卡面、弹窗内部、需要其他控件局部盖住动画的场景。在 Skia 后端，透明底色会透出 ArkUI 窗口，无法显示该区域原来的 Compose 背景。

页面最上层的装饰动画可选用 `transparentSource`。它用 CPF 的 `ForeArkUIView` 显示透明纹理，保留下面的渐变、位图等 Compose 内容。点击和滚动仍由 Compose 处理。它不截屏、不复制背景像素，也不要求再绘制一份背景。

```kotlin
val customPanel = rememberUpdatedState(showCustomPanel)
val source = remember(riveHost) {
    riveHost.transparentSource("rive/sample.riv") { customPanel.value }
}
```

页面不可见、正在转场或同一窗口的 `OverlayLayer` 仍在绘制时，前景纹理隐藏，业务会话和渲染器暂停。浮层退场结束后恢复。手动暂停仍显示最后一帧。只有自定义遮挡、独立面板或 `AboveOverlays` 提示等不经 `OverlayLayer` 的内容才需要通过上述 `covered` 回调报告遮挡。回调应只读取状态。遮挡隐藏整块纹理，不支持任意同层控件的局部遮盖。弹窗内部请用默认来源。

以下示例复用 `dzhz` 的 `Host` 消息通道，其他宿主可注入相同签名的函数。将 `riveHost` 保存在窗口的控制器上，在原生回调中按宿主分发事件。

```kotlin
val riveHost = OhosRiveHost(windowId, Host::newSignalId, Host::post)

// Host.receive 的负 token 事件分支
when (event) {
    80, 81 -> riveHost.receive(token, event, payload)
    // 宿主的其他事件
}
```

```kotlin
// 在组合中复用来源。每个 RiveAnimation 独立持有原生渲染器。
val source = remember(riveHost) { riveHost.source("rive/sample.riv") }
RiveAnimation(
    source = source,
    binding = RiveBinding("SampleModel", required = mapOf("beat" to RiveProperty.NUMBER)),
    modifier = Modifier.size(96.dp),
    onReady = { session -> session.number("beat", 1f) },
    fallback = { /* 由应用绘制静态图 */ },
)
```

## ArkTS

在 `Index.ets` 中导入以下符号。示例的 `native.receive` 由宿主现有的 N-API 桥提供。多窗口应用的回调需要路由到对应的 Kotlin 宿主。

```ts
import { RiveSurfaces, registerRiveSurface, unregisterRiveSurface } from './RiveSurface'
```

```ts
// 在创建 Compose 控制器之前注册。将 surfaces 保存到页面实例上。
const surfaces = new RiveSurfaces(windowId, (token: number, event: number, payload: string) => {
  native.receive(token, event, payload)
})
registerRiveSurface(surfaces)
```

将下面四种命令转给该窗口的 `surfaces.command(op, value, body)`。其中 `value` 为十进制 token 字符串。

| op | body |
| --- | --- |
| `rivePlaying` | `"1"` 允许播放，`"0"` 暂停 |
| `riveNumber` | 一批数值的 JSON 对象，如 `{"beat":1}` |
| `riveTrigger` | 一次性触发的 JSON 对象，如 `{"name":"blink"}` |
| `riveDispose` | 无 |

在 `onPageHide` 和 `onPageShow` 分别调用 `surfaces.visibility(false)` 和 `surfaces.visibility(true)`。新页面默认可见，预加载隐藏页面时应先传入 `false`。页面可见且 Compose 允许播放时才开始加载。每次绑定的首帧成功后发送事件 80，携带属性表。普通暂停和恢复不重复发送。加载、绑定或渲染失败时发送事件 81。连续可见并允许播放 5 秒后仍未取得纹理、绘出首帧或恢复绘制，也按失败处理。隐藏或暂停会取消计时。重建纹理时保留最后一批有效数值，暂停期间的瞬时事件和迟到的旧回调会被丢弃。

控制器退出时，在断开消息通道之前调用 Kotlin 的 `riveHost.detach()` 和 ArkTS 的 `unregisterRiveSurface(surfaces)`。重新创建页面时使用新的实例。

## 验证

在仓库根目录运行 `node --test rive/ohos/host/rive.test.mjs`，需要支持 `node:module.stripTypeScriptTypes` 的 Node.js，例如 Node 24。测试使用模拟运行时验证桥接时序和释放路径。还应构建目标架构 HAP，实测加载、本地输入、前后台切换、页面进出和失败回退。
