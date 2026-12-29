---
title: Route map
group: media
order: 17
---

# RouteMap

Show stops on a map and connect them in travel order. Use it for a walking route or a tour.

<Demo id="route-map" :height="350" />

## Usage

```kotlin
RouteMap(
    marks = listOf(
        RouteMark(0.15f, 0.8f, "South gate", order = 1),
        RouteMark(0.75f, 0.3f, "Gallery", order = 2),
    ),
)
```

## Stops and lines

In `RouteMark(x, y, label, order)`, both coordinates range from 0 to 1. The origin is the top-left corner. The x coordinate increases to the right and y increases downward. Pins near the edges shift inward to keep their numbers visible.

The optional `order` sets the number on a pin. Lines always follow the order of the list. Pass `route = false` to show just the pins and labels.
Labels avoid pins and existing labels. When no side has enough space, the label is hidden. Screen readers still announce all stops.

## Background

The map defaults to a height of 220 dp and a plain card background. If you supply a map in `background`, fill the container and convert geographic coordinates to fractions of the visible area.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `marks` | Stops in travel order | required |
| `modifier` | Map bounds | `Modifier` |
| `route` | Connect adjacent stops | `true` |
| `attribution` | Right-aligned credit below the map | `""` |
| `background` | Slot for the map beneath the pins | `{}` |
