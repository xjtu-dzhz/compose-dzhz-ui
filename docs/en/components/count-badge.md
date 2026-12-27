---
title: Count badge
group: controls
order: 15
---

# CountBadge

A small badge on the corner of an icon that shows a count. Anything above 99 is shown as `99+`.

<Demo id="count-badge" :height="220" />

## Usage

Place it over the top right corner of an icon with a `Box`:

```kotlin
Box(Modifier.size(48.dp), Alignment.Center) {
    Icon(SoftIcons.Mail.outline, contentDescription = "Mail")
    if (count > 0) CountBadge(count, Modifier.align(Alignment.TopEnd))
}
```

A count of 0 is drawn as `0`. Check for it yourself if you want to hide the badge.

## Color and material

It uses the accent color unless you pass another `accent`, such as `Accents.Rose.color`.

In a glass top bar or bottom bar, the badge is also translucent. Elsewhere it has a solid background of the same color.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `count` | The number | required |
| `modifier` | Set the position here | `Modifier` |
| `accent` | The color | accent color of the theme |
