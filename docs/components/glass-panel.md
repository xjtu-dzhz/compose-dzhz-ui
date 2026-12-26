---
title: 玻璃面板
group: glass
order: 3
---

# 玻璃面板 GlassPanel

一块圆角矩形的玻璃，大小跟着内容走。用在浮在内容上面的输入栏、气泡、小工具条。

<Demo id="glass-panel" :height="600" />

## 用法

```kotlin
val source = rememberGlassPageBackdrop()

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(DzhzTheme.colors.page)) { Messages() }
    GlassPanel(source, Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
        Text("写点什么", Modifier.padding(18.dp))
    }
}
```

面板在录下的那一层外面，和它并排。页面用了 `PageScaffold` 时，把采样挂在骨架上，面板放在骨架外面：

```kotlin
Box(Modifier.fillMaxSize()) {
    PageScaffold("消息", source?.recordInto(Modifier) ?: Modifier) { padding -> … }
    GlassPanel(source, Modifier.align(Alignment.BottomCenter).padding(16.dp)) { … }
}
```

面板可以移动，用 `Modifier.offset`。要整体缩放、变淡，用 `ProvideGlassHostTransform`，见[玻璃指南](/guide/glass)。

## 颜色

`tint` 是盖在玻璃上的一层颜色，透明度越低，背后越清楚。上面有字时不要低于 0.3，否则背景太花时看不清。

采样源为 `null` 时面板是实底，浅色主题下纯白，深色主题下纯黑。上面是白字的，用 `fallbackColor` 给自己的颜色。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `pageBackdrop` | 采样源 | 必填，可以是 `null` |
| `cornerRadius` | 圆角 | `Corners.Card`，26dp |
| `tint` | 盖在上面的颜色，带透明度 | 白或黑，55% |
| `fallbackColor` | 画不出玻璃时的底色 | 纯白或纯黑 |
| `blurRadius` | 背后糊多少，单位像素 | `10f` |

面板不带投影，需要时自己加。
