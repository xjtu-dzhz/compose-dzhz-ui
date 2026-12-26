---
title: 弹性头图
group: page
order: 8
---

# 弹性头图 StretchHeader

列表顶上的大图。到顶后继续往下拉，图会变高放大，松手弹回；往上滑时图走得比列表慢，同时变淡。

<Demo id="stretch-header" :height="600" finger />

## 用法

头图是列表的第一项，列表挂上 `stretchesHeader`：

```kotlin
val list = rememberLazyListState()
val header = rememberStretchHeaderState(list)

LazyColumn(Modifier.stretchesHeader(header), list) {
    item {
        StretchHeader(
            header, 280.dp,
            overlay = { Text("海边日落", Modifier.align(Alignment.BottomStart).padding(24.dp)) },
        ) { Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
    items(rows) { … }
}
```

会变形的只有 `picture`。字和按钮放在 `overlay` 里，大小不变，位置贴着头图的边。

## 顶栏标题

`titleProgress(barPx)` 在头图快滚完时从 0 走到 1，用来让顶栏浮出来。`barPx` 是顶栏的高度，单位像素。值逐帧变化，在 `graphicsLayer` 里读：

```kotlin
Modifier.graphicsLayer { alpha = header.titleProgress(barPx) }
```

放大跟着手指的拖动走，鼠标拖不动列表。上面的演示里按住鼠标左键就当成手指。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | 和列表共用的状态 | 必填 |
| `height` | 头图平时的高度 | 必填 |
| `overlay` | 压在图上、不变形的内容 | 空 |
| `picture` | 头图 | 必填 |
