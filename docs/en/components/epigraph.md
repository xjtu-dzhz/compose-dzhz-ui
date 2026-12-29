---
title: Epigraph
group: media
order: 18
---

# Epigraph

Open an article or a photo album with a short quote in centered serif type. An optional credit appears below it.

<Demo id="epigraph" :height="280" />

## Usage

```kotlin
Epigraph(
    quote = "The rain stopped.\nStars returned to the lake.",
    caption = "Lakeside journal",
)
```

## Line breaks and credits

Explicit line breaks are preserved. Two short phrases separated by a full-width comma (`，`) or semicolon (`；`) may split after the punctuation. Longer lines wrap to the available width.

A blank or `null` quote leaves just the credit. If both are empty, the component takes up no space.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `quote` | Quote text, accepts `null` | required |
| `caption` | Credit or source | `""` |
| `modifier` | Outer container | `Modifier` |
