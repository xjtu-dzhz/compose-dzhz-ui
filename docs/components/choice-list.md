---
title: 问卷选项
group: controls
order: 12
---

# 问卷选项 ChoiceList

投票、问卷里的一题：每个选项一张卡片，文字长了自动折行。可以单选或多选，也可以让人自己填一项「其他」。

<Demo id="choice-list" :height="500" />

## 用法

```kotlin
val options = listOf("爬山", "看展", "在家做饭")
val state = rememberChoiceState(key = question.id, options, multiple = false)

ChoiceList(state, options, allowOther = true)
PillButton("提交", { submit(state.answers) }, enabled = state.answers.isNotEmpty() && !state.otherMissing)
```

`key` 是这一题的身份，换了题就换一个，选择会重新开始。选项或单选、多选变了，也要跟着换 `key`。

## 答案

`state.answers` 是要提交的内容：选中的选项按原来的顺序，最后是自己填的那项。

- 单选时再点一次已选中的选项会取消，此时 `answers` 为空。
- 勾了「其他」却没有填字，`otherMissing` 为 `true`，应当不让提交。
- 自己填的内容里，顿号会换成逗号，方便用顿号把几项连成一句。

改以前提交过的答案时传 `previous`；里面不属于选项的那条会填进「其他」。

## 单独一张

只要卡片、状态自己管时用 `ChoiceTile`：

```kotlin
ChoiceTile("爬山", selected = picked, multiple = false, onClick = { picked = !picked })
```

扫一眼就能选的短选项用[选项组](/components/option-group)，合成一张卡，不要一项一张地叠起来。

## 参数

`rememberChoiceState`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `key` | 这一题的身份 | 必填 |
| `options` | 全部选项 | 必填 |
| `multiple` | 能不能多选 | 必填 |
| `previous` | 以前的答案 | 空 |

`ChoiceList`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | 上面得到的状态 | 必填 |
| `options` | 全部选项，和 `state` 用同一份 | 必填 |
| `allowOther` | 最后加一项「其他」，选中后展开输入框 | 必填 |
