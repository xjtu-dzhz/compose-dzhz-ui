---
title: 滚动位置
group: lists
order: 10
---

# 滚动位置

四个辅助，解决的都是同一类问题：内容变了，正在看的地方不该跟着跑。

<Demo id="scroll-helpers" :height="600" finger />

| 情况 | 用哪个 |
| --- | --- |
| `LazyColumn` 顶上插入新条目 | `KeepTopOnInsert` |
| `verticalScroll` 的页面，上面的内容变高变矮 | `KeptPlace` |
| 离开列表再回来 | `rememberRetainedLazyListState` |
| 数据里有重复的标识 | `stableLazyListKeys` |

## 顶上插入新条目

Lazy 列表按 `key` 守住第一条看得见的内容。往下翻过以后这正合适；停在顶上时，新条目却会藏到上面。`KeepTopOnInsert` 让停在顶上的列表留在顶上，其余情况不变。

```kotlin
val state = rememberLazyListState()
KeepTopOnInsert(state, topKey = entries.firstOrNull()?.id)

LazyColumn(state = state) {
    items(entries, key = { it.id }) { EntryRow(it) }
}
```

`topKey` 标识最前面的内容，变了才检查。网格和瀑布流的状态也能传。

## 上面的内容变高变矮

普通滚动页没有这种保护。`KeptPlace` 盯住一块，它上面怎么变，它都留在原地，带动画的变化也一样。

```kotlin
val scroll = rememberScrollState()
val place = rememberKeptPlace(scroll)
SideEffect { place.arrange(listOf(sections.map { it.id })) }

Column(Modifier.verticalScroll(scroll).then(place.content)) {
    for (section in sections) key(section.id) {
        Box(place.block(section.id)) { Section(section) }
    }
}
```

- `place.content` 紧跟在 `verticalScroll` 后面，每一块挂 `place.block(id)`。
- `arrange` 说明每一列从上到下是哪几块，一列就给一个列表。
- 内容要变之前调 `place.hold(id)`；用户自己动手改内容时先调 `place.release()`，之后的变化照常往下长。

## 离开再回来

页面被销毁重建以后，位置仍能恢复。只在这次运行期间有效，重新启动后从顶上开始。

```kotlin
val state = rememberRetainedLazyListState("journal/$albumId")
```

不同的内容要用不同的 `key`。整批数据换掉时，用 `ScrollMemory.clear("journal/")` 清掉这个前缀下的位置。瀑布流用 `rememberRetainedLazyStaggeredGridState`。

## 重复的标识

Lazy 列表里 `key` 重复会报错。`stableLazyListKeys` 给重复的条目依次编号，每一条都保留。

```kotlin
val keys = remember(entries) { entries.stableLazyListKeys { it.id } }

items(entries.size, key = { keys[it] }) { EntryRow(entries[it]) }
```

## 参数

| 函数 | 参数 | 说明 |
| --- | --- | --- |
| `KeepTopOnInsert` | `state`、`topKey` | 列表状态；最前面那条的标识 |
| `rememberKeptPlace` | `scroll` | 页面的 `ScrollState` |
| `KeptPlace.block` | `id`、`inset` | 这一块的标识；上沿自带的空白（像素），默认 `0` |
| `rememberRetainedLazyListState` | `key` | 这一份列表的名字 |
| `stableLazyListKeys` | `keyOf` | 怎么取每一条的标识 |
