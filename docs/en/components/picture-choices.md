---
title: Picture choices
group: controls
order: 21
---

# PictureChoices

A single choice with a picture above each name. Suits themes and avatars.

<Demo id="picture-choices" :height="340" />

## Usage

```kotlin
PictureChoices(looks.map { it.name }, selected, { selected = it }) { i ->
    Image(looks[i].picture, null, Modifier.size(56.dp).clip(ContinuousRoundedShape(Corners.Block)))
}
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `labels` | Name of each cell | required |
| `selected` / `onSelect` | Selected index | required |
| `columns` | Cells per row | `4` |
| `enabled` | Which cells can be chosen | all |
| `picture` | Picture of each cell | required |
