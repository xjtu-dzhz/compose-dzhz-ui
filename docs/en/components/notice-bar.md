---
title: Notice bar
group: feedback
order: 7
---

# NoticeBar

One line of information that stays on the page.

<Demo id="notice-bar" :height="420" />

## Usage

```kotlin
NoticeBar("没有网络，显示的是昨天的内容", tone = NoticeTone.Warning) {
    TextLink("重试", ::reload)
}
```

Colour and icon follow `tone`: `Plain`, `Info`, `Success`, `Warning` or `Danger`. New text fades in from a blur.

For something that leaves on its own use a [banner](/en/components/banner). For a one-time hint, pass `onClose`. To make the whole bar tappable, pass `onClick`.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The message | required |
| `tone` | Tone | `NoticeTone.Plain` |
| `trailing` | Actions on the right | `null` |
