---
title: 由糊变清
group: motion
order: 1
---

# 由糊变清 SoftSwap

换掉一小块内容：旧的糊着淡掉，新的由糊变清，大小跟着过渡，不回弹。状态文字、骨架换成真内容都用它。

<Demo id="soft-swap" :height="300" />

## 用法

```kotlin
SoftSwap(status) { shown -> Text(shown) }
```

`state` 变了就换一次。内容要用参数里给的那个值，不要直接读外面的，否则退场的那一层也会变成新内容。

整页的长列表不要用：模糊要逐帧算一大片，用普通淡入就够。

## 出现和消失

单个东西的显示与隐藏用 `SoftAppear`，它会顺带让出、收回自己的高度：

```kotlin
SoftAppear(visible = saved) { Text("已保存") }
```

## 选哪个

- 句子里只有数字在变，用 [数字滚动](/components/roll-text)。
- 同一件事的上一步、下一步，用 [StepSwap](/components/step-swap)。
- 点标签后整块换掉，用 [AppSwitchContent](/components/switch-content)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | 变了就换内容 | 必填 |
| `align` | 新旧两份大小不同时靠哪边对齐 | `Alignment.Center` |
| `blur` | 最糊时的模糊半径 | `8.dp` |
| `content` | 按给的值画内容 | 必填 |

`SoftAppear` 的参数是 `visible`、`modifier`、`blur` 和 `content`。
