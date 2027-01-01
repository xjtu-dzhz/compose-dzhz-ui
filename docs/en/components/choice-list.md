---
title: Choice list
group: controls
order: 12
---

# ChoiceList

One question of a poll or survey. Each option is a card, and long text wraps. It supports single and multiple selection, and can offer an "Other" option for people to fill in.

<Demo id="choice-list" :height="500" />

## Usage

```kotlin
val options = listOf("Hiking", "An exhibition", "Cooking at home")
val state = rememberChoiceState(key = question.id, options, multiple = false)

ChoiceList(state, options, allowOther = true)
PillButton("Submit", { submit(state.answers) }, enabled = state.answers.isNotEmpty() && !state.otherMissing)
```

`key` identifies the question. A new key starts a fresh selection. Change it as well when the options or `multiple` change.

## Answers

`state.answers` is what you submit: the selected options in their original order, followed by the custom one.

- With single selection, tapping the selected option again clears it, and `answers` becomes empty.
- `otherMissing` is `true` when "Other" is selected but left blank. Do not allow submitting in that case.
- In the custom text, the Chinese enumeration comma `、` is replaced with `，`, so that `、` can be used to join several answers.

To edit an earlier answer, pass it as `previous`. An entry that is not one of the options goes into "Other".

## A single card

To use only the card and manage the state yourself, use `ChoiceTile`:

```kotlin
ChoiceTile("Hiking", selected = picked, multiple = false, onClick = { picked = !picked })
```

For short options that people can pick at a glance, use an [option group](/en/components/option-group), which puts them on one card instead of stacking a card for each.

## Parameters

`rememberChoiceState`:

| Parameter | Description | Default |
| --- | --- | --- |
| `key` | Identifies the question | required |
| `options` | All options | required |
| `multiple` | Allow multiple selection | required |
| `previous` | Earlier answers | empty |

`ChoiceList`:

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | The state from above | required |
| `options` | All options, the same list as in `state` | required |
| `allowOther` | Add "Other" at the end, which opens a text field when selected | required |
