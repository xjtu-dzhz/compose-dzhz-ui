---
title: 欢迎过场
group: overlay
order: 8
---

# 欢迎过场 WelcomeVeil

更新大版本后第一次打开时的全屏过场：光从中心漫开，浮出应用名、版本号和几句话，最后收进页面上的一张卡片里。

<Demo id="welcome-veil" :height="620" />

## 用法

```kotlin
var card by remember { mutableStateOf<Rect?>(null) }

NewsCard(Modifier.onGloballyPositioned { card = it.boundsInWindow() })

WelcomeVeil(
    show = firstOpen,
    title = "手帐",
    version = "3.0",
    lines = listOf("照片和文字排在同一页", "地图上能看到去过的地方"),
    onEntered = { firstOpen = false },
    into = { card },
)
```

是不是第一次打开由应用判断，并在 `onEntered` 里记下来。只在大版本用，平常的小更新不要放。

要在 `GlassWindow` 或 `OverlayHost` 里面使用。

## 进入页面

轻触任何地方、按系统返回都会立刻进入，不用等动画。不碰它，大约 5 秒后自己进入。

`into` 返回卡片在窗口里的位置，光收到那里。返回 `null`，或者卡片不在屏幕上，就在原地淡掉。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `show` | 显不显示 | 必填 |
| `title` | 应用的名字 | 必填 |
| `version` | 版本号，用大字显示 | 必填 |
| `lines` | 版本号下面的几句话 | 必填 |
| `onEntered` | 已经进入页面，把 `show` 改成 `false` | 必填 |
| `into` | 收进哪张卡片，窗口坐标 | 返回 `null` |
| `intoCorner` | 那张卡片的圆角 | `24.dp` |
