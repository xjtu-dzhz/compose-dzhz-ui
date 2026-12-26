---
title: Text, dates and settings
order: 6
---

# Text, dates and settings

Your app can replace the built-in text, the way dates are written, and the storage behind the haptics switch.

## Switching to English

Every phrase that components bring along is in `UiWords`, including those only screen readers say. The default is Chinese, and an English set is included. Provide it once at the root and all components follow:

```kotlin
val english = Locale.current.language == "en"

DzhzTheme {
    CompositionLocalProvider(
        LocalUiWords provides if (english) UiWords.English else UiWords.Chinese,
        LocalMarkdownWords provides if (english) MarkdownWords.English else MarkdownWords(),
    ) { App() }
}
```

`Locale` is in `androidx.compose.ui.text.intl`. `LocalMarkdownWords` belongs to the separate `markdown` module. Leave it out if you do not use that module.

## Changing a few phrases

```kotlin
LocalUiWords provides UiWords.English.copy(retry = "Try again", upToDate = "All caught up")
```

To change the text of a single component, most have a parameter for it, such as `label` on `SearchField`.

## Adding a language

Start from `UiWords.English.copy(…)` and fill in each item. If you call `UiWords(…)` directly, anything you leave out is in Chinese.

```kotlin
val French = UiWords.English.copy(
    cancel = "Annuler",
    search = "Rechercher",
    retry = "Réessayer",
    page = { index, count -> "Page $index sur $count" },
    dates = FrenchDates,
)
```

Phrases with a number or a name are functions, so you control word order and plurals. Text for the card board is in `board`, a `BoardWords`. Items you leave out of a new `BoardWords` are also in Chinese.

## Dates

`DateWords` decides how the calendar writes dates. Each function returns a complete phrase, so every language can order the day, month and year its own way.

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

`weekdays` starts on Monday. With `by DateWords.English`, whatever you do not override stays in English, so complete the list before you ship:

| Member | Where it appears |
| --- | --- |
| `pick` / `pickMonth` / `today` | Choose a date, choose a month, back to today |
| `previousMonth` / `nextMonth` / `previousYear` / `nextYear` | Paging buttons, for screen readers |
| `weekdays` | The header row, seven items |
| `year` / `month` / `yearMonth` | The calendar title, and the months shown after tapping it |
| `day` / `detail` | The selected day, and the line below with the weekday and distance from today |
| `spoken` | What a screen reader says for a day |

## Haptics

One switch controls all built-in vibration. It is on by default. Add the ready-made row to your settings page:

```kotlin
SettingsCard { HapticsSettingItem() }
```

For your own switch, use `HapticsPrefs.isEnabled()` and `HapticsPrefs.setEnabled(…)`. On Android, nothing vibrates while the phone is silent.

To vibrate from your own page, use `rememberHaptics()` and pick by meaning. The library chooses the actual effect:

```kotlin
val haptics = rememberHaptics()

haptics.success()   // also tick, click, lowTick and error
```

Vibrate once per action. A long press through `appCombinedClickable` already does, so do not add another in the callback. Desktop and the web have no vibration by default.

## Saving settings

The switches for haptics and hidden content are kept in memory and lost when the app closes. To save them, connect `UiStore.open` to your own storage at startup, before any component is used.

```kotlin
class PrefsStore(private val prefs: SharedPreferences) : UiStore {
    override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
}

UiStore.open = { name -> PrefsStore(context.getSharedPreferences(name, Context.MODE_PRIVATE)) }
```

`open` is called every time a setting is read or written, including before each vibration. If opening your storage is slow, cache it by `name`.
