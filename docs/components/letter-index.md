---
title: 字母索引
group: controls
order: 14
---

# 字母索引 LetterIndex

放在长列表右边的一竖条字母，按住上下滑，跳到对应的组。手指附近的字母会让开并放大。

<Demo id="letter-index" :height="560" />

## 用法

它只管选字母，滚动由外面做。叠在列表上面，靠右对齐：

```kotlin
Box {
    LazyColumn(state = list) { /* 按字母分组的内容 */ }
    LetterIndex(
        available = groups.keys,
        current = currentLetter,
        onSelect = { letter -> scope.launch { list.scrollToItem(startOf(letter)) } },
        Modifier.align(Alignment.CenterEnd),
    )
}
```

手指滑过每个字母都会回调，用 `scrollToItem` 直接跳，不要用带动画的滚动。

## 没有内容的字母

不在 `available` 里的字母画得淡，手指停在上面时选最近的有内容的那个。`current` 是列表现在滚到的字母，会高亮，一般从 `firstVisibleItemIndex` 算出来。

高度放不下全部字母时，隔几个画一个，中间用点代替；滑到被省略的字母时，它会单独显示在手指旁边。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `available` | 有内容的字母 | 必填 |
| `current` | 列表现在在哪个字母，没有就给 `null` | 必填 |
| `onSelect` | 滑到了哪个字母 | 必填 |
| `modifier` | 宽 30dp，高度占满外面给的 | `Modifier` |
| `keys` | 全部字母，从上到下 | `LetterKeys`，A 到 Z 加 `#` |
