---
title: Text field
group: fields
order: 2
---

# TextField

A field with a floating label. The label sits in the middle while the field is empty and moves above the text once there is some.

<Demo id="text-field" :height="380" />

## Usage

```kotlin
import io.github.dzhz.ui.fields.TextField

TextField(place, { place = it }, Modifier.fillMaxWidth(), label = "Destination", singleLine = true)
```

A long label, or a large system font, wraps onto more lines instead of covering the text.

## Icons

Icons bring their own padding. The field adds none on a side that has an icon.

```kotlin
TextField(
    place, { place = it }, label = "Destination",
    leadingIcon = { Icon(SoftIcons.Pin.outline, null, Modifier.padding(horizontal = 14.dp)) },
)
```

## Cursor and selection

To control the cursor or the selection, pass a `TextFieldValue` as `value`. Everything else stays the same.

## Errors, counter and passwords

When `error` is set, the field shakes and shows the reason below. `maxCount` above 0 limits the length and shows the count. Text still being composed by an input method may run past the limit and is cut once committed; `onValueChange` never receives more than the limit. `password = true` hides the text and adds an eye button.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `value` / `onValueChange` | The text and its callback, as `String` or `TextFieldValue` | required |
| `label` | The label | `""` |
| `useLabelAsPlaceholder` | Hide the label once there is text | `false` |
| `leadingIcon` / `trailingIcon` | Content on either side | `null` |
| `enabled` / `readOnly` | Whether it accepts input / is read-only | `true` / `false` |
| `singleLine` | Keep to one line | `false` |
| `minLines` / `maxLines` | Fewest and most lines | `1` / no limit |
| `visualTransformation` | How the text is displayed, for example masked | `None` |
| `insideMargin` / `cornerRadius` / `colors` | Padding, corners and colors | `TextFieldDefaults` |
