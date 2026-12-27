---
title: 滑过线就执行
group: lists
order: 5
---

# 滑过线就执行 SwipeActionRow

左右各绑一个操作：拖过行宽的 35% 松手就执行，没拖到就弹回。过线时震一下，底色变实，松手前看得出会不会执行。

<Demo id="swipe-action-row" :height="440" finger />

## 用法

```kotlin
SwipeActionRow(
    swipeLeft = SwipeSpec("归档", SoftIcons.Archive.outline, green) { archive(mail) },
    swipeRight = SwipeSpec("标为已读", SoftIcons.DoneAll.outline, blue, removesRow = false) { markRead(mail) },
) { MailRow(mail) }
```

`swipeLeft` 是手指往左拖时的操作，`swipeRight` 相反。给 `null` 的那一边拖不动。列表里每一行要有稳定的 `key`。

## 这一行还在不在

`removesRow` 默认为真：整行滑出去以后调 `run`，这时要把数据删掉，不然会留下一段空白。做完还留在原处的操作，例如标为已读，给 `false`，它会弹回来。

删除这类操作一滑就执行，最好配上可以撤销的[消息条](/components/banner)。

## 和 SwipeRow 怎么选

每边只有一个操作、频繁使用、做错了容易补救，用这个。操作多，或者要看清再点，用 [SwipeRow](/components/swipe-row)。

## 鼠标

鼠标停在行上时，右侧露出同样的按钮，这时不能用鼠标拖。行尾本来就有按钮的，给 `hoverActions = false`，免得盖住。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `swipeLeft` / `swipeRight` | 往左、往右的操作，可以为 `null` | 必填 |
| `hoverActions` | 鼠标停上去时露出按钮 | `true` |

`SwipeSpec`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `label` / `icon` / `color` | 字、图标、底色 | 必填 |
| `removesRow` | 执行后这一行会消失 | `true` |
| `run` | 做什么 | 必填 |
