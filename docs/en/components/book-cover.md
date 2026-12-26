---
title: Book cover
group: media
order: 13
---

# BookCover

Shows the cover when there is one, and otherwise a colour chosen from the title with the title on it.

<Demo id="book-cover" :height="340" />

## Usage

```kotlin
BookCover(book.title, Modifier.size(56.dp, 78.dp), state) { Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | Title | required |
| `state` | Loading state; see [picture box](/en/components/picture-box) | `Failed` |
| `corner` | Corner radius | `10.dp` |
| `picture` | The cover | `null` |
