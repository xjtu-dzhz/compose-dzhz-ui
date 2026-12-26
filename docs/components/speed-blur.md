---
title: 快滑模糊
group: motion
order: 9
---

# 快滑模糊 speedBlur

列表甩得很快时，顺着滚动方向糊一点，看到的是连起来的一片，不是一格一格的重影。慢慢滑不受影响，一停立刻清楚。

<Demo id="speed-blur" :height="600" finger />

## 用法

挂在列表自己上，传同一个滚动状态：

```kotlin
val list = rememberLazyListState()

LazyColumn(Modifier.fillMaxSize().speedBlur(list), state = list) { … }
```

`verticalScroll` 的页面传 `ScrollState`。横着滚的列表把 `orientation` 设成 `Orientation.Horizontal`。

## 什么时候用

[`PageList`](/components/page-list) 和自适应网格默认就带，不用再挂。自己搭的长列表，比如横着滚的相册，才需要手动加。聊天这类边滚边读的列表不适合。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | 这个列表的滚动状态，列表、网格、瀑布流和 `ScrollState` 都可以 | 必填 |
| `orientation` | 往哪个方向滚 | `Orientation.Vertical` |
| `enabled` | 要不要模糊 | `true` |
