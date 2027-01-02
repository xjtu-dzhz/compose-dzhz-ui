---
title: 鼠标和键盘
order: 5
---

# 鼠标和键盘

控件支持触屏和指针两种输入模式。桌面和网页默认使用指针，安卓、iOS 和鸿蒙默认使用触屏。指针模式支持更多键鼠操作，动画更短，同时保留触摸操作。

鸿蒙展示应用会监听鼠标、触控板和完整键盘的连接状态，再通过 `OhosWindowEnvironment.pointer` 通知主题。接入方式见[鸿蒙宿主示例](./getting-started.md)。显式传给 `DzhzTheme` 的 `inputProfile` 优先。

## 选择哪一档

`DzhzTheme` 按平台选好，需要时自己指定：

```kotlin
DzhzTheme(inputProfile = InputProfile.Pointer) { App() }
```

在自己的控件里读当前这一档：

```kotlin
val profile = LocalInputProfile.current

if (profile.isPointer) RefreshButton()
tween<Float>(profile.motionMs(320))
```

`motionMs` 传触屏的时长，指针档返回一半。

## 右键等于长按

能长按的地方用 `appCombinedClickable` 代替 `combinedClickable`，参数相同。指针档下点右键会执行 `onLongClick`，一层套一层时由最里面的接收。

```kotlin
Row(Modifier.appCombinedClickable(onClick = { open() }, onLongClick = { showMenu() }))
```

只要右键、并且要知道点在哪里时，用 `onSecondaryClick`：

```kotlin
Box(Modifier.onSecondaryClick { position -> showMenuAt(position) })
```

它在按键抬起时执行，触屏档不响应。

## 快捷键

| 按键 | 作用 | 由谁提供 |
| --- | --- | --- |
| F5、Ctrl+R、Command+R | 刷新 | [DropRefresh](/components/drop-refresh) |
| ← → | 切换标签页 | `AppTabPager` |
| 方向键、Home、End、PageUp、PageDown、回车 | 选日期 | [AppDatePickerDialog](/components/date-picker) |

光标在输入框里时，按键先归输入框。看不见的页面不响应。刷新和翻页的快捷键需要外面有 `DzhzTheme`，并且处于指针档。

自己放 `HorizontalPager` 时，用 `HorizontalArrowKeys` 接上左右方向键。返回 `false` 表示没有用掉，按键会继续往外传：

```kotlin
HorizontalArrowKeys { step ->
    val target = page + step
    (target in 0 until count).also { if (it) scope.launch { pager.animateScrollToPage(target) } }
}
```

## 刷新

鼠标拖不动列表，所以在 `PageScaffold` 里放了 `DropRefresh` 的页面，顶栏右侧会自动多一颗刷新按钮。不在骨架里的，需要自己提供入口。

## 滚轮缩放

按住 Ctrl（macOS 为 Command）滚动滚轮等于双指缩放，[ZoomableBox](/components/zoomable-box) 已经带上。自己的内容用 `onWheelZoom`：

```kotlin
Modifier.onWheelZoom { center, factor -> zoomAround(center, factor) }
```

`center` 是指针的位置，`factor` 是这一下的倍率，大于 1 是放大。不按 Ctrl 的滚轮留给页面滚动。

## 悬停

指针停留时，可以点的列表行和卡片会微微变色，自己的控件用 `clickable` 就有。`pressScale` 和 `pressHighlight` 也包含悬停的样子，但传入的 `MutableInteractionSource` 要接到 `clickable` 或 `hoverable` 上。

[图标按钮](/components/icon-button)和顶栏圆钮在指针停留半秒后写出图标的说明，触屏上长按也会出现。只有图标的其他控件用 `HoverTip` 包一层。

[SwipeActionRow](/components/swipe-action-row) 在指针停留时，直接在右侧显示滑动才能看到的操作。

## 拖动

- 鼠标拖动不会触发滑动返回和底栏换页，页面上要有返回按钮。
- 列表排序用 `detectReorderDragGestures`：手指要先长按，鼠标按住移动 4dp 就开始拖。`pointer` 传 `LocalInputProfile.current.isPointer`。
