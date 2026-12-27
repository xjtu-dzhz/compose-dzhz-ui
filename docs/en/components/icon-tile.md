---
title: Icon tile
group: controls
order: 17
---

# IconTile

The tinted icon at the start of a row or a card.

<Demo id="icon-tile" :height="360" />

## Usage

```kotlin
IconTile(Icons.Default.Map, Accents.Teal.color)
IconTile(Accents.Violet.color, size = 56.dp) { Text("7") }
```

Only the size is yours to set; the corners and the icon scale with it, so tiles match across the app. Use the overload with `content` for a letter, an emoji or a small picture.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `icon` | The icon | required |
| `color` | Icon colour; the fill is a light version | required |
| `size` | Side length | `40.dp` |
