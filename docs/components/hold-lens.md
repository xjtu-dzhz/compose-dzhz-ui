---
title: 按住放大镜
group: media
order: 2
---

# 按住放大镜 HoldLens

按住内容，手指上方出现一面放大镜，显示手指正下方的内容。拖着找，松手就选中。用在又小又密、手指会挡住的内容上，例如座位图。

<Demo id="hold-lens" :height="420" />

## 用法

HoldLens 只报告手指的位置，指着的是哪一个由你判断，并在内容里标出来。

```kotlin
var under by remember { mutableStateOf<Seat?>(null) }

HoldLens(
    onMove = { under = seatAt(it) },
    onPick = { under?.let(::choose); under = null },
    onCancel = { under = null },
) {
    SeatMap(highlighted = under)
}
```

`onMove` 从按住那一刻起持续调用，坐标以内容的左上角为原点，单位是像素。手势被打断时调用 `onCancel`，不算选中。

## 和其他手势的关系

按住之前，点击和滑动照常交给里面的内容和外面的列表。放大镜放在手指上方，上面放不下时移到旁边。

需要整体放大、平移着看时，用 [ZoomableBox](/components/zoomable-box)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `onMove` | 手指在哪一点 | 必填 |
| `onPick` | 松手 | 必填 |
| `onCancel` | 手势被打断 | 不做事 |
| `enabled` | 能不能按住放大 | `true` |
| `lens` | 放大镜的直径 | `132.dp` |
| `zoom` | 放大几倍 | `2f` |
| `fill` | 放大镜的底色，设成和内容后面的底色一样 | 卡片底色 |
