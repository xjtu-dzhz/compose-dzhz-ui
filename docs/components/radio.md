---
title: 单选
group: controls
order: 3
---

# 单选 AppRadio

几项里只能选一项时用。选中时变成实心圆，中间长出白点。

<Demo id="radio" :height="280" />

## 用法

选中哪一项由外面记，每个 `AppRadio` 只管自己是不是那一项。

```kotlin
var way by remember { mutableIntStateOf(0) }

ways.forEachIndexed { i, name ->
    Row(Modifier.selectable(way == i, role = Role.RadioButton) { way = i }) {
        Text(name, Modifier.weight(1f))
        AppRadio(selected = way == i, onClick = null)
    }
}
```

`onClick` 传 `null` 时只显示，点击由整行处理。单独放一颗时直接给 `onClick`。

选项只有两到四个、文字又短，可以用[分段切换条](/components/segmented-tabs)；选项是长句子用[问卷选项](/components/choice-list)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `selected` | 是不是选中的那项 | 必填 |
| `onClick` | 点了做什么；`null` 时只显示 | 必填 |
| `modifier` | 图形固定 24dp | `Modifier` |
| `enabled` | 能不能点；不能点时变淡 | `true` |
