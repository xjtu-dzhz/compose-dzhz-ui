---
title: 卡片到详情
group: motion
order: 5
---

# 卡片到详情 SharedAnimatedContent

列表里的一张卡片长成一整页，封面、标题各自飞到新的位置，返回时缩回去。用在同一个页面里的列表和详情之间。

<Demo id="shared-element" :height="620" finger />

## 用法

外面用 `SharedAnimatedContent` 切换，两边对应的东西挂同一个 `key`：

```kotlin
var open by remember { mutableStateOf<Trip?>(null) }

SharedAnimatedContent(open, Modifier.fillMaxSize(), onBack = if (open == null) null else ({ open = null })) { trip ->
    if (trip == null) Column {
        for (each in trips) Box(
            Modifier.fillMaxWidth().sharedContainer(each.id, shape, Alignment.TopCenter)
                .clip(shape).background(LayerColors.card).clickable { open = each },
        ) { Text(each.title, Modifier.sharedText("${each.id}/title")) }
    } else Column(Modifier.fillMaxSize().sharedPage(trip.id, 26.dp).background(DzhzTheme.colors.page)) {
        Text(trip.title, Modifier.sharedText("${trip.id}/title"), fontSize = 28.sp)
    }
}
```

卡片挂 `sharedContainer`，页面最外层挂 `sharedPage`，两者同键。这几个修饰符要写在 `clip`、`background` 前面。

列表的滚动位置在 `SharedAnimatedContent` 外面 `remember`，返回时才停在原处。

## 挂哪个

| 修饰符 | 用在 |
| --- | --- |
| `sharedContainer` | 外框变大变小，里面的内容淡入淡出：卡片、色块、封面 |
| `sharedPage` | 由卡片长成的那一整页，挂在最外层 |
| `sharedText` | 标题；按缩放过渡，途中不重新换行 |
| `sharedElementOf` | 两边一模一样、只是位置和大小不同的：头像、图标 |
| `sharedReveal` | 两行摘要展开成全文；字不缩放，只有露出的高度在变 |
| `sharedBottomBar` | 详情页底部的常驻栏，转场中不会被盖住 |

不在 `SharedAnimatedContent` 里面时，它们什么都不做，同一个控件可以放心用在别处。

## 返回

有上一级时把返回的动作交给 `onBack`，没有时给 `null`。返回手势拉着时整页跟手缩一截，松手才退回。

它只管同一个 `SharedAnimatedContent` 里的内容，不能跨导航页面。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `targetState` | 现在显示哪一个 | 必填 |
| `transitionSpec` | 其余内容怎么过渡 | `sharedFade()` |
| `contentAlignment` | 两份大小不同时靠哪边 | `Alignment.TopStart` |
| `contentKey` | 相同就不演转场 | 状态本身 |
| `onBack` | 返回时做什么；`null` 不接管 | `null` |
