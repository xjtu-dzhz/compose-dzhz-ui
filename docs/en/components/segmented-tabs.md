---
title: Segmented tabs
group: controls
order: 6
---

# AppSegmentedTabs

Segments side by side in a rounded track, with a thumb resting on the selected one. Use it to switch between views of the same page. Two to five segments work best.

<Demo id="segmented-tabs" :height="400" />

## Usage

```kotlin
var span by remember { mutableIntStateOf(0) }

AppSegmentedTabs(listOf("Day", "Week", "Month"), span, onTabSelected = { span = it })
```

Tap a segment, or hold the thumb and drag. Each segment is selected as the thumb passes over it, before the finger lifts. Because `onTabSelected` runs during the drag, keep it light.

## Three placements

- Directly on a page: 16dp of margin on each side, lining up with cards.
- Inside a card: `embedded = true` gives 12dp on each side and 10dp above and below.
- Inside a form or toolbar: `compact = true` is 32dp high with no margin of its own.

If there are too many options for one line, use [chips](/en/components/chip), which can scroll.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `tabs` | Text of each segment; nothing is drawn for an empty list | required |
| `selectedTabIndex` | The selected segment | required |
| `onTabSelected` | Receives the new index | required |
| `embedded` | Placed inside a card | `false` |
| `compact` | Shorter, without margins | `false` |
| `reselectable` | Also call back when the selected segment is tapped again | `false` |
