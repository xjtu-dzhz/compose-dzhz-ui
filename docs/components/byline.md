---
title: 署名行
group: lists
order: 17
---

# 署名行 Byline

谁、什么身份、什么时候。帖子、评论、留言的开头用它。

<Demo id="byline" :height="360" />

## 用法

```kotlin
Byline("林舟", meta = "昨天 21:40", avatar = { Avatar("林舟") }, tags = { Tag("作者") }, action = "回复", onAction = { reply() })
```

名字太长时省略名字，标签和时间不会被挤掉。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `name` | 名字 | 必填 |
| `meta` | 名字下面一行，一般是时间 | `""` |
| `avatar` | 头像 | `null` |
| `tags` | 名字后面的身份 | `null` |
| `trailing` | 最右边的内容 | `null` |
| `action` / `onAction` | 时间后面的一个小动作 | `""` |
