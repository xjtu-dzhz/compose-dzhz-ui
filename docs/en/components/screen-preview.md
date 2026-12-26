---
title: Screen preview
group: media
order: 14
---

# ScreenPreview

A scaled-down screen for previewing wallpapers and themes with the real interface.

<Demo id="screen-preview" :height="440" />

## Usage

```kotlin
ScreenPreview(Modifier.height(320.dp), description = "壁纸预览") {
    HomePage(wallpaper)
}
```

Content is laid out at full screen size, so the same interface code can be used as is.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `screen` | Size of the real screen | this window |
| `shrink` | Scales the content | `true` |
| `color` | Screen background | page |
| `description` | Spoken description | `null` |
