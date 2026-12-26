---
title: Cover card
group: lists
order: 18
---

# CoverCard

A coloured card with a title and note on the left and a large figure on the right. Suits a few important entries such as a yearly summary.

<Demo id="cover-card" :height="420" />

## Usage

```kotlin
CoverCard("六月小结", { open() }, note = "一共走了 12 天", figure = "86")
```

The background is two soft lights that move away from the finger. You can draw your own instead. Keep them few on a page, and use a [list row](/en/components/list-row) in lists.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` / `onClick` | Title and tap | required |
| `note` | Note | `""` |
| `figure` | Large figure on the right; it rolls | `""` |
| `background` | What to draw behind | two lights |
