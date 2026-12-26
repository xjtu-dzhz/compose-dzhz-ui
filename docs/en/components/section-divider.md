---
title: Section divider
group: lists
order: 3
---

# SectionDivider

A line one physical pixel thick between two rows. It starts where the text starts and does not run under leading icons. `VerticalSectionDivider` separates two blocks side by side.

<Demo id="section-divider" :height="480" />

## Usage

```kotlin
items.forEachIndexed { i, item ->
    if (i > 0) SectionDivider()
    ItemRow(item)
}
```

The default start fits a 16dp margin, a 24dp icon and a 16dp gap. For rows without an icon, give both sides the same inset:

```kotlin
SectionDivider(startInset = 20.dp, endInset = 20.dp)
```

The vertical one fills the height of its row, so the `Row` needs a definite height:

```kotlin
Row(Modifier.height(IntrinsicSize.Min)) {
    Figure("Entries", Modifier.weight(1f))
    VerticalSectionDivider(Modifier.padding(vertical = 16.dp))
    Figure("Total", Modifier.weight(1f))
}
```

## When not to draw a line

- Below a title, above the first row or below the last one.
- In lists where each entry takes two or three lines. Space is enough; see [Grouped list](/en/components/grouped-list).
- Between cards.
- Inside a [SettingsCard](/en/components/settings), which draws its own.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `startInset` | Space at the start | `56.dp` |
| `endInset` | Space at the end | `16.dp` |
| `modifier` | Applied to the outside | `Modifier` |

`VerticalSectionDivider` only takes `modifier`.
