---
title: Week preview
group: lists
order: 20
---

# WeekPreview

The card that lifts from a week cell on long press, showing what the cell had no room for.

<Demo id="week-preview" :height="640" finger />

## Usage

```kotlin
WeekGrid(…, menu = { item ->
    WeekItemMenu({ WeekPreview(item, listOf("周二 8:00–9:50", "东楼 201")) }) { open ->
        option("查看", onClick = open)
    }
})
```

Put the most important line first: when, where and with whom. Empty lines take no space.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `item` | The item from the grid | required |
| `lines` | Lines of detail | required |
| `tag` | Small tag, when passing a title and colour directly | `""` |
