---
title: Heat grid
group: media
order: 10
---

# HeatGrid

One name per row; the darker the cell, the larger the value.

<Demo id="heat-grid" :height="360" finger />

## Usage

```kotlin
HeatGrid(rooms, hours, value = { r, c -> use[r][c] }, picked = hour..hour, onPick = { hour = it })
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `rows` / `columns` | Row and column names | required |
| `value` | From 0 to 1 | required |
| `text` | Text in the cell | empty |
| `picked` | Highlighted columns | all |
| `marked` | Column with a small dot | `-1` |
| `onPick` | Column tapped or swept | `null` |
