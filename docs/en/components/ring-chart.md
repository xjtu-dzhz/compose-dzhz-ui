---
title: Ring chart
group: media
order: 5
---

# RingChart

A ring chart that doubles as a progress ring.

<Demo id="ring-chart" :height="520" />

## Usage

```kotlin
RingChart(
    listOf(RingPart(46f, teal, "吃饭", "¥1,380"), RingPart(24f, amber, "交通", "¥720")),
    description = "这趟花了 3000 元，吃饭最多",
    picked = at, onPick = { at = it },
) { Text(if (at < 0) "¥3,000" else parts[at].text) }

RingChart(listOf(RingPart(72f, primary)), "已完成 72%", total = 100f, size = 72.dp) { Text("72%") }
```

Without `total` the parts fill the ring; with it, the rest shows as an empty track. With `onPick` the ring can be tapped and the chosen part thickens. Share one `picked` value with a [legend](/en/components/legend) to link them.

`description` is read aloud as a whole, so state the conclusion.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `parts` | The parts | required |
| `description` | Sentence for screen readers | required |
| `total` | What a full ring stands for | `null` |
| `size / stroke` | Diameter and thickness | `120.dp` |
| `picked` | Index of the picked part | `-1` |
| `onPick` | Called with the index, or -1 | `null` |
| `center` | What goes in the middle | empty |
