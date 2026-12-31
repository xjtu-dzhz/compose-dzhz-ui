---
title: Stat tiles
group: lists
order: 12
---

# StatTiles

A row of figures. When tappable, the chosen tile widens and its colour spreads from your finger.

<Demo id="stat-tiles" :height="420" />

## Usage

```kotlin
StatTiles(
    listOf(
        StatItem("想法", "12", Accents.Amber.color),
        StatItem("问题", "5", Accents.Rose.color),
    ),
    selected = filter, onSelect = { filter = it },
)
```

Tapping again clears the choice and `onSelect` receives -1. Without `onSelect` the tiles are read-only. Changed figures roll, and a tile showing 0 is dimmed but still works.

Figures use the body text colour until chosen. Set `emphasized` on the one or two that matter most to keep them in the accent colour:

```kotlin
StatTiles(listOf(StatItem("张数", "3"), StatItem("剩余面额", "¥45.00", emphasized = true)))
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `items` | Label, value and colour of each tile, and whether to emphasise it | required |
| `selected` | Index of the chosen tile | `-1` |
| `onSelect` | Called with the index | `null` |
