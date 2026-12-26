---
title: Dot and legend
group: lists
order: 13
---

# Dot, Legend

Dots mark categories and states. A legend explains the colours.

<Demo id="legend" :height="400" />

## Usage

```kotlin
Dot(Accents.Teal.color)
Legend(
    listOf(LegendItem("步行", teal), LegendItem("骑行", amber)),
    picked = kind, onPick = { kind = it },
)
```

With `onPick` the legend can be tapped; how the chart responds is up to you. If the chart draws something other than dots, pass the same drawing as `mark` so the legend matches.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `items` | Name and colour of each entry | required |
| `picked` | Index of the picked entry | `-1` |
| `onPick` | Called with the index, or -1 | `null` |
