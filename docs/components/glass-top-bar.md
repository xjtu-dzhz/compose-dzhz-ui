---
title: 玻璃顶栏
group: glass
order: 2
---

# 玻璃顶栏

停在顶部时没有底色，正文滚到下面才渐渐起雾。右上角的圆钮也是玻璃，按下会微缩、跟着手指走。

<Demo id="glass-top-bar" :height="600" finger />

## 用法

[页面骨架](/components/page-scaffold)已经带着玻璃顶栏，采样和留白都配好了，不用单独搭。按钮写进 `actions`：

```kotlin
PageScaffold("风景", scrollBehavior = bar, actions = {
    GlassToolbarActionButton({ like() }) { Icon(SoftIcons.Heart.solid, "喜欢") }
    GlassToolbarTextButton("保存", { save() })
}) { padding -> … }
```

`GlassToolbarActionButton` 是 40dp 的圆钮，点击范围 48dp。`GlassToolbarTextButton` 是放文字的胶囊，给「保存」「发布」这类操作。

## 带菜单的按钮

[`GlassIconMenu`](/components/icon-menu) 的菜单从圆钮长出来，收起时缩回去：

```kotlin
GlassIconMenu(open, { open = it }, icon = { Icon(SoftIcons.MoreVertical.outline, "更多") }) {
    option("按时间", selected = byTime) { byTime = true }
    divider()
    option("删除", danger = true) { delete() }
}
```

选了一项菜单会自己收起。这一段不是可组合函数，要翻译的文字先在外面取好。

## 不用骨架时

自己排页面时用 `GlassTopAppBar`，采样源和留白都要接上：

```kotlin
val glass = rememberPageGlass()
val bar = rememberGlassTopAppBarScrollBehavior()

AppPageScaffold(topBar = { GlassTopAppBar("风景", glass, bar, onBack = { back() }) }) { padding ->
    val top = padding.glassTop(glass)
    Box(
        Modifier.fillMaxSize()
            .padding(padding.withoutTop(glass))
            .glassSource(glass)
            .nestedScroll(bar.nestedScrollConnection),
    ) { LazyColumn(state = rememberReportedLazyListState(bar), contentPadding = PaddingValues(top = top)) { … } }
}
```

`glassSource` 只挂在正文上，不能连顶栏一起包进去。

版式不是标题栏时，用 `FadingBarSurface` 铺出同样的玻璃底，里面的圆钮会自动从它取样。圆钮不在任何玻璃底上时是实底的。

## 参数

`GlassToolbarActionButton`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `onClick` | 点了做什么 | 必填 |
| `enabled` | 不可用时图标变淡 | `true` |
| `content` | 图标 | 必填 |

`GlassIconMenu`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `expanded` / `onExpandedChange` | 开没开、请求开关 | 必填 |
| `icon` | 按钮里的图标 | 必填 |
| `content` | 菜单项：`option`、`check`、`submenu`、`divider` | 必填 |
