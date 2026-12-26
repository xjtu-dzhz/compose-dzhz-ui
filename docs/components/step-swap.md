---
title: 上一步、下一步
group: motion
order: 2
---

# 上一步、下一步 StepSwap

同一件事里前后两步的切换。往前走，这一步缩小、退到后面，下一步从近处落下来；往回走反过来。两步高矮不一样时高度跟着过渡。引导、分步填表用它。

<Demo id="step-swap" :height="380" />

## 用法

```kotlin
var step by remember { mutableIntStateOf(0) }
var forward by remember { mutableStateOf(true) }

StepSwap(step, forward = forward) { shown ->
    when (shown) {
        0 -> PlaceStep()
        else -> NightsStep()
    }
}
```

改 `step` 的同时把 `forward` 设成这次的方向。

## 右滑退回

给了 `previous` 就能右滑退回，画面跟手，没滑够会弹回。滑够以后调 `onBack`，在里面把 `step` 换成上一步、`forward` 设成 `false`：

```kotlin
StepSwap(
    step, forward = forward,
    previous = (step - 1).takeIf { it >= 0 },
    onBack = { forward = false; step -= 1 },
) { shown -> StepContent(shown) }
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `step` | 现在是哪一步，不能为 `null` | 必填 |
| `forward` | 这次是往前走 | `true` |
| `previous` | 右滑能退到哪一步；`null` 不能滑 | `null` |
| `onBack` | 右滑够了、松了手 | 空 |
| `align` | 两步大小不同时靠哪边对齐 | `Alignment.TopCenter` |
