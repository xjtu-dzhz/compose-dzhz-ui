---
title: 日期选择
group: controls
order: 10
---

# 日期选择 AppDatePickerDialog

选一天。`AppDatePickerDialog` 是带确定、取消的对话框，两颗按钮在标题右边，`DayCalendar` 是可以直接放在页面里的月历。

<Demo id="date-picker" :height="640" finger />

## 用法

```kotlin
var asking by remember { mutableStateOf(false) }

AppDatePickerDialog(
    show = asking,
    title = "出发日期",
    date = date,
    minDate = LocalDate(2026, 1, 1),
    maxDate = LocalDate(2027, 12, 31),
    onDismiss = { asking = false },
    onConfirm = { date = it; asking = false },
)
```

`LocalDate` 来自 `kotlinx.datetime`，库已经带上，不用另外引。对话框一直留在组合里，只改 `show`，收起的动画才完整。点确定只回调 `onConfirm`，关掉对话框要自己做。

## 看和选分开

左右滑、点箭头换月；点年月会退远一步，看到一整年的十二个月。这些只是翻看，点了哪天才算选中。选中的不是今天、或者翻到了别的月份时，日期下面那一行会出现「今天」，点一下就选中今天。

对话框里可以用键盘：方向键挪一天或一周，Home、End 到这周的头尾，PageUp、PageDown 翻月，加 Shift 翻年，回车确定。

列宽不到 44dp 时，选中的圆跟着列宽缩小；系统字号放大时，格子里的数字最多放大到不出格。

## 放在页面里

```kotlin
DayCalendar(
    value = date,
    onValueChange = { date = it },
    minDate = first,
    maxDate = last,
    today = today,
    title = "出发日期",
)
```

`DayCalendar` 点一下立刻生效，`today` 要自己传。日期怎么写、周几怎么称呼跟随 `LocalUiWords`，见[主题](/guide/theme#控件自带的文字)。

## 参数

`AppDatePickerDialog`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `show` | 是否显示 | 必填 |
| `title` | 大字上面的说明；空白时写「选择日期」 | 必填 |
| `date` | 打开时选中哪天 | 必填 |
| `minDate` / `maxDate` | 最早、最晚可选的一天 | 必填 |
| `onDismiss` | 取消、点外面、返回 | 必填 |
| `onConfirm` | 点了确定，给出选中的日期 | 必填 |
| `today` | 今天是哪天 | 按系统时区 |

`DayCalendar`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` / `onValueChange` | 选中的日期 / 点了哪天 | 必填 |
| `minDate` / `maxDate` | 最早、最晚可选的一天 | 必填 |
| `today` | 今天是哪天，会标出来 | 必填 |
| `title` | 大字上面的说明 | `""` |
