---
title: Bubble
group: feedback
order: 12
---

# Bubble

A speech bubble. The corner facing the speaker is smaller.

<Demo id="bubble" :height="340" />

## Usage

```kotlin
Bubble(tail = BubbleTail.BottomStart) { Text("周末去河边吗？") }
Bubble(tail = BubbleTail.BottomEnd, color = DzhzTheme.colors.accent) { Text("好，几点？") }
```

The text colour is chosen to suit the fill. Set `floating` when it sits above other content.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `tail` | Which corner faces the speaker | `None` |
| `color` | Fill | card |
| `floating` | Adds a light shadow | `false` |
| `onClick` / `onLongClick` | Tap and long press | `null` |
