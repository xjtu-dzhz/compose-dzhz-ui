---
title: 图片框和看大图
group: media
order: 6
---

# 图片框和看大图 PictureBox、PictureViewer

图片框管加载中、失败和出现，看大图是全屏的。

<Demo id="picture-box" :height="420" />

## 用法

```kotlin
PictureBox(state, Modifier.fillMaxWidth().height(200.dp), onRetry = ::load) {
    Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

if (viewing) PictureViewer({ viewing = false }, "海边日落") { zoom ->
    Image(bitmap, null, zoom, contentScale = ContentScale.Fit)
}
```

库不管从哪里取图，用什么加载都行，把进度告诉 `state` 就好。

`PictureViewer` 里要把给的修饰符挂到图上，双指和双击才能放大。点一下关闭，给 `onSave` 和 `saveIcon` 会多一颗保存。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | `Loading`、`Ready`、`Failed` | 必填 |
| `corner` | 圆角 | `Corners.Menu` |
| `onRetry` | 失败后重试 | `null` |
| `picture` | 图 | 必填 |
