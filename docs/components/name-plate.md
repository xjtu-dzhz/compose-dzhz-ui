---
title: 名牌
group: controls
order: 23
---

# 名牌 NamePlate

要看清楚的一个名字，例如确认是哪个账号。只用来看，不能点。

<Demo id="name-plate" :height="240" />

## 用法

```kotlin
NamePlate("lin@example.com", leading = { Avatar("林舟", size = NamePlateFigure) })
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 名字 | 必填 |
| `leading` | 前面的头像或表情 | `null` |
| `color` | 染一点颜色，几个并排时才用 | 不染 |
