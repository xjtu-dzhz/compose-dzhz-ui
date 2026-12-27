---
title: 壁纸玻璃
group: glass
order: 4
---

# 壁纸玻璃

铺在静止背景上的玻璃卡片。背景只抓一次图，之后每张卡片从图里取自己那一块，一屏放很多张也不重。会滚动、会变的背景用[玻璃面板](/components/glass-panel)。

<Demo id="wallpaper-glass" :height="600" />

## 整页铺壁纸

`PageWallpaperHost` 画背景、抓图，并把结果放进 `LocalWallpaperGlass`：

```kotlin
PageWallpaperHost(PageWallpaper(image = base64, blur = 0), frostCards = true) {
    val glass = LocalWallpaperGlass.current
    …
}
```

`image` 是 Base64 编码的图片。`frostCards` 为真才抓图；`blur` 到 5 以上时背景已经糊开，不再抓图，`LocalWallpaperGlass` 是 `null`，卡片改用普通底色。

放在它里面的 `PageScaffold` 不再铺底色，壁纸会透出来。

## 自己画背景

背景是渐变或自己画的图案时，手动接上：

```kotlin
val layer = rememberGraphicsLayer()
val glass = rememberWallpaperGlass(layer, enabled = true, frostRadius = LiquidGlassBlur)
val source = rememberGlassLayer(layer, onDraw = glass.recordBackground).also { it.onRecorded = glass::markDirty }

Canvas(
    Modifier.fillMaxSize()
        .graphicsLayer()
        .recordGlass(source)
        .onGloballyPositioned { glass.coordinates = it },
) { drawPattern() }
```

`graphicsLayer()` 让背景单独成一层，卡片移动时不会连带重画。背景变了以后会自动重新抓图，约 0.1 秒后生效；一直在动的背景不适合用它。

## 直接能用的

有了上面的壁纸，页面上的东西用这几个就会透出来，没有壁纸时自动是实底，不用自己判断：

```kotlin
WallpaperCard(hue = DzhzTheme.colors.accent, onClick = { open() }) {
    ListRow("去灯塔的船", note = "9:40 出发")
}
```

- `WallpaperCard`：卡片。`hue` 染一层淡色，`strength` 是染得多重。透出壁纸时里面的次要文字自动加深。
- [`WallpaperPanel`](/components/wallpaper-panel)：页面顶上的横条。
- [`WeekGrid`](/components/week-grid)：周表的格子自己会透。

别的形状用 `wallpaperGlass`。它返回一个修饰符，没有壁纸时是 `null`，这时自己铺实底：

```kotlin
val glass = wallpaperGlass(corner = 26.dp, fill = DzhzTheme.colors.card.copy(alpha = 0.68f))
Box {
    Spacer(Modifier.matchParentSize().then(glass ?: Modifier.clip(shape).background(DzhzTheme.colors.card)))
    Content()
}
```

每个东西各调一次，不要把同一个修饰符用在两处。

## 自己选哪种玻璃

玻璃放在文字后面，单独一块，移动时文字不用重画：

```kotlin
Box {
    Spacer(Modifier.matchParentSize().liquidGlass(glass, 26.dp, tint = liquidGlassFill(dark), rimAlpha = wallpaperGlassRimAlpha(dark)))
    CardText()
}
```

- `liquidGlass`：边缘折射，带一圈细高光。背景要清楚才看得出来，`frostRadius` 用 `LiquidGlassBlur`。
- `softGlass`：只有模糊和柔光，不需要着色器。从 `LocalWallpaperGlass` 取图，没有 `frost` 时把 `sampled` 设为 `glass.ready`。`frostRadius` 用 `WallpaperGlassBlur`。

`wallpaperGlassSupported` 为假的设备（安卓 13 以下）上，`liquidGlass` 只剩一层半透明的底色，改用 `softGlass`。

## 参数

| 名称 | 参数 | 默认 |
| --- | --- | --- |
| `WallpaperCard` | `hue` 染什么颜色 | 不染 |
| | `strength` 染得多重 | `1f` |
| | `onClick`、`onLongPress`、`corner`、`padding` | 与 `SolidCard` 相同 |
| `wallpaperGlass` | `corner` 圆角、`fill` 采不到样时的底色 | 必填 |
| `rememberWallpaperGlass` | `backgroundLayer` 背景那一层 | 必填 |
| | `enabled` 抓不抓图 | 必填 |
| | `frostRadius` 糊多少 | 必填 |
| `liquidGlass` | `glass`、`radius` 圆角、`tint` 盖的颜色、`rimAlpha` 高光多亮 | 必填 |
| `softGlass` | `frost` 图没好时用的模糊层，可以是 `null` | 必填 |
| | `radius`、`fill` 底色、`softLight` 柔光、`dark` | 必填 |
| | `sampled` 透不透出背景 | `frost != null` |
| `PageWallpaper` | `blur` 糊多少 dp | 必填 |
| | `imageOpacity` 壁纸的不透明度，0 到 100 | `100` |
| | `cardRefraction` 卡片用折射，抓图时少糊一些 | `false` |
