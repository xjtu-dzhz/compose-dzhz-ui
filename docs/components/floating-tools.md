---
title: 浮动工具栏
group: controls
order: 16
---

# 浮动工具栏 FloatingTools

浮在一块内容上的一条工具。地图、图片的角上竖着放；多选时横在底部，前面写一句已选了几项。

<Demo id="floating-tools" :height="500" />

## 用法

```kotlin
FloatingTools(
    listOf(
        FloatingTool(SoftIcons.Layers.outline, "图层", on = layers) { layers = !layers },
        FloatingTool(SoftIcons.Locate.outline, "定位", busy = locating) { locate() },
    ),
    Modifier.align(Alignment.CenterEnd),
    vertical = true,
)
```

点一下选中，也可以按住滑到想要的那个再松手；滑出去松手就不选。键盘用 Tab 逐个选中，回车或空格触发。

## 图标增减

`tools` 变了，图标会弹进弹出，胶囊跟着变宽。`label` 是工具的身份，读屏也念它，同一条里不能重名；状态变了也不要改它，否则会当成换了一个工具。

## 多选时出现

用 `visible` 控制，不要用 `if` 拿掉，收起的动画才能演完。`title` 只在横着放时显示，数字变化会滚动。

```kotlin
FloatingTools(tools, visible = picked.isNotEmpty(), title = "已选 ${picked.size} 张")
```

## 参数

`FloatingTools`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `tools` | 有哪些工具 | 必填 |
| `modifier` | 位置在这里给 | `Modifier` |
| `vertical` | 竖着放 | `false` |
| `visible` | 是否显示 | `true` |
| `title` | 图标前的一句话，横着放时有效 | `null` |

`FloatingTool`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `icon` / `label` / `onClick` | 图标 / 名称 / 点了做什么 | 必填 |
| `on` | 开着：图标换成 `tint`，底下衬一块淡底 | `false` |
| `busy` | 正在做：图标换成转圈，点了没有反应 | `false` |
| `enabled` | 能不能点 | `true` |
| `dot` | 右上角的红点 | `false` |
| `tint` | 开着时的颜色 | 主题色 |
