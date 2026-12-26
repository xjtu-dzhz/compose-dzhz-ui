---
title: 看大图
group: media
order: 3
---

# 看大图 ZoomableBox

给图片加上缩放和平移：双指缩放，双击在 1 倍和 2.5 倍之间切换，放大后拖动查看。用在全屏看图的页面。

<Demo id="zoomable-box" :height="400" />

## 用法

把收到的 `Modifier` 用在图片上，缩放和平移都在里面。

```kotlin
ZoomableBox(Modifier.fillMaxSize(), key = photo.id, onTap = { close() }) { transform ->
    Image(photo.bitmap, null, transform, contentScale = ContentScale.Fit)
}
```

换图时改变 `key`，缩放会复位。`onTap` 只在没有放大时调用，常用来关闭页面。

## 范围

最小 1 倍，最大 6 倍，平移不会超出图片放大后的边缘。放大的内容会画到框外面，没有铺满屏幕时加上 `Modifier.clip(…)`。

## 不要放进列表

即使没有放大，拖动也由它接管，外面的列表在这一块上滚不动。列表里放普通的缩略图，点开以后再用它。

## 鼠标

在桌面和网页上，按住 Ctrl（macOS 为 Command）滚动滚轮，以指针所在处为中心缩放；放大后按住拖动。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `modifier` | 外框 | `Modifier` |
| `key` | 变了就复位 | `Unit` |
| `onTap` | 没放大时单击 | `null` |
| `content` | 图片，收到带着缩放和平移的 `Modifier` | 必填 |
