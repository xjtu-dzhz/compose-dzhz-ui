---
title: Streaming text
group: motion
order: 6
---

# StreamingText and BlurReveal

Text that appears as it is produced. Choose by length: `StreamingText` for a one-line status, `BlurRevealText` for a sentence or two, and `blurReveal` for long answers.

<Demo id="streaming-text" :height="380" />

## A one-line status

```kotlin
StreamingText("Checking the weekend weather…")
```

Characters fly in at a steady pace, even when a long chunk arrives at once. Pass all the text received so far, not just the new part. If something in the middle changes, it restarts from there. Only one line is shown. When it runs out of room, the newest text stays and the left side fades out.

## A sentence or two

```kotlin
BlurRevealText("Good morning. A fine day to be out.")
```

The text comes into focus, and does so again whenever it changes.

## Long answers

New characters come into focus while earlier ones stay still. Create a queue, take one line per paragraph, and attach both `onTextLayout` and `blurReveal`:

```kotlin
val queue = rememberRevealQueue(active = generating)
val line = queue.rememberLine(0)

Text(answer, Modifier.fillMaxWidth().blurReveal(line), onTextLayout = line::onTextLayout)
```

Number paragraphs `0`, `1`, `2` in reading order, and each waits for the one before it. Do not put `padding` after `blurReveal`. For code, tables and anything that appears as a block, use `Modifier.revealBlock(queue, index)`.

Set `active` to `false` when generation ends. Characters still waiting will finish. To avoid a replay when a list scrolls back, use `settledBlocks` to say how many paragraphs are already there.

## Parameters

`StreamingText`

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | All the text received so far | required |
| `animateFirst` | Animate text that is there from the start | `true` |
| `onSettled` | Runs when all current characters have landed | empty |

`rememberRevealQueue`

| Parameter | Description | Default |
| --- | --- | --- |
| `active` | Whether new characters animate | required |
| `settledBlocks` | Paragraphs shown at once on first display | `0` |
