---
title: 屏幕预览
group: media
order: 14
---

# 屏幕预览 ScreenPreview

一块按比例缩小的屏幕，挑壁纸、换主题时照真实界面画给人看。

<Demo id="screen-preview" :height="440" />

## 用法

```kotlin
ScreenPreview(Modifier.height(320.dp), description = "壁纸预览") {
    HomePage(wallpaper)
}
```

里面按真实屏幕的尺寸排版，同一份界面代码可以直接放进来。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `screen` | 真实屏幕多大 | 当前窗口 |
| `shrink` | 里面跟着缩小 | `true` |
| `color` | 屏幕的底色 | 页面底色 |
| `description` | 读屏念的一句话 | `null` |
