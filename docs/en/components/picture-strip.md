---
title: Picture strip
group: media
order: 12
---

# PictureStrip

Pictures in a post: one fills the width, two or three share it, and the rest are counted as "+4".

<Demo id="picture-strip" :height="360" />

## Usage

```kotlin
PictureStrip(photos.size) { i, modifier -> Photo(photos[i], modifier) }
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `count` | Number of pictures | required |
| `max` | Most to show | `3` |
| `picture` | Draws a picture; apply the given modifier | required |
