---
title: Avatar
group: controls
order: 18
---

# Avatar

A round avatar. Without a picture it shows the first letter, always in the same colour for the same name.

<Demo id="avatar" :height="300" />

## Usage

```kotlin
Avatar(user.name)
Avatar(user.name, size = 56.dp) { AsyncImage(user.photo, null, Modifier.matchParentSize()) }
```

Load the picture however you like and draw it in `image`, filling the parent. The letter shows until it arrives.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `name` | Name | required |
| `size` | Diameter | `40.dp` |
| `color` | Colour | from the name |
| `image` | Picture | `null` |
