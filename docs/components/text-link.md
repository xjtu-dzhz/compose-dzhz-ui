---
title: 文字按钮
group: controls
order: 17
---

# 文字按钮 TextLink

没有底色的次要操作，例如标题旁边的「全部」、列表末尾的「显示更多」。

<Demo id="text-link" :height="320" />

## 用法

```kotlin
TextLink("全部", onClick = { openAll() }, chevron = true)
```

`chevron` 在文字后面加一个小箭头，表示会去另一页。

放在有底色的提示条里时，`color` 取提示条的文字色，不用主题色。

## 点按范围

默认的留白适合嵌在标题行里，不会把行撑高。自己占一块地方时，例如重试、显示更多，换成大一些的：

```kotlin
TextLink("显示更多", { showMore() }, Modifier.fillMaxWidth(), contentPadding = TextLinkDefaults.TouchPadding)
```

给了宽度时文字居中。一屏里最主要的操作用[按钮](/components/button)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 文字 | 必填 |
| `onClick` | 点了做什么 | 必填 |
| `enabled` | 能不能点；不能点时变淡 | `true` |
| `chevron` | 后面带小箭头 | `false` |
| `color` | 文字颜色 | 主题色 |
| `contentPadding` | 文字四周的留白，都算点按范围 | `TextLinkDefaults.InlinePadding` |
