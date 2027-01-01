---
title: 页面转场
group: page
order: 3
---

# 页面转场 PageHost

管整个应用的页面。从卡片打开的页面由那张卡片长大，返回时收回去；不是从卡片打开的，从右侧滑入。

<Demo id="page-host" :height="620" finger />

## 用法

每一页实现 `PageRoute`，`id` 用来对上点开的卡片和打开的页面，同一页要始终相同。

```kotlin
sealed class Screen(override val id: String) : PageRoute {
    data object Album : Screen("album")
    data class Place(val index: Int) : Screen("place/$index")
}

val stack = remember { navBackStackOf(Screen.Album) }

fun open(to: Screen) {
    ExpandOrigins.onPush(to, aboveRoot = stack.size == 1)
    stack.add(to)
}
fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

PageHost(stack, ::back) { expand ->
    rootPage<Screen.Album>(stack) { Album(::open) }
    page<Screen.Place>(expand(Screen.Place::class)) { route -> Place(route.index, ::back) }
}
```

栈底一页用 `rootPage`，其余用 `page`。每次压栈前都要调 `ExpandOrigins.onPush`，它决定这一次用不用卡片的位置。

## 从卡片长大

```kotlin
val zoom = rememberZoomOrigin(26.dp)

Box(
    Modifier
        .then(zoom.modifier)
        .clip(RoundedCornerShape(26.dp))
        .clickable { zoom.open(route) { open(route) } },
) { … }
```

- `zoom.modifier` 放在裁切和底色之前，圆角和卡片自己的一致。
- 圆形按钮给 `round = true`。
- 返回时按卡片此刻的位置收，列表滚动过也能落准。
- 返回的卡片接近原位时，就可以点开下一张，不必等它停稳。
- 起点按页面类型记，一种页面同时只记一个。从一页再打开同一类型的页，前一页返回时会改为平移。

## 返回

在页面里从左往右滑就是返回，跟着手指走，没滑够会弹回。横滑先给页面里的内容，没人要才算返回；鼠标拖动不算。某一页自己要横滑时，用 `canSwipeBack` 关掉。

信号和返回的顺序见[导航指南](/guide/navigation)。

## 参数

`PageHost`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `backStack` | 页面栈，用 `navBackStackOf` 建 | 必填 |
| `onBack` | 退一页 | 必填 |
| `screenCornerPx` | 屏幕圆角，单位像素 | `0f` |
| `canSwipeBack` | 当前页能不能在页内右滑返回 | `{ true }` |
| `pages` | 登记页面 | 必填 |

`page`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `transition` | 用 `expand(页面::class)` | 必填 |
| `behind` | 没用骨架的页面往后退时露出的底色；用了骨架的露出骨架自己的底 | 主题的 `surface` |
| `background` | 铺满、不跟着往后退的背景 | 空 |

`rememberZoomOrigin`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `corner` / `shape` | 圆角，或整个形状 | 矩形 |
| `round` | 是不是圆形按钮 | `false` |
| `face` | 转场时画的卡面；不给就画卡片当时的画面 | `null` |
