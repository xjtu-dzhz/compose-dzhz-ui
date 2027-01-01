---
title: 分组列表
group: lists
order: 2
---

# 分组列表 rowGroup

一组一个小标题、一张大圆角卡，里面一行一条。适合按日期分的内容，例如通知、消息、流水。每一行仍是 `LazyColumn` 自己的一项，组再长也只排看得见的部分。

<Demo id="grouped-list" :height="560" />

## 用法

```kotlin
LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
    rowGroup("今天", today, key = { it.id }) { item, _ ->
        NewsRow(item.title, item.note, onClick = { open(item) }, unread = !item.read)
    }
    rowGroup("更早", earlier, key = { it.id }) { item, _ ->
        NewsRow(item.title, item.note, onClick = { open(item) }, unread = !item.read)
    }
}
```

没有内容的组连标题一起不出现。标题和 `key` 都会作为列表项的标识：同一个列表里，组名不能重复，各组之间的 `key` 也不能重复。

## 未读

`unread` 为真时标题加重，左边有一个小圆点；读过以后圆点缩掉，字退一档。标题最多两行，`note` 一行，留空就不画这一行。读屏会念出「未读」，组名按标题念，可以逐组跳。

## 形状

`row` 的第二个参数是这一行的形状：第一行圆上面两角，最后一行圆下面两角，中间是直边。底色和裁切已经处理好，只有要让这一行长成别的东西时才用得上它：传给 `rememberZoomOrigin`，首行、末行和单独一条从圆角长出来，中间的从直角长出来。

行与行之间靠留白分开，不画线。只有一行字的短列表用[分隔线](/components/section-divider)。

## 参数

`rowGroup`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 组名 | 必填 |
| `rows` | 这一组的内容 | 必填 |
| `key` | 每一条的标识 | 必填 |
| `row` | 怎么画一条，给出内容和形状 | 必填 |

`NewsRow`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` / `note` | 标题 / 下面的来源、时间，可以是空串 | 必填 |
| `onClick` | 点了做什么 | 必填 |
| `unread` | 没读过 | `false` |
| `onLongClick` | 长按做什么 | `null` |
