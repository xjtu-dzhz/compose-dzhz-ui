---
title: 动效
order: 7
---

# 动效

自己写控件和页面时照这几条来，才和库里的控件快慢一致，也不会让页面白白重画。

## 只在绘制时读动画值

动画值在 `graphicsLayer { }`、`drawBehind { }` 里读，每一帧只重画这一块，不重组。写成 `State<Float>` 或 `() -> Float` 往下传，不要在组合里用 `by` 取出来。

```kotlin
val shown = animateFloatAsState(if (open) 1f else 0f)

Box(Modifier.graphicsLayer { alpha = shown.value })
```

库里收 `() -> Float` 的参数都是这个意思，比如 `PillButton` 的 `progress`、`SilkLight` 的 `bloom`。

## 弹簧

跟着手指走、会被打断的动画用弹簧，松手时带上手指的速度。`responseSpring` 按阻尼比和周期（秒）来写：

```kotlin
offset.animateTo(0f, responseSpring(damping = 1f, response = 0.35f), initialVelocity = velocity)
```

`damping` 为 1 时不会冲过头，`response` 越小越快。值的单位是像素时，把第三个参数 `threshold` 放大到 `0.5f` 左右，免得走完以后还在算看不见的差别。

## 曲线

按进度算透明度、模糊、大小时用这几条，不要拿它们控制时间：

| 函数 | 作用 |
| --- | --- |
| `smooth(t)` | 两头缓、中间快，越界按两头算 |
| `smoother(t)` | 两头更缓 |
| `ramp(t, from, to)` | 进度从 `from` 走到 `to` 这一段里，从 0 到 1 |

`ramp` 用来错开几样东西的先后，`from` 可以比 `to` 大：

```kotlin
Modifier.graphicsLayer {
    val t = progress.value
    alpha = ramp(t, 0.2f, 0.7f)
    scaleX = 0.96f + 0.04f * smooth(t)
}
```

按固定时长走的动画，弹出和放大用 `AppDecelerate`，页面内自己做的滑入用 `AppPageMotion` 的时长和曲线。

## 入场

`Modifier.enterOnce()` 让一块内容从下方淡入，只演一次：

```kotlin
SolidCard(Modifier.enterOnce().fillMaxWidth()) { … }
```

先后按它在屏幕上的高度排，不用给序号。只有第一屏会演，滚动中才出现的直接就位，返回页面也不重演。整页转场时 `LocalEnterAnimations` 会关掉它，免得控件和页面各走各的。

图表、进度条这类「揭开」的用 `rememberRevealProgress(key)`，`key` 变了才重演。

## 系统的动画时长

系统里可以调慢、关掉动画，苹果和网页另有「减弱动态效果」。`tween`、`spring`、`Animatable` 已经跟着走，不用管。

自己按真实时间推进的动画要折算一下：

| | |
| --- | --- |
| `SystemMotion.scale` | 1 是正常，2 是慢一倍，0 是关掉 |
| `SystemMotion.scaled(seconds)` | 过渡动画：真实经过的秒数折成动画时间 |
| `SystemMotion.loopRate` | 常驻循环每秒推进几秒，关掉动画时是 0 |
| `SystemMotion.reduced` | 系统要求减少动画 |

应用自己的「简化光效」开关在 `DzhzTheme` 外面给 `LocalReducedEffects`。打开以后，装饰性的背景动画停下，[逐字出现](/components/streaming-text)、[明暗切换](/components/theme-reveal)、[隐私遮罩](/components/privacy-veil) 不再用模糊和着色器；系统要求减少动画时它自动为 `true`。

```kotlin
CompositionLocalProvider(LocalReducedEffects provides simple) {
    DzhzTheme { … }
}
```

## 常驻动画什么时候停

一直在动的东西用 `rememberAmbientSeconds` 取时间，不要用无限动画。它约每秒推进 30 次，遇到下面这些情况会停，回来接着走：

- 页面被盖住，或不是底栏当前那一格；
- 正在转场；
- 应用不在前台；
- 系统关掉了动画；
- 开了减少动画，而且 `decorative` 是 `true`。

页面看不看得见由 `LocalPageVisible` 说明。`PageHost` 和 `TabPageHost` 会给出它，自己写页面容器时也要给。

动态背景只留给少见的时刻，天天看的页面用静止的，或者像 `HeroMesh` 那样动几秒就停。放在玻璃顶栏、底栏后面的尤其要停：背后一动，玻璃就得跟着重新取样。

用到这些规则的控件：[由糊变清](/components/soft-swap)、[网格渐变](/components/mesh-background)、[流光](/components/silk-light)。
