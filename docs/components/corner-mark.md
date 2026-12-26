---
title: 角标和小叉
group: controls
order: 24
---

# 角标和小叉 CornerMark、CornerClose

在图标或图片的角上挂一个状态，或者放一颗去掉它的小叉。

<Demo id="corner-mark" :height="300" />

## 用法

```kotlin
CornerMark(verified, mark = { Icon(Glyphs.Check, null) }) { Avatar("林舟", size = 56.dp) }

Box {
    Photo(photo)
    CornerClose({ photos -= photo }, "移除图片")
}
```

角标会在底下的内容上挖出一圈，垫什么背景都清楚。未读数用[数量角标](/components/count-badge)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `shown` | 有没有角标 | 必填 |
| `mark` | 角标里画什么 | 必填 |
| `content` | 被挂的内容 | 必填 |
| `color` / `size` | 颜色、大小 | 主色、18.dp |
| `bottom` | 挂在右下角 | `false` |
