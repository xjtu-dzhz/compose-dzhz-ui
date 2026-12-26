---
title: 逐字出现
group: motion
order: 6
---

# 逐字出现 StreamingText、BlurReveal

边生成边显示的文字。按长短分三种：一行状态用 `StreamingText`，一两句完整的话用 `BlurRevealText`，长的回答用 `blurReveal`。

<Demo id="streaming-text" :height="380" />

## 一行状态

```kotlin
StreamingText("正在查周末的天气…")
```

字按稳定的节奏一个个飞进来，哪怕一次收到一大段。传目前收到的全部文字，不是新增的部分；中间改了会从改动处重来。它只显示一行，放不下时留着最新的，左边淡出。

## 一两句话

```kotlin
BlurRevealText("早上好，今天适合出门。")
```

整段由糊变清地出现，换了文字会重新来一遍。

## 长的回答

新来的字由糊变清，前面的不动。先建一个队列，每一段取自己的一行，然后把 `onTextLayout` 和 `blurReveal` 都挂上：

```kotlin
val queue = rememberRevealQueue(active = generating)
val line = queue.rememberLine(0)

Text(answer, Modifier.fillMaxWidth().blurReveal(line), onTextLayout = line::onTextLayout)
```

分成几段的，按阅读顺序给序号 `0`、`1`、`2`，上一段放完才轮到下一段。`blurReveal` 后面不能再接 `padding`。代码、表格这类整块出现的用 `Modifier.revealBlock(queue, index)`。

`active` 在生成结束时改成 `false`，还没放完的字会接着放完。列表滚回来时不想重演，用 `settledBlocks` 说明已经有几段。

## 参数

`StreamingText`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 目前收到的全部文字 | 必填 |
| `animateFirst` | 第一次显示时已有的字也飞进来 | `true` |
| `onSettled` | 目前这些字都落定了 | 空 |

`rememberRevealQueue`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `active` | 新来的字要不要演 | 必填 |
| `settledBlocks` | 第一次显示时直接清楚的段数 | `0` |
