---
title: Poll option
group: controls
order: 15
---

# PollOption

One option in a poll. After voting, the share fills in from the left and the percentage rolls up.

<Demo id="poll-option" :height="420" />

## Usage

```kotlin
for ((i, option) in poll.options.withIndex()) PollOption(
    option.text, selected = i == mine, onClick = { vote(i) },
    share = if (mine < 0) null else option.share,
)
```

Leave `share` as `null` to hide the result, for example until the person has voted. Their own choice has a tick and its own colour.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The option | required |
| `selected` | Whether it is chosen | required |
| `onClick` | Vote for it | required |
| `share` | Share from 0 to 1 | `null` |
| `enabled` | Whether voting is open | `true` |
