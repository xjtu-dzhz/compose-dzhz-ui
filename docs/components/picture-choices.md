---
title: 带图单选
group: controls
order: 21
---

# 带图单选 PictureChoices

图在上、字在下的单选，适合选皮肤、选形象。

<Demo id="picture-choices" :height="340" />

## 用法

```kotlin
PictureChoices(looks.map { it.name }, selected, { selected = it }) { i ->
    Image(looks[i].picture, null, Modifier.size(56.dp).clip(ContinuousRoundedShape(Corners.Block)))
}
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `labels` | 每格的名字 | 必填 |
| `selected` / `onSelect` | 选中第几个 | 必填 |
| `columns` | 一行几格 | `4` |
| `enabled` | 哪几格能选 | 全部 |
| `picture` | 第几格画什么 | 必填 |
