---
title: 设置行
group: lists
order: 1
---

# 设置行 SettingsCard

一张圆角卡片，里面一行一项：开关、跳转、下拉单选。标题、说明、图标的位置和行高已经排好。

<Demo id="settings" :height="440" />

## 用法

```kotlin
SmallTitle("提醒")
SettingsCard {
    SwitchPreference("到期提醒", checked = remind, onCheckedChange = { remind = it }, summary = "到期前一小时通知")
    AppDropdownPreference("排序方式", items = names, selectedIndex = sort, onSelectedIndexChange = { sort = it })
    ArrowPreference("个人资料", onClick = { openProfile() })
}
```

`SmallTitle` 是卡片上方的分组标题。`SettingsCard` 自带左右 16dp 的外边距，直接放进通栏的一列里。

## 分隔线

`SettingsCard` 把每个直接子项当作一行，行与行之间自动画线，从文字起点开始。不要自己再插分隔线；几行外面多包一层 `Column` 会被当成一行，中间没有线。

## 前置图标

`startAction` 放图标，用 `SettingsIcon` 尺寸和间距才对得上分隔线。

```kotlin
ArrowPreference("个人资料", { openProfile() }, startAction = { SettingsIcon(SoftIcons.Person.duo, color) })
```

## 等结果的开关

要等服务器确认的开关给 `loading`：等待期间整行和开关都点不动，拿到结果再改 `checked`。

```kotlin
SwitchPreference("自动备份", backup, { requestBackup(it) }, loading = saving)
```

## 参数

三种行共有：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 标题，一行 | 必填 |
| `summary` | 标题下的说明，最多两行 | `null` |
| `startAction` | 左边的图标 | `null` |
| `enabled` | 能不能点 | `true` |

各自的：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `ArrowPreference` 的 `onClick` | 点整行做什么 | 必填 |
| `SwitchPreference` 的 `checked` / `onCheckedChange` | 开没开、点了以后 | 必填 |
| `SwitchPreference` 的 `loading` | 正在等结果 | `false` |
| `AppDropdownPreference` 的 `items` / `selectedIndex` | 选项、选中第几个 | 必填 |
| `AppDropdownPreference` 的 `onSelectedIndexChange` | 选了哪个，菜单自己收起 | 必填 |

右边要放别的内容时用 `PreferenceItem`，它多出 `value`、`showChevron`、`trailing`，`onClick` 不给就点不动。
