---
title: 日程行
group: lists
order: 15
---

# 日程行 AgendaRow

日程里的一行：左边一颗时间胶囊，右边是名字和说明。正在进行的那条，颜色从胶囊长到整行，从左往右填到走了多少。

<Demo id="agenda-row" :height="360" />

## 用法

```kotlin
AgendaRow("取画框", "14:30", Accents.Rose.color, note = "东街 18 号", hint = "还有 20 分钟") { open(it) }
```

正在进行的给 `progress`，从 0 到 1；过去的给 `past = true`，整行淡下去。写什么字、哪条算正在进行由应用定。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 名字 | 必填 |
| `time` | 时间 | 必填 |
| `color` | 分类的颜色 | 必填 |
| `note` | 名字下面的说明 | `""` |
| `progress` | 正在进行时走了多少 | `null` |
| `hint` | 右边的一小句 | `""` |
| `past` | 已经过去 | `false` |
| `onClick` | 点开，不给就不能点 | `null` |
