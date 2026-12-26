---
title: Seat cell
group: controls
order: 27
---

# SeatCell

One seat in a list. Free, taken, own and favourite seats are easy to tell apart.

<Demo id="seat-cell" :height="360" />

## Usage

```kotlin
LazyVerticalGrid(GridCells.Adaptive(72.dp)) {
    items(seats) { SeatCell(it.name, it.state, { pick(it) }, selected = it.name == picked, favorite = it.name in favorites) }
}
```

A taken seat cannot be tapped but can still be long pressed. When only free and full matter, use the [slot picker](/en/components/slot-picker).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `label` | Seat number | required |
| `state` | Current state | required |
| `onClick` | Choose it | required |
| `selected` | Selected | `false` |
| `favorite` | Favourite | `false` |
| `onLongClick` | Long press | `null` |
