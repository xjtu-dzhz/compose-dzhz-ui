---
title: 选项组
group: controls
order: 13
---

# 选项组 AppOptionGroup

一组扫一眼就能选的选项，用在页面、对话框和面板里。`AppOptionGroup` 是一张圆角卡片，里面放几行 `AppCheckRow`。

<Demo id="option-group" :height="620" />

## 用法

```kotlin
AppOptionGroup {
    notices.forEach { notice ->
        AppCheckRow(notice.name, selected = notice in on) { toggle(notice) }
    }
}
```

选中的那行文字变成主题色，右边出现对勾。卡片的颜色比页面和面板的底亮一级，两层分得开。

卡片里不限于 `AppCheckRow`，也可以放自己的行，例如文字加[单选](/components/radio)或[开关](/components/switch)。

每一项都要停下来读一段话，或者要能自己填，用[问卷选项](/components/choice-list)。

## 只能选一项

`multiple` 传 `false`，卡片加上 `selectableGroup()`，读屏就会念成单选。文字下面可以带一句说明。

```kotlin
AppOptionGroup(Modifier.selectableGroup()) {
    calendars.forEach { calendar ->
        AppCheckRow(calendar.name, calendar == target, note = calendar.owner, multiple = false) { target = calendar }
    }
}
```

## 单独一句

删除前的「同时删除缓存」、提交前的「已经核对过」，只有一句话要勾选，用 `AppCheckLine`。勾选框在前，没有卡片底。

```kotlin
AppCheckLine("同时删除缓存", checked = wipe, onCheckedChange = { wipe = it })
```

## 参数

`AppCheckRow`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 文字，长了折行 | 必填 |
| `selected` | 是否选中 | 必填 |
| `note` | 文字下面一句说明 | `""` |
| `multiple` | 能选好几项；`false` 是只能选一项 | `true` |
| `enabled` | 能不能点；不能点时变淡 | `true` |
| `onClick` | 点了做什么 | 必填 |
