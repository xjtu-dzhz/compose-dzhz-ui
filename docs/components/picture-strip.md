---
title: 配图条
group: media
order: 12
---

# 配图条 PictureStrip

一条内容里的配图：一张铺满，两张、三张并排，放不下的写「+4」。

<Demo id="picture-strip" :height="360" />

## 用法

```kotlin
PictureStrip(photos.size) { i, modifier -> Photo(photos[i], modifier) }
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `count` | 一共几张 | 必填 |
| `max` | 最多摆几张 | `3` |
| `picture` | 第几格画什么，修饰符要挂上 | 必填 |
