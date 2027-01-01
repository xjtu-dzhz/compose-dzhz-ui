---
title: 玻璃
order: 3
---

# 玻璃

玻璃控件画的是它背后那块内容：先把内容录成一层，再从这一层里取自己压住的那一块，加上模糊、折射和高光。所以每个玻璃控件都要有一个采样源，没有就退成实底。

## 准备

应用最外面包一层 `GlassWindow`，菜单、面板和页面的玻璃顶栏都靠它：

```kotlin
DzhzTheme {
    GlassWindow(glassEffectsSupported) { App() }
}
```

第一个参数决定页面用不用玻璃顶栏，给 `false` 时顶栏是实底。

## 玻璃光效

在 `GlassWindow` 外提供 `LocalGlassLightIntensity`，底栏、浮动工具栏和菜单会一起调节边缘高光与光晕。背景模糊、投影、按压反馈和页面动画保持原样。

```kotlin
import androidx.compose.runtime.CompositionLocalProvider
import io.github.dzhz.ui.glass.live.GlassLightIntensity
import io.github.dzhz.ui.glass.live.LocalGlassLightIntensity

CompositionLocalProvider(LocalGlassLightIntensity provides GlassLightIntensity.Weak) {
    GlassWindow(glassEffectsSupported) { App() }
}
```

| 档位 | 边缘高光 | 内光晕与焦散 |
| --- | ---: | ---: |
| 弱 `Weak` | 25% | 10% |
| 均衡 `Balanced` | 60% | 45% |
| 强 `Strong` | 100% | 100% |

比例基于每个组件在当前主题下的原始强度。库默认用强档，演示应用默认用弱档，可在「我的 → 外观 → 玻璃光效」切换。关闭 `LocalGlassContourGlowEnabled` 或开启 `LocalReducedEffects` 时，轮廓光会关闭。恢复后仍沿用选中的档位。

## 采样源从哪来

| 场合 | 采样源 |
| --- | --- |
| [页面骨架](/components/page-scaffold)的顶栏和圆钮 | 骨架自动录正文，不用管 |
| 菜单 | `GlassWindow` 自动录整个窗口 |
| [底栏](/components/glass-bottom-bar) | `rememberGlassBarBackdrop()`，经 `LocalGlassBarBackdrop` 传给底栏 |
| [侧栏](/components/side-dock)、[玻璃面板](/components/glass-panel) | `rememberGlassPageBackdrop()`，从参数传 |
| 静止背景上的一片卡片 | [壁纸玻璃](/components/wallpaper-glass) |

后面几种都要自己录，写法一样：

```kotlin
val source = rememberGlassPageBackdrop()

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) { Content() }
    GlassPanel(source) { … }
}
```

- 一个采样源只挂在一个节点上。
- `recordInto` 写在 `background` 前面，底色才会录进去。底色画在外层时，用 `source.setBase(颜色)` 补上。

页面和底栏的采样源默认是两层，都要补底色时分别调用 `setBase`。底栏的 `asPageBackdrop()` 与底栏共用一层，只需调用一次。

## 自己不能录进自己

玻璃控件要放在录下的那一层**外面**，和它并排。放在里面就成了自己取自己，这时会取不到内容，玻璃里是空的。

最常见的两种写错：

- 采样挂在整个页面上，把顶栏、底栏一起包了进去。只挂正文。
- 在 `PageScaffold` 的正文里放 `GlassPanel`，又用 `padding.glass?.source` 当采样源。面板放在骨架外面，采样挂在骨架的 `modifier` 上。

## 外面不要套整体效果

玻璃的投影画在自己的边界外面。外层加了透明度、缩放、模糊或裁切，投影会被切成一个矩形，缩放时取样还会慢一帧。这些写法都不要放在玻璃控件外面：

- `Modifier.alpha`、`scale`、`blur`、`clip`，以及设了这些属性的 `graphicsLayer`
- `fadeIn`、`scaleIn`、`Crossfade`，没有指定过渡的 `AnimatedVisibility` 和 `AnimatedContent`

要整体淡入淡出、缩放，交给 `ProvideGlassHostTransform`，由玻璃自己处理：

```kotlin
val shown by animateFloatAsState(if (visible) 1f else 0f)

ProvideGlassHostTransform(scale = { 0.6f + 0.4f * shown }, alpha = { shown }) {
    GlassToolbarActionButton({ add() }) { Icon(SoftIcons.Add.outline, "添加") }
}
```

两个值在绘制时读，动画每一帧都不会重组。它作用于圆钮、面板这类玻璃控件，不影响里面的普通内容。位移没有问题，用 `Modifier.offset`。整页一起转场也没有问题，投影不会超出屏幕。

自己画投影的普通控件也一样：透明度、缩放和 `shadowElevation` 写在同一个 `graphicsLayer` 里，拆成内外两层时投影会被裁掉。

## 画不出玻璃时

| 平台 | 完整效果 | 否则 |
| --- | --- | --- |
| 安卓 | 15 及以上 | 简化的材质，顶栏是均匀模糊，没有渐隐 |
| iOS | 都有 | |
| 鸿蒙 | 都有 | |
| 桌面 | 窗口有显卡加速，并设置 `DesktopGraphics.accelerated = true` | 没有采样源 |
| 网页 | 浏览器有硬件加速的 WebGL 2 | 没有采样源 |

`glassEffectsSupported` 表示有没有完整效果，`glassBarSupported` 表示能不能取样。不能取样时：

- 页面顶栏、圆钮、菜单、`GlassPanel` 和侧栏是实底，布局和手势不变。
- `GlassBottomTabs` 不画，要自己换一条实底的底栏。

壁纸玻璃的折射另算，安卓 13 起可用，见 `wallpaperGlassSupported`。

实底没有做成半透明，是为了让字始终看得清。

## 耗电

玻璃背后的内容每变一帧，玻璃就要重画一次。

- 没有玻璃在取样时，采样源不录制，留着没有代价。
- 玻璃后面不要放一直在动的东西。需要时用 `VisiblePageEffect` 启动动画，页面看不见就停；`pauseWhileSettling = true` 时转场途中也停。
- 背景静止时调用 `source.setStaticSnapshot(true)`，几处玻璃共用一张缩小的图。会滚动的内容不要开。
- 有很多张卡片时用壁纸玻璃，不要每张放一个 `GlassPanel`。
- 底栏用 `SampleForGlassBar` 只取当前页的正文，写法见[玻璃底栏](/components/glass-bottom-bar)。
