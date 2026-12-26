---
title: 资料行
group: lists
order: 4
---

# 资料行 FieldRow

一栏资料：左边栏目名，右边内容，几行的内容对成一列。

<Demo id="field-row" :height="420" />

## 用法

```kotlin
FieldRow("地点", place.name)
FieldRow("电话", phone, copy = { clipboard.set(it) })
FieldRow("地址", address, stacked = true, selectable = true)
```

给了 `copy`，长按就能复制，电脑上是右键；`selectable` 可以拖选其中几个字，两样都给时只认 `copy`。`masked` 是打过码的写法，先显示它，点一下看全。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `label` / `value` | 栏目名、内容 | 必填 |
| `stacked` | 上下排：名字小、内容大 | `false` |
| `copy` | 复制时怎么做 | `null` |
| `selectable` | 能拖选 | `false` |
| `masked` | 打过码的写法 | `null` |
| `veil` | 按哪一类隐私遮住，见[隐私遮盖](/components/privacy-veil) | `null` |
| `labelWidth` | 栏目名占多宽 | 五个汉字 |
| `valueColor` | 内容的颜色 | 正文色 |
