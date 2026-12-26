---
title: 点赞
group: controls
order: 25
---

# 点赞 LikeButton

点亮时颜色灌满、图标弹一下，数字跟着滚动。

<Demo id="like-button" :height="300" />

## 用法

```kotlin
LikeButton(liked, count, { toggleLike() })
```

一进来就是赞过的不会弹。`vertical` 把图标和数字竖着排，没有底，适合放在评论右边。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `liked` / `count` | 赞没赞、多少个 | 必填 |
| `onToggle` | 点了以后 | 必填 |
| `vertical` | 竖着排 | `false` |
| `enabled` | 不能赞时给 `false`，自己赞过的仍能取消 | `true` |
| `onLongClick` | 长按，例如弹出表情 | `null` |
