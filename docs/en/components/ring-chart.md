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
    listOf(RingPart(1380f, teal, "Food"), RingPart(720f, amber, "Transport")),
    description = "2,100 spent, mostly on food",
    title = "Total", format = { "¥${it.toInt()}" },
    picked = at, onPick = { at = it },
)

RingChart(listOf(RingPart(72f, primary)), "已完成 72%", total = 100f, size = 72.dp) { Text("72%") }
```

Without `total` the parts fill the ring; with it, the rest shows as an empty track. With `format` the middle shows the sum of the parts, or the value and name of the chosen part. `total` only sets the size of a full ring and is never written out. With `onPick` the ring can be tapped and the chosen part thickens. Share one `picked` value with a [legend](/en/components/legend) to link them.

`description` is read aloud as a whole, so state the conclusion.

Very small parts are still drawn wide enough to see. The extra angle is taken from the larger parts in proportion, so parts never overlap.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `parts` | The parts | required |
| `description` | Sentence for screen readers | required |
| `total` | What a full ring stands for | `null` |
| `title` | Text under the number when nothing is picked | empty |
| `format` | How to write the number; without it the middle shows `center` | `null` |
| `size / stroke` | Diameter and thickness | `200.dp`, a tenth of the diameter |
| `picked` | Index of the picked part | `-1` |
| `onPick` | Called with the index, or -1 | `null` |
| `onLook` | Called with the part under the finger, or -1 when it leaves | `null` |
| `center` | What goes in the middle when `format` is not given | empty |
