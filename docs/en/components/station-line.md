---
title: Station line
group: lists
order: 14
---

# StationLine

A vertical line of stops with the travelled part filled in. Suits trips and step-by-step progress.

<Demo id="station-line" :height="460" />

## Usage

```kotlin
StationLine(
    listOf(Station("东门", "8:00"), Station("湖边", "8:20", "停 5 分钟"), Station("山脚", "8:45")),
    at = 1.4f,
)
```

`at` is the current position: 1.4 means past the second stop and 40% of the way to the third. A negative value means not started.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `stations` | Stops, each with a name, time and note | required |
| `at` | Current position | `-1f` |
| `color` | Colour of the travelled part | accent |
