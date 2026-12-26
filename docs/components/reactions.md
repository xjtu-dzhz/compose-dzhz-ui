---
title: 表情回应
group: controls
order: 26
---

# 表情回应 EmojiRow、ReactionChip

`EmojiRow` 是一排可以选的表情，`ReactionChip` 是已有的一种回应和它的数量。

<Demo id="reactions" :height="360" />

## 用法

```kotlin
EmojiRow(all, isPicked = { all[it] in mine }, onPick = { toggle(all[it]) })

Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    counts.forEach { (emoji, n) -> ReactionChip(emoji, n, picked = emoji in mine) { toggle(emoji) } }
}
```

一排表情可以点，也可以按住滑到想要的那个再松手，适合放进[长按预览](/components/preview-menu)的上排。`ReactionChip` 不给 `onToggle` 就只用来看。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `emojis` | 有哪些表情 | 必填 |
| `isPicked` / `onPick` | 哪些选过、点了哪个 | 必填 |
| `emoji` / `count` | 表情和数量 | 必填 |
| `picked` / `onToggle` | 自己点过没有、点了以后 | 必填 |
| `enabled` | 能不能点 | `true` |
