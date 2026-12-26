---
title: 名字墙
group: lists
order: 17
---

# 名字墙 WordWall

一片名字，权重越大字越大。

<Demo id="word-wall" :height="320" />

## 用法

```kotlin
WordWall(people.map { it.name to it.share }, picked = at, onPick = { at = it })
```

适合致谢、标签云。名字多时放在能滚动的页面里，它自己不滚。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `words` | 名字和权重，0 到 1 | 必填 |
| `picked` | 点中第几个 | `-1` |
| `onPick` | 点了第几个，取消是 -1 | `null` |
