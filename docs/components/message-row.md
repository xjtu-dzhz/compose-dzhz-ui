---
title: 消息行
group: lists
order: 14
---

# 消息行 MessageRow

收件箱里的一条，带来源、时间、标题和说明。

<Demo id="message-row" :height="460" />

## 用法

```kotlin
MessageRow(
    title = "周六的船票已出票", source = "行程", time = "刚刚",
    icon = SoftIcons.Map.outline, color = Accents.Teal.color,
    onClick = { open(message) }, unread = !message.read, done = message.done,
)
```

未读的角上有一颗点，办完的写一个对勾，都在图标底板上真挖掉一圈，垫着壁纸也不露底色。读过以后点缩掉、字退一档。

这一行要长成详情时，外面挂 `morphSource`，再把同一个锚点给 `anchor`，标题会一路飞过去。行里写短标题、详情里写全文也可以：都有的字各自飞到新的位置，多出来的淡入。见[从元素长出来的面板](/components/element-sheet)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 标题 | 必填 |
| `source / time` | 来源、时间 | 必填 |
| `icon / color` | 图标和颜色 | 必填 |
| `onClick` | 点开 | 必填 |
| `note` | 标题下面的说明 | `""` |
| `unread / done` | 未读、办完了 | `false` |
| `urgent` | 时间标红 | `false` |
| `faded` | 整行退一档 | `false` |
| `tag` | 来源后面的标签 | `null` |
| `onLongClick` | 长按 | `null` |
