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

用双指缩放或旋转，变换后可用单指拖动。用鼠标时，按住 Ctrl（macOS 为 Command）滚动滚轮即可缩放。未到拖动边界时，缩放会保持双指中点或指针下的原图点不变。双击可从全貌放大到最多 2.5 倍，再双击复位。

左上角的缩略图保持原方向，标出当前视口，停手两秒后淡出。点缩略图也能复位。可见区太小、放不下复位按钮时，缩略图会隐藏，仍可双击画布复位。

## 给面板留出空间

底部卡片盖住画布时，把实际遮挡的高度传给 `viewportPadding`。画布会在剩余区域内居中显示全图，手势、点按和缩略图的指示框都以这块区域为准。

```kotlin
OverviewCanvas(
    contentSize = Size(1000f, 1000f),
    viewportPadding = PaddingValues(bottom = 320.dp),
    modifier = Modifier.fillMaxSize(),
    allowEdgeCentering = true,
) {
    drawRect(Color.LightGray)
    drawCircle(Color.Blue, radius = 16f, center = Offset(20f, 980f))
}
```

在 400 × 800 dp 的画布上，可见区中心位于距左侧 200 dp、距顶部 240 dp 处。开启 `allowEdgeCentering` 后，放大或旋转即可把左下角的蓝点拖到这里。画面中心始终落在原图内。显示全貌时，单指仍可滚动外层列表。

收起卡片时传 `PaddingValues(0.dp)`，横屏侧栏可用 `PaddingValues(end = 280.dp)`。`start` 和 `end` 跟随布局方向。可见区变化时保留缩放倍率和旋转角度，尽量让原来看到的中心点留在新中心，必要时按拖动边界调整。完全遮挡时暂停绘制和点按，重新露出后恢复视图。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `contentSize` | 原图尺寸，宽高须为有限正数 | 必填 |
| `viewportPadding` | 四边的遮挡量，省略时使用整个画布 | 面板重载必填 |
| `modifier` | 画布范围 | `Modifier` |
| `key` | 换图时改变此值以复位 | `Unit` |
| `maxZoom` | 相对于全貌的最大倍率，至少为 1 | `6f` |
| `resetLabel` | 缩略图的无障碍描述 | `LocalUiWords.current.resetOverview` |
| `onTap` | 收到图内点按的原图坐标 | `null` |
| `drawOverview` | 缩略图的简化画法，省略时沿用主图 | `null` |
| `allowEdgeCentering` | 面板重载中允许将原图边缘拖到可见区中心 | `false` |
| `draw` | 绘制主图 | 必填 |
