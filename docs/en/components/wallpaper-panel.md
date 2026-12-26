---
title: Wallpaper panel
group: glass
order: 8
---

# WallpaperPanel

A strip at the top of a page. It lets the wallpaper through when there is one and is a light fill otherwise.

<Demo id="wallpaper-panel" :height="360" />

## Usage

```kotlin
WallpaperPanel(color = DzhzTheme.colors.accent.copy(alpha = 0.14f)) {
    Text("明天 9:00 出发", Modifier.padding(14.dp))
}
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `color` | Light tint on top | transparent |
| `corner` | Corner radius | `Corners.Menu` |
