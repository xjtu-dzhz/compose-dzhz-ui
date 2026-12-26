---
title: 头像
group: controls
order: 18
---

# 头像 Avatar

圆头像。没有图时用名字的第一个字，同一个人总是同一个颜色。

<Demo id="avatar" :height="300" />

## 用法

```kotlin
Avatar(user.name)
Avatar(user.name, size = 56.dp) { AsyncImage(user.photo, null, Modifier.matchParentSize()) }
```

图怎么加载由应用定，画在 `image` 里，铺满父级。没来之前露出的就是首字。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `name` | 名字 | 必填 |
| `size` | 直径 | `40.dp` |
| `color` | 底和字的颜色 | 按名字挑 |
| `image` | 图 | `null` |
