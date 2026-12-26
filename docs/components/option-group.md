---
title: 选项组
group: controls
order: 13
---

# 选项组 AppOptionGroup

对话框、面板里的一组选项。`AppOptionGroup` 是一张圆角卡片，里面放几行 `AppCheckRow`。

<Demo id="option-group" :height="360" />

## 用法

```kotlin
AppOptionGroup {
    notices.forEach { notice ->
        AppCheckRow(notice.name, selected = notice in on, onClick = { toggle(notice) })
    }
}
```

选中的那行文字变成主题色，右边出现对勾。卡片的颜色比页面和面板的底亮一级，两层分得开。

卡片里不限于 `AppCheckRow`，也可以放自己的行，例如文字加[单选](/components/radio)或[开关](/components/switch)。

选项是整句话、或者要能自己填，用[问卷选项](/components/choice-list)。

## 参数

`AppCheckRow`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 文字，长了折行 | 必填 |
| `selected` | 是否选中 | 必填 |
| `onClick` | 点了做什么 | 必填 |
