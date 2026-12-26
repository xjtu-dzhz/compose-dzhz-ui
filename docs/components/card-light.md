---
title: 卡片光影
group: motion
order: 8
---

# 卡片光影 SolidCard、GlowField

卡片被按住时的反应。单张卡片用 `SolidCard`：按下变暗、轻轻沉下去。能长按挪动的一片卡片用 `GlowField`：长按的那张从手指处亮开，挨着它的卡片只在朝着它的边上接到一线光。

<Demo id="card-light" :height="760" finger />

## 单张卡片

```kotlin
SolidCard(Modifier.fillMaxWidth(), onClick = { open() }, padding = PaddingValues(18.dp)) {
    Text("账单")
}
```

`onClick` 和 `onLongPress` 都不给，就是一张不能按的底板。用鼠标时没有下沉，换成底色变化；右键等于长按。

## 一片卡片

外面包 `GlowField`，每张卡挂 `fingertipGlow`，写在 `clip` 和 `background` 前面：

```kotlin
GlowField {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (item in items) Box(
            Modifier.weight(1f).fingertipGlow(shape, corner = 26.dp).clip(shape).background(LayerColors.card).padding(16.dp),
        ) { Text(item) }
    }
}
```

它只看触摸，不拦点击、长按和滚动；手指开始滚动，光就熄掉。手指经过别的卡片时不会让它们跟着变。

拿起的卡片画在 `GlowField` 外面时，用 `rememberCardLight()` 建好同一束光，一份交给 `GlowField(light = …)`，另一份交给外面那张的 `Modifier.liftedGlow`。[卡片板](/components/board) 已经接好，不用再包。

## HDR {#hdr}

白卡片已经是屏幕上最白的颜色，普通的光在浅色下只能很含蓄。屏幕支持 HDR 时，给一个 `LocalBrightLight`，长按拿起的那张会真的比白更亮，黑字还是黑的。[卡片板](/components/board)也认它，默认不开。

`times` 是最亮的边到原来的几倍，建议不超过 1.6，夜里再高会刺眼。`ask` 在拿起时收到 `true`，光收完时收到 `false`，用来向系统要亮度、用完就还。安卓 15 起可以这样接：

```kotlin
val activity = LocalActivity.current
val usable = Build.VERSION.SDK_INT >= 35 && activity?.display?.isHdr == true
val bright = remember(activity) {
    if (!usable) null
    else BrightLight(1.6f) { on -> activity?.window?.desiredHdrHeadroom = if (on) 1.6f else 1f }
}
DisposableEffect(activity) {
    val window = activity?.window
    val before = window?.colorMode ?: ActivityInfo.COLOR_MODE_DEFAULT
    if (usable) {
        window?.colorMode = ActivityInfo.COLOR_MODE_HDR
        window?.desiredHdrHeadroom = 1f
    }
    onDispose {
        if (usable) {
            window?.desiredHdrHeadroom = 0f
            window?.colorMode = before
        }
    }
}
CompositionLocalProvider(LocalBrightLight provides bright) { Page() }
```

给不给、给到几倍由系统决定，例如在太阳底下亮度已经拉满时就没有余量，这时和普通的光一样。截图、录屏和上面的网页演示都看不出 HDR。

## 列表里的一行

自己写的可点元素用 `SinkGlowFeedback` 当点击反馈，先 `clip` 再挂。卡片里的一行把 `sink` 设成 `false`，否则下沉会露出上下两行之间的缝：

```kotlin
val feedback = remember(dark) { SinkGlowFeedback(dark, sink = false) }
Modifier.clickable(remember { MutableInteractionSource() }, feedback) { open() }
```

## 参数

`SolidCard`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `onClick` / `onLongPress` | 点了、长按了做什么 | `null` |
| `color` | 底色 | `LayerColors.card` |
| `corner` | 圆角 | `Corners.Card` |
| `padding` | 内边距 | 没有 |

`GlowField`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `enabled` | 要不要光 | `true` |
| `light` | 一片卡片共用的光 | `rememberCardLight()` |

`Modifier.fingertipGlow` 要给卡片的 `shape` 和 `corner`（默认 `24.dp`），两者要和卡片一致。
