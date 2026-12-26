---
title: Corner mark
group: controls
order: 24
---

# CornerMark, CornerClose

Attach a status to the corner of an icon or picture, or a small cross that removes it.

<Demo id="corner-mark" :height="300" />

## Usage

```kotlin
CornerMark(verified, mark = { Icon(Glyphs.Check, null) }) { Avatar("林舟", size = 56.dp) }

Box {
    Photo(photo)
    CornerClose({ photos -= photo }, "移除图片")
}
```

The mark cuts a ring out of the content below, so it reads on any background. For unread counts use a [count badge](/en/components/count-badge).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `shown` | Whether the mark is shown | required |
| `mark` | Content of the mark | required |
| `content` | What it is attached to | required |
| `color` / `size` | Colour and size | accent, 18.dp |
| `bottom` | At the bottom right | `false` |
