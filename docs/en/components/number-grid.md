---
title: Number grid
group: controls
order: 12
---

# NumberGrid

A grid of small cells for short, numerous choices such as weekdays or weeks.

<Demo id="number-grid" :height="420" />

## Usage

```kotlin
NumberGrid(
    labels = List(18) { "${it + 1}" },
    isSelected = { it in weeks },
    onClick = { weeks = if (it in weeks) weeks - it else weeks + it },
    columns = 6, marked = thisWeek, faded = { it !in busyWeeks },
)
```

Pass `single = true` when only one cell can be chosen so screen readers announce radio buttons; otherwise they announce checkboxes. `marked` points out the current cell. `faded` cells are dimmed but still work.

For labels of different lengths use the [slot picker](/en/components/slot-picker).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `labels` | Text of each cell | required |
| `isSelected` | Whether a cell is selected | required |
| `onClick` | Called with the cell index | required |
| `columns` | Cells per row | `7` |
| `single` | Only one can be chosen | `false` |
| `marked` | Index of the marked cell | `-1` |
| `faded` | Which cells are dimmed | `{ false }` |
| `cellHeight` | Cell height | `40.dp` |
