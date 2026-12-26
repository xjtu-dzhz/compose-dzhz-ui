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
Tag("直播中", color = DzhzTheme.colors.danger, solid = true)
```

表示状态时给颜色，前面多一颗同色的圆点，字和底仍然是灰的；分类、数量不给颜色。`solid` 是实底，留给一屏里最要紧的那一个，例如直播中。能点的用[胶囊](/components/chip)，未读数用[数量角标](/components/count-badge)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 字 | 必填 |
| `color` | 圆点的颜色，实底时是底色 | 没有圆点 |
| `solid` | 实底 | `false` |
