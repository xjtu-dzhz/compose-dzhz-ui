---
title: 标签
group: controls
order: 16
---

# 标签 Tag

静态的小标签，标出状态或数量，不能点。

<Demo id="tag" :height="260" />

## 用法

```kotlin
Tag("草稿")
Tag("已完成", color = SemanticColors.current.success.foreground)
Tag("管理员", color = DzhzTheme.colors.danger, style = TagStyle.Tint)
Tag("直播中", color = DzhzTheme.colors.danger, style = TagStyle.Solid)
```

数量和一般的分类不给颜色，是灰底小胶囊。给了颜色，按 `style` 上色：

- `Dot`：一颗同色的圆点，字是灰的，没有底。用于进行中、已完成这类状态。
- `Tint`：彩色的字和同色淡底。用于身份，或者一列里要靠颜色区分的几个类别。字色会按底色压深或提亮到看得清，深色和浅色主题给同一个颜色即可。
- `Solid`：实底白字，留给一屏里最要紧的那一个，例如直播中。

能点的用[胶囊](/components/chip)，未读数用[数量角标](/components/count-badge)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 字 | 必填 |
| `color` | 圆点、淡底或实底的颜色 | 灰底小胶囊 |
| `style` | 给了颜色时怎么上色 | `TagStyle.Dot` |
