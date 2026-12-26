---
title: Week grid
group: lists
order: 19
---

# WeekGrid

A week of time slots. Each column is a day and every item sits at its real time.

<Demo id="week-grid" :height="640" finger />

## Usage

```kotlin
WeekGrid(
    days = days, rows = slots,
    items = listOf(WeekItem("paint", 0, from = 8 * 60, to = 9 * 60 + 50, "水彩", Brights.Rose, "东楼 201")),
    onClick = { open(it) }, today = 2, now = 15 * 60 + 20,
)
```

A long gap between slots stays folded until something falls into it. Items that clash share one cell and can be swiped. For the long-press content see [week preview](/en/components/week-preview).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `days` / `rows` / `items` | Days, slots and items | required |
| `onClick` | Tap on a cell | required |
| `today` | Column of today, -1 for none | `-1` |
| `now` | Current time in minutes from midnight | `-1` |
| `spans` | All-day items | empty |
| `menu` | What a long press shows | none |
| `topPadding` / `bottomPadding` | Space at the top and bottom, scrolls with the content | `0.dp` |
