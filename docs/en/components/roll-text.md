---
title: Rolling text
group: motion
order: 4
---

# RollText

A line of text that compares itself with its last value. When a number in the sentence changes, only the digits that differ roll and everything else stays still. If the wording changes, the whole line swaps with a soft blur. Use it for months, item counts and likes.

<Demo id="roll-text" :height="380" />

## Usage

```kotlin
RollText("$left left")
```

Pass the whole new sentence. There is no need to split numbers from words. Digits roll up when the number grows and down when it shrinks, based on the first number that differs from the left. If a digit is added, the text after it makes room.

Screen readers get the full sentence.

## Numbers that never stop

For values that change many times a second, such as download progress or a countdown, set `rollLast` to `false`. The last digit then switches at once, and only the higher ones roll.

```kotlin
RollText("$percent%", rollLast = false)
```

## Counting up to a value

To show a balance or a score climbing to its new value, use `RollingNumberText`. It displays the values in between, formatted by `format`:

```kotlin
RollingNumberText(balance, format = { formatMoney(it) })
```

The first time it appears, it counts up from 0.

## Parameters

`RollText`

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The whole sentence | required |
| `color` / `fontSize` / `fontWeight` | Override the same fields in `style` | from `style` |
| `style` | Text style | `DzhzTheme.type.body` |
| `rollLast` | Roll the last digit too | `true` |

`RollingNumberText`

| Parameter | Description | Default |
| --- | --- | --- |
| `value` | Target value | required |
| `format` | Turns the current value into text | required |
| `durationMillis` | How long it takes | `500` |
