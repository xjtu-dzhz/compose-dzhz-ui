---
title: 路线图
group: media
order: 17
---

# 路线图 RouteMap

在底图上标记地点，按行程顺序连线。适合展示步行路线或参观顺序。

<Demo id="route-map" :height="350" />

## 用法

```kotlin
RouteMap(
    marks = listOf(
        RouteMark(0.15f, 0.8f, "南门", order = 1),
        RouteMark(0.75f, 0.3f, "展厅", order = 2),
    ),
)
```

## 地点与连线

`RouteMark(x, y, label, order)` 的 `x` 从左往右，`y` 从上往下，均为 0 到 1 之间的比例。左上角是 `(0f, 0f)`。靠近边缘的标记会向内移动，以显示完整序号。

`order` 是可选的显示序号。连线始终按列表顺序绘制。如果只想标出地点，传入 `route = false`。
标签会避开点位和已有标签。四周都放不下时隐藏标签，读屏仍可读出全部地点。

## 底图

默认高度为 220 dp，省略底图时显示卡片底色。用 `background` 放置底图时，请铺满容器，并按实际显示区域把地理坐标换算成比例。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `marks` | 按途经顺序排列的地点 | 必填 |
| `modifier` | 地图外框 | `Modifier` |
| `route` | 是否连接相邻地点 | `true` |
| `attribution` | 底图下方靠右的来源说明 | `""` |
| `background` | 标记下方的底图插槽 | `{}` |
