---
title: 题记
group: media
order: 18
---

# 题记 Epigraph

用居中的衬线体短句为文章或相册开篇，下方可附落款。

<Demo id="epigraph" :height="280" />

## 用法

```kotlin
Epigraph(
    quote = "雨停了，湖面又有了星光。",
    caption = "湖边日记",
)
```

## 换行与落款

两个短句用中文逗号或分号隔开时，题记会尝试在标点后分行。已有的换行会保留。长句按可用宽度折行。

引文为 `null` 或空白时只显示落款。两者都没有内容时，题记不占空间。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `quote` | 引文，可传 `null` | 必填 |
| `caption` | 落款或出处 | `""` |
| `modifier` | 题记外框 | `Modifier` |
