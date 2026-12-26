---
title: 透壁纸的横条
group: glass
order: 8
---

# 透壁纸的横条 WallpaperPanel

页面顶上的横条。页面垫着壁纸时透出壁纸，平时是一块淡色。

<Demo id="wallpaper-panel" :height="360" />

## 用法

```kotlin
WallpaperPanel(color = DzhzTheme.colors.accent.copy(alpha = 0.14f)) {
    Text("明天 9:00 出发", Modifier.padding(14.dp))
}
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `color` | 压在上面的淡色 | 透明 |
| `corner` | 圆角 | `Corners.Menu` |
