---
title: 文字、日期与设置
order: 6
---

# 文字、日期与设置

控件自带的文字、日期写法和触感开关都可以由应用替换。

## 换成英文

控件自带的每一句话都在 `UiWords` 里，包括只有读屏软件会念的。默认是中文，另有一份英文。在最外层提供一次，所有控件都会跟着换：

```kotlin
val english = Locale.current.language == "en"

DzhzTheme {
    CompositionLocalProvider(
        LocalUiWords provides if (english) UiWords.English else UiWords.Chinese,
        LocalMarkdownWords provides if (english) MarkdownWords.English else MarkdownWords(),
    ) { App() }
}
```

`Locale` 在 `androidx.compose.ui.text.intl` 包里。`LocalMarkdownWords` 属于单独的 `markdown` 模块，没有引用就不用写。

## 只改几句

```kotlin
LocalUiWords provides UiWords.Chinese.copy(retry = "再试一次", upToDate = "已是最新")
```

只有一个控件要用不同的字时，多数控件有对应的参数，例如 `SearchField` 的 `label`。

## 加一种语言

从 `UiWords.English.copy(…)` 开始，逐项填写。直接写 `UiWords(…)` 时，没有填的会是中文。

```kotlin
val French = UiWords.English.copy(
    cancel = "Annuler",
    search = "Rechercher",
    retry = "Réessayer",
    page = { index, count -> "Page $index sur $count" },
    dates = FrenchDates,
)
```

带数字或名称的句子是函数，语序和单复数由你决定。卡片板的文字在 `board` 里，类型是 `BoardWords`，它没填的项同样是中文。

## 日期的写法

月历上的日期由 `DateWords` 决定，每个函数返回完整的一句，年月日的先后由各语言自己安排。

```kotlin
object FrenchDates : DateWords by DateWords.English {
    private val months = listOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.")

    override val pick = "Choisir une date"
    override val today = "Aujourd'hui"
    override val weekdays = listOf("L", "M", "M", "J", "V", "S", "D")
    override fun month(month: Month) = months[month.number - 1]
    override fun day(date: LocalDate) = "${date.day} ${month(date.month)}"
}
```

`weekdays` 从周一开始。用 `by DateWords.English` 时，没有改写的部分会是英文，正式使用前应全部写完：

| 成员 | 用在哪里 |
| --- | --- |
| `pick` / `pickMonth` / `today` | 选择日期、选择年月、回到今天 |
| `previousMonth` / `nextMonth` / `previousYear` / `nextYear` | 翻页按钮，读屏念 |
| `weekdays` | 表头，七个 |
| `year` / `month` / `yearMonth` | 月历的标题，和点开标题后的月份 |
| `day` / `detail` | 选中的那天，和下面一行周几、离今天几天 |
| `spoken` | 读屏念一格 |

## 触感

控件自带的震动都受同一个开关控制，默认打开。设置页里直接放现成的一行：

```kotlin
SettingsCard { HapticsSettingItem() }
```

自己做开关时，读写 `HapticsPrefs.isEnabled()` 和 `HapticsPrefs.setEnabled(…)`。安卓手机静音时也不会震。

页面里需要震一下时用 `rememberHaptics()`，按场景选，不用管具体的震动方式：

```kotlin
val haptics = rememberHaptics()

haptics.success()   // 另有 tick、click、lowTick、error
```

一次操作只震一下。`appCombinedClickable` 的长按自带震动，回调里不要再加。桌面和网页默认没有震动。

## 把设置存下来

触感和隐私遮挡的开关默认只保存在内存里，退出应用就会丢失。要保存下来，启动时把 `UiStore.open` 接到自己的存储，必须在用到任何控件之前完成。

```kotlin
class PrefsStore(private val prefs: SharedPreferences) : UiStore {
    override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
}

UiStore.open = { name -> PrefsStore(context.getSharedPreferences(name, Context.MODE_PRIVATE)) }
```

`open` 每次读写设置时都会调用，震动之前也会。打开存储较慢的，应按 `name` 缓存。
