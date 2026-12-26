---
title: Like button
group: controls
order: 25
---

# LikeButton

Fills with colour and gives a small bounce when turned on; the count rolls.

<Demo id="like-button" :height="300" />

## Usage

```kotlin
LikeButton(liked, count, { toggleLike() })
```

An item that is already liked when it appears does not bounce. `vertical` stacks the icon and count with no fill, for the side of a comment.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `liked` / `count` | State and count | required |
| `onToggle` | Called on tap | required |
| `vertical` | Stacked layout | `false` |
| `enabled` | Pass `false` to block new likes; an existing one can still be removed | `true` |
| `onLongClick` | Long press, for example to show reactions | `null` |
