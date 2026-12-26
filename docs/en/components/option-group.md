---
title: Option group
group: controls
order: 13
---

# AppOptionGroup

A set of options inside a dialog or sheet. `AppOptionGroup` is a rounded card that holds rows of `AppCheckRow`.

<Demo id="option-group" :height="360" />

## Usage

```kotlin
AppOptionGroup {
    notices.forEach { notice ->
        AppCheckRow(notice.name, selected = notice in on, onClick = { toggle(notice) })
    }
}
```

A selected row turns to the accent color and shows a tick on the right. The card is one level lighter than the page or sheet behind it, so use the theme's `surface` as the background to tell them apart.

The card is not limited to `AppCheckRow`. You can put your own rows in it, such as text with a [radio](/en/components/radio) or a [switch](/en/components/switch).

For options that are full sentences, or that people can write themselves, use a [choice list](/en/components/choice-list).

## Parameters

`AppCheckRow`:

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The text; wraps when long | required |
| `selected` | Whether it is selected | required |
| `onClick` | Runs on tap | required |
