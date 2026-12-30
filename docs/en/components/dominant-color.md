---
title: Color from a picture
group: media
order: 20
---

# dominantColor

Returns the most striking color of a picture. A common use is an accent color that follows the wallpaper.

<Demo id="dominant-color" :height="400" />

## Usage

```kotlin
val seed = withContext(Dispatchers.Default) {
    val size = decodeImageSize(bytes) ?: return@withContext null
    decodeImage(bytes, size, maxDim = 96)?.dominantColor()
}

DzhzTheme(wallpaperSeed = seed) { App() }
```

It reads every pixel, so call it on a background thread and decode the picture small.

## How it chooses

Similar colors are grouped, and vivid ones count for more, so a small bright area can win over a large gray one. Transparent parts are ignored, and a fully transparent picture gives `null`.

The result is a color from the picture itself and may be very light or very dark. For an accent color, pass it to `wallpaperSeed` of the [theme](/en/guide/theme).
