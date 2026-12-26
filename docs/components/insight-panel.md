---
title: 生成结果
group: lists
order: 9
---

# 生成结果 InsightPanel

给「填条件、生成、看结果」这类内容用的一块版面：头部有标题和状态，中间是条件和输入，下面是结果。等待、重新生成时的样子已经处理好。

<Demo id="insight-panel" :height="640" />

## 用法

```kotlin
InsightPanel(
    title = "周末去哪",
    status = if (busy) "正在整理…" else "找到 3 个去处",
    busy = busy,
    onRefresh = { generate() },
    controls = {
        InsightComposer(question, { question = it }, placeholder = "例如：不想开车", onSubmit = { generate() }, busy = busy)
    },
    content = if (result == null) null else ({
        InsightSummary(result.summary)
        InsightList(result.places) { ListRow(it.name, note = it.reason) }
    }),
)
```

它只有内容，没有底色和边距，放在页面或面板里都行。

## 三种状态

- 还没有结果：`content` 给 `null`，只有头部和条件。
- 第一次生成：`busy` 为真、`content` 仍是 `null`，下面显示骨架。
- 重新生成：`busy` 为真、`content` 还在，旧结果变淡并且不接触摸，直到换成新的。

`busy` 期间不显示重新生成和主按钮。

## 配套的零件

| 名字 | 用处 |
| --- | --- |
| `InsightContextLine` | 一句话说明当前条件；给了 `filters` 就多出「调整」，原地展开筛选 |
| `InsightChipFlow` | 会折行的一组筛选项 |
| `InsightComposer` | 输入框和发送键；`suggestions` 在空着时给出可点的例子 |
| `InsightToken` | 放进输入框 `leading` 的标记，例如日期 |
| `InsightSummary` | 结果的一句总括 |
| `InsightList` | 结果列表，每行用[列表行](/components/grouped-list) |
| `InsightIconAction` | 行尾的图标操作，`done` 后变成对勾 |
| `InsightTip` / `InsightHint` | 一句提醒 / 一句灰字说明 |

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 标题 | 必填 |
| `status` | 标题下的一行小字 | `""` |
| `busy` | 正在生成 | `false` |
| `onRefresh` | 重新生成；`null` 不显示按钮 | `null` |
| `trailing` | 头部最右边的内容 | `null` |
| `controls` | 条件和输入 | `null` |
| `primary` | 结果右下角的主按钮 | `null` |
| `content` | 结果；还没有时给 `null` | 必填 |
