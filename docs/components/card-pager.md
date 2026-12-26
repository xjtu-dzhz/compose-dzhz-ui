---
title: 翻页卡片
group: lists
order: 6
---

# 翻页卡片 CardPager

卡片不动，左右滑只换里面的内容，下面一排圆点跟着走。适合功能介绍这类一页说一件事的内容。要紧的信息放在第一页。

<Demo id="card-pager" :height="380" finger />

## 用法

```kotlin
CardPager(pageCount = 3, height = 210.dp) { index ->
    IntroPage(index)
}
```

`height` 是内容区的高度，各页一样高，翻页时卡片不会变形。只有一页时不显示圆点。

## 用代码翻页

自己建一份 `PagerState` 传进去：

```kotlin
val state = rememberPagerState { 3 }
val scope = rememberCoroutineScope()

CardPager(3, 210.dp, state = state) { index -> IntroPage(index) }
PillButton("下一页", { scope.launch { state.animateScrollToPage(state.currentPage + 1) } })
```

## 单独用圆点

`PageDots` 可以配自己的翻页容器。点当前圆点的左右两侧各翻一页，按住横着拖可以快速翻。

```kotlin
PageDots(
    pageCount = 3,
    position = { state.currentPage + state.currentPageOffsetFraction },
    onPage = { page, dragging ->
        scope.launch { if (dragging) state.scrollToPage(page) else state.animateScrollToPage(page) }
    },
)
```

## 参数

`CardPager`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `pageCount` | 一共几页 | 必填 |
| `height` | 内容区高度 | 必填 |
| `state` | 翻到哪一页 | `rememberPagerState` |
| `containerColor` | 卡片底色 | `LayerColors.card` |
| `page` | 画第几页，内容居中 | 必填 |

`PageDots`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `pageCount` | 一共几页 | 必填 |
| `position` | 此刻翻到哪，可以是小数 | 必填 |
| `onPage` | 要去哪一页，以及是不是正在拖 | 必填 |
