---
title: Soft swap
group: motion
order: 1
---

# SoftSwap

Replaces a small piece of content. The old one blurs and fades, the new one comes into focus, and the size follows without a bounce. Use it for status text, or to turn a skeleton into real content.

<Demo id="soft-swap" :height="300" />

## Usage

```kotlin
SoftSwap(status) { shown -> Text(shown) }
```

It swaps whenever `state` changes. Draw from the value passed to the lambda. If you read the outer state instead, the outgoing layer changes too.

Avoid it for full-page lists. Blurring that much on every frame is expensive, and a plain fade is enough.

## Appearing and disappearing

To show or hide one element, use `SoftAppear`. It also opens and closes its own height:

```kotlin
SoftAppear(visible = saved) { Text("Saved") }
```

## Which one to use

- Only the numbers in a sentence change: [RollText](/en/components/roll-text).
- Previous and next steps of one task: [StepSwap](/en/components/step-swap).
- A whole block changes after tapping a tab: [AppSwitchContent](/en/components/switch-content).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | A change triggers the swap | required |
| `align` | How the two versions line up when their sizes differ | `Alignment.Center` |
| `blur` | Blur radius at its strongest | `8.dp` |
| `content` | Draws the given value | required |

`SoftAppear` takes `visible`, `modifier`, `blur` and `content`.
