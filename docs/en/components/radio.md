---
title: Radio
group: controls
order: 3
---

# AppRadio

Selects one item out of several. The selected one becomes a solid circle with a white dot.

<Demo id="radio" :height="280" />

## Usage

You keep track of which item is selected. Each `AppRadio` only knows whether it is the one.

```kotlin
var way by remember { mutableIntStateOf(0) }

ways.forEachIndexed { i, name ->
    Row(Modifier.selectable(way == i, role = Role.RadioButton) { way = i }) {
        Text(name, Modifier.weight(1f))
        AppRadio(selected = way == i, onClick = null)
    }
}
```

With `onClick = null` it only shows the state and the row handles the tap. For a radio on its own, pass `onClick` directly.

For two to four short options, consider [segmented tabs](/en/components/segmented-tabs). For options that are full sentences, use a [choice list](/en/components/choice-list).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `selected` | Whether this is the selected item | required |
| `onClick` | Runs on tap; display only when `null` | required |
| `modifier` | The mark is always 24dp | `Modifier` |
| `enabled` | Whether it responds; faded when it does not | `true` |
