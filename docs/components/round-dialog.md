---
title: 对话框
group: overlay
order: 3
---

# 对话框 RoundDialog

屏幕中间的小对话框，用来问一个是或否的问题，或者填一两项。看内容、挑选项、填长表单用[底部面板](/components/round-sheet)。

<Demo id="round-dialog" :height="600" />

## 用法

```kotlin
RoundDialog(show, onDismissRequest = { show = false }, title = "删除相册", summary = "删除后无法恢复。") {
    DialogButtons(
        confirm = "删除", onConfirm = { delete(); show = false },
        cancel = "取消", onCancel = { show = false },
        danger = true,
    )
}
```

看的是“某一项”时，直接把这一项交给它：给了就打开，变成 `null` 就收起，收完之前标题和内容一直是刚才那一项，不会缩成空的一条。

```kotlin
var picked by remember { mutableStateOf<Service?>(null) }

RoundDialog(picked, onDismissRequest = { picked = null }, title = { it.name }) { service ->
    ServiceDetail(service)
}
```

一直把它留在组合里，用 `show` 控制开关。`DialogButtons` 点了不会自动关闭，要在回调里改 `show`。不给 `cancel` 就只有一颗按钮。

`content` 可以放输入框这类内容。键盘弹出时整体上移；说明太长时自己滚动，按钮一直露着。

## 从按钮长出来

不用写什么。点库里的按钮、[图标按钮](/components/icon-button)、[文字按钮](/components/text-link)或能点的卡片，当场打开的对话框就从它那里长出来，关闭时缩回去；按钮上的字会飞成标题。前提是最外层有 `GlassWindow`。

等网络回来才弹的、程序自己弹的，仍在中间弹出。这次不想要，给 `anchor = ElementAnchor.None`。

要从别的元素长出来，例如自己画的一格，给它挂 `morphSource`，再把锚点传给 `anchor`，写法见[从元素长出来的面板](/components/element-sheet)。

## 关闭

点外面、按系统返回都会调 `onDismissRequest`，返回手势拖动时对话框跟着缩小。必须回答的问题给 `allowDismiss = false`，这时返回键由对话框拦下，不会传给下面的页面。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `show` | 开没开 | 必填 |
| `onDismissRequest` | 用户想关掉它 | 必填 |
| `title` / `summary` | 标题 / 说明 | `null` |
| `allowDismiss` | 用户能不能关 | `true` |
| `backgroundColor` | 底色 | `LayerColors.sheet` |
| `anchor` | 从哪个元素长出来 | `null` |
| `zIndex` | 几层叠着时，大的在上 | `0f` |
| `onClosed` | 收起演完 | 什么都不做 |
| `content` | 说明下面的内容 | 必填 |

`DialogButtons`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `confirm` / `onConfirm` | 右边那颗的字和操作 | 必填 |
| `cancel` / `onCancel` | 左边那颗；`cancel` 为 `null` 时不显示 | `null` / 什么都不做 |
| `danger` | 确认是红色 | `false` |
| `enabled` | 确认能不能点 | `true` |
