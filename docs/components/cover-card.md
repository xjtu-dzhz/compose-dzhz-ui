---
title: 封面卡
group: lists
order: 18
---

# 封面卡 CoverCard

一张有颜色的卡：左边标题和说明，右边一个大数字。适合账单、年度小结这类少而重要的入口。

<Demo id="cover-card" :height="420" />

## 用法

```kotlin
CoverCard("六月小结", { open() }, note = "一共走了 12 天", figure = "86")
```

底下默认是两团会随手指让开的光，也可以换成自己画的内容。同一页不要放太多，列表里用[列表行](/components/list-row)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` / `onClick` | 标题、点开 | 必填 |
| `note` | 说明 | `""` |
| `figure` | 右边的大数字，会滚动 | `""` |
| `background` | 底下画什么 | 两团光 |
