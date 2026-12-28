---
title: 圆环图
group: media
order: 5
---

# 圆环图 RingChart

圆环图，也能当进度环。

<Demo id="ring-chart" :height="520" />

## 用法

```kotlin
RingChart(
    listOf(RingPart(1380f, teal, "吃饭"), RingPart(720f, amber, "交通")),
    description = "这趟花了 2100 元，吃饭最多",
    title = "一共", format = { "¥${it.toInt()}" },
    picked = at, onPick = { at = it },
)

RingChart(listOf(RingPart(72f, primary)), "已完成 72%", total = 100f, size = 72.dp) { Text("72%") }
```

不给 `total` 就按各段之和铺满一圈；给了，剩下的露出底环。给了 `format`，中间写各段之和，选中时换成那一段的数和名字；`total` 只决定一圈是多少，不会写出来。给了 `onPick` 能点，点中的那段加粗。配上[图例](/components/legend)，两边传同一个 `picked` 就能联动。

`description` 是读屏念的整句话，要把结论说出来。

很小的一段也会画出看得见的一截，多占的角度从大段里按比例扣，各段不会重叠。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `parts` | 每一段 | 必填 |
| `description` | 读屏念的一句话 | 必填 |
| `total` | 一整圈是多少 | `null` |
| `title` | 没选中时数字下面写的字 | 空 |
| `format` | 数字怎么写；不给就不写数，中间放 `center` | `null` |
| `size / stroke` | 直径、环有多粗 | `200.dp`、直径的十分之一 |
| `picked` | 点中第几段 | `-1` |
| `onPick` | 点了第几段，取消是 -1 | `null` |
| `onLook` | 手指划到第几段，离开是 -1 | `null` |
| `center` | 没给 `format` 时中间放什么 | 空 |
