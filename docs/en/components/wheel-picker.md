---
title: Wheel picker
group: controls
order: 9
---

# AppWheelPicker

Scroll up or down to pick a whole number, such as hours or minutes. It can be flung and always comes to rest on a value.

<Demo id="wheel-picker" :height="300" />

## Usage

Place several wheels in a row and split the width with `weight`:

```kotlin
Row {
    AppWheelPicker(hour, { hour = it }, 0..23, label = "Hour", Modifier.weight(1f))
    AppWheelPicker(minute, { minute = it }, 0..59, label = "Minute", Modifier.weight(1f))
}
```

The wheel wraps around, except when there are three values or fewer. Tap the value above or below to move one step, or hold to keep moving. The up and down keys and the mouse wheel also work. `onValueChange` runs for every value passed.

## Custom text

`formatter` decides how each number is written. The default pads it to two digits. To pick something other than a number, use the indices of a list as the `range`:

```kotlin
AppWheelPicker(day, { day = it }, days.indices, label = "Day", formatter = { days[it] })
```

To pick a full date, use the [date picker](/en/components/date-picker).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `value` | The current number, clamped to `range` | required |
| `onValueChange` | Receives the new number | required |
| `range` | Allowed values | required |
| `label` | Name read by screen readers | required |
| `enabled` | Whether it responds | `true` |
| `formatter` | Text for each number | two digits |
