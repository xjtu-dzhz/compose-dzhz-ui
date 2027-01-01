---
title: 输入框
group: fields
order: 2
---

# 输入框 TextField

带浮动标签的输入框。没有内容时标签在正中，输入后缩小移到上方。

<Demo id="text-field" :height="380" />

## 用法

```kotlin
import io.github.dzhz.ui.fields.TextField

TextField(place, { place = it }, Modifier.fillMaxWidth(), label = "目的地", singleLine = true)
```

标签很长或系统字号放大时，标签会换行，不会压住正文。

## 图标

图标自己带边距。给了图标以后，那一侧不再留白。

```kotlin
TextField(
    place, { place = it }, label = "目的地",
    leadingIcon = { Icon(SoftIcons.Pin.outline, null, Modifier.padding(horizontal = 14.dp)) },
)
```

## 光标和选区

需要控制光标位置或选中的文字时，`value` 传 `TextFieldValue`，其余参数相同。

## 出错提示、字数和密码

`error` 非空时整块晃一下，原因写在下面。`maxCount` 大于 0 时限制字数，右边写已输入多少；拼音选字以前可以超出，选完再截，`onValueChange` 收到的始终不超。`password = true` 默认遮住，右边有眼睛。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` / `onValueChange` | 内容和修改，`String` 或 `TextFieldValue` | 必填 |
| `label` | 标签 | `""` |
| `useLabelAsPlaceholder` | 标签只当提示，输入后消失 | `false` |
| `leadingIcon` / `trailingIcon` | 左右两侧的内容 | `null` |
| `enabled` / `readOnly` | 能不能输入 / 只读 | `true` / `false` |
| `singleLine` | 只有一行 | `false` |
| `minLines` / `maxLines` | 最少、最多几行 | `1` / 不限 |
| `visualTransformation` | 显示时的变换，例如遮住密码 | `None` |
| `insideMargin` / `cornerRadius` / `colors` | 内边距、圆角、颜色 | `TextFieldDefaults` |
