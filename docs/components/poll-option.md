---
title: 投票选项
group: controls
order: 15
---

# 投票选项 PollOption

投票里的一项。没投时是一格选项，投完后票数从左边铺开，百分比滚出来。

<Demo id="poll-option" :height="420" />

## 用法

```kotlin
for ((i, option) in poll.options.withIndex()) PollOption(
    option.text, selected = i == mine, onClick = { vote(i) },
    share = if (mine < 0) null else option.share,
)
```

`share` 给 `null` 就不显示结果，可以做成投了才能看。自己投的那项有一个对勾，颜色也不一样。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 选项 | 必填 |
| `selected` | 投的是不是它 | 必填 |
| `onClick` | 投它 | 必填 |
| `share` | 占多少，0 到 1 | `null` |
| `enabled` | 还能不能投 | `true` |
