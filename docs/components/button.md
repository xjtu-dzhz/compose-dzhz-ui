---
title: 按钮
group: controls
order: 1
---

# 按钮 PillButton

整条胶囊的大按钮。按下微缩，手指在上面滑时跟着被拉扯，光斑跟着手指走，松手弹回。

<Demo id="button" :height="380" />

## 用法

```kotlin
PillButton("保存", onClick = { save() }, Modifier.fillMaxWidth(), primary = true)
```

`primary` 是主色，`danger` 是红色，都不给是浅灰底。再加 `tonal` 会淡一档，给次一级的操作。一屏里主色按钮只放一颗。

## 提交中和完成

`phase` 跟着真实进展给，宽度始终不变；很快就完成的不会闪一下加载。

```kotlin
var phase by remember { mutableStateOf(ButtonPhase.Idle) }

PillButton("提交", { phase = ButtonPhase.Busy; send() }, primary = true, phase = phase)
```

知道进度时再给 `progress`，按钮会从左往右填满。

一排有几个按钮时，只给点的那一个 `Busy`，其余的给 `enabled = false`。

## 按住确认

无法撤销的操作用它：按住从左填满才执行，提前松手退回。文字要写明「按住」。

```kotlin
PillButton("按住删除", { delete() }, danger = true, holdToConfirm = true)
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 按钮上的字；要自己排图标时用带 `content` 的那个 | 必填 |
| `onClick` | 点了做什么；`holdToConfirm` 时是按满以后 | 必填 |
| `primary` / `danger` / `tonal` | 主色 / 红色 / 淡一档 | `false` |
| `enabled` | 能不能点 | `true` |
| `phase` | `Idle`、`Busy`、`Done` | `Idle` |
| `progress` | 走了多少，0 到 1；只在 `Busy` 时看 | `null` |
| `busyText` / `doneText` | 提交中、完成时的字 | 跟随 `LocalUiWords` |
| `holdToConfirm` | 按住才执行 | `false` |
