---
title: 记录行
group: lists
order: 11
---

# 记录行 RecordRows

可以切过去的几条记录，例如历史对话、最近打开。正开着的那条是一块浮起来的底，换一条时底滑过去。

<Demo id="record-row" :height="360" />

## 用法

```kotlin
RecordRows(
    notes, current = notes.indexOfFirst { it.id == openId },
    title = { it.title }, note = { it.time }, onClick = { open(it) },
)
```

它自己带底，不要再放进卡片。按日期分组时，标题由页面写，每组放一个；不在这一组的 `current` 给 -1。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `items` | 全部记录 | 必填 |
| `current` | 开着第几条 | 必填 |
| `title` / `note` | 每条的标题、说明 | 必填 |
| `onClick` | 切过去 | 必填 |
| `onLongClick` | 长按 | `null` |
| `leading` / `trailing` | 最前、最后的内容 | `null` |
