---
title: 数字滚动
group: motion
order: 4
---

# 数字滚动 RollText

一行会自己比对的字：句子里的数变了，只有变了的那几位滚过去，其余的字不动。话本身变了，整句由糊变清地换。月份、件数、点赞数用它。

<Demo id="roll-text" :height="380" />

## 用法

```kotlin
RollText("还剩 $left 件")
```

直接传新的整句就行，不用拆开数字和文字。变大往上滚，变小往下滚，由从左往右第一个不同的数决定。多出一位时，后面的字让开。

读屏念的是完整的一句。

## 一直在跳的数

下载百分比、倒计时这类每秒变很多次的，把 `rollLast` 设成 `false`：最末一位直接换，十位以上才滚。

```kotlin
RollText("$percent%", rollLast = false)
```

## 从旧数涨到新数

余额、总分要看到数字一路涨上去时，用 `RollingNumberText`。它中间显示的是经过的每个值，格式由 `format` 定：

```kotlin
RollingNumberText(balance, format = { formatMoney(it) })
```

第一次出现时从 0 开始涨。

## 参数

`RollText`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 整句话 | 必填 |
| `color` / `fontSize` / `fontWeight` | 覆盖 `style` 里的对应项 | 跟随 `style` |
| `style` | 文字样式 | `DzhzTheme.type.body` |
| `rollLast` | 最末一位也滚 | `true` |

`RollingNumberText`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` | 目标值 | 必填 |
| `format` | 把当前值变成文字 | 必填 |
| `durationMillis` | 走多久 | `500` |
