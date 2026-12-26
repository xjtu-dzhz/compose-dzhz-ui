---
title: 周表预览
group: lists
order: 20
---

# 周表预览 WeekPreview

长按周表一格浮起来的卡片，把格子里放不下的内容写全。

<Demo id="week-preview" :height="640" finger />

## 用法

```kotlin
WeekGrid(…, menu = { item ->
    WeekItemMenu({ WeekPreview(item, listOf("周二 8:00–9:50", "东楼 201")) }) { open ->
        option("查看", onClick = open)
    }
})
```

要紧的说明放第一行：什么时候、在哪里、和谁。空的行不占地方。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `item` | 周表里的那一件事 | 必填 |
| `lines` | 几行说明 | 必填 |
| `tag` | 小标签，直接给标题和颜色时用 | `""` |
