---
title: 明暗切换
group: motion
order: 12
---

# 明暗切换 ThemeReveal

切换深浅色或主题色时，先留住旧画面，新的样子从手指按下的地方铺满整个窗口。

<Demo id="theme-reveal" :height="600" />

演示只换自己这一块的主题，不会改动整个网站的深浅色。应用里换的是最外面那一层 `DzhzTheme`，做法相同。

## 用法

把改主题的那一步放进 `ThemeReveal.change`：

```kotlin
var dark by remember { mutableStateOf(false) }

DzhzTheme(dark = dark) {
    GlassWindow(glass = true) {
        PillButton("切换明暗", { ThemeReveal.change { dark = !dark } })
    }
}
```

铺开的画面由 `GlassWindow` 提供。没有用 `GlassWindow` 时，自己在窗口外面包一层 `ThemeRevealHost`；两样都没有就直接换，没有过渡。

任何地方都可以调，不用把状态一路传下去。换主题以外的整窗变化也能用，比如换一套 [皮肤](/guide/skin)。

## 什么时候不演

- 改了设置但画面不会变，比如「浅色」改成「跟随系统」而系统正是浅色：传 `animate = false`。
- 系统关掉了动画：直接换。
- 跑不了着色器、开了减少动画：旧画面整个淡出，不从手指处铺开。

不是手点出来的切换（定时、跟随系统）传 `fromTouch = false`，从窗口中间铺开。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `fromTouch` | 从最近一次按下的地方铺开；`false` 从中间 | `true` |
| `animate` | `false` 直接换 | `true` |
| `change` | 真正改主题的那一步 | 必填 |
