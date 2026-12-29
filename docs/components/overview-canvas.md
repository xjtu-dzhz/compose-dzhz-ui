---
title: 全览画布
group: media
order: 16
---

# 全览画布 OverviewCanvas

用来查看座位图、展厅平面图等大幅自绘内容。只要缩放和平移一张图片时，用[看大图](/components/zoomable-box)。

<Demo id="overview-canvas" :height="440" />

## 用法

```kotlin
OverviewCanvas(
    contentSize = Size(800f, 400f),
    modifier = Modifier.fillMaxWidth().height(240.dp),
) {
    drawCircle(Color.Blue, radius = 40f, center = Offset(200f, 100f))
}
```

## 原图坐标

给画布限定宽高。初始视图等比缩放，居中显示整张图。主图和缩略图的 `size` 都等于 `contentSize`，点按回调也使用这套坐标。上例中，圆心始终对应原图上的 `(200, 100)`。点到图外的留白时不会触发回调。

## 查看与复位

用双指缩放或旋转，变换后可用单指拖动。用鼠标时，按住 Ctrl 滚动滚轮即可缩放。双击可从全貌放大到最多 2.5 倍，再双击复位。

左上角的缩略图保持原方向，标出当前视口，停手两秒后淡出。点缩略图也能复位。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `contentSize` | 原图尺寸，宽高须为有限正数 | 必填 |
| `modifier` | 画布范围 | `Modifier` |
| `key` | 换图时改变此值以复位 | `Unit` |
| `maxZoom` | 相对于全貌的最大倍率，至少为 1 | `6f` |
| `resetLabel` | 缩略图的无障碍描述 | `LocalUiWords.current.resetOverview` |
| `onTap` | 收到图内点按的原图坐标 | `null` |
| `drawOverview` | 缩略图的简化画法，省略时沿用主图 | `null` |
| `draw` | 绘制主图 | 必填 |
