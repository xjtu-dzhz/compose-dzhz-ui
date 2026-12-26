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
    listOf(RingPart(46f, teal, "吃饭", "¥1,380"), RingPart(24f, amber, "交通", "¥720")),
    description = "这趟花了 3000 元，吃饭最多",
    picked = at, onPick = { at = it },
) { Text(if (at < 0) "¥3,000" else parts[at].text) }

RingChart(listOf(RingPart(72f, primary)), "已完成 72%", total = 100f, size = 72.dp) { Text("72%") }
```

不给 `total` 就按各段之和铺满一圈；给了，剩下的露出底环。给了 `onPick` 能点，点中的那段加粗。配上[图例](/components/legend)，两边传同一个 `picked` 就能联动。

`description` 是读屏念的整句话，要把结论说出来。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `parts` | 每一段 | 必填 |
| `description` | 读屏念的一句话 | 必填 |
| `total` | 一整圈是多少 | `null` |
| `size / stroke` | 直径、环有多粗 | `120.dp` |
| `picked` | 点中第几段 | `-1` |
| `onPick` | 点了第几段，取消是 -1 | `null` |
| `center` | 中间写什么 | 空 |
