---
title: Day strip
group: controls
order: 20
---

# DayStrip

A row of dates for picking one of the next few days. For a whole month use the [date picker](/en/components/date-picker).

<Demo id="day-strip" :height="260" finger />

## Usage

```kotlin
DayStrip(
    dates.map { StripDay(weekday(it), "${it.day}", if (it.day == 1) "${it.month} 月" else "") },
    selected = index, onSelect = { index = it }, today = 0,
)
```

A selected day outside the view scrolls in by itself. Usually only the first of a month needs `bottom`.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `days` | Weekday, date and month of each day | required |
| `selected` / `onSelect` | The selected day | required |
| `today` | Index of today, marked with a dot | `-1` |
