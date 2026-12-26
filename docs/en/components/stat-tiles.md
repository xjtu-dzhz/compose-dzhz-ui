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
        StatItem("想法", "12", Icons.Default.Lightbulb, Accents.Amber.color),
        StatItem("问题", "5", Icons.Default.BugReport, Accents.Rose.color),
    ),
    selected = filter, onSelect = { filter = it },
)
```

Tapping again clears the choice and `onSelect` receives -1. Without `onSelect` the tiles are read-only. Changed figures roll, and a tile showing 0 is dimmed but still works.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `items` | Label, value, icon and colour of each tile | required |
| `selected` | Index of the chosen tile | `-1` |
| `onSelect` | Called with the index | `null` |
