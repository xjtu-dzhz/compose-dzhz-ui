---
title: 勾选框
group: controls
order: 2
---

# 勾选框 AppCheckbox

圆形的勾选框，用在待办、多选列表这类可以选好几项的地方。选中时颜色从圆心长满，再写出一个对勾。

<Demo id="checkbox" :height="300" />

## 用法

```kotlin
var done by remember { mutableStateOf(false) }

AppCheckbox(done, onCheckedChange = { done = it })
```

## 带一句话

删除前的「同时删除缓存」、提交前的「已经核对过」，给 `label`。点字也能勾，读屏念成一项。

```kotlin
AppCheckbox(wipe, onCheckedChange = { wipe = it }, label = "同时删除缓存")
```

## 整行可点

列表里通常点整行都算。把点击放在行上，`onCheckedChange` 传 `null`，勾选框就只负责显示，读屏也只念一次。

```kotlin
Row(Modifier.toggleable(done, role = Role.Checkbox) { done = it }) {
    Text("买牛奶", Modifier.weight(1f))
    AppCheckbox(done, onCheckedChange = null)
}
```

这时触感也由行来给：勾选框只在自己处理点击时才震。

只能选一项用[单选](/components/radio)，立刻生效的设置用[开关](/components/switch)，不想自己排行用[选项组](/components/option-group)里的 `AppCheckRow`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `checked` | 是否勾选 | 必填 |
| `onCheckedChange` | 点了以后的新值；`null` 时只显示 | 必填 |
| `modifier` | 图形固定 24dp，内边距加在这里可以扩大点按范围 | `Modifier` |
| `label` | 勾选框后面的一句话，不给就只有勾选框；给了以后 `onCheckedChange` 不能是 `null` | 无 |
| `enabled` | 能不能点；不能点时变淡 | `true` |
