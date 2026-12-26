---
title: 底栏换页
group: page
order: 6
---

# 底栏换页 TabPageHost

底栏几个标签页的宿主。点底栏或左右滑换页，新旧两页各自缩一点、淡一点交接。

<Demo id="tab-page-host" :height="620" finger />

## 用法

```kotlin
val source = rememberGlassBarBackdrop()

Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalTabRoot provides true, LocalTabBottomPadding provides 100.dp) {
        TabPageHost(
            tabs.size, selected, { selected = it },
            source?.recordInto(Modifier) ?: Modifier,
        ) { index -> TabPage(index) }
    }
    CompositionLocalProvider(LocalGlassBarBackdrop provides source) {
        GlassBottomTabs(tabs, selected, { selected = it }, Modifier.align(Alignment.BottomCenter))
    }
}
```

- `LocalTabRoot` 为真时，页面里的 `PageScaffold` 不再让出底部的系统区域，返回键也不画。
- `LocalTabBottomPadding` 是底栏占的高度。列表的留白用 `tabContentPadding(padding.toPaddingValues())`，最后一项就不会被底栏挡住。

## 页面的状态

去过的页一直留着，换回来时滚动位置和输入都在。没去过的页在界面空闲时提前组合，其中的加载等副作用到真正切过去才开始；要提前加载的给 `prewarm`。

藏着的页不接触摸，`LocalPageVisible` 为假，见[导航指南](/guide/navigation)。

## 左右滑归谁

- 在顶栏上、屏幕两侧 72dp 以内起手，换页。
- 其他地方，页面里能横滑的内容优先，没人要才换页。
- 自己要横着拖的控件挂 `Modifier.ownsHorizontalDrag()`，换页不会抢。
- 按住超过长按时间再动不算，鼠标拖动也不算。

页面里的几栏内容用 `AppTabPager`，不要再套一层 `TabPageHost`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `pageCount` / `selected` | 共几页、当前第几页 | 必填 |
| `onSelect` | 滑到了哪一页 | 必填 |
| `animated` | 换页时有没有过渡，宽屏侧栏可以关掉 | `true` |
| `swipeEnabled` | 能不能左右滑 | 同 `animated` |
| `overWallpaper` | 页面后面铺着壁纸时打开，换页时不闪底色 | `false` |
| `canSelect` | 能不能滑到这一页 | `{ true }` |
| `prewarm` | 这一页要不要提前加载 | `{ false }` |
