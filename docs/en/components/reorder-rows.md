---
title: Reorder rows
group: lists
order: 12
---

# ReorderRows

A few rows that can be reordered. Drag the handle on the right, or long press the row to lift it.

<Demo id="reorder-rows" :height="360" finger />

## Usage

```kotlin
val order = remember { mutableStateListOf(*names) }

ReorderRows(order, key = { it }, onMove = { from, to -> order.add(to, order.removeAt(from)) }) { name ->
    Text(name, Modifier.weight(1f))
}
```

`onMove` must change the order at once. Rows where `canMove` returns `false` cannot be dragged and are not pushed aside. It is not meant for long scrolling lists.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `items` / `key` | Items and their keys | required |
| `onMove` | Moves an item from one index to another | required |
| `rowHeight` | Row height | `56.dp` |
| `canMove` | Which rows can move | all |
| `row` | Content of a row | required |
