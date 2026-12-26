---
title: Closable chip
group: controls
order: 22
---

# ClosableChip

An attachment or an active filter. The cross removes it; tapping the text can do something else.

<Demo id="closable-chip" :height="240" />

## Usage

```kotlin
ClosableChip("只看周末", { weekendOnly = false })
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Text | required |
| `onClose` | Remove it | required |
| `icon` | Icon in front | `null` |
| `floating` | Floats above content with a shadow | `false` |
| `closeLabel` | What the screen reader says for the cross | Close |
| `onClick` | Tap on the text | `null` |
