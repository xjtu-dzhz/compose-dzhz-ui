---
title: Expand row
group: lists
order: 11
---

# ExpandRow

A row that opens to show more below it.

<Demo id="expand-row" :height="440" />

## Usage

```kotlin
SolidCard {
    ExpandRow("第一天", expanded, { expanded = !expanded }, summary = "海边日落") {
        Photos()
    }
}
```

The arrow turns half a circle and screen readers announce the state. To lay out your own header, use `ExpandArrow` for the arrow and `ExpandBody` around the content; the motion is the same.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | Title | required |
| `expanded` | Whether it is open | required |
| `onToggle` | Called when the row is tapped | required |
| `summary` | Text under the title | `null` |
| `leading` | Before the title | `null` |
| `trailing` | Before the arrow | `null` |
| `content` | What opens | required |
