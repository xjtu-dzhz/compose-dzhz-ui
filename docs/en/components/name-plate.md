---
title: Name plate
group: controls
order: 23
---

# NamePlate

A name that must be read clearly, such as the account about to be used. It cannot be tapped.

<Demo id="name-plate" :height="240" />

## Usage

```kotlin
NamePlate("lin@example.com", leading = { Avatar("林舟", size = NamePlateFigure) })
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Name | required |
| `leading` | Avatar or emoji in front | `null` |
| `color` | A light tint, for telling several apart | none |
