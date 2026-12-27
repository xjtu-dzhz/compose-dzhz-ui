---
title: 输入条
group: fields
order: 7
---

# 输入条 MessageField

能写好几行的输入条，字多了往上长。

<Demo id="message-field" :height="300" />

## 用法

```kotlin
MessageField(
    text, { text = it }, "写点什么",
    above = if (file != null) ({ FileChip(file) }) else null,
    leading = { AppIconButton(::pickFile) { Icon(SoftIcons.Add.outline, "附件") } },
    trailing = { SendKey(SoftIcons.ArrowUp.outline, "发送", ::send, enabled = text.isNotBlank()) },
)
```

长到 `maxLines` 行后在里面滚。`above` 放附件、引用的那句，进出时整条跟着变高变矮。

`SendKey` 是右下角那颗实心圆钮，能发时才亮起来。发送中给 `busy = true` 和 `busyIcon`，图标换成停止，仍然能点。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` | 字 | 必填 |
| `onValueChange` | 字变了 | 必填 |
| `placeholder` | 空着时的提示 | 必填 |
| `maxLines` | 最多长到几行 | `6` |
| `enabled` | 能不能写 | `true` |
| `above` | 输入框上面的一条 | `null` |
| `leading` | 左下角 | `null` |
| `trailing` | 右下角 | `null` |
