---
title: 拖动排序
group: lists
order: 12
---

# 拖动排序 ReorderRows

能拖动排序的几行。右边的圆钮一碰就能拖，长按整行也能拿起来。

<Demo id="reorder-rows" :height="360" finger />

## 用法

```kotlin
val order = remember { mutableStateListOf(*names) }

ReorderRows(order, key = { it }, onMove = { from, to -> order.add(to, order.removeAt(from)) }) { name ->
    Text(name, Modifier.weight(1f))
}
```

`onMove` 要当场改好顺序。`canMove` 返回 `false` 的行不能拖，也不会被挤开。几十行、需要滚动的长列表不适合。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `items` / `key` | 内容和标识 | 必填 |
| `onMove` | 从第几个挪到第几个 | 必填 |
| `rowHeight` | 行高 | `56.dp` |
| `canMove` | 哪些能拖 | 全部 |
| `row` | 一行里画什么 | 必填 |
