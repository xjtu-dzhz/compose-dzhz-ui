---
title: 书封面
group: media
order: 13
---

# 书封面 BookCover

有图就铺满；没有图时，按书名定一片颜色，写上书名。

<Demo id="book-cover" :height="340" />

## 用法

```kotlin
BookCover(book.title, Modifier.size(56.dp, 78.dp), state) { Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 书名 | 必填 |
| `state` | 图片到哪一步，见[图片框](/components/picture-box) | `Failed` |
| `corner` | 圆角 | `10.dp` |
| `picture` | 封面图 | `null` |
