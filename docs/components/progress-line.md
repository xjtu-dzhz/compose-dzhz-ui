---
title: 长条进度
group: feedback
order: 3
---

# 长条进度 ProgressLine

一根圆头的长条，表示下载、上传或用量走到了哪里。进度一格一格地来，画面上也是匀速前进。

<Demo id="progress-line" :height="320" />

## 用法

```kotlin
ProgressLine(progress = downloaded / total)
```

宽度占满。`progress` 传 `null` 表示还不知道总量，一小段来回走；知道以后从那一段接着长，不会跳。

## 正在传输和暂停

```kotlin
ProgressLine(progress, flowing = true, paused = paused)
```

`flowing` 用在下载、上传上，走完的部分隔一会儿滑过一道光。`paused` 时光停下，颜色变灰。用量、完成度这类静止的进度都不需要给。

## 走满以后

`whenDone` 决定收尾方式：

| 值 | 效果 |
| --- | --- |
| `LineEnd.Stay` | 留着一整条 |
| `LineEnd.Tick` | 两头收拢，折成一个对勾并停住 |
| `LineEnd.Leave` | 折成对勾，停一下，再连同高度一起收起 |

折成对勾时高度会从 6dp 长到 20dp。不希望下面的内容移动时，外面放一个固定高度的 `Box`。进度回到 1 以下时，长条会重新展开。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `progress` | 0 到 1；`null` 表示未知 | 必填 |
| `height` | 粗细 | `6.dp` |
| `color` | 颜色 | 主题色 |
| `flowing` | 正在传输 | `false` |
| `paused` | 已暂停 | `false` |
| `whenDone` | 走满以后 | `LineEnd.Stay` |
