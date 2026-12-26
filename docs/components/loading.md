---
title: 加载
group: feedback
order: 1
---

# 加载 LoadingArc、MorphingLoader、SkeletonList

三种表示「正在加载」的方式。小处用转圈，整页用形变的图形，列表首次加载用骨架。

<Demo id="loading" :height="500" />

## 怎么选

| 情况 | 用什么 |
| --- | --- |
| 一行字旁边、卡片的一角 | `LoadingArc` |
| 整页或整块内容 | [LoadingState](/components/page-states)，里面就是 `MorphingLoader` |
| 列表第一次加载，知道大致版面 | `SkeletonList` |
| 按钮里 | [PillButton](/components/button) 的 `phase` |
| 长时间的下载、上传 | [ProgressLine](/components/progress-line) |

## 转圈 LoadingArc

```kotlin
LoadingArc(size = 20.dp)
LoadingArc(progress = { downloaded / total })
```

给了 `progress` 就按进度画弧，不再转动。颜色默认跟随所在处的文字颜色。

## 形变的图形 MorphingLoader

```kotlin
MorphingLoader(size = 48.dp)
```

在三角、方、圆之间变化，每变一次停一会儿。所在的页面看不见时会停下。

用着整套主题皮肤时，加载动画可能由皮肤提供。`ThemedLoader()` 会先用皮肤的，没有再用 `MorphingLoader`。

## 骨架 SkeletonList、SkeletonBlock

```kotlin
if (trips == null) SkeletonList(rows = 5, rowHeight = 72.dp, slowMessage = "正在载入行程…")
else TripList(trips)
```

`rowHeight` 取真实条目的高度，数据到了版面不会跳。超过 1.5 秒还没有结果时，灰块换成加载动画和一行说明，占的高度不变。

自己排版时用 `SkeletonBlock`，大小由 `modifier` 决定。这两个在 `io.github.dzhz.ui.motion` 包里。

## 参数

`LoadingArc`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `size` | 直径 | `24.dp` |
| `strokeWidth` | 线宽 | 随 `size`，1.5 到 3dp |
| `color` | 颜色 | 所在处的文字颜色 |
| `progress` | 进度，0 到 1；空表示转圈 | `null` |

`MorphingLoader`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `size` | 大小 | `48.dp` |
| `color` | 颜色 | 主题色 |
| `morphDurationMs` / `pauseDurationMs` | 每次变化、停留的毫秒数 | `280` / `520` |

`SkeletonList`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `rows` / `rowHeight` | 几块、每块多高 | `6` / `72.dp` |
| `slowMessage` | 等久了显示的说明 | 跟随 `LocalUiWords` |

`SkeletonBlock`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `cornerRadius` | 圆角 | `12.dp` |
