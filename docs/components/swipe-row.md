---
title: 滑开露出按钮
group: lists
order: 4
---

# 滑开露出按钮 SwipeRow

往左滑一点，露出几颗胶囊按钮，点了才执行；滑到底松手，直接执行最靠边的那一个。

<Demo id="swipe-row" :height="380" finger />

## 用法

```kotlin
val rows = rememberSwipeRowsState()

for (todo in todos) key(todo.id) {
    SwipeRow(
        actions = listOf(
            SwipeAction("删除", SoftIcons.Trash.outline, danger = true) { remove(todo) },
            SwipeAction("置顶", SoftIcons.Pushpin.outline) { pin(todo) },
        ),
        state = rows,
    ) { TodoRow(todo) }
}
```

同一个列表共用一份 `rememberSwipeRowsState()`，一次只开一行。点打开的那一行，或者按到别的行，都会收回去；也可以调 `rows.close()`。

## 和 SwipeActionRow 怎么选

- 有两三个操作，或者操作要看清再点：用 `SwipeRow`。
- 左右各一个常用操作，想一滑就完成：用 [SwipeActionRow](/components/swipe-action-row)。

## 滑到底

`actions` 的第一个排在最靠边的位置，也是滑到底时执行的那个。滑过线时震一下，再往回收可以反悔。不希望一滑到底就执行时，给 `fullSwipe = false`。

## 鼠标

真实应用里鼠标拖不动这一行，上面的演示是把按住鼠标当成了手指。桌面和网页上要给出另一条路，例如右键菜单，见[长按预览菜单](/components/preview-menu)。读屏可以直接调用这些操作。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `actions` | 露出来的操作，第一个最靠边 | 必填 |
| `state` | 整个列表共用的那一份 | 必填 |
| `rowColor` | 这一行的底色，要和所在卡片一样 | `LayerColors.card` |
| `fullSwipe` | 滑到底直接执行第一个 | `true` |

`SwipeAction`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `label` / `icon` | 字和图标 | 必填 |
| `color` | 按钮颜色，不给是主色 | `Color.Unspecified` |
| `danger` | 红色 | `false` |
| `run` | 做什么 | 必填 |
