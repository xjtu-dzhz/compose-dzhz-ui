---
title: Station line
group: lists
order: 14
---

# StationLine

A vertical line of stops. When the position is known, the travelled part is filled in; a plain list of stops is drawn as dots on a thin line.

<Demo id="station-line" :height="640" />

## Usage

```kotlin
StationLine(
    listOf(Station("东门", "8:00"), Station("湖边", "8:20", "停 5 分钟"), Station("山脚", "8:45")),
    at = 1.4f,
)
```

`at` is the current position: 1.4 means past the second stop and 40% of the way to the third. A negative value means not started, and the whole track stays pale.

Leave `at` out for timetables and step lists, which have no current position. Otherwise they look like progress that never moves.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `stations` | Stops, each with a name, time and note | required |
| `at` | Current position; omit it to draw no progress | `null` |
| `color` | Colour of the travelled part, or of the line and dots when there is no progress | accent |
