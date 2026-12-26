---
title: Step swap
group: motion
order: 2
---

# StepSwap

Moves between the steps of one task. Going forward, the current step shrinks away and the next one settles in from the front. Going back reverses it. If the steps differ in height, the height follows. Use it for onboarding and multi-step forms.

<Demo id="step-swap" :height="380" />

## Usage

```kotlin
var step by remember { mutableIntStateOf(0) }
var forward by remember { mutableStateOf(true) }

StepSwap(step, forward = forward) { shown ->
    when (shown) {
        0 -> PlaceStep()
        else -> NightsStep()
    }
}
```

Whenever you change `step`, set `forward` to match the direction.

## Swiping back

Pass `previous` to allow swiping right to go back. The steps follow the finger and spring back if the swipe is too short. When it is long enough, `onBack` runs. Set `step` to the previous one and `forward` to `false` there:

```kotlin
StepSwap(
    step, forward = forward,
    previous = (step - 1).takeIf { it >= 0 },
    onBack = { forward = false; step -= 1 },
) { shown -> StepContent(shown) }
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `step` | The current step, never `null` | required |
| `forward` | Whether this move goes forward | `true` |
| `previous` | The step a right swipe returns to, or `null` for no swipe | `null` |
| `onBack` | Runs after a completed swipe | empty |
| `align` | How steps line up when their sizes differ | `Alignment.TopCenter` |
