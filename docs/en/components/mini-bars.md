---
title: Mini bars
group: media
order: 9
---

# MiniBars

A row of small bars without axes; each can have several colours. For trends with readings use the [touch chart](/en/components/touch-chart).

<Demo id="mini-bars" :height="320" finger />

## Usage

```kotlin
MiniBars(weeks.map { MiniBar(listOf(it.runs.toFloat() to DzhzTheme.colors.accent), it.name) }, max = 7f, isPicked = { it == picked }, onPick = { picked = it })
```

With `onPick`, bars can be tapped or swept with a held finger.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `bars` | Parts and label of each bar | required |
| `max` | Value at full height | required |
| `columns` | Bars per row before wrapping | all |
| `isPicked` / `onPick` | Highlighted bars and the one picked | none |
| `height` | Height | `64.dp` |
