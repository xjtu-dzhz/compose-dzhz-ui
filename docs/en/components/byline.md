---
title: Byline
group: lists
order: 17
---

# Byline

Who wrote it, in what role and when. Use it at the top of posts and comments.

<Demo id="byline" :height="360" />

## Usage

```kotlin
Byline("林舟", meta = "昨天 21:40", avatar = { Avatar("林舟") }, tags = { Tag("作者") }, action = "回复", onAction = { reply() })
```

When space runs out the name is shortened first; tags and time stay visible.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `name` | Name | required |
| `meta` | Line under the name, usually the time | `""` |
| `avatar` | Avatar | `null` |
| `tags` | Roles after the name | `null` |
| `trailing` | Content on the far right | `null` |
| `action` / `onAction` | A small action after the time | `""` |
