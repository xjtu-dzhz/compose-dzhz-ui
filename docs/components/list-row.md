---
title: 列表行
group: lists
order: 1
---

# 列表行 ListRow

中性的一行：左边图标或头像，中间标题和说明，右边放什么都行。搜索结果、文件、目录这类内容用它。

<Demo id="list-row" :height="420" />

## 用法

```kotlin
SolidCard(padding = PaddingValues(vertical = 6.dp)) {
    files.forEach { file ->
        ListRow(file.name, note = file.time, leading = { IconTile(file.icon, Brights.of(file.kind)) }, chevron = true) { open(file) }
    }
}
```

它自己没有底，放在 `SolidCard` 或分组列表里，几条挨着排，不画线。有专门意思的用专门的行：设置用[设置行](/components/settings)，消息用[消息行](/components/message-row)，日程用[日程行](/components/agenda-row)，排名用[排名](/components/rank-row)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 标题 | 必填 |
| `note` | 说明 | `""` |
| `leading` / `trailing` | 左边、右边的内容 | `null` |
| `below` | 接在说明下面的内容 | `null` |
| `chevron` | 右边画一个箭头 | `false` |
| `overline` | 标题上面的一行小字 | `""` |
| `marker` | 最前面的一颗色点 | `null` |
| `titleLines` / `noteLines` | 最多几行 | `2` |
| `onClick` / `onLongClick` | 点、长按 | `null` |
