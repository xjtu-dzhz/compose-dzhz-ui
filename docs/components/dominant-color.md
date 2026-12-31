---
title: 从图片取色
group: media
order: 20
---

# 从图片取色 dominantColor

取出图里最显眼的颜色，常用来让主题色跟着壁纸走。

<Demo id="dominant-color" :height="400" />

## 用法

```kotlin
val seed = withContext(Dispatchers.Default) {
    val size = decodeImageSize(bytes) ?: return@withContext null
    decodeImage(bytes, size, maxDim = 96)?.dominantColor()
}

DzhzTheme(wallpaperSeed = seed) { App() }
```

要读整张图的像素，放在后台线程里，图先解成小的。

## 怎么选

相近的颜色归成一组，越鲜艳分量越重，所以大片灰底上的一小块亮色也能选中。透明的地方不算；整张都透明时返回 `null`。

得到的是图上原有的颜色，可能很浅或很深。当主题色用时，交给[主题](/guide/theme)的 `wallpaperSeed`。
