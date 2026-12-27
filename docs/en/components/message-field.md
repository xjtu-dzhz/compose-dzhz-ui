---
title: Message field
group: fields
order: 7
---

# MessageField

A message box that grows as the text gets longer.

<Demo id="message-field" :height="300" />

## Usage

```kotlin
MessageField(
    text, { text = it }, "写点什么",
    above = if (file != null) ({ FileChip(file) }) else null,
    leading = { AppIconButton(::pickFile) { Icon(SoftIcons.Add.outline, "附件") } },
    trailing = { SendKey(SoftIcons.ArrowUp.outline, "发送", ::send, enabled = text.isNotBlank()) },
)
```

It scrolls inside after `maxLines`. `above` holds an attachment or a quoted line, and the box resizes as it comes and goes.

`SendKey` is the solid round button that lights up when there is something to send. While sending, pass `busy = true` and a `busyIcon` to turn it into a stop button.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `value` | Text | required |
| `onValueChange` | Called when the text changes | required |
| `placeholder` | Hint when empty | required |
| `maxLines` | Most lines before it scrolls | `6` |
| `enabled` | Whether it can be edited | `true` |
| `above` | Content above the text | `null` |
| `leading` | Bottom left | `null` |
| `trailing` | Bottom right | `null` |
