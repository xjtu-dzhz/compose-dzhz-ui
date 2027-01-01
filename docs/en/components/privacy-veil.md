---
title: Privacy veil
group: motion
order: 7
---

# PrivateContent

Covers balances, ID numbers and similar content with drifting grains. A tap clears them outward from the finger. The content is covered again when the user leaves the page or switches apps.

<Demo id="privacy-veil" :height="480" />

## Usage

```kotlin
val Amounts = PrivacyKind("amounts")

PrivateContent(Amounts, label = "Balance") { Text("$1,837.60") }
```

You decide how to group content into kinds. Each kind has a switch that is off by default, in which case the content shows as usual. Let people turn it on in settings:

```kotlin
SwitchPreference(
    "Hide amounts",
    checked = PrivacyVeilPrefs.hides(Amounts),
    onCheckedChange = { PrivacyVeilPrefs.setHides(Amounts, it) },
)
```

`UiStore.open` decides where the switch is stored. Without a store it lives in memory and returns to off on the next launch.

If your app changes the store without going through `setHides`, for example when it restores a backup or syncs, call `PrivacyVeilPrefs.reload()` afterwards. Every switch then takes its stored value, and open pages cover or show their content to match. It does not write to the store. Content the user has already revealed stays revealed until they leave the page or the window loses focus.

## Revealing together

When a page has many numbers, wrap them in `PrivacyGroup`. Tapping one reveals them all:

```kotlin
PrivacyGroup {
    for (bill in bills) PrivateContent(Amounts, bill.name) { Text(bill.amount) }
}
```

## While covered

The content is not drawn at all, so screenshots hold no pixels derived from it. Its text cannot be selected, and screen readers say "Balance, hidden". Make `label` say what the content is, and keep the actual value out of it.

The veil is as large as the content, so its length can still be guessed. Give it a fixed width if that matters.

A tap only reveals the content and does not reach the row around it. A long press still does.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `kind` | Which kind it is, and so which switch applies | required |
| `label` | Name read by screen readers | required |
| `color` | Color of the grains. Pass the text color | content color |
| `soften` | Bring the content into focus as the grains clear | `true` |
