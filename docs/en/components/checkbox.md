---
title: Checkbox
group: controls
order: 2
---

# AppCheckbox

A round checkbox for lists where several items can be selected, such as to-dos. When checked, the color grows from the center and a tick is drawn on top.

<Demo id="checkbox" :height="300" />

## Usage

```kotlin
var done by remember { mutableStateOf(false) }

AppCheckbox(done, onCheckedChange = { done = it })
```

## With a label

For a statement such as "Also delete cached data" before deleting, or "I have checked this" before submitting, pass `label`. Tapping the text works too, and screen readers announce one item.

```kotlin
AppCheckbox(wipe, onCheckedChange = { wipe = it }, label = "Also delete cached data")
```

## Making the whole row tappable

In a list, a tap anywhere on the row usually counts. Put the click handling on the row and pass `null` as `onCheckedChange`. The checkbox then only shows the state, and screen readers announce the row once.

```kotlin
Row(Modifier.toggleable(done, role = Role.Checkbox) { done = it }) {
    Text("Buy milk", Modifier.weight(1f))
    AppCheckbox(done, onCheckedChange = null)
}
```

Haptics are then up to the row as well. The checkbox vibrates only when it handles the tap itself.

If only one item can be selected, use a [radio](/en/components/radio). For a setting that takes effect at once, use a [switch](/en/components/switch). If you do not want to lay out rows yourself, use `AppCheckRow` from the [option group](/en/components/option-group).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `checked` | Whether it is checked | required |
| `onCheckedChange` | Receives the new value; display only when `null` | required |
| `modifier` | The mark is always 24dp. Padding added here enlarges the touch area | `Modifier` |
| `label` | The statement after the checkbox; leave it out for the checkbox alone. With a label, `onCheckedChange` cannot be `null` | none |
| `enabled` | Whether it responds; faded when it does not | `true` |
