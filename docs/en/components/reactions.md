---
title: Reactions
group: controls
order: 26
---

# EmojiRow, ReactionChip

`EmojiRow` is a row of emoji to choose from; `ReactionChip` shows one reaction and its count.

<Demo id="reactions" :height="360" />

## Usage

```kotlin
EmojiRow(all, isPicked = { all[it] in mine }, onPick = { toggle(all[it]) })

Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    counts.forEach { (emoji, n) -> ReactionChip(emoji, n, picked = emoji in mine) { toggle(emoji) } }
}
```

Tap an emoji, or hold and slide to one and release. It fits at the top of a [preview menu](/en/components/preview-menu). Without `onToggle` a `ReactionChip` is read-only.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `emojis` | The emoji | required |
| `isPicked` / `onPick` | Which are picked, and the one tapped | required |
| `emoji` / `count` | Emoji and count | required |
| `picked` / `onToggle` | Whether it is the person's own, and on tap | required |
| `enabled` | Can be tapped | `true` |
